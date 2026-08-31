package com.uplock.alarm.alarm

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.uplock.alarm.challenge.ChallengeCredential
import com.uplock.alarm.data.AlarmRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AlarmRingingService : Service() {
    private var mediaPlayer: MediaPlayer? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var vibrationActive = false
    private var exitGuardVisible = false
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val repository by lazy { AlarmRepository(applicationContext) }
    private lateinit var exitGuardController: AlarmExitGuardController
    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF) exitGuardController.hide()
        }
    }

    override fun onCreate() {
        super.onCreate()
        AlarmNotificationPolicy.ensureChannel(this)
        exitGuardController = AlarmExitGuardController(this, ::isRinging) { visible ->
            exitGuardVisible = visible
            publishResourceState()
        }
        ContextCompat.registerReceiver(
            this,
            screenOffReceiver,
            IntentFilter(Intent.ACTION_SCREEN_OFF),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_DISMISS_COMPLETED -> verifyDismissal(intent.getStringExtra(EXTRA_CHALLENGE_TOKEN), startId)

            ACTION_SHOW_EXIT_GUARD -> {
                exitGuardController.show()
                if (!isRinging()) stopSelfResult(startId)
            }

            ACTION_HIDE_EXIT_GUARD -> {
                exitGuardController.hide()
                if (!isRinging()) stopSelfResult(startId)
            }

            else -> {
                startForeground(NOTIFICATION_ID, AlarmNotificationFactory.create(this))
                AlarmRuntimeState.markRinging(true)
                acquireWakeLock()
                startSound()
                startVibration()
                publishResourceState()
            }
        }
        return if (isRinging()) START_STICKY else START_NOT_STICKY
    }

    override fun onDestroy() {
        exitGuardController.release()
        runCatching { unregisterReceiver(screenOffReceiver) }
        AlarmRuntimeState.markRinging(false)
        serviceScope.cancel()
        mediaPlayer?.let(::releasePlayer)
        stopVibration()
        wakeLock?.takeIf { it.isHeld }?.release()
        wakeLock = null
        publishResourceState()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (isRinging()) exitGuardController.show()
        super.onTaskRemoved(rootIntent)
    }

    private fun verifyDismissal(candidateToken: String?, startId: Int) {
        serviceScope.launch {
            val expectedToken = runCatching { repository.config.first().challengeToken }.getOrNull()
            if (ChallengeCredential.matches(expectedToken, candidateToken)) {
                exitGuardController.hide()
                AlarmRuntimeState.markRinging(false)
                stopSelfResult(startId)
            } else if (!isRinging()) {
                stopSelfResult(startId)
            }
        }
    }

    private fun isRinging(): Boolean = mediaPlayer != null || wakeLock?.isHeld == true

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        wakeLock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "UpLock:AlarmWakeLock")
            .apply { acquire(WAKE_LOCK_TIMEOUT_MS) }
    }

    private fun startSound() {
        if (mediaPlayer?.isPlaying == true) return
        val candidates = buildList {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)?.let(::add)
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)?.let(::add)
            Settings.System.DEFAULT_ALARM_ALERT_URI?.let(::add)
        }
        startSoundFrom(candidates)
    }

    private fun startSoundFrom(candidates: List<Uri>) {
        val uri = candidates.firstOrNull() ?: return
        val player = MediaPlayer()
        mediaPlayer = player
        player.runCatching {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            isLooping = true
            setOnPreparedListener { prepared ->
                if (prepared === mediaPlayer) prepared.start()
            }
            setOnErrorListener { failed, _, _ ->
                releasePlayer(failed)
                startSoundFrom(candidates.drop(1))
                true
            }
            setDataSource(this@AlarmRingingService, uri)
            prepareAsync()
        }.onFailure {
            releasePlayer(player)
            startSoundFrom(candidates.drop(1))
        }
    }

    private fun releasePlayer(player: MediaPlayer) {
        if (mediaPlayer === player) mediaPlayer = null
        player.runCatching {
            if (isPlaying) stop()
            release()
        }
        publishResourceState()
    }

    @Suppress("DEPRECATION")
    private fun defaultVibrator(): Vibrator =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(VibratorManager::class.java).defaultVibrator
        } else {
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }

    private fun startVibration() {
        defaultVibrator().vibrate(VibrationEffect.createWaveform(longArrayOf(0, 700, 350), 0))
        vibrationActive = true
    }

    private fun stopVibration() {
        defaultVibrator().cancel()
        vibrationActive = false
    }

    private fun publishResourceState() {
        AlarmRuntimeState.markResources(
            AlarmResourceState(
                soundActive = mediaPlayer != null,
                vibrationActive = vibrationActive,
                wakeLockHeld = wakeLock?.isHeld == true,
                exitGuardVisible = exitGuardVisible
            )
        )
    }

    companion object {
        const val ACTION_START = "com.uplock.alarm.action.START"
        const val ACTION_DISMISS_COMPLETED = "com.uplock.alarm.action.DISMISS_COMPLETED"
        const val ACTION_SHOW_EXIT_GUARD = "com.uplock.alarm.action.SHOW_EXIT_GUARD"
        const val ACTION_HIDE_EXIT_GUARD = "com.uplock.alarm.action.HIDE_EXIT_GUARD"
        const val EXTRA_CHALLENGE_TOKEN = "com.uplock.alarm.extra.CHALLENGE_TOKEN"
        private const val NOTIFICATION_ID = AlarmNotificationPolicy.NOTIFICATION_ID
        private const val WAKE_LOCK_TIMEOUT_MS = 60 * 60 * 1_000L
    }
}
