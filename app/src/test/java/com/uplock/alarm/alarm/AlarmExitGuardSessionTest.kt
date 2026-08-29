package com.uplock.alarm.alarm

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmExitGuardSessionTest {
    @Test
    fun guardStartsOnlyForEligibleRingingSession() {
        val session = AlarmExitGuardSession()

        assertFalse(session.begin(eligibility(ringing = false)))
        assertFalse(session.begin(eligibility(keyguardLocked = true)))
        assertFalse(session.begin(eligibility(overlayPermissionGranted = false)))
        assertFalse(session.begin(eligibility(systemInterruptionActive = true)))
        assertTrue(session.begin(eligibility()))
        assertTrue(session.visible)
    }

    @Test
    fun repeatedLeaveRequestDoesNotCreateAnotherGuardSession() {
        val session = AlarmExitGuardSession()

        assertTrue(session.begin(eligibility()))
        assertFalse(session.begin(eligibility()))
        assertTrue(session.visible)
    }

    @Test
    fun endingSessionIsIdempotentAndAllowsFutureRingingGuard() {
        val session = AlarmExitGuardSession()
        session.begin(eligibility())

        assertTrue(session.end())
        assertFalse(session.end())
        assertFalse(session.visible)
        assertTrue(session.begin(eligibility()))
    }

    private fun eligibility(
        ringing: Boolean = true,
        keyguardLocked: Boolean = false,
        overlayPermissionGranted: Boolean = true,
        systemInterruptionActive: Boolean = false
    ) = AlarmExitGuardEligibility(
        ringing = ringing,
        keyguardLocked = keyguardLocked,
        overlayPermissionGranted = overlayPermissionGranted,
        systemInterruptionActive = systemInterruptionActive
    )
}
