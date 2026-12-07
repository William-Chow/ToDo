package com.menu.my.todo.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Alarms do not survive a restart, and are not guaranteed to survive an app update, so the daily
 * digest is queued again after either.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> DailyReminder.reschedule(context)
        }
    }
}
