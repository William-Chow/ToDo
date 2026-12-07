package com.menu.my.todo

import android.Manifest
import android.app.TimePickerDialog
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.format.DateFormat
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.android.gms.ads.MobileAds
import com.menu.my.todo.ads.AdConsent
import com.menu.my.todo.ads.InterstitialAdController
import com.menu.my.todo.data.Templates
import com.menu.my.todo.model.AreaIcons
import com.menu.my.todo.model.Chore
import com.menu.my.todo.model.doneToday
import com.menu.my.todo.model.isDueBy
import com.menu.my.todo.model.shareText
import com.menu.my.todo.model.shownMemberIds
import com.menu.my.todo.notification.DailyReminder
import com.menu.my.todo.ui.screens.EditorScreen
import com.menu.my.todo.ui.screens.HomeTabsScreen
import com.menu.my.todo.ui.screens.RoomScreen
import com.menu.my.todo.ui.screens.SettingsScreen
import com.menu.my.todo.ui.screens.SetupScreen
import com.menu.my.todo.ui.theme.TodoTheme
import com.menu.my.todo.viewmodel.ChoreDraft
import com.menu.my.todo.viewmodel.HomeViewModel
import com.menu.my.todo.viewmodel.Route
import com.menu.my.todo.viewmodel.millisUntilNextDay
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private lateinit var interstitialAds: InterstitialAdController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        interstitialAds = InterstitialAdController(this)
        gatherAdConsent()
        DailyReminder.reschedule(this)
        setContent {
            val viewModel: HomeViewModel = viewModel()
            // The day can turn over while the app is away — caught up as soon as it is back on
            // screen — or while it is open, which is what the wait for midnight is for.
            val lifecycleOwner = LocalLifecycleOwner.current
            LaunchedEffect(viewModel, lifecycleOwner) {
                lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                    while (true) {
                        viewModel.catchUpWithToday()
                        delay(millisUntilNextDay(System.currentTimeMillis()))
                    }
                }
            }
            TodoTheme(themeMode = viewModel.themeMode) {
                KemasApp(
                    viewModel,
                    adsAllowed = AdConsent.canRequestAds,
                    privacyOptionsRequired = AdConsent.privacyOptionsRequired,
                    onPrivacyOptions = { showPrivacyOptions() },
                    onChoreSaved = { interstitialAds.onTaskSaved() }
                )
            }
        }
    }

    /** Consent first, ads second: the order is what the policy is about. */
    private fun gatherAdConsent() {
        AdConsent.gather(this) { startAdsIfAllowed() }
    }

    /** Safe to call more than once: the SDK starts once and [InterstitialAdController] holds one ad. */
    private fun startAdsIfAllowed() {
        if (!AdConsent.canRequestAds) return
        // Initializing the ads SDK does disk and network I/O, so keep it off the main thread.
        lifecycleScope.launch(Dispatchers.IO) {
            MobileAds.initialize(this@MainActivity)
            withContext(Dispatchers.Main) { interstitialAds.preload() }
        }
    }

    private fun showPrivacyOptions() {
        AdConsent.showPrivacyOptions(this) { shown ->
            if (!shown) {
                Toast.makeText(this, R.string.privacy_options_unavailable, Toast.LENGTH_SHORT).show()
            }
            interstitialAds.onConsentChanged()
            startAdsIfAllowed()
        }
    }
}

@Composable
fun KemasApp(
    vm: HomeViewModel,
    adsAllowed: Boolean,
    privacyOptionsRequired: Boolean,
    onPrivacyOptions: () -> Unit,
    onChoreSaved: () -> Unit
) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val reminderTime = remember(vm.reminderMinute, locale) {
        LocalTime.of(vm.reminderMinute / 60, vm.reminderMinute % 60)
            .format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale))
    }

    // Reminders need the notification permission from Android 13 on. It is asked for when the user
    // turns them on — the moment the question makes sense — rather than at first launch.
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        vm.setReminder(granted)
        if (!granted) Toast.makeText(context, R.string.reminder_permission_denied, Toast.LENGTH_LONG).show()
    }
    fun setReminder(on: Boolean) {
        if (on && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            vm.setReminder(on)
        }
    }
    fun pickTime() {
        TimePickerDialog(
            context,
            { _, hour, minute -> vm.changeReminderTime(hour * 60 + minute) },
            vm.reminderMinute / 60,
            vm.reminderMinute % 60,
            DateFormat.is24HourFormat(context)
        ).show()
    }
    fun openEditor(choreId: Int?, areaId: Int?) {
        if (vm.home.areas.isEmpty()) vm.addArea(context.getString(R.string.room_whole_home), AreaIcons.HOME)
        vm.navigate(Route.Edit(choreId, areaId))
    }

    BackHandler(enabled = vm.canGoBack) { vm.back() }

    when (val route = vm.route) {
        Route.Setup -> {
            var wantReminder by remember { mutableStateOf(true) }
            SetupScreen(
                reminderEnabled = wantReminder,
                reminderTime = reminderTime,
                onReminderChange = { wantReminder = it },
                onPickTime = ::pickTime,
                onCreate = { rooms ->
                    vm.createPlan(rooms)
                    if (wantReminder) setReminder(true)
                },
                onStartEmpty = {
                    vm.startEmpty()
                    if (wantReminder) setReminder(true)
                }
            )
        }

        Route.Today, Route.Rooms -> HomeTabsScreen(
            home = vm.home,
            today = vm.today,
            showRooms = route == Route.Rooms,
            memberFilter = vm.memberFilter,
            migratedTasks = vm.migratedTasks,
            adsAllowed = adsAllowed,
            onTab = { rooms -> vm.navigate(if (rooms) Route.Rooms else Route.Today) },
            onFilter = vm::setFilter,
            onToggle = { chore -> toggle(vm, chore) },
            onOpenChore = { openEditor(it.id, null) },
            onAddChore = { openEditor(null, null) },
            onOpenRoom = { vm.navigate(Route.Room(it.id)) },
            onAddRoom = { name, icon -> vm.navigate(Route.Room(vm.addArea(name, icon))) },
            onShare = { shareToday(context, vm) },
            onSettings = { vm.navigate(Route.Settings) },
            onDismissMigration = vm::dismissMigrationNotice
        )

        is Route.Room -> {
            val area = vm.area(route.areaId)
            if (area == null) {
                LaunchedEffect(route) { vm.back() }
            } else {
                RoomScreen(
                    home = vm.home,
                    area = area,
                    today = vm.today,
                    adsAllowed = adsAllowed,
                    onBack = vm::back,
                    onToggle = { chore -> toggle(vm, chore) },
                    onOpenChore = { openEditor(it.id, area.id) },
                    onAddChore = { openEditor(null, area.id) },
                    onQuickAdd = { res ->
                        val template = Templates.rooms.flatMap { it.chores }.first { it.name == res }
                        vm.saveChore(
                            ChoreDraft(
                                id = null,
                                name = context.getString(res),
                                areaId = area.id,
                                every = template.every,
                                unit = template.unit,
                                dueDay = vm.today,
                                memberIds = emptyList(),
                                takeTurns = false,
                                note = ""
                            )
                        )
                    },
                    onEditRoom = { name, icon -> vm.updateArea(area.id, name, icon) },
                    onDeleteRoom = { vm.deleteArea(area.id); vm.back() }
                )
            }
        }

        is Route.Edit -> EditorScreen(
            chore = route.choreId?.let(vm::chore),
            areas = vm.home.areas,
            members = vm.home.members,
            initialAreaId = route.areaId,
            today = vm.today,
            onSave = { draft ->
                vm.saveChore(draft)
                vm.back()
                onChoreSaved()
            },
            onDelete = {
                route.choreId?.let(vm::deleteChore)
                vm.back()
            },
            onManagePeople = { vm.navigate(Route.Settings) },
            onBack = vm::back
        )

        Route.Settings -> SettingsScreen(
            members = vm.home.members,
            reminderEnabled = vm.reminderEnabled,
            reminderTime = reminderTime,
            themeMode = vm.themeMode,
            dynamicColorAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
            languagePickerAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
            privacyOptionsRequired = privacyOptionsRequired,
            versionName = BuildConfig.VERSION_NAME,
            onAddMember = vm::addMember,
            onRenameMember = vm::renameMember,
            onRemoveMember = vm::removeMember,
            onReminderChange = ::setReminder,
            onPickTime = ::pickTime,
            onTheme = vm::setTheme,
            onLanguage = { openLanguageSettings(context) },
            onPrivacyPolicy = { openPrivacyPolicy(context) },
            onPrivacyOptions = onPrivacyOptions,
            onBack = vm::back
        )
    }
}

/** Ticks a chore off, or takes back today's tick. */
private fun toggle(vm: HomeViewModel, chore: Chore) {
    if (chore.doneToday(vm.today) || chore.doneOnce) vm.undoDone(chore.id) else vm.markDone(chore.id)
}

/** Today's list as text, to send to the family chat. */
private fun shareToday(context: Context, vm: HomeViewModel) {
    val today = vm.today
    val home = vm.home
    val areas = home.areas.associateBy { it.id }
    val members = home.members.associateBy { it.id }
    val due = home.chores.filter { it.isDueBy(today) }.sortedBy { it.dueDay }
    val lines = due.map { chore ->
        val people = chore.shownMemberIds(members.keys).mapNotNull { members[it]?.name }
        val detail = listOfNotNull(areas[chore.areaId]?.name, people.joinToString(", ").ifEmpty { null }).joinToString(" · ")
        chore.name to detail
    }
    val date = LocalDate.ofEpochDay(today).format(
        DateTimeFormatter.ofPattern(context.getString(R.string.date_header_pattern), context.resources.configuration.locales[0])
    )
    val text = shareText(
        header = context.getString(R.string.share_header, date),
        lines = lines,
        allDoneLine = context.getString(R.string.share_all_done)
    ) + "\n\n" + context.getString(R.string.share_footer)
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    try {
        context.startActivity(Intent.createChooser(send, context.getString(R.string.action_share)))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, R.string.share_unavailable, Toast.LENGTH_SHORT).show()
    }
}

/** The page Play lists for the app, which Play also wants reachable from inside it. */
private const val PRIVACY_POLICY_URL = "https://github.com/William-Chow/ToDo/blob/main/PRIVACY.md"

private fun openPrivacyPolicy(context: Context) {
    val intent = Intent(Intent.ACTION_VIEW, PRIVACY_POLICY_URL.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, R.string.privacy_policy_unavailable, Toast.LENGTH_LONG).show()
    }
}

/** Android 13's per-app language screen, where the app can be set apart from the phone's language. */
private fun openLanguageSettings(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val intent = Intent(Settings.ACTION_APP_LOCALE_SETTINGS, Uri.fromParts("package", context.packageName, null))
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)))
    }
}
