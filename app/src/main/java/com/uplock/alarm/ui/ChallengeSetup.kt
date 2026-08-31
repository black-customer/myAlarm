package com.uplock.alarm.ui

import android.graphics.Bitmap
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uplock.alarm.challenge.QrCode
import com.uplock.alarm.data.AlarmConfig
import com.uplock.alarm.data.ChallengeType
import com.uplock.alarm.ui.theme.Cloud
import com.uplock.alarm.ui.theme.Dawn
import com.uplock.alarm.ui.theme.Ink
import com.uplock.alarm.ui.theme.Muted
import com.uplock.alarm.ui.theme.Night
import com.uplock.alarm.ui.theme.Success
import com.uplock.alarm.ui.theme.Wake

@Composable
internal fun ChallengeSetup(
    draft: AlarmConfig,
    readiness: SystemReadiness,
    onDraftChange: (AlarmConfig) -> Unit,
    onShareQr: (Bitmap) -> Unit,
    onWriteNfc: (String, (Result<Unit>) -> Unit) -> Unit,
    onOpenNfc: () -> Unit
) {
    var nfcStatus by remember { mutableStateOf<String?>(null) }
    var isWritingNfc by remember { mutableStateOf(false) }
    Text("用什么动作停止？", style = MaterialTheme.typography.headlineLarge)
    Text("把任务点放在必须离床才能到达的位置。", color = Muted)
    Spacer(Modifier.size(22.dp))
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
    Spacer(Modifier.size(20.dp))
    LocationPicker(label = draft.challengeLabel) { onDraftChange(draft.copy(challengeLabel = it)) }
    Spacer(Modifier.size(20.dp))

    if (draft.challengeType == ChallengeType.QR) {
        val bitmap = remember(draft.challengeToken) { QrCode.create(draft.challengeToken, 640) }
        Surface(shape = MaterialTheme.shapes.large, color = Color.White, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "用于停止闹钟的二维码",
                    modifier = Modifier.fillMaxWidth(.72f).aspectRatio(1f)
                )
                Text("把它打印或保存后贴在「${draft.challengeLabel}」", textAlign = TextAlign.Center)
                Spacer(Modifier.size(12.dp))
                OutlinedButton(onClick = { onShareQr(bitmap) }, shape = MaterialTheme.shapes.small) {
                    Text("分享 / 打印二维码", color = Ink)
                }
                Spacer(Modifier.size(8.dp))
                Button(
                    onClick = { onDraftChange(draft.copy(challengeReady = true)) },
                    colors = ButtonDefaults.buttonColors(containerColor = if (draft.challengeReady) Success else Night),
                    shape = MaterialTheme.shapes.small
                ) { Text(if (draft.challengeReady) "✓ 已贴到指定位置" else "我已经贴好了") }
            }
        }
    } else {
        Surface(shape = MaterialTheme.shapes.large, color = Color.White, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                NfcBadge(
                    size = 100.dp,
                    fontSize = 25.sp,
                    background = Dawn.copy(alpha = .35f),
                    textColor = Night
                )
                Spacer(Modifier.size(14.dp))
                Text("准备一枚可写的 NFC 标签", style = MaterialTheme.typography.titleLarge)
                Text(
                    "你需要：支持 NFC 的 Android 手机 + 一枚可写 NDEF 标签",
                    color = Muted,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.size(10.dp))
                Surface(shape = MaterialTheme.shapes.medium, color = Cloud) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("购买关键词：NTAG213 / 215 / 216 可写 NFC 标签或贴纸")
                        Text("1. 开启手机 NFC", color = Muted)
                        Text("2. 点击下方“写入”，把手机背部感应区贴住标签", color = Muted)
                        Text("3. 保持不动直到提示成功，再贴到「${draft.challengeLabel}」", color = Muted)
                        Text(
                            "不要尝试写入银行卡、身份证、公交卡或门禁卡。",
                            color = Wake,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Spacer(Modifier.size(16.dp))
                if (!readiness.nfcAvailable) {
                    Text(
                        "这台手机没有可用的 NFC，请返回选择免费的二维码方案。",
                        color = Wake,
                        textAlign = TextAlign.Center
                    )
                } else if (!readiness.nfcEnabled) {
                    OutlinedButton(onClick = onOpenNfc) { Text("先开启 NFC") }
                } else {
                    Button(
                        onClick = {
                            isWritingNfc = true
                            nfcStatus = "请把手机贴近 NFC 标签…"
                            onWriteNfc(draft.challengeToken) { result ->
                                isWritingNfc = false
                                result.onSuccess {
                                    nfcStatus = "写入成功，可以贴到指定位置了"
                                    onDraftChange(draft.copy(challengeReady = true))
                                }.onFailure {
                                    nfcStatus = it.message ?: "写入失败，请换一枚标签重试"
                                }
                            }
                        },
                        enabled = !isWritingNfc,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (draft.challengeReady) Success else Night
                        )
                    ) {
                        Text(
                            when {
                                isWritingNfc -> "等待 NFC 标签…"
                                draft.challengeReady -> "✓ NFC 已绑定"
                                else -> "写入 NFC 标签"
                            }
                        )
                    }
                }
                nfcStatus?.let {
                    Text(
                        it,
                        color = if (draft.challengeReady) Success else Muted,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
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
            .clip(MaterialTheme.shapes.medium)
            .clickable(enabled = enabled, onClick = onClick)
            .border(2.dp, if (selected) Wake else Color.Transparent, MaterialTheme.shapes.medium),
        shape = MaterialTheme.shapes.medium,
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
        Spacer(Modifier.size(9.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { option ->
                val active = label == option
                Surface(
                    modifier = Modifier
                        .clip(MaterialTheme.shapes.small)
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clickable { onChange(option) },
                    color = if (active) Night else Cloud,
                    shape = MaterialTheme.shapes.small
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
