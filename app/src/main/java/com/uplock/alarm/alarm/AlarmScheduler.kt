package com.uplock.alarm.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.uplock.alarm.MainActivity
import com.uplock.alarm.data.AlarmConfig

internal class AlarmScheduler(private val context: Context) : AlarmScheduling {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    override fun canScheduleExact(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    override fun schedule(config: AlarmConfig): Boolean {
        cancel()
        val trigger = AlarmTimeCalculator.nextTrigger(config) ?: return false
        if (!canScheduleExact()) return false

        scheduleAlarmClock(trigger.toInstant().toEpochMilli(), AlarmTriggerKind.SCHEDULED)
        return true
    }

    override fun scheduleTest(delayMillis: Long): Long? {
        require(delayMillis > 0) { "Test delay must be positive" }
        if (!canScheduleExact()) return null
        val triggerAtMillis = System.currentTimeMillis() + delayMillis
        scheduleAlarmClock(triggerAtMillis, AlarmTriggerKind.TEST)
        return triggerAtMillis
    }

    override fun cancel() {
        alarmManager.cancel(alarmPendingIntent(AlarmTriggerKind.SCHEDULED))
    }

    override fun cancelTest() {
        alarmManager.cancel(alarmPendingIntent(AlarmTriggerKind.TEST))
    }

    private fun scheduleAlarmClock(triggerAtMillis: Long, kind: AlarmTriggerKind) {
        alarmManager.setAlarmClock(
            AlarmManager.AlarmClockInfo(triggerAtMillis, showAlarmPendingIntent()),
            alarmPendingIntent(kind)
        )
    }

    internal fun alarmPendingIntent(kind: AlarmTriggerKind): PendingIntent = PendingIntent.getBroadcast(
        context,
        kind.requestCode,
        Intent(context, AlarmReceiver::class.java)
            .putExtra(AlarmReceiver.EXTRA_IS_TEST, kind == AlarmTriggerKind.TEST),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun showAlarmPendingIntent(): PendingIntent = PendingIntent.getActivity(
        context,
        SHOW_ALARM_REQUEST_CODE,
        Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private companion object {
        const val SHOW_ALARM_REQUEST_CODE = 7304
    }
}
