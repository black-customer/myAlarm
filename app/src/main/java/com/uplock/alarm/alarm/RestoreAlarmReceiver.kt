package com.uplock.alarm.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.uplock.alarm.data.AlarmRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class RestoreAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action !in AlarmRestoreCoordinator.RESTORE_ACTIONS) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                AlarmRestoreCoordinator(
                    configStore = AlarmRepository(context),
                    scheduling = AlarmScheduler(context)
                ).onSystemRestore(intent?.action)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
