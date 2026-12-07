package com.menu.my.todo.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.menu.my.todo.R
import com.menu.my.todo.model.Member
import com.menu.my.todo.ui.theme.ThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    members: List<Member>,
    reminderEnabled: Boolean,
    reminderTime: String,
    themeMode: ThemeMode,
    dynamicColorAvailable: Boolean,
    languagePickerAvailable: Boolean,
    privacyOptionsRequired: Boolean,
    versionName: String,
    onAddMember: (String) -> Unit,
    onRenameMember: (Int, String) -> Unit,
    onRemoveMember: (Int) -> Unit,
    onReminderChange: (Boolean) -> Unit,
    onPickTime: () -> Unit,
    onTheme: (ThemeMode) -> Unit,
    onLanguage: () -> Unit,
    onPrivacyPolicy: () -> Unit,
    onPrivacyOptions: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    // null: closed; a member: renaming them; a member with id -1: adding someone.
    var nameDialog by remember { mutableStateOf<Member?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.action_settings)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
        ) {
            SettingsHeader(stringResource(R.string.settings_household))
            Text(
                stringResource(R.string.settings_household_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            members.forEach { member ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { nameDialog = member }
                        .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                ) {
                    Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(16.dp))
                    Text(member.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    IconButton(onClick = { onRemoveMember(member.id) }) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.remove_person_desc, member.name))
                    }
                }
            }
            TextButton(onClick = { nameDialog = Member(-1, "") }, modifier = Modifier.padding(horizontal = 8.dp)) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.action_add_person))
            }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            SettingsHeader(stringResource(R.string.settings_reminder))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_reminder_daily), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        stringResource(R.string.settings_reminder_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = reminderEnabled, onCheckedChange = onReminderChange)
            }
            SettingsItem(
                title = stringResource(R.string.settings_reminder_time),
                value = reminderTime,
                enabled = reminderEnabled,
                onClick = onPickTime
            )

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            SettingsHeader(stringResource(R.string.settings_appearance))
            val themes = buildList {
                add(ThemeMode.SYSTEM to R.string.theme_system)
                add(ThemeMode.LIGHT to R.string.theme_light)
                add(ThemeMode.DARK to R.string.theme_dark)
                if (dynamicColorAvailable) add(ThemeMode.DYNAMIC to R.string.theme_dynamic)
            }
            themes.forEach { (mode, label) ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onTheme(mode) }
                        .padding(horizontal = 4.dp)
                ) {
                    RadioButton(selected = themeMode == mode, onClick = { onTheme(mode) })
                    Text(stringResource(label), style = MaterialTheme.typography.bodyLarge)
                }
            }
            if (languagePickerAvailable) {
                SettingsItem(title = stringResource(R.string.settings_language), value = null, onClick = onLanguage)
            }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            SettingsHeader(stringResource(R.string.settings_about))
            SettingsItem(title = stringResource(R.string.action_privacy_policy), value = null, onClick = onPrivacyPolicy)
            if (privacyOptionsRequired) {
                SettingsItem(title = stringResource(R.string.action_privacy_options), value = null, onClick = onPrivacyOptions)
            }
            SettingsItem(title = stringResource(R.string.settings_version), value = versionName, onClick = null)
            Spacer(Modifier.padding(12.dp))
        }
    }

    nameDialog?.let { editing ->
        var text by remember(editing) { mutableStateOf(editing.name) }
        AlertDialog(
            onDismissRequest = { nameDialog = null },
            title = { Text(stringResource(if (editing.id < 0) R.string.action_add_person else R.string.rename_person)) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text(stringResource(R.string.field_person_name)) },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(enabled = text.isNotBlank(), onClick = {
                    if (editing.id < 0) onAddMember(text) else onRenameMember(editing.id, text)
                    nameDialog = null
                }) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = { TextButton(onClick = { nameDialog = null }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }
}

@Composable
private fun SettingsHeader(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp)
    )
}

@Composable
private fun SettingsItem(title: String, value: String?, enabled: Boolean = true, onClick: (() -> Unit)?) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null && enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            title,
            style = MaterialTheme.typography.bodyLarge,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (value != null) {
            Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
