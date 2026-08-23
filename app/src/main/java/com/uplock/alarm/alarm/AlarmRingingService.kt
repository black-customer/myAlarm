package com.uplock.alarm.alarm

import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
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
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val repository by lazy { AlarmRepository(applicationContext) }

    override fun onCreate() {
        super.onCreate()
        AlarmNotificationPolicy.ensureChannel(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_DISMISS_COMPLETED) {
            verifyDismissal(intent.getStringExtra(EXTRA_CHALLENGE_TOKEN), startId)
            return if (isRinging()) START_STICKY else START_NOT_STICKY
        }

        startForeground(NOTIFICATION_ID, AlarmNotificationFactory.create(this))
        AlarmRuntimeState.markRinging(true)
        acquireWakeLock()
        startSound()
        startVibration()
        return START_STICKY
    }

    override fun onDestroy() {
        AlarmRuntimeState.markRinging(false)
        serviceScope.cancel()
        mediaPlayer?.runCatching {
            if (isPlaying) stop()
            release()
        }
        mediaPlayer = null
        stopVibration()
        wakeLock?.takeIf { it.isHeld }?.release()
        wakeLock = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun verifyDismissal(candidateToken: String?, startId: Int) {
        serviceScope.launch {
            val expectedToken = runCatching { repository.config.first().challengeToken }.getOrNull()
            if (ChallengeCredential.matches(expectedToken, candidateToken)) {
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
            .apply { acquire(60 * 60 * 1_000L) }
    }

    private fun startSound() {
        if (mediaPlayer?.isPlaying == true) return
        val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: Settings.System.DEFAULT_ALARM_ALERT_URI
        mediaPlayer = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            setDataSource(this@AlarmRingingService, alarmUri)
            isLooping = true
            prepare()
            start()
        }
    }

    @Suppress("DEPRECATION")
    private fun startVibration() {
        val effect = VibrationEffect.createWaveform(longArrayOf(0, 700, 350), 0)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(VibratorManager::class.java).defaultVibrator.vibrate(effect)
        } else {
            (getSystemService(Context.VIBRATOR_SERVICE) as Vibrator).vibrate(effect)
        }
    }

    @Suppress("DEPRECATION")
    private fun stopVibration() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(VibratorManager::class.java).defaultVibrator.cancel()
        } else {
            (getSystemService(Context.VIBRATOR_SERVICE) as Vibrator).cancel()
        }
    }

    companion object {
        const val ACTION_START = "com.uplock.alarm.action.START"
        const val ACTION_DISMISS_COMPLETED = "com.uplock.alarm.action.DISMISS_COMPLETED"
        const val EXTRA_CHALLENGE_TOKEN = "com.uplock.alarm.extra.CHALLENGE_TOKEN"
        private const val NOTIFICATION_ID = AlarmNotificationPolicy.NOTIFICATION_ID
    }
}
