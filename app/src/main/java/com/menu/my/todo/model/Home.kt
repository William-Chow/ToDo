package com.menu.my.todo.model

/*
 * The household as it is stored: rooms, the chores in them and the people who share them.
 *
 * Everything here is written to SharedPreferences as Gson JSON and read back by field name, so the
 * field names are the storage format (proguard-rules.pro keeps them). Gson does not run Kotlin
 * constructors, so a field missing from older JSON comes back as null whatever its declared type —
 * [Home.normalized] puts every such gap right before anything else reads the data.
 */

/** How a repeat interval is counted. Months follow the calendar, so "monthly" stays on its date. */
enum class FreqUnit { DAYS, WEEKS, MONTHS }

data class Area(
    val id: Int,
    val name: String,
    /** One of [AreaIcons]' keys. */
    val icon: String
)

data class Member(
    val id: Int,
    val name: String
)

/**
 * One chore. It repeats every [every] [unit] counted from the day it was last done, not from a fixed
 * calendar slot: a bathroom cleaned two days late is next due a week after that, not five days later.
 * [every] of 0 is a one-off job that is finished once it is done ([doneOnce]).
 *
 * Days are epoch days (LocalDate.toEpochDay) in the phone's time zone.
 */
data class Chore(
    val id: Int,
    val name: String,
    val areaId: Int,
    val every: Int,
    val unit: FreqUnit = FreqUnit.DAYS,
    /** The day it is next due. */
    val dueDay: Long,
    val lastDoneDay: Long? = null,
    /** Who does it. Empty means anyone. */
    val memberIds: List<Int> = emptyList(),
    /** With two or more [memberIds]: they take turns, [turn] says whose it is now. Otherwise they share it. */
    val takeTurns: Boolean = false,
    val turn: Int = 0,
    val note: String = "",
    /** A one-off chore that has been done. */
    val doneOnce: Boolean = false,
    /** What the last "done" changed, so that it can be taken back. */
    val undo: ChoreUndo? = null
)

data class ChoreUndo(
    val dueDay: Long,
    val lastDoneDay: Long?,
    val turn: Int,
    val doneOnce: Boolean
)

data class Home(
    val areas: List<Area> = emptyList(),
    val chores: List<Chore> = emptyList(),
    val members: List<Member> = emptyList(),
    /** Next id to hand out, shared by rooms, chores and members so that none is ever reused. */
    val nextId: Int = 1
) {
    /** Fills in what JSON written by an older version, or a hand-edited backup, left out. */
    @Suppress("SENSELESS_COMPARISON", "USELESS_ELVIS")
    fun normalized(): Home {
        val areas = (areas ?: emptyList()).filter { it != null && it.name != null }
            .map { it.copy(icon = it.icon ?: AreaIcons.DEFAULT) }
        val members = (members ?: emptyList()).filter { it != null && it.name != null }
        val chores = (chores ?: emptyList()).filter { it != null && it.name != null }.map {
            it.copy(
                unit = it.unit ?: FreqUnit.DAYS,
                memberIds = it.memberIds ?: emptyList(),
                note = it.note ?: ""
            )
        }
        val highest = (areas.map { it.id } + members.map { it.id } + chores.map { it.id }).maxOrNull() ?: 0
        return Home(areas, chores, members, maxOf(nextId, highest + 1))
    }
}

/** The icons a room can have, by the key stored in [Area.icon]. The UI maps each to a drawable. */
object AreaIcons {
    const val KITCHEN = "kitchen"
    const val BATHROOM = "bathroom"
    const val BEDROOM = "bedroom"
    const val LIVING = "living"
    const val LAUNDRY = "laundry"
    const val HOME = "home"
    const val GARDEN = "garden"
    const val CAR = "car"
    const val PETS = "pets"
    const val KIDS = "kids"
    const val WORK = "work"
    const val DEFAULT = "other"

    val ALL = listOf(KITCHEN, BATHROOM, BEDROOM, LIVING, LAUNDRY, HOME, GARDEN, CAR, PETS, KIDS, WORK, DEFAULT)
}
