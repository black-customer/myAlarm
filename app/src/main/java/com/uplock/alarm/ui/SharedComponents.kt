package com.uplock.alarm.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.uplock.alarm.data.AlarmConfig
import com.uplock.alarm.data.ChallengeType
import com.uplock.alarm.ui.theme.Cloud
import com.uplock.alarm.ui.theme.Dawn
import com.uplock.alarm.ui.theme.Muted
import com.uplock.alarm.ui.theme.Night
import com.uplock.alarm.ui.theme.Success
import com.uplock.alarm.ui.theme.Wake
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.delay

@Composable
internal fun rememberCurrentTime(): ZonedDateTime {
    var now by remember { mutableStateOf(ZonedDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            val nextMinute = now.truncatedTo(ChronoUnit.MINUTES).plusMinutes(1)
            delay(ZonedDateTime.now().until(nextMinute, ChronoUnit.MILLIS).coerceAtLeast(16))
            now = ZonedDateTime.now()
        }
    }
    return now
}

@Composable
internal fun DayStrip(selected: Set<Int>, onToggle: ((Int) -> Unit)? = null) {
    val labels = listOf("一", "二", "三", "四", "五", "六", "日")
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        labels.forEachIndexed { index, label ->
            val day = index + 1
            val active = day in selected
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (active) Night else Cloud)
                    .then(
                        if (onToggle != null) {
                            Modifier
                                .clickable { onToggle(day) }
                                .semantics {
                                    contentDescription = "星期$label"
                                    this.selected = active
                                }
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(label, color = if (active) Color.White else Muted, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
internal fun NfcBadge(
    size: Dp,
    fontSize: TextUnit,
    background: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.size(size).background(background, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text("NFC", color = textColor, fontSize = fontSize, fontWeight = FontWeight.Black)
    }
}

@Composable
internal fun ExitGuardHint(
    enabled: Boolean,
    modifier: Modifier = Modifier,
    textAlign: TextAlign? = null
) {
    Text(
        if (enabled) {
            "防退出保护已开启：响铃时离开应用会自动返回停止任务。"
        } else {
            "防退出保护未开启，响铃时仍可能离开停止页。"
        },
        color = if (enabled) Success else Wake,
        style = MaterialTheme.typography.bodyMedium,
        textAlign = textAlign,
        modifier = modifier
    )
}

@Composable
internal fun ReadinessCard(
    config: AlarmConfig,
    readiness: SystemReadiness,
    onRequestExactAlarm: () -> Unit,
    onRequestNotifications: () -> Unit,
    onRequestCamera: () -> Unit,
    onRequestFullScreen: () -> Unit,
    onRequestExitGuard: () -> Unit,
    onOpenNfc: () -> Unit
) {
    Surface(shape = MaterialTheme.shapes.large, color = Color.White, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("系统检查", style = MaterialTheme.typography.labelSmall, color = Wake)
            PermissionRow("准点响铃", readiness.exactAlarm, onRequestExactAlarm)
            PermissionRow("通知与声音", readiness.notifications, onRequestNotifications)
            PermissionRow("锁屏全屏显示", readiness.fullScreen, onRequestFullScreen)
            PermissionRow("防退出保护", readiness.exitGuardReady, onRequestExitGuard)
            ExitGuardHint(
                enabled = readiness.exitGuardReady,
                modifier = Modifier.padding(start = 36.dp, bottom = 5.dp)
            )
            if (config.challengeType == ChallengeType.QR) {
                PermissionRow("相机扫码", readiness.camera, onRequestCamera)
            } else {
                PermissionRow(
                    label = if (readiness.nfcAvailable) "开启 NFC" else "此手机不支持 NFC",
                    granted = readiness.nfcAvailable && readiness.nfcEnabled,
                    onClick = onOpenNfc,
                    canFix = readiness.nfcAvailable
                )
            }
        }
    }
}

@Composable
private fun PermissionRow(
    label: String,
    granted: Boolean,
    onClick: () -> Unit,
    canFix: Boolean = true
) {
    val interactive = !granted && canFix
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (interactive) Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp) else Modifier)
            .clickable(enabled = interactive, onClick = onClick)
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(25.dp).background(if (granted) Success else Dawn, CircleShape),
            contentAlignment = Alignment.Center
        ) { Text(if (granted) "✓" else "!", color = Color.White, fontWeight = FontWeight.Bold) }
        Spacer(Modifier.width(11.dp))
        Text(label, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
        Text(
            when {
                granted -> "已允许"
                canFix -> "去设置"
                else -> "不可用"
            },
            color = if (granted) Success else Wake,
            style = MaterialTheme.typography.labelLarge
        )
    }
}
