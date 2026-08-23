package com.uplock.alarm.ui

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.uplock.alarm.data.AlarmConfig
import com.uplock.alarm.ui.theme.Mist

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
