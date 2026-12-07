package com.menu.my.todo.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import com.menu.my.todo.R
import com.menu.my.todo.data.HomeStorage
import com.menu.my.todo.data.Templates
import com.menu.my.todo.data.migrateLegacy
import com.menu.my.todo.model.Area
import com.menu.my.todo.model.Chore
import com.menu.my.todo.model.FreqUnit
import com.menu.my.todo.model.Home
import com.menu.my.todo.model.Member
import com.menu.my.todo.model.cycleDays
import com.menu.my.todo.model.markDone
import com.menu.my.todo.model.staggeredDueDays
import com.menu.my.todo.model.undoDone
import com.menu.my.todo.notification.DailyReminder
import com.menu.my.todo.ui.theme.ThemeMode
import java.time.LocalDate

/** Where the app is. Today and Rooms are the two tabs; the rest open on top of them. */
sealed interface Route {
    data object Today : Route
    data object Rooms : Route
    data class Room(val areaId: Int) : Route
    data class Edit(val choreId: Int?, val areaId: Int?) : Route
    data object Setup : Route
    data object Settings : Route
}

/** What the chore editor hands back. [id] is null for a new chore. */
data class ChoreDraft(
    val id: Int?,
    val name: String,
    val areaId: Int,
    val every: Int,
    val unit: FreqUnit,
    val dueDay: Long,
    val memberIds: List<Int>,
    val takeTurns: Boolean,
    val note: String
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = HomeStorage.prefs(application)

    var home by mutableStateOf(Home())
        private set

    /** Today's epoch day. State, so that the lists move on when the day does (see [catchUpWithToday]). */
    var today by mutableLongStateOf(LocalDate.now().toEpochDay())
        private set

    var themeMode by mutableStateOf(loadThemeMode())
        private set

    /** The person Today is filtered to, or null for everyone. */
    var memberFilter by mutableStateOf<Int?>(null)
        private set

    var reminderEnabled by mutableStateOf(DailyReminder.isEnabled(prefs))
        private set
    var reminderMinute by mutableStateOf(DailyReminder.minuteOfDay(prefs))
        private set

    /** Set once when a to-do list from before 2.0 has just been turned into chores. */
    var migratedTasks by mutableStateOf(0)
        private set

    private val backStack = mutableStateListOf<Route>()
    val route: Route get() = backStack.lastOrNull() ?: Route.Today
    val canGoBack: Boolean get() = backStack.size > 1

    init {
        val stored = HomeStorage.load(prefs)
        when {
            stored != null -> home = stored
            else -> {
                val legacy = HomeStorage.loadLegacy(prefs).orEmpty()
                if (legacy.isNotEmpty()) {
                    val migrated = migrateLegacy(legacy, application.getString(R.string.room_my_tasks), today)
                    home = migrated
                    persist()
                    DailyReminder.clearLegacy(application, legacy.map { it.id })
                    migratedTasks = migrated.chores.size
                }
            }
        }
        backStack.add(if (home.chores.isEmpty() && home.areas.isEmpty()) Route.Setup else Route.Today)
        memberFilter = prefs.getInt(KEY_MEMBER_FILTER, -1).takeIf { id -> id >= 0 && home.members.any { it.id == id } }
    }

    // ---- Navigation ------------------------------------------------------------------------------

    fun navigate(to: Route) {
        when (to) {
            // The tabs replace each other rather than stacking up.
            Route.Today, Route.Rooms -> {
                backStack.clear()
                backStack.add(to)
            }
            else -> backStack.add(to)
        }
    }

    fun back() {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    // ---- Day and settings ------------------------------------------------------------------------

    fun catchUpWithToday() {
        today = LocalDate.now().toEpochDay()
    }

    fun setTheme(mode: ThemeMode) {
        themeMode = mode
        prefs.edit { putString(KEY_THEME_MODE, mode.name) }
    }

    fun setFilter(memberId: Int?) {
        memberFilter = memberId
        prefs.edit { putInt(KEY_MEMBER_FILTER, memberId ?: -1) }
    }

    fun setReminder(enabled: Boolean) {
        reminderEnabled = enabled
        DailyReminder.setEnabled(getApplication(), enabled)
    }

    fun changeReminderTime(minute: Int) {
        reminderMinute = minute
        DailyReminder.setMinuteOfDay(getApplication(), minute)
    }

    fun dismissMigrationNotice() {
        migratedTasks = 0
    }

    // ---- Chores ----------------------------------------------------------------------------------

    fun chore(id: Int): Chore? = home.chores.firstOrNull { it.id == id }
    fun area(id: Int): Area? = home.areas.firstOrNull { it.id == id }

    fun markDone(id: Int) = updateChore(id) { it.markDone(today) }

    fun undoDone(id: Int) = updateChore(id) { it.undoDone() ?: it }

    fun saveChore(draft: ChoreDraft) {
        val name = draft.name.trim()
        if (name.isEmpty()) return
        val existing = draft.id?.let(::chore)
        home = if (existing == null) {
            val chore = Chore(
                id = home.nextId,
                name = name,
                areaId = draft.areaId,
                every = draft.every,
                unit = draft.unit,
                dueDay = draft.dueDay,
                memberIds = draft.memberIds,
                takeTurns = draft.takeTurns && draft.memberIds.size > 1,
                note = draft.note.trim()
            )
            home.copy(chores = home.chores + chore, nextId = home.nextId + 1)
        } else {
            val updated = existing.copy(
                name = name,
                areaId = draft.areaId,
                every = draft.every,
                unit = draft.unit,
                dueDay = draft.dueDay,
                memberIds = draft.memberIds,
                takeTurns = draft.takeTurns && draft.memberIds.size > 1,
                turn = if (draft.memberIds == existing.memberIds) existing.turn else 0,
                note = draft.note.trim(),
                // A one-off chore given a repeat (or a new day) is back on the list.
                doneOnce = existing.doneOnce && draft.every <= 0 && draft.dueDay == existing.dueDay
            )
            home.copy(chores = home.chores.map { if (it.id == updated.id) updated else it })
        }
        persist()
    }

    fun deleteChore(id: Int) {
        home = home.copy(chores = home.chores.filterNot { it.id == id })
        persist()
    }

    /** Puts back a chore that was just deleted, where it was. */
    fun restoreChore(chore: Chore, index: Int) {
        if (home.chores.any { it.id == chore.id }) return
        val list = home.chores.toMutableList()
        list.add(index.coerceIn(0, list.size), chore)
        home = home.copy(chores = list)
        persist()
    }

    // ---- Rooms -----------------------------------------------------------------------------------

    fun addArea(name: String, icon: String): Int {
        val id = home.nextId
        home = home.copy(areas = home.areas + Area(id, name.trim(), icon), nextId = id + 1)
        persist()
        return id
    }

    fun updateArea(id: Int, name: String, icon: String) {
        if (name.isBlank()) return
        home = home.copy(areas = home.areas.map { if (it.id == id) it.copy(name = name.trim(), icon = icon) else it })
        persist()
    }

    /** Deletes a room and every chore in it. */
    fun deleteArea(id: Int) {
        home = home.copy(
            areas = home.areas.filterNot { it.id == id },
            chores = home.chores.filterNot { it.areaId == id }
        )
        persist()
    }

    // ---- Household -------------------------------------------------------------------------------

    fun addMember(name: String) {
        if (name.isBlank()) return
        home = home.copy(members = home.members + Member(home.nextId, name.trim()), nextId = home.nextId + 1)
        persist()
    }

    fun renameMember(id: Int, name: String) {
        if (name.isBlank()) return
        home = home.copy(members = home.members.map { if (it.id == id) it.copy(name = name.trim()) else it })
        persist()
    }

    /** Removes a person; their chores go back to anyone, or to whoever else shared them. */
    fun removeMember(id: Int) {
        home = home.copy(
            members = home.members.filterNot { it.id == id },
            chores = home.chores.map { chore ->
                if (id !in chore.memberIds) chore else {
                    val left = chore.memberIds - id
                    chore.copy(memberIds = left, takeTurns = chore.takeTurns && left.size > 1, turn = 0)
                }
            }
        )
        if (memberFilter == id) setFilter(null)
        persist()
    }

    // ---- Setup -----------------------------------------------------------------------------------

    /** Builds the starter plan from the rooms picked on the setup screen, and opens Today. */
    fun createPlan(roomKeys: Set<String>) {
        val app = getApplication<Application>()
        var nextId = home.nextId
        val areas = mutableListOf<Area>()
        val pending = mutableListOf<Chore>()
        for (room in Templates.rooms.filter { it.key in roomKeys }) {
            val area = Area(nextId++, app.getString(room.name), room.icon)
            areas += area
            room.chores.forEach { template ->
                pending += Chore(
                    id = nextId++,
                    name = app.getString(template.name),
                    areaId = area.id,
                    every = template.every,
                    unit = template.unit,
                    dueDay = today
                )
            }
        }
        val dueDays = staggeredDueDays(pending.map { it.cycleDays }, today)
        val chores = pending.mapIndexed { i, chore -> chore.copy(dueDay = dueDays[i]) }
        home = home.copy(areas = home.areas + areas, chores = home.chores + chores, nextId = nextId)
        persist()
        navigate(Route.Today)
    }

    /** Leaves setup with nothing but an empty room to start from. */
    fun startEmpty() {
        if (home.areas.isEmpty()) addArea(getApplication<Application>().getString(R.string.room_whole_home), "home")
        navigate(Route.Rooms)
    }

    // ---- Storage ---------------------------------------------------------------------------------

    private fun updateChore(id: Int, change: (Chore) -> Chore) {
        home = home.copy(chores = home.chores.map { if (it.id == id) change(it) else it })
        persist()
    }

    private fun persist() = HomeStorage.save(prefs, home)

    private fun loadThemeMode(): ThemeMode =
        runCatching { ThemeMode.valueOf(prefs.getString(KEY_THEME_MODE, null) ?: "") }.getOrElse {
            when {
                !prefs.contains(LEGACY_DARK_THEME) -> ThemeMode.SYSTEM
                prefs.getBoolean(LEGACY_DARK_THEME, false) -> ThemeMode.DARK
                else -> ThemeMode.LIGHT
            }
        }

    private companion object {
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_MEMBER_FILTER = "member_filter"
        const val LEGACY_DARK_THEME = "is_dark_theme"
    }
}

/** Milliseconds from [now] until the next local midnight — how long the open app waits to move the day on. */
fun millisUntilNextDay(now: Long, zone: java.time.ZoneId = java.time.ZoneId.systemDefault()): Long {
    val today = java.time.Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val midnight = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    // A second past midnight, so that the day read on waking is the new one.
    return (midnight - now + 1_000L).coerceAtLeast(1_000L)
}
