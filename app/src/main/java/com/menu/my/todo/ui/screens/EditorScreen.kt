package com.menu.my.todo.ui.screens

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.menu.my.todo.R
import com.menu.my.todo.model.Area
import com.menu.my.todo.model.Chore
import com.menu.my.todo.model.FreqUnit
import com.menu.my.todo.model.Member
import com.menu.my.todo.viewmodel.ChoreDraft
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private const val MAX_EVERY = 365

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditorScreen(
    chore: Chore?,
    areas: List<Area>,
    members: List<Member>,
    initialAreaId: Int?,
    today: Long,
    onSave: (ChoreDraft) -> Unit,
    onDelete: () -> Unit,
    onManagePeople: () -> Unit,
    onBack: () -> Unit
) {
    var name by remember { mutableStateOf(chore?.name ?: "") }
    var areaId by remember { mutableIntStateOf(chore?.areaId ?: initialAreaId ?: areas.firstOrNull()?.id ?: 0) }
    var repeats by remember { mutableStateOf(chore?.let { it.every > 0 } ?: true) }
    var every by remember { mutableIntStateOf(chore?.every?.takeIf { it > 0 } ?: 1) }
    var unit by remember { mutableStateOf(chore?.unit ?: FreqUnit.WEEKS) }
    var dueDay by remember { mutableLongStateOf(chore?.dueDay ?: today) }
    var memberIds by remember { mutableStateOf(chore?.memberIds?.filter { id -> members.any { it.id == id } } ?: emptyList()) }
    var takeTurns by remember { mutableStateOf(chore?.takeTurns ?: true) }
    var note by remember { mutableStateOf(chore?.note ?: "") }
    var confirmDelete by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val dateFormat = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }

    fun save() = onSave(
        ChoreDraft(
            id = chore?.id,
            name = name,
            areaId = areaId,
            every = if (repeats) every else 0,
            unit = unit,
            dueDay = dueDay,
            memberIds = memberIds,
            takeTurns = takeTurns,
            note = note
        )
    )

    BackHandler(onBack = onBack)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (chore == null) R.string.editor_title_add else R.string.editor_title_edit)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    if (chore != null) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.action_delete))
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { padding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .navigationBarsPadding()
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.field_chore_name)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )

            // Ready-made names for this kind of room, while the field is still empty.
            val areaIcon = areas.firstOrNull { it.id == areaId }?.icon
            if (chore == null && name.isBlank() && areaIcon != null) {
                val suggestions = suggestionsFor(areaIcon).take(8)
                if (suggestions.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        suggestions.forEach { res ->
                            val label = stringResource(res)
                            AssistChip(onClick = { name = label }, label = { Text(label) })
                        }
                    }
                }
            }

            // Room
            if (areas.isNotEmpty()) {
                var open by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(expanded = open, onExpandedChange = { open = it }) {
                    OutlinedTextField(
                        value = areas.firstOrNull { it.id == areaId }?.name ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.field_room)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = open) },
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                        areas.forEach { area ->
                            DropdownMenuItem(
                                text = { Text(area.name) },
                                leadingIcon = { Icon(areaIcon(area.icon), contentDescription = null) },
                                onClick = { areaId = area.id; open = false }
                            )
                        }
                    }
                }
            }

            // How often
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FieldLabel(stringResource(R.string.field_repeat))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = repeats, onClick = { repeats = true }, label = { Text(stringResource(R.string.repeat_repeats)) })
                    FilterChip(selected = !repeats, onClick = { repeats = false }, label = { Text(stringResource(R.string.freq_once)) })
                }
                if (repeats) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.repeat_every), style = MaterialTheme.typography.bodyLarge)
                        Spacer(Modifier.width(10.dp))
                        FilledTonalIconButton(onClick = { every = (every - 1).coerceAtLeast(1) }, enabled = every > 1) {
                            Icon(Icons.Default.Remove, contentDescription = stringResource(R.string.action_less))
                        }
                        Text(
                            "$every",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp)
                        )
                        FilledTonalIconButton(onClick = { every = (every + 1).coerceAtMost(MAX_EVERY) }) {
                            Icon(Icons.Default.Add, contentDescription = stringResource(R.string.action_more))
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FreqUnit.entries.forEach { option ->
                            FilterChip(
                                selected = unit == option,
                                onClick = { unit = option },
                                label = {
                                    Text(
                                        stringResource(
                                            when (option) {
                                                FreqUnit.DAYS -> R.string.unit_days
                                                FreqUnit.WEEKS -> R.string.unit_weeks
                                                FreqUnit.MONTHS -> R.string.unit_months
                                            }
                                        )
                                    )
                                }
                            )
                        }
                    }
                    Text(
                        frequencyLabel(every, unit) + " · " + stringResource(R.string.repeat_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Next due
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FieldLabel(stringResource(if (repeats) R.string.field_next_due else R.string.field_due))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilterChip(selected = dueDay == today, onClick = { dueDay = today }, label = { Text(stringResource(R.string.due_today)) })
                    FilterChip(selected = dueDay == today + 1, onClick = { dueDay = today + 1 }, label = { Text(stringResource(R.string.due_tomorrow)) })
                    OutlinedButton(onClick = {
                        val date = LocalDate.ofEpochDay(dueDay)
                        DatePickerDialog(context, { _, y, m, d ->
                            dueDay = LocalDate.of(y, m + 1, d).toEpochDay()
                        }, date.year, date.monthValue - 1, date.dayOfMonth).show()
                    }) {
                        Icon(Icons.Default.Event, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(LocalDate.ofEpochDay(dueDay).format(dateFormat))
                    }
                }
            }

            // Who
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FieldLabel(stringResource(R.string.field_who))
                if (members.isEmpty()) {
                    Text(
                        stringResource(R.string.who_no_people),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = onManagePeople) { Text(stringResource(R.string.action_add_people)) }
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = memberIds.isEmpty(), onClick = { memberIds = emptyList() }, label = { Text(stringResource(R.string.who_anyone)) })
                        members.forEach { member ->
                            FilterChip(
                                selected = member.id in memberIds,
                                onClick = { memberIds = if (member.id in memberIds) memberIds - member.id else memberIds + member.id },
                                label = { Text(member.name) }
                            )
                        }
                    }
                    if (memberIds.size > 1) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(R.string.who_take_turns), style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    stringResource(if (takeTurns) R.string.who_take_turns_on else R.string.who_take_turns_off),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = takeTurns, onCheckedChange = { takeTurns = it })
                        }
                    }
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(stringResource(R.string.field_note)) },
                modifier = Modifier.fillMaxWidth()
            )

            Button(onClick = { save() }, enabled = name.isNotBlank() && areas.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.action_save))
            }
        }
    }

    if (confirmDelete && chore != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_chore_title, chore.name)) },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete() }) {
                    Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }
}

@Composable
fun FieldLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
