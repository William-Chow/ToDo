package com.menu.my.todo.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.menu.my.todo.R
import com.menu.my.todo.data.Templates
import com.menu.my.todo.model.Area
import com.menu.my.todo.model.AreaIcons
import com.menu.my.todo.model.Chore
import com.menu.my.todo.model.Home
import com.menu.my.todo.model.doneToday
import com.menu.my.todo.model.freshness
import com.menu.my.todo.model.isDueBy
import com.menu.my.todo.model.isOneOff
import com.menu.my.todo.model.shownMemberIds
import com.menu.my.todo.model.todayProgress
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Lookups every list needs: a chore's room and the names of the people on it. */
private class Labels(home: Home) {
    val areas = home.areas.associateBy { it.id }
    val members = home.members.associateBy { it.id }
    val memberIds = members.keys

    fun people(chore: Chore): String? =
        chore.shownMemberIds(memberIds).mapNotNull { members[it]?.name }.joinToString(", ").ifEmpty { null }
}

/** Today and Rooms: the two tabs under one app bar, with the banner anchored below. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeTabsScreen(
    home: Home,
    today: Long,
    showRooms: Boolean,
    memberFilter: Int?,
    migratedTasks: Int,
    adsAllowed: Boolean,
    onTab: (rooms: Boolean) -> Unit,
    onFilter: (Int?) -> Unit,
    onToggle: (Chore) -> Unit,
    onOpenChore: (Chore) -> Unit,
    onAddChore: () -> Unit,
    onOpenRoom: (Area) -> Unit,
    onAddRoom: (name: String, icon: String) -> Unit,
    onShare: () -> Unit,
    onSettings: () -> Unit,
    onDismissMigration: () -> Unit
) {
    var addingRoom by remember { mutableStateOf(false) }
    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text(stringResource(R.string.app_name), fontWeight = FontWeight.Bold)
                            Text(
                                headerDate(today),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        titleContentColor = MaterialTheme.colorScheme.onPrimary,
                        actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    actions = {
                        if (!showRooms) {
                            IconButton(onClick = onShare) {
                                Icon(Icons.Default.Share, contentDescription = stringResource(R.string.action_share))
                            }
                        }
                        IconButton(onClick = if (showRooms) ({ addingRoom = true }) else onAddChore) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = stringResource(if (showRooms) R.string.action_add_room else R.string.action_add_chore)
                            )
                        }
                        IconButton(onClick = onSettings) {
                            Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.action_settings))
                        }
                    }
                )
                val selected = if (showRooms) 1 else 0
                PrimaryTabRow(
                    selectedTabIndex = selected,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    indicator = {
                        TabRowDefaults.PrimaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(selected, matchContentSize = true),
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                ) {
                    Tab(selected = !showRooms, onClick = { onTab(false) }, text = { Text(stringResource(R.string.tab_today)) })
                    Tab(selected = showRooms, onClick = { onTab(true) }, text = { Text(stringResource(R.string.tab_rooms)) })
                }
            }
        },
        // Left out of the tree rather than left to fail, so no request is made without consent.
        bottomBar = { if (adsAllowed) com.menu.my.todo.ads.AdBanner() }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            if (showRooms) {
                RoomsList(home, today, onOpenRoom, onAdd = { addingRoom = true })
            } else {
                TodayList(home, today, memberFilter, migratedTasks, onFilter, onToggle, onOpenChore, onAddChore, onDismissMigration)
            }
        }
    }
    if (addingRoom) {
        RoomDialog(
            initial = null,
            onDismiss = { addingRoom = false },
            onSave = { name, icon -> addingRoom = false; onAddRoom(name, icon) }
        )
    }
}

@Composable
private fun headerDate(today: Long): String {
    val locale = LocalConfiguration.current.locales[0]
    val pattern = stringResource(R.string.date_header_pattern)
    return remember(today, locale, pattern) {
        LocalDate.ofEpochDay(today).format(DateTimeFormatter.ofPattern(pattern, locale))
    }
}

/** Space under the last row of a list, so that it never sits against the banner. */
private val ListEndPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp)

@Composable
private fun TodayList(
    home: Home,
    today: Long,
    memberFilter: Int?,
    migratedTasks: Int,
    onFilter: (Int?) -> Unit,
    onToggle: (Chore) -> Unit,
    onOpenChore: (Chore) -> Unit,
    onAddChore: () -> Unit,
    onDismissMigration: () -> Unit
) {
    val labels = remember(home) { Labels(home) }
    val visible = remember(home, memberFilter) {
        if (memberFilter == null) home.chores
        else home.chores.filter { memberFilter in it.shownMemberIds(labels.memberIds) }
    }
    val overdue = visible.filter { it.isDueBy(today) && it.dueDay < today }.sortedBy { it.dueDay }
    val dueToday = visible.filter { it.isDueBy(today) && it.dueDay == today }
    val doneToday = visible.filter { it.doneToday(today) }
    val comingUp = visible
        .filter { !it.doneOnce && !it.doneToday(today) && it.dueDay in (today + 1)..(today + 7) }
        .sortedBy { it.dueDay }
    val (done, total) = todayProgress(visible, today)

    LazyColumn(contentPadding = ListEndPadding, modifier = Modifier.fillMaxSize()) {
        if (migratedTasks > 0) {
            item(key = "migrated") {
                MigrationNotice(migratedTasks, onDismissMigration)
            }
        }
        item(key = "progress") { ProgressCard(done, total) }
        if (home.members.isNotEmpty()) {
            item(key = "filter") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 12.dp)
                ) {
                    item {
                        FilterChip(
                            selected = memberFilter == null,
                            onClick = { onFilter(null) },
                            label = { Text(stringResource(R.string.filter_everyone)) }
                        )
                    }
                    items(home.members, key = { it.id }) { member ->
                        FilterChip(
                            selected = memberFilter == member.id,
                            onClick = { onFilter(member.id) },
                            label = { Text(member.name) }
                        )
                    }
                }
            }
        }
        fun section(titleRes: Int, chores: List<Chore>, key: String) {
            if (chores.isEmpty()) return
            item(key = "h-$key") { SectionHeader("${stringResource(titleRes)} · ${chores.size}") }
            items(chores, key = { "$key-${it.id}" }) { chore ->
                val area = labels.areas[chore.areaId]
                ChoreRow(
                    chore = chore,
                    today = today,
                    areaName = area?.name,
                    areaIconKey = area?.icon,
                    people = labels.people(chore),
                    onToggle = { onToggle(chore) },
                    onOpen = { onOpenChore(chore) },
                    modifier = Modifier.animateItem()
                )
            }
        }
        section(R.string.section_overdue, overdue, "overdue")
        section(R.string.section_today, dueToday, "today")
        if (overdue.isEmpty() && dueToday.isEmpty()) {
            item(key = "clear") { AllClear(hasChores = home.chores.isNotEmpty(), onAddChore = onAddChore) }
        }
        section(R.string.section_done_today, doneToday, "done")
        section(R.string.section_coming_up, comingUp, "soon")
    }
}

@Composable
private fun MigrationNotice(count: Int, onDismiss: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(stringResource(R.string.migration_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(pluralStringResource(R.plurals.migration_body, count, count), style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                Text(stringResource(R.string.action_got_it))
            }
        }
    }
}

@Composable
private fun ProgressCard(done: Int, total: Int) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    if (total == 0) stringResource(R.string.progress_nothing_due)
                    else if (done == total) stringResource(R.string.progress_all_done)
                    else stringResource(R.string.progress_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.weight(1f)
                )
                if (total > 0) {
                    Text(
                        stringResource(R.string.progress_count, done, total),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            if (total > 0) {
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { done.toFloat() / total },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(50)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surface,
                    drawStopIndicator = {}
                )
            }
        }
    }
}

@Composable
private fun AllClear(hasChores: Boolean, onAddChore: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 28.dp)
    ) {
        Text("✨", style = MaterialTheme.typography.displaySmall)
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(if (hasChores) R.string.all_clear_title else R.string.empty_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(if (hasChores) R.string.all_clear_body else R.string.empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (!hasChores) {
            Spacer(Modifier.height(12.dp))
            FilledTonalButton(onClick = onAddChore) { Text(stringResource(R.string.action_add_chore)) }
        }
    }
}

// ---- Rooms ------------------------------------------------------------------------------------

@Composable
private fun RoomsList(home: Home, today: Long, onOpenRoom: (Area) -> Unit, onAdd: () -> Unit) {
    LazyColumn(contentPadding = ListEndPadding, modifier = Modifier.fillMaxSize()) {
        items(home.areas, key = { it.id }) { area ->
            val chores = home.chores.filter { it.areaId == area.id && !it.doneOnce }
            val due = chores.count { it.isDueBy(today) }
            val repeating = chores.filterNot { it.isOneOff }
            val freshness = if (repeating.isEmpty()) 1f else repeating.map { it.freshness(today) }.average().toFloat()
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp)
                    .clip(CardDefaults.shape)
                    .clickable { onOpenRoom(area) },
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
                    AreaBadge(area.icon)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            area.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            pluralStringResource(R.plurals.room_chore_count, chores.size, chores.size),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (repeating.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            FreshnessBar(freshness)
                        }
                    }
                    if (due > 0) {
                        Spacer(Modifier.width(12.dp))
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.error) {
                            Text(
                                "$due",
                                color = MaterialTheme.colorScheme.onError,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
        item(key = "add") {
            OutlinedButton(
                onClick = onAdd,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.action_add_room))
            }
        }
    }
}

/** One room's chores, with ready-made ones for that kind of room to add in a tap. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RoomScreen(
    home: Home,
    area: Area,
    today: Long,
    adsAllowed: Boolean,
    onBack: () -> Unit,
    onToggle: (Chore) -> Unit,
    onOpenChore: (Chore) -> Unit,
    onAddChore: () -> Unit,
    onQuickAdd: (nameRes: Int) -> Unit,
    onEditRoom: (name: String, icon: String) -> Unit,
    onDeleteRoom: () -> Unit
) {
    val labels = remember(home) { Labels(home) }
    var editing by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val chores = home.chores.filter { it.areaId == area.id }
        .sortedWith(compareBy<Chore> { it.doneOnce }.thenBy { it.dueDay })
    val names = chores.map { it.name.lowercase() }.toSet()
    val suggestions = suggestionsFor(area.icon).filter { stringResource(it).lowercase() !in names }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(area.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    IconButton(onClick = onAddChore) { Icon(Icons.Default.Add, contentDescription = stringResource(R.string.action_add_chore)) }
                    IconButton(onClick = { editing = true }) { Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.action_edit_room)) }
                    IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.action_delete_room)) }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        bottomBar = { if (adsAllowed) com.menu.my.todo.ads.AdBanner() }
    ) { padding ->
        LazyColumn(
            contentPadding = ListEndPadding,
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            if (chores.isEmpty()) {
                item(key = "empty") {
                    Text(
                        stringResource(R.string.room_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                }
            }
            items(chores, key = { it.id }) { chore ->
                ChoreRow(
                    chore = chore,
                    today = today,
                    areaName = null,
                    areaIconKey = null,
                    people = labels.people(chore),
                    onToggle = { onToggle(chore) },
                    onOpen = { onOpenChore(chore) },
                    modifier = Modifier.animateItem()
                )
            }
            if (suggestions.isNotEmpty()) {
                item(key = "suggest") {
                    Column {
                        SectionHeader(stringResource(R.string.room_suggestions))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            suggestions.forEach { res ->
                                AssistChip(
                                    onClick = { onQuickAdd(res) },
                                    label = { Text(stringResource(res)) },
                                    leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp)) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    if (editing) {
        RoomDialog(
            initial = area,
            onDismiss = { editing = false },
            onSave = { name, icon -> editing = false; onEditRoom(name, icon) }
        )
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_room_title, area.name)) },
            text = { Text(pluralStringResource(R.plurals.delete_room_body, chores.size, chores.size)) },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDeleteRoom() }) {
                    Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }
}

/** The starter chores for rooms with this icon, or for every room when it matches none. */
fun suggestionsFor(icon: String): List<Int> {
    val matching = Templates.rooms.filter { it.icon == icon }
    val rooms = matching.ifEmpty { if (icon == AreaIcons.DEFAULT) emptyList() else Templates.rooms }
    return rooms.flatMap { room -> room.chores.map { it.name } }.distinct()
}

/** Adds or renames a room and picks its icon. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoomDialog(initial: Area?, onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var icon by remember { mutableStateOf(initial?.icon ?: AreaIcons.HOME) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (initial == null) R.string.action_add_room else R.string.action_edit_room)) },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.field_room_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AreaIcons.ALL.forEach { key ->
                        val selected = key == icon
                        Surface(
                            shape = CircleShape,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .clickable { icon = key }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    areaIcon(key),
                                    contentDescription = null,
                                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = { onSave(name, icon) }) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    )
}
