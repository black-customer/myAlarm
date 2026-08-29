package com.uplock.alarm.alarm

import com.uplock.alarm.data.AlarmConfigStore
import kotlinx.coroutines.flow.first

internal class AlarmRestoreCoordinator(
    private val configStore: AlarmConfigStore,
    private val scheduling: AlarmScheduling
) {
    suspend fun onAlarmDelivered(kind: AlarmTriggerKind) {
        if (!kind.rescheduleAfterDelivery) return
        val config = configStore.config.first()
        if (config.enabled) scheduling.schedule(config)
    }

    suspend fun onSystemRestore(action: String?) {
        if (action !in RESTORE_ACTIONS) return
        val config = configStore.config.first()
        if (config.enabled) scheduling.schedule(config)
    }

    companion object {
        internal val RESTORE_ACTIONS = setOf(
            "android.intent.action.BOOT_COMPLETED",
            "android.intent.action.TIME_SET",
            "android.intent.action.TIMEZONE_CHANGED",
            "android.intent.action.MY_PACKAGE_REPLACED",
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"
        )
    }
}
