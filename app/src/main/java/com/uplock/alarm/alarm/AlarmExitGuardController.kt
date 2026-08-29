package com.uplock.alarm.alarm

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.ViewCompat
import com.uplock.alarm.AlarmRingingActivity
import com.uplock.alarm.R

internal class AlarmExitGuardController(
    private val context: Context,
    private val isRinging: () -> Boolean,
    private val onVisibilityChanged: (Boolean) -> Unit = {}
) {
    private val windowManager = context.getSystemService(WindowManager::class.java)
    private val keyguardManager = context.getSystemService(KeyguardManager::class.java)
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private val session = AlarmExitGuardSession()
    private var overlayView: View? = null
    private var countdownText: TextView? = null
    private var systemMessage: Toast? = null

    private val showOneSecond = Runnable {
        countdownText?.setText(R.string.exit_guard_countdown_one)
    }
    private val returnToChallenge = Runnable { openChallenge() }

    fun show() {
        check(Looper.myLooper() == Looper.getMainLooper())
        val eligibility = eligibility()
        if (!eligibility.canShow) {
            hide()
            return
        }
        if (!session.begin(eligibility)) return

        val view = createOverlayView()
        val added = runCatching {
            windowManager.addView(view, layoutParams())
        }.isSuccess
        if (!added) {
            session.end()
            return
        }

        overlayView = view
        onVisibilityChanged(true)
        systemMessage = Toast.makeText(
            context,
            R.string.exit_guard_system_message,
            Toast.LENGTH_SHORT
        ).also(Toast::show)
        handler.postDelayed(showOneSecond, ONE_SECOND_MILLIS)
        handler.postDelayed(returnToChallenge, RETURN_DELAY_MILLIS)
    }

    fun hide() {
        check(Looper.myLooper() == Looper.getMainLooper())
        handler.removeCallbacks(showOneSecond)
        handler.removeCallbacks(returnToChallenge)
        systemMessage?.cancel()
        systemMessage = null
        countdownText = null
        overlayView?.let { view ->
            runCatching { windowManager.removeViewImmediate(view) }
        }
        overlayView = null
        session.end()
        onVisibilityChanged(false)
    }

    fun release() = hide()

    private fun openChallenge() {
        if (!eligibility().canShow) {
            hide()
            return
        }
        handler.removeCallbacks(showOneSecond)
        handler.removeCallbacks(returnToChallenge)
        runCatching {
            context.startActivity(challengeIntent(context))
        }.onFailure {
            countdownText?.setText(R.string.exit_guard_return_blocked)
        }
    }

    private fun eligibility() = AlarmExitGuardEligibility(
        ringing = isRinging(),
        keyguardLocked = keyguardManager.isKeyguardLocked,
        overlayPermissionGranted = AlarmExitGuardPermission.isGranted(context),
        systemInterruptionActive = audioManager.mode != AudioManager.MODE_NORMAL
    )

    private fun createOverlayView(): View {
        val density = context.resources.displayMetrics.density
        fun dp(value: Int): Int = (value * density).toInt()

        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(30), dp(34), dp(30), dp(34))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(28).toFloat()
                setColor(Color.rgb(26, 41, 72))
            }
        }

        content.addView(TextView(context).apply {
            setText(R.string.exit_guard_title)
            setTextColor(Color.WHITE)
            textSize = 30f
            gravity = Gravity.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        })
        content.addView(TextView(context).apply {
            setText(R.string.exit_guard_body)
            setTextColor(Color.rgb(207, 218, 236))
            textSize = 18f
            gravity = Gravity.CENTER
            setPadding(0, dp(14), 0, 0)
        })
        content.addView(TextView(context).apply {
            setText(R.string.exit_guard_tap)
            setTextColor(Color.rgb(255, 180, 90))
            textSize = 17f
            gravity = Gravity.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setPadding(0, dp(26), 0, 0)
        })
        content.addView(TextView(context).apply {
            setText(R.string.exit_guard_countdown_two)
            setTextColor(Color.rgb(120, 198, 227))
            textSize = 15f
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, 0)
            countdownText = this
        })

        return FrameLayout(context).apply {
            setBackgroundColor(Color.rgb(14, 25, 48))
            isClickable = true
            isFocusable = true
            contentDescription = context.getString(R.string.exit_guard_accessibility_description)
            ViewCompat.setAccessibilityPaneTitle(this, context.getString(R.string.exit_guard_title))
            setPadding(dp(22), dp(22), dp(22), dp(22))
            addView(
                content,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.CENTER
                )
            )
            setOnClickListener { openChallenge() }
        }
    }

    private fun layoutParams() = WindowManager.LayoutParams(
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
        PixelFormat.TRANSLUCENT
    ).apply {
        gravity = Gravity.FILL
        title = "UpLock alarm exit guard"
    }

    companion object {
        internal fun challengeIntent(context: Context): Intent =
            Intent(context, AlarmRingingActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            }

        private const val ONE_SECOND_MILLIS = 1_000L
        private const val RETURN_DELAY_MILLIS = 2_000L
    }
}
