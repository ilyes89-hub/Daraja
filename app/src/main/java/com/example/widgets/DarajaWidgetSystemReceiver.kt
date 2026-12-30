package com.example.widgets

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

/**
 * Refreshes all active Daraja home-screen widgets after reboot, clock/timezone updates,
 * date rollovers, exact-alarm permission changes, or app updates so countdowns, next classes,
 * and today's meal state stay accurate.
 */
class DarajaWidgetSystemReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val exactPermAction = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        } else {
            null
        }
        when (intent?.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            exactPermAction -> {
                runCatching { DarajaWidgetSnapshotStore.broadcastRefreshAll(context.applicationContext) }
            }
        }
    }
}
