package com.uplock.alarm.ui

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.uplock.alarm.data.AlarmConfig
import com.uplock.alarm.data.AlarmRepository
import com.uplock.alarm.data.ChallengeType
import com.uplock.alarm.ui.theme.Ink
import com.uplock.alarm.ui.theme.Muted
import com.uplock.alarm.ui.theme.Wake

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SetupFlow(
    existing: AlarmConfig,
    isFirstSetup: Boolean,
    initialStep: Int = 0,
    readiness: SystemReadiness,
    onSave: (AlarmConfig) -> Unit,
    onCancel: (() -> Unit)?,
    onShareQr: (Bitmap) -> Unit,
    onWriteNfc: (String, (Result<Unit>) -> Unit) -> Unit,
    onRequestExactAlarm: () -> Unit,
    onRequestNotifications: () -> Unit,
    onRequestCamera: () -> Unit,
    onRequestFullScreen: () -> Unit,
    onRequestExitGuard: () -> Unit,
    onOpenNfc: () -> Unit
) {
    var step by rememberSaveable { mutableIntStateOf(initialStep) }
    var draft by remember(existing) {
        mutableStateOf(
            existing.copy(
                challengeToken = existing.challengeToken.ifBlank { AlarmRepository.newChallengeToken() }
            )
        )
    }
    val scroll = rememberScrollState()
    LaunchedEffect(step) { scroll.animateScrollTo(0) }
    BackHandler(enabled = step > 0 || onCancel != null) {
        if (step > 0) step-- else onCancel?.invoke()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onCancel != null) TextButton(onClick = onCancel) { Text("取消", color = Muted) }
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                Text(
                    if (isFirstSetup) "第一次设置" else "修改闹钟",
                    style = MaterialTheme.typography.labelSmall,
                    color = Wake
                )
                Text("${step + 1} / 3", color = Muted, style = MaterialTheme.typography.bodyMedium)
            }
        }
        Spacer(Modifier.height(18.dp))

        when (step) {
            0 -> {
                Text("你要几点起身？", style = MaterialTheme.typography.headlineLarge)
                Text("选择时间和需要重复的日期。", color = Muted)
                Spacer(Modifier.height(24.dp))
                val timeState = rememberTimePickerState(
                    initialHour = draft.hour,
                    initialMinute = draft.minute,
                    is24Hour = true
                )
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TimePicker(state = timeState)
                }
                LaunchedEffect(timeState.hour, timeState.minute) {
                    draft = draft.copy(hour = timeState.hour, minute = timeState.minute)
                }
                Spacer(Modifier.height(20.dp))
                Text("重复", style = MaterialTheme.typography.labelSmall, color = Muted)
                Spacer(Modifier.height(10.dp))
                DayStrip(selected = draft.days) { day ->
                    draft = draft.copy(days = draft.days.toMutableSet().apply {
                        if (!add(day)) remove(day)
                    })
                }
            }

            1 -> ChallengeSetup(
                draft = draft,
                readiness = readiness,
                onDraftChange = { draft = it },
                onShareQr = onShareQr,
                onWriteNfc = onWriteNfc,
                onOpenNfc = onOpenNfc
            )

            2 -> {
                Text("最后，允许它准时叫醒你", style = MaterialTheme.typography.headlineLarge)
                Text("Android 会分别管理准点响铃、锁屏显示、相机和防退出权限。", color = Muted)
                Spacer(Modifier.height(24.dp))
                ReadinessCard(
                    config = draft,
                    readiness = readiness,
                    onRequestExactAlarm = onRequestExactAlarm,
                    onRequestNotifications = onRequestNotifications,
                    onRequestCamera = onRequestCamera,
                    onRequestFullScreen = onRequestFullScreen,
                    onRequestExitGuard = onRequestExitGuard,
                    onOpenNfc = onOpenNfc
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    "完成后先用“立即试响”验证声音和停止页，再用“1 分钟后真实测试”分别验证亮屏通知与锁屏显示。部分国产手机还需要把本应用加入后台运行白名单。",
                    color = Muted,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        Spacer(Modifier.height(30.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (step > 0) {
                OutlinedButton(
                    onClick = { step-- },
                    modifier = Modifier.height(54.dp),
                    shape = RoundedCornerShape(18.dp)
                ) { Text("上一步", color = Ink) }
            }
            val canContinue = when (step) {
                0 -> draft.days.isNotEmpty()
                1 -> draft.challengeReady
                else -> readiness.exactAlarm && readiness.notifications && readiness.fullScreen &&
                    readiness.exitGuardReady &&
                    when (draft.challengeType) {
                        ChallengeType.QR -> readiness.camera
                        ChallengeType.NFC -> readiness.nfcAvailable && readiness.nfcEnabled
                    }
            }
            Button(
                onClick = {
                    if (step < 2) step++ else onSave(draft.copy(configured = true, enabled = true))
                },
                enabled = canContinue,
                modifier = Modifier.weight(1f).height(54.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Wake)
            ) { Text(if (step < 2) "继续" else "启用闹钟") }
        }
    }
}
