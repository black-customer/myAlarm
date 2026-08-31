package com.uplock.alarm

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.nfc.NfcAdapter
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.uplock.alarm.alarm.AlarmRingingService
import com.uplock.alarm.alarm.AlarmExitGuardPermission
import com.uplock.alarm.alarm.AlarmRuntimeState
import com.uplock.alarm.challenge.ChallengeCompletionAuthorizer
import com.uplock.alarm.challenge.NfcChallenge
import com.uplock.alarm.challenge.startReaderMode
import com.uplock.alarm.data.AlarmRepository
import com.uplock.alarm.data.ChallengeType
import com.uplock.alarm.ui.AlarmRingingScreen
import com.uplock.alarm.ui.theme.UpLockTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AlarmRingingActivity : ComponentActivity() {
    private val repository by lazy { AlarmRepository(this) }
    private val completionAuthorizer = ChallengeCompletionAuthorizer()
    private var expectedNfcToken: String? = null
    private var nfcReaderActive = false
    private var challengeCompleted = false
    private var exitGuardSuppressed = false
    private var challengeFeedback by mutableStateOf<String?>(null)

    private val cameraPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        exitGuardSuppressed = false
        recreate()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = Unit
        })

        setContent {
            val config by repository.config.collectAsStateWithLifecycle(initialValue = null)
            UpLockTheme(darkAlarmScreen = true) {
                AlarmRingingScreen(
                    config = config,
                    hasCameraPermission = ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.CAMERA
                    ) == PackageManager.PERMISSION_GRANTED,
                    exitGuardReady = AlarmExitGuardPermission.isGranted(this),
                    onRequestCamera = {
                        exitGuardSuppressed = true
                        cameraPermission.launch(Manifest.permission.CAMERA)
                    },
                    onChallengeCompleted = { candidateToken ->
                        completeChallenge(candidateToken)
                    },
                    onNfcListening = { enabled, token ->
                        if (enabled) enableNfcReader(token) else disableNfcReader()
                    },
                    nfcError = challengeFeedback
                )
            }
        }
    }

    override fun onPause() {
        disableNfcReader(clearExpectedToken = false)
        super.onPause()
        requestExitGuardIfNeeded()
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        requestExitGuardIfNeeded()
    }

    private fun requestExitGuardIfNeeded() {
        if (
            AlarmRuntimeState.ringing.value &&
            !challengeCompleted &&
            !exitGuardSuppressed &&
            !isChangingConfigurations
        ) {
            startService(
                Intent(this, AlarmRingingService::class.java)
                .setAction(AlarmRingingService.ACTION_SHOW_EXIT_GUARD)
            )
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean =
        if (isVolumeKey(keyCode)) true else super.onKeyDown(keyCode, event)

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean =
        if (isVolumeKey(keyCode)) true else super.onKeyUp(keyCode, event)

    private fun isVolumeKey(keyCode: Int): Boolean = keyCode in setOf(
        KeyEvent.KEYCODE_VOLUME_DOWN,
        KeyEvent.KEYCODE_VOLUME_UP,
        KeyEvent.KEYCODE_VOLUME_MUTE
    )

    override fun onResume() {
        super.onResume()
        if (AlarmRuntimeState.ringing.value) {
            startService(
                Intent(this, AlarmRingingService::class.java)
                    .setAction(AlarmRingingService.ACTION_HIDE_EXIT_GUARD)
            )
        }
        expectedNfcToken?.let(::enableNfcReader)
    }

    private fun enableNfcReader(expectedToken: String) {
        val adapter = NfcAdapter.getDefaultAdapter(this) ?: return
        expectedNfcToken = expectedToken
        if (nfcReaderActive) return
        nfcReaderActive = adapter.startReaderMode(this) { tag ->
            val token = NfcChallenge.read(tag)
            runOnUiThread { completeChallenge(token) }
        }
    }

    private fun disableNfcReader(clearExpectedToken: Boolean = true) {
        if (nfcReaderActive) {
            NfcAdapter.getDefaultAdapter(this)?.disableReaderMode(this)
            nfcReaderActive = false
        }
        if (clearExpectedToken) expectedNfcToken = null
    }

    private fun completeChallenge(candidateToken: String?) {
        lifecycleScope.launch {
            val expectedToken = repository.config.first().challengeToken
            if (!completionAuthorizer.tryAuthorize(expectedToken, candidateToken)) {
                challengeFeedback = "这不是绑定的停止凭据，请使用指定任务凭据"
                return@launch
            }
            challengeFeedback = null
            challengeCompleted = true
            disableNfcReader()
            startService(
                Intent(this@AlarmRingingActivity, AlarmRingingService::class.java)
                    .setAction(AlarmRingingService.ACTION_DISMISS_COMPLETED)
                    .putExtra(AlarmRingingService.EXTRA_CHALLENGE_TOKEN, candidateToken)
            )
            delay(CHALLENGE_FINISH_DELAY_MS)
            finishAndRemoveTask()
        }
    }

    private companion object {
        const val CHALLENGE_FINISH_DELAY_MS = 900L
    }
}
