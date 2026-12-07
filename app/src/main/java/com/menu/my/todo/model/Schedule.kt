package com.menu.my.todo.model

import java.time.LocalDate

/*
 * The scheduling rules, kept free of Android so that they can be unit tested on their own.
 */

val Chore.isOneOff: Boolean get() = every <= 0

/** The day [n] intervals of this unit after [day]. */
fun FreqUnit.after(day: Long, n: Int): Long {
    val date = LocalDate.ofEpochDay(day)
    return when (this) {
        FreqUnit.DAYS -> date.plusDays(n.toLong())
        FreqUnit.WEEKS -> date.plusWeeks(n.toLong())
        FreqUnit.MONTHS -> date.plusMonths(n.toLong())
    }.toEpochDay()
}

/** Roughly how many days one cycle lasts, for the freshness bar. Never less than one. */
val Chore.cycleDays: Int
    get() = when {
        isOneOff -> 1
        unit == FreqUnit.DAYS -> every
        unit == FreqUnit.WEEKS -> every * 7
        else -> every * 30
    }.coerceAtLeast(1)

/** Days until it is due: 0 today, negative when overdue. */
fun Chore.daysUntilDue(today: Long): Long = dueDay - today

/** Whether it was ticked off today — it is then shown as done until tomorrow. */
fun Chore.doneToday(today: Long): Boolean = lastDoneDay == today && undo != null

/** Whether it belongs on today's list: due or overdue, and not already done today. */
fun Chore.isDueBy(today: Long): Boolean =
    !doneOnce && !doneToday(today) && dueDay <= today

/**
 * How fresh it still is, from 1 (just done) down to 0 (due today); stays at 0 once overdue. Read off
 * the due day rather than the last-done day, so that a due day moved by hand moves the bar with it.
 */
fun Chore.freshness(today: Long): Float {
    if (isOneOff) return if (doneOnce) 1f else 0f
    return ((dueDay - today).toFloat() / cycleDays).coerceIn(0f, 1f)
}

/**
 * Ticks it off on [today]. A repeating chore is next due one interval after today, whenever it was
 * due; with turns, it passes to the next person. A one-off chore is finished.
 */
fun Chore.markDone(today: Long): Chore = copy(
    undo = ChoreUndo(dueDay, lastDoneDay, turn, doneOnce),
    lastDoneDay = today,
    dueDay = if (isOneOff) dueDay else unit.after(today, every),
    doneOnce = isOneOff,
    turn = if (takeTurns && memberIds.size > 1) (turn + 1) % memberIds.size else turn
)

/** Takes back the last [markDone], or null when there is nothing to take back. */
fun Chore.undoDone(): Chore? = undo?.let {
    copy(dueDay = it.dueDay, lastDoneDay = it.lastDoneDay, turn = it.turn, doneOnce = it.doneOnce, undo = null)
}

/**
 * Whose turn it is, for a chore that rotates; null when nobody in particular (unassigned or shared).
 * Members who have been removed are skipped over rather than left holding the chore.
 */
fun Chore.currentMemberId(existing: Set<Int>): Int? {
    val live = memberIds.filter { it in existing }
    return when {
        live.isEmpty() -> null
        live.size == 1 -> live[0]
        takeTurns -> live[turn.mod(live.size)]
        else -> null
    }
}

/** The people a chore is shown under: the one whose turn it is, or everyone it is shared by. */
fun Chore.shownMemberIds(existing: Set<Int>): List<Int> {
    val current = currentMemberId(existing)
    return if (current != null) listOf(current) else memberIds.filter { it in existing }
}

/** Today's progress: chores ticked off today, and how many were on the list (done + still due). */
fun todayProgress(chores: List<Chore>, today: Long): Pair<Int, Int> {
    val done = chores.count { it.doneToday(today) }
    val due = chores.count { it.isDueBy(today) }
    return done to (done + due)
}

/**
 * First due days for chores created together from a template, so that a new plan does not put a
 * month of work on its first day: daily chores start today, the rest are spread over their first
 * cycle (at most two weeks out), a few to a day.
 */
fun staggeredDueDays(cycles: List<Int>, today: Long): List<Long> {
    var slot = 0
    return cycles.map { cycle ->
        if (cycle <= 1) {
            today
        } else {
            val window = minOf(cycle, 14)
            val offset = (slot % window).toLong()
            slot += 1
            today + offset
        }
    }
}

/** Today's list as plain text, one chore a line, for sharing to a chat. */
fun shareText(
    header: String,
    lines: List<Pair<String, String?>>,
    allDoneLine: String
): String = buildString {
    append(header)
    if (lines.isEmpty()) {
        append('\n').append(allDoneLine)
    } else {
        for ((chore, detail) in lines) {
            append("\n☐ ").append(chore)
            if (!detail.isNullOrBlank()) append(" — ").append(detail)
        }
    }
}
