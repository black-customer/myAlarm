package com.uplock.alarm.alarm

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.uplock.alarm.AlarmRingingActivity
import com.uplock.alarm.R

object AlarmNotificationFactory {
    fun create(context: Context): Notification {
        val openChallenge = PendingIntent.getActivity(
            context,
            OPEN_CHALLENGE_REQUEST_CODE,
            Intent(context, AlarmRingingActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, AlarmNotificationPolicy.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.alarm_notification_title))
            .setContentText(context.getString(R.string.alarm_notification_body))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(openChallenge)
            .setFullScreenIntent(openChallenge, true)
            .addAction(
                R.drawable.ic_notification,
                context.getString(R.string.alarm_notification_action),
                openChallenge
            )
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    private const val OPEN_CHALLENGE_REQUEST_CODE = 7302
}
