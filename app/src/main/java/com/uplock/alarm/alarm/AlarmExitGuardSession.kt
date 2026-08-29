package com.uplock.alarm.alarm

internal data class AlarmExitGuardEligibility(
    val ringing: Boolean,
    val keyguardLocked: Boolean,
    val overlayPermissionGranted: Boolean,
    val systemInterruptionActive: Boolean = false
) {
    val canShow: Boolean
        get() = ringing && !keyguardLocked && overlayPermissionGranted &&
            !systemInterruptionActive
}

internal class AlarmExitGuardSession {
    var visible: Boolean = false
        private set

    fun begin(eligibility: AlarmExitGuardEligibility): Boolean {
        if (!eligibility.canShow || visible) return false
        visible = true
        return true
    }

    fun end(): Boolean {
        val wasVisible = visible
        visible = false
        return wasVisible
    }
}
