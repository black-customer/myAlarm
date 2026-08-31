package com.uplock.alarm.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.uplock.alarm.data.AlarmRepository

class RestoreAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action !in AlarmRestoreCoordinator.RESTORE_ACTIONS) return
        goAsyncOnIo {
            AlarmRestoreCoordinator(
                configStore = AlarmRepository(context),
                scheduling = AlarmScheduler(context)
            ).onSystemRestore(intent?.action)
        }
    }
}
