package com.uplock.alarm.alarm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmTriggerKindTest {
    @Test
    fun `scheduled and test alarms cannot replace each other`() {
        assertNotEquals(AlarmTriggerKind.SCHEDULED.requestCode, AlarmTriggerKind.TEST.requestCode)
    }

    @Test
    fun `only scheduled alarm delivery arranges the next occurrence`() {
        assertTrue(AlarmTriggerKind.SCHEDULED.rescheduleAfterDelivery)
        assertFalse(AlarmTriggerKind.TEST.rescheduleAfterDelivery)
        assertEquals(AlarmTriggerKind.TEST, AlarmTriggerKind.fromTestFlag(isTest = true))
    }
}
