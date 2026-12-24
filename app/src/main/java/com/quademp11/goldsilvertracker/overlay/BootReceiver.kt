package com.quademp11.goldsilvertracker.overlay

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            if (OverlayPrefs.isEnabled(context) &&
                OverlayPrefs.mode(context) != OverlayMode.OFF &&
                OverlayController.hasPermission(context)
            ) {
                OverlayController.start(context)
            }
        }
    }
}
