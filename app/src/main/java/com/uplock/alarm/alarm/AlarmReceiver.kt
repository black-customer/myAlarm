package com.uplock.alarm.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.uplock.alarm.data.AlarmRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val kind = AlarmTriggerKind.fromTestFlag(
            intent?.getBooleanExtra(EXTRA_IS_TEST, false) == true
        )
        ContextCompat.startForegroundService(
            context,
            Intent(context, AlarmRingingService::class.java)
                .setAction(AlarmRingingService.ACTION_START)
        )

        if (!kind.rescheduleAfterDelivery) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                AlarmRestoreCoordinator(
                    configStore = AlarmRepository(context),
                    scheduling = AlarmScheduler(context)
                ).onAlarmDelivered(kind)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val EXTRA_IS_TEST = "com.uplock.alarm.extra.IS_TEST"
    }
}
