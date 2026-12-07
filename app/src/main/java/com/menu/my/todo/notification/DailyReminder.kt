package com.menu.my.todo.notification

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.menu.my.todo.MainActivity
import com.menu.my.todo.R
import com.menu.my.todo.data.HomeStorage
import com.menu.my.todo.model.isDueBy
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * One notification a day, at a time the user picks, saying what is due — instead of an alarm per
 * chore, which for a household plan would be a dozen pings a day.
 *
 * It is an inexact alarm on purpose: a digest that turns up a few minutes late is fine, and inexact
 * alarms need no special permission (SCHEDULE_EXACT_ALARM is off by default from Android 14 and Play
 * restricts it). Each firing queues the next one; [BootReceiver] queues it again after a restart or
 * an app update, and the app does too every time it starts.
 */
object DailyReminder {
    private const val KEY_ENABLED = "reminder_on"
    private const val KEY_MINUTE = "reminder_minute"
    private const val DEFAULT_MINUTE = 8 * 60
    private const val CHANNEL_ID = "daily_chores"
    private const val NOTIFICATION_ID = 1
    private const val REQUEST_CODE = 9001

    /** Shown in the notification, at most; the rest are summed up as "+N more". */
    private const val LISTED = 5

    fun isEnabled(prefs: SharedPreferences) = prefs.getBoolean(KEY_ENABLED, false)
    fun minuteOfDay(prefs: SharedPreferences) = prefs.getInt(KEY_MINUTE, DEFAULT_MINUTE)

    fun setEnabled(context: Context, enabled: Boolean) {
        HomeStorage.prefs(context).edit { putBoolean(KEY_ENABLED, enabled) }
        reschedule(context)
    }

    fun setMinuteOfDay(context: Context, minute: Int) {
        HomeStorage.prefs(context).edit { putInt(KEY_MINUTE, minute.coerceIn(0, 24 * 60 - 1)) }
        reschedule(context)
    }

    /** Queues the next digest, or cancels it when reminders are off. Safe to call any number of times. */
    fun reschedule(context: Context) {
        val prefs = HomeStorage.prefs(context)
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pending = pendingIntent(context)
        if (!isEnabled(prefs)) {
            alarmManager.cancel(pending)
            return
        }
        val trigger = nextTrigger(minuteOfDay(prefs), LocalDateTime.now(), ZoneId.systemDefault())
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
    }

    /** Posts today's digest, if anything is due and notifications are allowed. */
    fun post(context: Context) {
        val prefs = HomeStorage.prefs(context)
        if (!isEnabled(prefs)) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return
        val home = HomeStorage.load(prefs) ?: return
        val today = LocalDate.now().toEpochDay()
        val due = home.chores.filter { it.isDueBy(today) }.sortedBy { it.dueDay }
        if (due.isEmpty()) return

        createChannel(context)
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val title = context.resources.getQuantityString(R.plurals.notification_title, due.size, due.size)
        val style = NotificationCompat.InboxStyle()
        due.take(LISTED).forEach { style.addLine(it.name) }
        if (due.size > LISTED) style.setSummaryText(context.getString(R.string.notification_more, due.size - LISTED))
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(due.take(LISTED).joinToString(", ") { it.name })
            .setStyle(style)
            .setContentIntent(open)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Permission withdrawn between the check and the post.
        }
    }

    private fun createChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = context.getString(R.string.notification_channel_description) }
        )
    }

    private fun pendingIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context,
        REQUEST_CODE,
        Intent(context, DailyReminderReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    /**
     * Clears what the to-do list of 1.4 and earlier left scheduled: one exact alarm per task, keyed
     * by the task id, aimed at a receiver that no longer exists, and its notification channel.
     */
    fun clearLegacy(context: Context, taskIds: List<Int>) {
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        for (id in taskIds) {
            val intent = Intent().setClassName(context.packageName, "com.menu.my.todo.notification.ReminderReceiver")
            PendingIntent.getBroadcast(context, id, intent, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
                ?.let { alarmManager?.cancel(it); it.cancel() }
        }
        context.getSystemService(NotificationManager::class.java)?.deleteNotificationChannel("todo_reminders")
    }
}

/** When the digest set for [minuteOfDay] next goes off: later today if that is still to come, else tomorrow. */
internal fun nextTrigger(minuteOfDay: Int, now: LocalDateTime, zone: ZoneId): Long {
    val time = LocalTime.of(minuteOfDay / 60, minuteOfDay % 60)
    var at = now.toLocalDate().atTime(time)
    if (!at.isAfter(now)) at = at.plusDays(1)
    return at.atZone(zone).toInstant().toEpochMilli()
}

class DailyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        DailyReminder.post(context)
        DailyReminder.reschedule(context)
    }
}
