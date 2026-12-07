package com.menu.my.todo.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.menu.my.todo.R
import com.menu.my.todo.data.Templates

/** First run: pick the rooms, get the usual chores for them, choose whether to be reminded. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetupScreen(
    reminderEnabled: Boolean,
    reminderTime: String,
    onReminderChange: (Boolean) -> Unit,
    onPickTime: () -> Unit,
    onCreate: (Set<String>) -> Unit,
    onStartEmpty: () -> Unit
) {
    var picked by remember { mutableStateOf(Templates.rooms.filter { it.suggested }.map { it.key }.toSet()) }
    val choreCount = Templates.rooms.filter { it.key in picked }.sumOf { it.chores.size }

    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp)
        ) {
            Text("🧹", style = MaterialTheme.typography.displayMedium)
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.setup_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.setup_body),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(24.dp))
            Text(stringResource(R.string.setup_rooms), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Templates.rooms.forEach { room ->
                    val selected = room.key in picked
                    FilterChip(
                        selected = selected,
                        onClick = { picked = if (selected) picked - room.key else picked + room.key },
                        label = { Text(stringResource(room.name)) },
                        leadingIcon = { Icon(areaIcon(room.icon), contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                pluralStringResource(R.plurals.setup_chore_count, choreCount, choreCount),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(24.dp))
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.setup_reminder), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        TextButton(onClick = onPickTime, enabled = reminderEnabled, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                            Text(stringResource(R.string.setup_reminder_at, reminderTime))
                        }
                    }
                    Switch(checked = reminderEnabled, onCheckedChange = onReminderChange)
                }
            }

            Spacer(Modifier.height(28.dp))
            Button(
                onClick = { onCreate(picked) },
                enabled = picked.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(stringResource(R.string.setup_create), style = MaterialTheme.typography.titleMedium)
            }
            TextButton(onClick = onStartEmpty, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text(stringResource(R.string.setup_empty))
            }
        }
    }
}
