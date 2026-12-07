package com.menu.my.todo.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.core.content.edit
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.menu.my.todo.model.Area
import com.menu.my.todo.model.AreaIcons
import com.menu.my.todo.model.Chore
import com.menu.my.todo.model.FreqUnit
import com.menu.my.todo.model.Home
import com.menu.my.todo.model.RepeatType
import com.menu.my.todo.model.TodoItem
import com.menu.my.todo.model.after
import java.time.Instant
import java.time.ZoneId

/**
 * The one place the household is read from and written to. The activity and the reminder receiver
 * both come through here, so the preference names and the Gson wiring live in one file.
 *
 * Until 1.4 the app was a plain to-do list stored under [LEGACY_KEY]. The first read of a phone that
 * still has that list turns it into chores (see [migrateLegacy]) and keeps the old entry, untouched,
 * in case anything has to be recovered from it.
 */
object HomeStorage {
    const val KEY_HOME = "home_v2"
    private const val LEGACY_KEY = "todo_list"
    private const val PREFS_NAME = "todo_prefs"
    private const val TAG = "HomeStorage"

    private val gson = Gson()

    fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** The stored household, or null when there is none yet (a first run). */
    fun load(prefs: SharedPreferences): Home? {
        val json = prefs.getString(KEY_HOME, null) ?: return null
        return try {
            gson.fromJson(json, Home::class.java)?.normalized()
        } catch (e: Exception) {
            Log.e(TAG, "Stored home could not be read", e)
            null
        }
    }

    fun save(prefs: SharedPreferences, home: Home) {
        prefs.edit { putString(KEY_HOME, gson.toJson(home)) }
    }

    /** The to-do list a version before 2.0 left behind, or null when there is none. */
    fun loadLegacy(prefs: SharedPreferences): List<TodoItem>? {
        if (prefs.contains(KEY_HOME)) return null
        val json = prefs.getString(LEGACY_KEY, null) ?: return null
        return try {
            val type = object : TypeToken<List<TodoItem>>() {}.type
            gson.fromJson<List<TodoItem>>(json, type)?.filterNotNull()
        } catch (e: Exception) {
            Log.e(TAG, "Old to-do list could not be read", e)
            null
        }
    }
}

/**
 * The old to-do list as chores, all in one room called [areaName]. Daily and weekly tasks become
 * chores that repeat that often; the rest become one-off jobs. Finished one-off tasks are left out.
 * A repeating task that fell behind is due today rather than weeks overdue, since it was never a
 * chore that could pile up; a one-off task keeps its date, late or not.
 */
fun migrateLegacy(
    todos: List<TodoItem>,
    areaName: String,
    today: Long,
    zone: ZoneId = ZoneId.systemDefault()
): Home {
    fun dayOf(millis: Long) = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate().toEpochDay()

    val areaId = 1
    var nextId = 2
    val chores = todos.mapNotNull { todo ->
        @Suppress("USELESS_ELVIS", "SENSELESS_COMPARISON")
        val title = todo.title ?: return@mapNotNull null
        val repeat = todo.repeatType ?: RepeatType.NONE
        val (every, unit) = when (repeat) {
            RepeatType.DAILY -> 1 to FreqUnit.DAYS
            RepeatType.WEEKLY -> 1 to FreqUnit.WEEKS
            RepeatType.NONE -> 0 to FreqUnit.DAYS
        }
        if (every == 0 && todo.isDone) return@mapNotNull null
        val dated = (todo.dueDate ?: todo.reminderTime)?.let(::dayOf) ?: today
        val (dueDay, lastDone) = when {
            every == 0 -> dated to null
            todo.isDone -> {
                val done = todo.completedAt?.let(::dayOf)?.coerceAtMost(today) ?: today
                maxOf(unit.after(done, every), today) to done
            }
            else -> maxOf(dated, today) to null
        }
        @Suppress("USELESS_ELVIS")
        Chore(
            id = nextId++,
            name = title,
            areaId = areaId,
            every = every,
            unit = unit,
            dueDay = dueDay,
            lastDoneDay = lastDone,
            note = todo.description ?: ""
        )
    }
    return Home(
        areas = listOf(Area(areaId, areaName, AreaIcons.DEFAULT)),
        chores = chores,
        nextId = nextId
    )
}
