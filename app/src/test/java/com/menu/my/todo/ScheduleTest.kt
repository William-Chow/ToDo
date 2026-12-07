package com.menu.my.todo

import com.google.gson.Gson
import com.menu.my.todo.data.migrateLegacy
import com.menu.my.todo.model.Chore
import com.menu.my.todo.model.FreqUnit
import com.menu.my.todo.model.Home
import com.menu.my.todo.model.RepeatType
import com.menu.my.todo.model.TodoItem
import com.menu.my.todo.model.after
import com.menu.my.todo.model.currentMemberId
import com.menu.my.todo.model.doneToday
import com.menu.my.todo.model.freshness
import com.menu.my.todo.model.isDueBy
import com.menu.my.todo.model.markDone
import com.menu.my.todo.model.shareText
import com.menu.my.todo.model.staggeredDueDays
import com.menu.my.todo.model.todayProgress
import com.menu.my.todo.model.undoDone
import com.menu.my.todo.notification.nextTrigger
import com.menu.my.todo.viewmodel.millisUntilNextDay
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleTest {
    private val today = LocalDate.of(2026, 12, 9).toEpochDay()
    private fun chore(every: Int = 1, unit: FreqUnit = FreqUnit.WEEKS, due: Long = today) =
        Chore(id = 1, name = "Clean the toilet", areaId = 1, every = every, unit = unit, dueDay = due)

    @Test
    fun aLateChoreIsNextDueOneIntervalAfterItWasDone() {
        val late = chore(due = today - 3).markDone(today)
        assertEquals(today + 7, late.dueDay)
        assertEquals(today, late.lastDoneDay)
    }

    @Test
    fun anEarlyChoreIsAlsoCountedFromTheDayItWasDone() {
        assertEquals(today + 7, chore(due = today + 2).markDone(today).dueDay)
    }

    @Test
    fun monthsFollowTheCalendar() {
        val jan31 = LocalDate.of(2027, 1, 31).toEpochDay()
        assertEquals(LocalDate.of(2027, 2, 28).toEpochDay(), FreqUnit.MONTHS.after(jan31, 1))
    }

    @Test
    fun doneTodayLeavesTheListButCanBeTakenBack() {
        val original = chore()
        val done = original.markDone(today)
        assertTrue(done.doneToday(today))
        assertFalse(done.isDueBy(today))
        assertFalse(done.doneToday(today + 1))
        assertEquals(original, done.undoDone())
    }

    @Test
    fun aOneOffChoreIsFinishedOnceDone() {
        val job = chore(every = 0, due = today - 1).markDone(today)
        assertTrue(job.doneOnce)
        assertEquals(today - 1, job.dueDay)
        assertFalse(job.isDueBy(today + 5))
        assertFalse(job.undoDone()!!.doneOnce)
    }

    @Test
    fun turnsPassToTheNextPersonAndWrapAround() {
        var c = chore().copy(memberIds = listOf(10, 20, 30), takeTurns = true)
        val people = setOf(10, 20, 30)
        assertEquals(10, c.currentMemberId(people))
        c = c.markDone(today)
        assertEquals(20, c.currentMemberId(people))
        c = c.markDone(today + 7).markDone(today + 14)
        assertEquals(10, c.currentMemberId(people))
    }

    @Test
    fun aRemovedPersonsTurnGoesToSomeoneStillHere() {
        val c = chore().copy(memberIds = listOf(10, 20), takeTurns = true, turn = 1)
        assertEquals(10, c.currentMemberId(setOf(10)))
        assertNull(chore().copy(memberIds = listOf(10, 20)).currentMemberId(setOf(10, 20)))
    }

    @Test
    fun freshnessRunsFromOneDownToZeroOnTheDueDay() {
        assertEquals(1f, chore(due = today + 7).freshness(today), 0.001f)
        assertEquals(0.5f, chore(every = 2, unit = FreqUnit.DAYS, due = today + 1).freshness(today), 0.001f)
        assertEquals(0f, chore(due = today).freshness(today), 0.001f)
        assertEquals(0f, chore(due = today - 4).freshness(today), 0.001f)
    }

    @Test
    fun progressCountsTodaysTicksAgainstWhatWasDue() {
        val chores = listOf(
            chore().markDone(today),
            chore(due = today - 1).copy(id = 2),
            chore(due = today + 1).copy(id = 3)
        )
        assertEquals(1 to 2, todayProgress(chores, today))
    }

    @Test
    fun aNewPlanStartsDailyChoresTodayAndSpreadsTheRest() {
        val days = staggeredDueDays(listOf(1, 7, 7, 30, 1, 14), today)
        assertEquals(listOf(today, today, today + 1, today + 2, today, today + 3), days)
        assertTrue(staggeredDueDays(List(40) { 30 }, today).all { it in today..(today + 13) })
    }

    @Test
    fun storedJsonWithMissingFieldsIsFilledIn() {
        // Gson skips Kotlin's defaults, so fields an older version did not write come back null.
        val json = """{"chores":[{"id":9,"name":"Sweep","areaId":1,"every":1,"dueDay":0}],"nextId":1}"""
        val home = Gson().fromJson(json, Home::class.java).normalized()
        assertEquals(FreqUnit.DAYS, home.chores[0].unit)
        assertEquals(emptyList<Int>(), home.chores[0].memberIds)
        assertEquals("", home.chores[0].note)
        assertEquals(emptyList<Any>(), home.areas)
        assertEquals(10, home.nextId)
    }

    @Test
    fun sharedTextListsEachChore() {
        val text = shareText("Chores", listOf("Sweep" to "Kitchen · Ali", "Dishes" to null), "All done")
        assertEquals("Chores\n☐ Sweep — Kitchen · Ali\n☐ Dishes", text)
        assertEquals("Chores\nAll done", shareText("Chores", emptyList(), "All done"))
    }
}

class MigrationTest {
    private val zone = ZoneId.of("Asia/Kuala_Lumpur")
    private val today = LocalDate.of(2026, 12, 9).toEpochDay()
    private fun millis(date: LocalDate) = date.atStartOfDay(zone).toInstant().toEpochMilli()

    @Test
    fun repeatsBecomeIntervalsAndFinishedOneOffsAreDropped() {
        val todos = listOf(
            TodoItem(1, "Water plants", "balcony", repeatType = RepeatType.DAILY, dueDate = millis(LocalDate.of(2026, 10, 1))),
            TodoItem(2, "Bins", "", repeatType = RepeatType.WEEKLY),
            TodoItem(3, "Call plumber", "", dueDate = millis(LocalDate.of(2026, 12, 1))),
            TodoItem(4, "Old", "", isDone = true)
        )
        val home = migrateLegacy(todos, "My tasks", today, zone)
        assertEquals(1, home.areas.size)
        assertEquals(listOf("Water plants", "Bins", "Call plumber"), home.chores.map { it.name })
        val (plants, bins, plumber) = home.chores
        assertEquals(1 to FreqUnit.DAYS, plants.every to plants.unit)
        assertEquals(today, plants.dueDay)
        assertEquals("balcony", plants.note)
        assertEquals(1 to FreqUnit.WEEKS, bins.every to bins.unit)
        assertEquals(0, plumber.every)
        assertEquals(LocalDate.of(2026, 12, 1).toEpochDay(), plumber.dueDay)
        assertTrue(home.nextId > home.chores.maxOf { it.id })
    }

    @Test
    fun aRepeatingTaskDoneTodayIsNextDueAfterItsInterval() {
        val todos = listOf(
            TodoItem(1, "Bins", "", isDone = true, repeatType = RepeatType.WEEKLY, completedAt = millis(LocalDate.of(2026, 12, 9)) + 3_600_000)
        )
        val bins = migrateLegacy(todos, "My tasks", today, zone).chores.single()
        assertEquals(today + 7, bins.dueDay)
        assertEquals(today, bins.lastDoneDay)
    }
}

class TimingTest {
    private val zone = ZoneId.of("Asia/Kuala_Lumpur")

    @Test
    fun theDigestGoesOffLaterTodayOrTomorrow() {
        val morning = LocalDateTime.of(2026, 12, 9, 7, 0)
        assertEquals(
            LocalDateTime.of(2026, 12, 9, 8, 0).atZone(zone).toInstant().toEpochMilli(),
            nextTrigger(8 * 60, morning, zone)
        )
        val atEight = LocalDateTime.of(2026, 12, 9, 8, 0)
        assertEquals(
            LocalDateTime.of(2026, 12, 10, 8, 0).atZone(zone).toInstant().toEpochMilli(),
            nextTrigger(8 * 60, atEight, zone)
        )
    }

    @Test
    fun theOpenAppWakesJustAfterMidnight() {
        val now = LocalDateTime.of(2026, 12, 9, 23, 59).atZone(zone).toInstant().toEpochMilli()
        assertEquals(61_000L, millisUntilNextDay(now, zone))
    }
}
