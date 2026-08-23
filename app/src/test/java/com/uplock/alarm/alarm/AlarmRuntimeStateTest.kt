package com.uplock.alarm.alarm

import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmRuntimeStateTest {
    @After
    fun resetState() {
        AlarmRuntimeState.markRinging(false)
    }

    @Test
    fun `service lifecycle can expose ringing state to visible app`() {
        AlarmRuntimeState.markRinging(true)
        assertTrue(AlarmRuntimeState.ringing.value)

        AlarmRuntimeState.markRinging(false)
        assertFalse(AlarmRuntimeState.ringing.value)
    }
}
