package com.uplock.alarm.alarm

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

object AlarmExitGuardPermission {
    fun isGranted(context: Context): Boolean = Settings.canDrawOverlays(context)

    fun settingsIntent(context: Context): Intent =
        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).apply {
            data = Uri.parse("package:${context.packageName}")
        }
}
