package com.uplock.alarm.ui

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uplock.alarm.alarm.AlarmTimeCalculator
import com.uplock.alarm.challenge.QrCode
import com.uplock.alarm.data.AlarmConfig
import com.uplock.alarm.data.AlarmRepository
import com.uplock.alarm.data.ChallengeType
import com.uplock.alarm.ui.theme.Cloud
import com.uplock.alarm.ui.theme.Dawn
import com.uplock.alarm.ui.theme.Ink
import com.uplock.alarm.ui.theme.Mist
import com.uplock.alarm.ui.theme.Muted
import com.uplock.alarm.ui.theme.Night
import com.uplock.alarm.ui.theme.Sky
import com.uplock.alarm.ui.theme.Success
import com.uplock.alarm.ui.theme.Wake
import java.time.Duration
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class SystemReadiness(
    val exactAlarm: Boolean,
    val notifications: Boolean,
    val camera: Boolean,
    val fullScreen: Boolean,
    val nfcAvailable: Boolean,
    val nfcEnabled: Boolean
)

@Composable
fun UpLockApp(
    config: AlarmConfig,
    readiness: SystemReadiness,
    onSave: (AlarmConfig) -> Unit,
    onToggle: (Boolean) -> Unit,
    onShareQr: (Bitmap) -> Unit,
    onWriteNfc: (String, (Result<Unit>) -> Unit) -> Unit,
    onRequestExactAlarm: () -> Unit,
    onRequestNotifications: () -> Unit,
    onRequestCamera: () -> Unit,
    onRequestFullScreen: () -> Unit,
    onOpenNfc: () -> Unit,
    onTestAlarm: () -> Unit
) {
    var editing by rememberSaveable(config.configured) { mutableStateOf(!config.configured) }

    Surface(modifier = Modifier.fillMaxSize(), color = Mist) {
        AnimatedContent(targetState = editing, label = "main-screen") { isEditing ->
            if (isEditing) {
                SetupFlow(
                    existing = config,
                    isFirstSetup = !config.configured,
                    readiness = readiness,
                    onSave = {
                        onSave(it)
                        editing = false
                    },
                    onCancel = if (config.configured) ({ editing = false }) else null,
                    onShareQr = onShareQr,
                    onWriteNfc = onWriteNfc,
                    onRequestExactAlarm = onRequestExactAlarm,
                    onRequestNotifications = onRequestNotifications,
                    onRequestCamera = onRequestCamera,
                    onRequestFullScreen = onRequestFullScreen,
                    onOpenNfc = onOpenNfc
                )
            } else {
                HomeScreen(
                    config = config,
                    readiness = readiness,
                    onToggle = onToggle,
                    onEdit = { editing = true },
                    onRequestExactAlarm = onRequestExactAlarm,
                    onRequestNotifications = onRequestNotifications,
                    onRequestCamera = onRequestCamera,
                    onRequestFullScreen = onRequestFullScreen,
                    onTestAlarm = onTestAlarm
                )
            }
        }
    }
}

@Composable
private fun HomeScreen(
    config: AlarmConfig,
    readiness: SystemReadiness,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onRequestExactAlarm: () -> Unit,
    onRequestNotifications: () -> Unit,
    onRequestCamera: () -> Unit,
    onRequestFullScreen: () -> Unit,
    onTestAlarm: () -> Unit
) {
    val next = remember(config, ZonedDateTime.now().minute) {
        AlarmTimeCalculator.nextTrigger(config, ZonedDateTime.now())
    }
    val allReady = readiness.exactAlarm && readiness.notifications && readiness.fullScreen &&
        (config.challengeType != ChallengeType.QR || readiness.camera)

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
                colors = SwitchDefaults.colors(checkedTrackColor = Wake)
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(30.dp),
            color = Night,
            shadowElevation = 2.dp
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    if (config.enabled && next != null) nextLabel(next) else "闹钟已暂停",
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
                            "  ${untilLabel(next)}",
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
            shape = RoundedCornerShape(24.dp),
            color = Color.White
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("停止任务", style = MaterialTheme.typography.labelSmall, color = Wake)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .background(if (config.challengeType == ChallengeType.QR) Sky else Dawn, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(if (config.challengeType == ChallengeType.QR) "▦" else "N", fontSize = 23.sp, fontWeight = FontWeight.Bold)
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
                onRequestFullScreen = onRequestFullScreen
            )
        }

        Button(
            onClick = onEdit,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Night)
        ) { Text("修改闹钟") }
        OutlinedButton(
            onClick = onTestAlarm,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(18.dp)
        ) { Text("试响一次", color = Ink) }
        Text(
            "建议试响一次并锁屏验证。关机、强制停止或卸载应用仍会中断闹钟。",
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

@Composable
private fun DayStrip(selected: Set<Int>, onToggle: ((Int) -> Unit)? = null) {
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
                    .then(if (onToggle != null) Modifier.clickable { onToggle(day) } else Modifier),
                contentAlignment = Alignment.Center
            ) {
                Text(label, color = if (active) Color.White else Muted, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SetupFlow(
    existing: AlarmConfig,
    isFirstSetup: Boolean,
    readiness: SystemReadiness,
    onSave: (AlarmConfig) -> Unit,
    onCancel: (() -> Unit)?,
    onShareQr: (Bitmap) -> Unit,
    onWriteNfc: (String, (Result<Unit>) -> Unit) -> Unit,
    onRequestExactAlarm: () -> Unit,
    onRequestNotifications: () -> Unit,
    onRequestCamera: () -> Unit,
    onRequestFullScreen: () -> Unit,
    onOpenNfc: () -> Unit
) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var draft by remember(existing) {
        mutableStateOf(
            existing.copy(
                challengeToken = existing.challengeToken.ifBlank { AlarmRepository.newChallengeToken() }
            )
        )
    }
    val scroll = rememberScrollState()
    LaunchedEffect(step) { scroll.animateScrollTo(0) }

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
                Text(if (isFirstSetup) "第一次设置" else "修改闹钟", style = MaterialTheme.typography.labelSmall, color = Wake)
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
                Text("Android 会分别管理准点响铃、锁屏显示和相机权限。", color = Muted)
                Spacer(Modifier.height(24.dp))
                ReadinessCard(
                    config = draft,
                    readiness = readiness,
                    onRequestExactAlarm = onRequestExactAlarm,
                    onRequestNotifications = onRequestNotifications,
                    onRequestCamera = onRequestCamera,
                    onRequestFullScreen = onRequestFullScreen
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    "完成后请使用“试响一次”验证声音、锁屏显示和任务点位。部分国产手机还需要把本应用加入后台运行白名单。",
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
                    (draft.challengeType != ChallengeType.QR || readiness.camera)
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

@Composable
private fun ChallengeSetup(
    draft: AlarmConfig,
    readiness: SystemReadiness,
    onDraftChange: (AlarmConfig) -> Unit,
    onShareQr: (Bitmap) -> Unit,
    onWriteNfc: (String, (Result<Unit>) -> Unit) -> Unit,
    onOpenNfc: () -> Unit
) {
    var nfcStatus by remember { mutableStateOf<String?>(null) }
    Text("用什么动作停止？", style = MaterialTheme.typography.headlineLarge)
    Text("把任务点放在必须离床才能到达的位置。", color = Muted)
    Spacer(Modifier.height(22.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ChallengeChoice(
            title = "扫二维码",
            subtitle = "免费 · 兼容性最好",
            selected = draft.challengeType == ChallengeType.QR,
            modifier = Modifier.weight(1f)
        ) {
            onDraftChange(draft.copy(challengeType = ChallengeType.QR, challengeReady = false))
        }
        ChallengeChoice(
            title = "碰 NFC",
            subtitle = if (readiness.nfcAvailable) "更快 · 需要标签" else "此手机不支持",
            selected = draft.challengeType == ChallengeType.NFC,
            enabled = readiness.nfcAvailable,
            modifier = Modifier.weight(1f)
        ) {
            onDraftChange(draft.copy(challengeType = ChallengeType.NFC, challengeReady = false))
        }
    }
    Spacer(Modifier.height(20.dp))
    LocationPicker(label = draft.challengeLabel) { onDraftChange(draft.copy(challengeLabel = it)) }
    Spacer(Modifier.height(20.dp))

    if (draft.challengeType == ChallengeType.QR) {
        val bitmap = remember(draft.challengeToken) { QrCode.create(draft.challengeToken, 640) }
        Surface(shape = RoundedCornerShape(26.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "用于停止闹钟的二维码",
                    modifier = Modifier.fillMaxWidth(.72f).aspectRatio(1f)
                )
                Text("把它打印或保存后贴在「${draft.challengeLabel}」", textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = { onShareQr(bitmap) }, shape = RoundedCornerShape(15.dp)) {
                    Text("分享 / 打印二维码", color = Ink)
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { onDraftChange(draft.copy(challengeReady = true)) },
                    colors = ButtonDefaults.buttonColors(containerColor = if (draft.challengeReady) Success else Night),
                    shape = RoundedCornerShape(15.dp)
                ) { Text(if (draft.challengeReady) "✓ 已贴到指定位置" else "我已经贴好了") }
            }
        }
    } else {
        Surface(shape = RoundedCornerShape(26.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier.size(100.dp).background(Dawn.copy(alpha = .35f), CircleShape),
                    contentAlignment = Alignment.Center
                ) { Text("NFC", fontWeight = FontWeight.Black, color = Night, fontSize = 25.sp) }
                Spacer(Modifier.height(14.dp))
                Text("准备一枚可写的 NFC 标签", style = MaterialTheme.typography.titleLarge)
                Text("写入后把它贴在「${draft.challengeLabel}」", color = Muted, textAlign = TextAlign.Center)
                Spacer(Modifier.height(16.dp))
                if (!readiness.nfcEnabled) {
                    OutlinedButton(onClick = onOpenNfc) { Text("先开启 NFC") }
                } else {
                    Button(
                        onClick = {
                            nfcStatus = "请把手机贴近 NFC 标签…"
                            onWriteNfc(draft.challengeToken) { result ->
                                result.onSuccess {
                                    nfcStatus = "写入成功，可以贴到指定位置了"
                                    onDraftChange(draft.copy(challengeReady = true))
                                }.onFailure { nfcStatus = it.message ?: "写入失败，请换一枚标签重试" }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = if (draft.challengeReady) Success else Night)
                    ) { Text(if (draft.challengeReady) "✓ NFC 已绑定" else "写入 NFC 标签") }
                }
                nfcStatus?.let { Text(it, color = if (draft.challengeReady) Success else Muted, modifier = Modifier.padding(top = 10.dp)) }
            }
        }
    }
}

@Composable
private fun ChallengeChoice(
    title: String,
    subtitle: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .border(2.dp, if (selected) Wake else Color.Transparent, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        color = if (selected) Color.White else Cloud.copy(alpha = if (enabled) 1f else .45f)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, fontWeight = FontWeight.Bold, color = if (enabled) Ink else Muted)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Muted)
        }
    }
}

@Composable
private fun LocationPicker(label: String, onChange: (String) -> Unit) {
    val options = listOf("洗手台", "厨房", "客厅", "门口")
    Column {
        Text("任务点位置", style = MaterialTheme.typography.labelSmall, color = Muted)
        Spacer(Modifier.height(9.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { option ->
                val active = label == option
                Surface(
                    modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable { onChange(option) },
                    color = if (active) Night else Cloud,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        option,
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                        color = if (active) Color.White else Ink,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun ReadinessCard(
    config: AlarmConfig,
    readiness: SystemReadiness,
    onRequestExactAlarm: () -> Unit,
    onRequestNotifications: () -> Unit,
    onRequestCamera: () -> Unit,
    onRequestFullScreen: () -> Unit
) {
    Surface(shape = RoundedCornerShape(24.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("系统检查", style = MaterialTheme.typography.labelSmall, color = Wake)
            PermissionRow("准点响铃", readiness.exactAlarm, onRequestExactAlarm)
            PermissionRow("通知与声音", readiness.notifications, onRequestNotifications)
            PermissionRow("锁屏全屏显示", readiness.fullScreen, onRequestFullScreen)
            if (config.challengeType == ChallengeType.QR) {
                PermissionRow("相机扫码", readiness.camera, onRequestCamera)
            }
        }
    }
}

@Composable
private fun PermissionRow(label: String, granted: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(enabled = !granted, onClick = onClick).padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(25.dp).background(if (granted) Success else Dawn, CircleShape),
            contentAlignment = Alignment.Center
        ) { Text(if (granted) "✓" else "!", color = Color.White, fontWeight = FontWeight.Bold) }
        Spacer(Modifier.width(11.dp))
        Text(label, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
        Text(if (granted) "已允许" else "去设置", color = if (granted) Success else Wake, style = MaterialTheme.typography.labelLarge)
    }
}

private fun nextLabel(next: ZonedDateTime): String {
    val now = ZonedDateTime.now(next.zone)
    val day = when (next.toLocalDate()) {
        now.toLocalDate() -> "今天"
        now.toLocalDate().plusDays(1) -> "明天"
        else -> next.format(DateTimeFormatter.ofPattern("EEEE", Locale.CHINA))
    }
    return "$day · 下一次响铃"
}

private fun untilLabel(next: ZonedDateTime): String {
    val minutes = Duration.between(ZonedDateTime.now(next.zone), next).toMinutes().coerceAtLeast(0)
    val hours = minutes / 60
    val rest = minutes % 60
    return when {
        hours > 0 -> "$hours 小时 $rest 分后"
        else -> "$rest 分钟后"
    }
}
