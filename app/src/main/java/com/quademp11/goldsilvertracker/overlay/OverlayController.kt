package com.quademp11.goldsilvertracker.overlay

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat

object OverlayController {
    fun hasPermission(context: Context): Boolean = Settings.canDrawOverlays(context)

    fun requestPermission(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun areNotificationsEnabled(context: Context): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    /**
     * Starts the single overlay service. Returns true when the start request
     * was sent. Missing permission or a blocked background start fails safely.
     */
    fun start(context: Context): Boolean {
        if (!OverlayPrefs.isEnabled(context)) return false
        if (!hasPermission(context)) return false
        if (OverlayPrefs.mode(context) == OverlayMode.OFF) {
            OverlayPrefs.setMode(
                context,
                if (OverlayPrefs.defaultExpanded(context)) OverlayMode.EXPANDED else OverlayMode.BUBBLE
            )
        }
        val intent = Intent(context, OverlayService::class.java)
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
            true
        } catch (e: Exception) {
            false
        }
    }

    fun stop(context: Context) {
        context.stopService(Intent(context, OverlayService::class.java))
    }

    /** Hides the overlay and keeps the app open. */
    fun hide(context: Context) {
        OverlayPrefs.setEnabled(context, false)
        OverlayPrefs.setMode(context, OverlayMode.OFF)
        stop(context)
    }

    /** Opens the main app from the overlay or its notification. */
    fun openApp(context: Context) {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: Intent().setClassName(context.packageName, "com.quademp11.goldsilvertracker.MainActivity")
        intent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
        )
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            // The launcher intent is best effort.
        }
    }
}
