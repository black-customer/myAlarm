package com.uplock.alarm

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.nfc.NfcAdapter
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.uplock.alarm.alarm.AlarmNotificationPolicy
import com.uplock.alarm.alarm.AlarmExitGuardPermission
import com.uplock.alarm.alarm.AlarmRingingService
import com.uplock.alarm.alarm.AlarmRuntimeState
import com.uplock.alarm.alarm.AlarmScheduler
import com.uplock.alarm.challenge.NfcChallenge
import com.uplock.alarm.data.AlarmRepository
import com.uplock.alarm.ui.SystemReadiness
import com.uplock.alarm.ui.UpLockApp
import com.uplock.alarm.ui.theme.UpLockTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()
    private var readiness by mutableStateOf(emptyReadiness())
    private var nfcWriteCallback: ((Result<Unit>) -> Unit)? = null

    private val cameraPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { refreshReadiness() }

    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { refreshReadiness() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AlarmNotificationPolicy.ensureChannel(this)
        refreshReadiness()
        setContent {
            val config by viewModel.config.collectAsStateWithLifecycle()
            UpLockTheme {
                UpLockApp(
                    config = config,
                    readiness = readiness,
                    onSave = viewModel::save,
                    onToggle = ::setAlarmEnabled,
                    onShareQr = ::shareQr,
                    onWriteNfc = ::beginNfcWrite,
                    onRequestExactAlarm = ::requestExactAlarm,
                    onRequestNotifications = ::requestNotifications,
                    onRequestCamera = ::requestCamera,
                    onRequestFullScreen = ::requestFullScreenPermission,
                    onRequestExitGuard = ::requestExitGuardPermission,
                    onOpenNfc = ::openNfcSettings,
                    onPreviewAlarm = ::startPreviewAlarm,
                    onScheduleRealTest = ::scheduleRealAlarmTest
                )
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                AlarmRuntimeState.ringing.filter { it }.collect {
                    openRingingScreen()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshReadiness()
        lifecycleScope.launch {
            val config = AlarmRepository(this@MainActivity).config.first()
            if (config.enabled) AlarmScheduler(this@MainActivity).schedule(config)
        }
    }

    override fun onPause() {
        if (nfcWriteCallback != null) {
            NfcAdapter.getDefaultAdapter(this)?.disableReaderMode(this)
            nfcWriteCallback = null
        }
        super.onPause()
    }

    private fun refreshReadiness() {
        val adapter = NfcAdapter.getDefaultAdapter(this)
        readiness = SystemReadiness(
            exactAlarm = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                getSystemService(AlarmManager::class.java).canScheduleExactAlarms(),
            notifications = AlarmNotificationPolicy.areAlertsReady(this),
            camera = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED,
            fullScreen = AlarmNotificationPolicy.canUseFullScreenIntent(this),
            exitGuardReady = AlarmExitGuardPermission.isGranted(this),
            nfcAvailable = adapter != null,
            nfcEnabled = adapter?.isEnabled == true
        )
    }

    private fun setAlarmEnabled(enabled: Boolean) {
        when {
            enabled && !readiness.exitGuardReady -> requestExitGuardPermission()
            enabled && !readiness.exactAlarm -> requestExactAlarm()
            else -> viewModel.setEnabled(enabled)
        }
    }

    private fun requestExactAlarm() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                startActivity(
                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                        data = Uri.parse("package:$packageName")
                    }
                )
            }.onFailure { startActivity(Intent(Settings.ACTION_SETTINGS)) }
        }
    }

    private fun requestNotifications() {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            runCatching { startActivity(AlarmNotificationPolicy.settingsIntent(this)) }
                .onFailure {
                    startActivity(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                            putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                        }
                    )
                }
        }
    }

    private fun requestCamera() {
        cameraPermission.launch(Manifest.permission.CAMERA)
    }

    private fun requestFullScreenPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            runCatching {
                startActivity(
                    Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                        data = Uri.parse("package:$packageName")
                    }
                )
            }.onFailure { startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply { putExtra(Settings.EXTRA_APP_PACKAGE, packageName) }) }
        }
    }

    private fun requestExitGuardPermission() {
        runCatching {
            startActivity(AlarmExitGuardPermission.settingsIntent(this))
        }.onFailure {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
        }
    }

    private fun openNfcSettings() {
        runCatching { startActivity(Intent(Settings.ACTION_NFC_SETTINGS)) }
            .onFailure { startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS)) }
    }

    private fun beginNfcWrite(token: String, callback: (Result<Unit>) -> Unit) {
        val adapter = NfcAdapter.getDefaultAdapter(this)
        if (adapter == null) {
            callback(Result.failure(IllegalStateException("这台手机不支持 NFC")))
            return
        }
        if (!adapter.isEnabled) {
            callback(Result.failure(IllegalStateException("请先开启 NFC")))
            openNfcSettings()
            return
        }

        nfcWriteCallback = callback
        adapter.enableReaderMode(
            this,
            { tag ->
                val result = NfcChallenge.write(tag, token)
                runOnUiThread {
                    adapter.disableReaderMode(this)
                    nfcWriteCallback?.invoke(result)
                    nfcWriteCallback = null
                }
            },
            NfcAdapter.FLAG_READER_NFC_A or NfcAdapter.FLAG_READER_NFC_B or
                NfcAdapter.FLAG_READER_NFC_F or NfcAdapter.FLAG_READER_NFC_V or
                NfcAdapter.FLAG_READER_NFC_BARCODE,
            null
        )
    }

    private fun shareQr(bitmap: Bitmap) {
        lifecycleScope.launch {
            val uri = withContext(Dispatchers.IO) {
                val directory = File(cacheDir, "shared").apply { mkdirs() }
                val file = File(directory, "起身-闹钟停止码.png")
                FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                FileProvider.getUriForFile(this@MainActivity, "$packageName.files", file)
            }
            startActivity(
                Intent.createChooser(
                    Intent(Intent.ACTION_SEND).apply {
                        type = "image/png"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    },
                    "保存、发送或打印二维码"
                )
            )
        }
    }

    private fun startPreviewAlarm() {
        if (!AlarmNotificationPolicy.areAlertsReady(this)) requestNotifications()
        ContextCompat.startForegroundService(
            this,
            Intent(this, AlarmRingingService::class.java).setAction(AlarmRingingService.ACTION_START)
        )
        openRingingScreen()
    }

    private fun scheduleRealAlarmTest() {
        val triggerAtMillis = AlarmScheduler(this).scheduleTest()
        val message = if (triggerAtMillis != null) {
            "已安排 1 分钟后的真实测试，请分别尝试亮屏和锁屏等待"
        } else {
            "无法安排真实测试，请先允许准点响铃"
        }
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    private fun openRingingScreen() {
        startActivity(
            Intent(this, AlarmRingingActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
        )
    }

    private companion object {
        fun emptyReadiness() = SystemReadiness(
            exactAlarm = false,
            notifications = false,
            camera = false,
            fullScreen = false,
            exitGuardReady = false,
            nfcAvailable = false,
            nfcEnabled = false
        )
    }
}
