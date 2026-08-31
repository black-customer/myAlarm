package com.uplock.alarm.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uplock.alarm.alarm.AlarmTimeCalculator
import com.uplock.alarm.data.AlarmConfig
import com.uplock.alarm.data.ChallengeType
import com.uplock.alarm.ui.theme.Dawn
import com.uplock.alarm.ui.theme.Ink
import com.uplock.alarm.ui.theme.Muted
import com.uplock.alarm.ui.theme.Night
import com.uplock.alarm.ui.theme.Sky
import com.uplock.alarm.ui.theme.Success
import com.uplock.alarm.ui.theme.Wake
import java.time.Duration
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun HomeScreen(
    config: AlarmConfig,
    readiness: SystemReadiness,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onNfcHelp: () -> Unit,
    onRequestExactAlarm: () -> Unit,
    onRequestNotifications: () -> Unit,
    onRequestCamera: () -> Unit,
    onRequestFullScreen: () -> Unit,
    onRequestExitGuard: () -> Unit,
    onOpenNfc: () -> Unit,
    onPreviewAlarm: () -> Unit,
    onScheduleRealTest: () -> Unit
) {
    val now = rememberCurrentTime()
    val next = remember(config, now) {
        AlarmTimeCalculator.nextTrigger(config, now)
    }
    val challengeReady = when (config.challengeType) {
        ChallengeType.QR -> readiness.camera
        ChallengeType.NFC -> readiness.nfcAvailable && readiness.nfcEnabled
    }
    val allReady = readiness.exactAlarm && readiness.notifications && readiness.fullScreen &&
        readiness.exitGuardReady && challengeReady

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("起身", style = MaterialTheme.typography.headlineLarge, color = Ink)
                Text("不是叫醒你，是让你离开床。", color = Muted)
            }
            Switch(
                checked = config.enabled,
                onCheckedChange = onToggle,
                modifier = Modifier.semantics { contentDescription = "启用闹钟" },
                colors = SwitchDefaults.colors(checkedTrackColor = Wake)
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            color = Night,
            shadowElevation = 2.dp
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    if (config.enabled && next != null) nextLabel(next, now) else "闹钟已暂停",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (config.enabled) Dawn else Color.White.copy(alpha = .6f)
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        String.format(Locale.CHINA, "%02d:%02d", config.hour, config.minute),
                        style = MaterialTheme.typography.displayLarge,
                        color = Color.White
                    )
                    if (next != null) {
                        Text(
                            "  ${untilLabel(next, now)}",
                            modifier = Modifier.padding(bottom = 10.dp),
                            color = Color.White.copy(alpha = .65f),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
                WakePath(label = config.challengeLabel, enabled = config.enabled)
            }
        }

        DayStrip(selected = config.days)

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = Color.White
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("停止任务", style = MaterialTheme.typography.labelSmall, color = Wake)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .background(if (config.challengeType == ChallengeType.QR) Sky else Dawn, CircleShape)
                            .semantics {
                                contentDescription =
                                    if (config.challengeType == ChallengeType.QR) "二维码挑战" else "NFC 挑战"
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (config.challengeType == ChallengeType.QR) "▦" else "N",
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (config.challengeType == ChallengeType.QR) "扫描指定二维码" else "碰一碰 NFC 标签",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text("位置：${config.challengeLabel}", color = Muted)
                    }
                    Text("已绑定", color = Success, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        AnimatedVisibility(visible = !allReady, enter = fadeIn(), exit = fadeOut()) {
            ReadinessCard(
                config = config,
                readiness = readiness,
                onRequestExactAlarm = onRequestExactAlarm,
                onRequestNotifications = onRequestNotifications,
                onRequestCamera = onRequestCamera,
                onRequestFullScreen = onRequestFullScreen,
                onRequestExitGuard = onRequestExitGuard,
                onOpenNfc = onOpenNfc
            )
        }

        ExitGuardHint(
            enabled = readiness.exitGuardReady,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            textAlign = TextAlign.Center
        )

        Button(
            onClick = onEdit,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.buttonColors(containerColor = Night)
        ) { Text("修改闹钟") }
        if (config.challengeType == ChallengeType.NFC) {
            TextButton(
                onClick = onNfcHelp,
                modifier = Modifier.fillMaxWidth()
            ) { Text("NFC 使用说明 / 重新绑定", color = Wake) }
        }
        OutlinedButton(
            onClick = onPreviewAlarm,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = MaterialTheme.shapes.medium
        ) { Text("立即试响声音和停止页", color = Ink) }
        OutlinedButton(
            onClick = onScheduleRealTest,
            enabled = allReady,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = MaterialTheme.shapes.medium
        ) { Text("1 分钟后真实测试", color = if (allReady) Ink else Muted) }
        Text(
            "立即试响只验证声音和停止页；真实测试才会经过正式定时链路。请分别在亮屏和锁屏状态验证。关机、强制停止或卸载应用仍会中断闹钟。",
            color = Muted,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        )
    }
}

@Composable
private fun WakePath(label: String, enabled: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("床", color = Color.White, fontWeight = FontWeight.Bold)
            Text("现在", color = Color.White.copy(alpha = .5f), style = MaterialTheme.typography.labelSmall)
        }
        Canvas(modifier = Modifier.weight(1f).height(40.dp).padding(horizontal = 10.dp)) {
            val y = size.height / 2
            drawLine(
                color = Color.White.copy(alpha = .18f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 5.dp.toPx(),
                cap = StrokeCap.Round
            )
            if (enabled) {
                drawLine(
                    color = Dawn,
                    start = Offset(0f, y),
                    end = Offset(size.width * .72f, y),
                    strokeWidth = 5.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(Wake, radius = 6.dp.toPx(), center = Offset(size.width * .72f, y))
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label.take(5), color = Color.White, fontWeight = FontWeight.Bold)
            Text("停止点", color = Color.White.copy(alpha = .5f), style = MaterialTheme.typography.labelSmall)
        }
    }
}

private val WEEKDAY_FORMAT = DateTimeFormatter.ofPattern("EEEE", Locale.CHINA)

private fun nextLabel(next: ZonedDateTime, now: ZonedDateTime): String {
    val day = when (next.toLocalDate()) {
        now.toLocalDate() -> "今天"
        now.toLocalDate().plusDays(1) -> "明天"
        else -> next.format(WEEKDAY_FORMAT)
    }
    return "$day · 下一次响铃"
}

private fun untilLabel(next: ZonedDateTime, now: ZonedDateTime): String {
    val minutes = Duration.between(now, next).toMinutes().coerceAtLeast(0)
    val hours = minutes / 60
    val rest = minutes % 60
    return when {
        hours > 0 -> "$hours 小时 $rest 分后"
        else -> "$rest 分钟后"
    }
}
