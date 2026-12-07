package com.menu.my.todo.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bathtub
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.LocalLaundryService
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Weekend
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.menu.my.todo.R
import com.menu.my.todo.model.AreaIcons
import com.menu.my.todo.model.Chore
import com.menu.my.todo.model.FreqUnit
import com.menu.my.todo.model.daysUntilDue
import com.menu.my.todo.model.doneToday
import com.menu.my.todo.model.freshness
import com.menu.my.todo.model.isOneOff
import com.menu.my.todo.ui.theme.StatusFresh
import com.menu.my.todo.ui.theme.StatusOverdue
import com.menu.my.todo.ui.theme.StatusSoon

fun areaIcon(key: String): ImageVector = when (key) {
    AreaIcons.KITCHEN -> Icons.Default.Kitchen
    AreaIcons.BATHROOM -> Icons.Default.Bathtub
    AreaIcons.BEDROOM -> Icons.Default.Bed
    AreaIcons.LIVING -> Icons.Default.Weekend
    AreaIcons.LAUNDRY -> Icons.Default.LocalLaundryService
    AreaIcons.HOME -> Icons.Default.Home
    AreaIcons.GARDEN -> Icons.Default.LocalFlorist
    AreaIcons.CAR -> Icons.Default.DirectionsCar
    AreaIcons.PETS -> Icons.Default.Pets
    AreaIcons.KIDS -> Icons.Default.ChildCare
    AreaIcons.WORK -> Icons.Default.Work
    else -> Icons.Default.Category
}

/** Green while fresh, amber in the last fifth of the cycle, red once due. */
fun freshnessColor(freshness: Float): Color = when {
    freshness <= 0f -> StatusOverdue
    freshness < 0.2f -> StatusSoon
    else -> StatusFresh
}

@Composable
fun frequencyLabel(every: Int, unit: FreqUnit): String = when {
    every <= 0 -> stringResource(R.string.freq_once)
    every == 1 -> stringResource(
        when (unit) {
            FreqUnit.DAYS -> R.string.freq_daily
            FreqUnit.WEEKS -> R.string.freq_weekly
            FreqUnit.MONTHS -> R.string.freq_monthly
        }
    )
    else -> pluralStringResource(
        when (unit) {
            FreqUnit.DAYS -> R.plurals.freq_every_days
            FreqUnit.WEEKS -> R.plurals.freq_every_weeks
            FreqUnit.MONTHS -> R.plurals.freq_every_months
        },
        every,
        every
    )
}

@Composable
fun dueLabel(days: Long): String = when {
    days == 0L -> stringResource(R.string.due_today)
    days == 1L -> stringResource(R.string.due_tomorrow)
    days > 1L -> pluralStringResource(R.plurals.due_in_days, days.toInt(), days.toInt())
    else -> pluralStringResource(R.plurals.due_overdue, (-days).toInt(), (-days).toInt())
}

@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(top = 20.dp, bottom = 6.dp, start = 4.dp)
    )
}

/**
 * A chore on a list. The round button ticks it off (or takes the tick back); the rest of the row
 * opens it for editing. The button is a full 48 dp target, apart from the row, so a tap meant for one
 * does not land on the other.
 */
@Composable
fun ChoreRow(
    chore: Chore,
    today: Long,
    areaName: String?,
    areaIconKey: String?,
    people: String?,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val done = chore.doneToday(today) || chore.doneOnce
    val days = chore.daysUntilDue(today)
    val freshness = chore.freshness(today)
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (done) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (done) 0.dp else 1.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CheckButton(
                checked = done,
                accent = if (done) MaterialTheme.colorScheme.primary else freshnessColor(freshness),
                label = stringResource(if (done) R.string.row_undo_desc else R.string.row_done_desc, chore.name),
                onClick = onToggle
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onOpen)
                    .padding(top = 10.dp, bottom = 10.dp, end = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = chore.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textDecoration = if (done) TextDecoration.LineThrough else null,
                        color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    if (!done) {
                        Spacer(Modifier.width(8.dp))
                        DuePill(days = days, oneOff = chore.isOneOff)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (areaName != null) {
                        MetaItem(icon = areaIcon(areaIconKey ?: AreaIcons.DEFAULT), text = areaName, modifier = Modifier.weight(1f, fill = false))
                    }
                    if (!chore.isOneOff) {
                        MetaItem(icon = Icons.Default.Repeat, text = frequencyLabel(chore.every, chore.unit))
                    }
                    if (people != null) {
                        MetaItem(icon = Icons.Default.Person, text = people, modifier = Modifier.weight(1f, fill = false))
                    }
                }
                if (!chore.isOneOff && !done) {
                    Spacer(Modifier.height(8.dp))
                    FreshnessBar(freshness)
                }
            }
        }
    }
}

@Composable
private fun MetaItem(icon: ImageVector, text: String, modifier: Modifier = Modifier) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(3.dp))
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun FreshnessBar(freshness: Float, modifier: Modifier = Modifier) {
    val color by animateColorAsState(freshnessColor(freshness), label = "freshness")
    LinearProgressIndicator(
        progress = { freshness.coerceAtLeast(0.03f) },
        modifier = modifier
            .fillMaxWidth()
            .height(5.dp)
            .clip(RoundedCornerShape(50)),
        color = color,
        trackColor = MaterialTheme.colorScheme.surfaceVariant,
        drawStopIndicator = {}
    )
}

@Composable
private fun DuePill(days: Long, oneOff: Boolean) {
    val (container, content) = when {
        days < 0 -> StatusOverdue.copy(alpha = 0.15f) to StatusOverdue
        days == 0L -> StatusSoon.copy(alpha = 0.18f) to MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    if (oneOff && days > 7) return
    Text(
        text = dueLabel(days),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = content,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(container)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    )
}

@Composable
private fun CheckButton(checked: Boolean, accent: Color, label: String, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .padding(start = 6.dp)
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Checkbox, onClick = onClick)
            .semantics { contentDescription = label }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .then(
                    if (checked) Modifier.background(MaterialTheme.colorScheme.primary)
                    else Modifier.border(2.5.dp, accent, CircleShape)
                )
        ) {
            if (checked) {
                Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
            }
        }
    }
}

/** A round tinted badge holding a room's icon. */
@Composable
fun AreaBadge(iconKey: String, modifier: Modifier = Modifier, size: Int = 44) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer)
    ) {
        Icon(
            areaIcon(iconKey),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size((size * 0.55f).dp)
        )
    }
}
