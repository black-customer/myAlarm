package com.uplock.alarm.alarm

import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmRuntimeStateTest {
    @After
    fun resetState() {
        AlarmRuntimeState.markRinging(false)
        AlarmRuntimeState.markResources(AlarmResourceState())
    }

    @Test
    fun `service lifecycle can expose ringing state to visible app`() {
        AlarmRuntimeState.markRinging(true)
        assertTrue(AlarmRuntimeState.ringing.value)

        AlarmRuntimeState.markRinging(false)
        assertFalse(AlarmRuntimeState.ringing.value)
    }

    @Test
    fun `resource snapshot reports complete lifecycle cleanup`() {
        AlarmRuntimeState.markResources(
            AlarmResourceState(
                soundActive = true,
                vibrationActive = true,
                wakeLockHeld = true,
                exitGuardVisible = true
            )
        )
        assertFalse(AlarmRuntimeState.resources.value.allReleased)

        AlarmRuntimeState.markResources(AlarmResourceState())
        assertTrue(AlarmRuntimeState.resources.value.allReleased)
    }
}
