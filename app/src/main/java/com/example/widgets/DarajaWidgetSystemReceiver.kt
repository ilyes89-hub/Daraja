package com.example.widgets

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Refreshes all active Daraja home-screen widgets after reboot, clock/timezone updates,
 * date rollovers, or app updates so countdowns, next classes, and today's meal state stay accurate.
 */
class DarajaWidgetSystemReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> {
                DarajaWidgetSnapshotStore.broadcastRefreshAll(context)
            }
        }
    }
}
