package com.uplock.alarm.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uplock.alarm.challenge.QrScannerView
import com.uplock.alarm.challenge.ChallengeCredential
import com.uplock.alarm.data.AlarmConfig
import com.uplock.alarm.data.ChallengeType
import com.uplock.alarm.ui.theme.Dawn
import com.uplock.alarm.ui.theme.DeepNight
import com.uplock.alarm.ui.theme.Panel
import com.uplock.alarm.ui.theme.Sky
import com.uplock.alarm.ui.theme.Success
import com.uplock.alarm.ui.theme.Wake
import java.time.format.DateTimeFormatter

private val CLOCK_FORMAT = DateTimeFormatter.ofPattern("HH:mm")

@Composable
fun AlarmRingingScreen(
    config: AlarmConfig?,
    hasCameraPermission: Boolean,
    exitGuardReady: Boolean,
    onRequestCamera: () -> Unit,
    onChallengeCompleted: (String) -> Unit,
    onNfcListening: (Boolean, String) -> Unit,
    nfcError: String? = null
) {
    var errorText by remember { mutableStateOf<String?>(null) }
    var success by remember { mutableStateOf(false) }

    if (config?.challengeType == ChallengeType.NFC && config.challengeToken.isNotBlank()) {
        DisposableEffect(config.challengeToken) {
            onNfcListening(true, config.challengeToken)
            onDispose { onNfcListening(false, config.challengeToken) }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(DeepNight)) {
        DawnHorizon(modifier = Modifier.fillMaxSize())
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                rememberCurrentTime().toLocalTime().format(CLOCK_FORMAT),
                style = MaterialTheme.typography.displayMedium,
                color = Color.White
            )
            Text("该起身了", style = MaterialTheme.typography.headlineLarge, color = Color.White)
            Text(
                if (success) "任务完成，闹钟已停止" else "去「${config?.challengeLabel ?: "任务点"}」完成动作",
                color = if (success) Success else Color.White.copy(alpha = .65f)
            )
            Spacer(Modifier.height(22.dp))

            if (success) {
                SuccessState()
            } else if (config == null) {
                LoadingState()
            } else if (config.challengeType == ChallengeType.QR) {
                QrAlarmTask(
                    expectedToken = config.challengeToken,
                    hasCameraPermission = hasCameraPermission,
                    onRequestCamera = onRequestCamera,
                    onMatched = {
                        success = true
                        errorText = null
                        onChallengeCompleted(it)
                    },
                    onError = { errorText = it }
                )
            } else {
                NfcAlarmTask()
            }

            if (!success) {
                (errorText ?: nfcError)?.let {
                    Spacer(Modifier.height(12.dp))
                    Text(it, color = Dawn, textAlign = TextAlign.Center)
                }
            }
            Spacer(Modifier.weight(1f))
            Text(
                if (exitGuardReady) {
                    "返回、音量或离开应用都不会停止；系统会带你回到任务页"
                } else {
                    "返回和音量不会停止；离开后请从持续通知返回"
                },
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = .65f),
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }
    }
}

@Composable
private fun QrAlarmTask(
    expectedToken: String,
    hasCameraPermission: Boolean,
    onRequestCamera: () -> Unit,
    onMatched: (String) -> Unit,
    onError: (String) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().height(400.dp),
        shape = MaterialTheme.shapes.extraLarge,
        color = Panel
    ) {
        if (!hasCameraPermission) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("需要相机才能完成任务", color = Color.White, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = onRequestCamera,
                    colors = ButtonDefaults.buttonColors(containerColor = Wake)
                ) { Text("允许相机") }
            }
        } else {
            Box(Modifier.fillMaxSize()) {
                QrScannerView(
                    modifier = Modifier.fillMaxSize().clip(MaterialTheme.shapes.extraLarge),
                    onCodeFound = { code ->
                        if (ChallengeCredential.matches(expectedToken, code)) {
                            onMatched(code)
                        } else {
                            onError("不是绑定的停止码，继续寻找指定二维码")
                        }
                    },
                    onError = onError
                )
                ScannerFrame(Modifier.align(Alignment.Center).size(235.dp))
                Surface(
                    modifier = Modifier.align(Alignment.BottomCenter).padding(14.dp),
                    shape = MaterialTheme.shapes.small,
                    color = DeepNight.copy(alpha = .82f)
                ) {
                    Text("将二维码完整放入框内", color = Color.White, modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp))
                }
            }
        }
    }
}

@Composable
private fun ScannerFrame(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "scan")
    val progress by transition.animateFloat(
        initialValue = .08f,
        targetValue = .92f,
        animationSpec = infiniteRepeatable(tween(1600), RepeatMode.Reverse),
        label = "scan-line"
    )
    Canvas(modifier) {
        val corner = 28.dp.toPx()
        val stroke = 4.dp.toPx()
        val length = 44.dp.toPx()
        val points = listOf(
            Offset(0f, length) to Offset(0f, corner), Offset(corner, 0f) to Offset(length, 0f),
            Offset(size.width - length, 0f) to Offset(size.width - corner, 0f), Offset(size.width, corner) to Offset(size.width, length),
            Offset(size.width, size.height - length) to Offset(size.width, size.height - corner), Offset(size.width - corner, size.height) to Offset(size.width - length, size.height),
            Offset(length, size.height) to Offset(corner, size.height), Offset(0f, size.height - corner) to Offset(0f, size.height - length)
        )
        points.forEach { (start, end) -> drawLine(Dawn, start, end, stroke, StrokeCap.Round) }
        drawLine(
            Wake,
            Offset(18.dp.toPx(), size.height * progress),
            Offset(size.width - 18.dp.toPx(), size.height * progress),
            2.dp.toPx(),
            StrokeCap.Round
        )
    }
}

@Composable
private fun NfcAlarmTask() {
    val transition = rememberInfiniteTransition(label = "nfc")
    val scale by transition.animateFloat(
        initialValue = .8f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "nfc-pulse"
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(modifier = Modifier.size(260.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(Sky.copy(alpha = .08f), radius = size.minDimension * .46f * scale)
                drawCircle(Sky.copy(alpha = .18f), radius = size.minDimension * .33f * scale, style = Stroke(2.dp.toPx()))
            }
            NfcBadge(
                size = 128.dp,
                fontSize = 28.sp,
                background = Dawn,
                textColor = DeepNight
            )
        }
        Text("把手机贴近绑定的 NFC 标签", color = Color.White, style = MaterialTheme.typography.titleLarge)
        Text("保持贴近，直到闹钟停止", color = Color.White.copy(alpha = .55f))
    }
}

@Composable
private fun SuccessState() {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(top = 70.dp)) {
        Box(
            modifier = Modifier.size(150.dp).background(Success, CircleShape),
            contentAlignment = Alignment.Center
        ) { Text("✓", color = Color.White, fontSize = 74.sp, fontWeight = FontWeight.Light) }
        Spacer(Modifier.height(20.dp))
        Text("你已经离开床了", color = Color.White, style = MaterialTheme.typography.headlineMedium)
    }
}

@Composable
private fun LoadingState() {
    Box(modifier = Modifier.fillMaxWidth().height(320.dp), contentAlignment = Alignment.Center) {
        Text("正在读取起身任务…", color = Color.White.copy(alpha = .65f))
    }
}

@Composable
private fun DawnHorizon(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        drawCircle(
            color = Dawn.copy(alpha = .06f),
            radius = size.width * .75f,
            center = Offset(size.width / 2, size.height * .92f)
        )
        drawCircle(
            color = Wake.copy(alpha = .05f),
            radius = size.width * .46f,
            center = Offset(size.width / 2, size.height * .92f)
        )
    }
}
