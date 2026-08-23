package com.uplock.alarm.alarm

import com.uplock.alarm.data.AlarmConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.ZoneId
import java.time.ZonedDateTime

class AlarmTimeCalculatorTest {
    private val zone = ZoneId.of("Asia/Shanghai")

    @Test
    fun `same day alarm is returned when still ahead`() {
        val monday = ZonedDateTime.of(2026, 8, 24, 6, 0, 0, 0, zone)
        val config = AlarmConfig(hour = 7, minute = 30, enabled = true, days = setOf(1))
        assertEquals(monday.withHour(7).withMinute(30), AlarmTimeCalculator.nextTrigger(config, monday))
    }

    @Test
    fun `passed alarm rolls to next selected day`() {
        val monday = ZonedDateTime.of(2026, 8, 24, 8, 0, 0, 0, zone)
        val config = AlarmConfig(
            hour = 7,
            minute = 30,
            enabled = true,
            days = setOf(DayOfWeek.MONDAY.value, DayOfWeek.WEDNESDAY.value)
        )
        assertEquals(
            ZonedDateTime.of(2026, 8, 26, 7, 30, 0, 0, zone),
            AlarmTimeCalculator.nextTrigger(config, monday)
        )
    }

    @Test
    fun `disabled alarm has no trigger`() {
        assertNull(AlarmTimeCalculator.nextTrigger(AlarmConfig(enabled = false)))
    }

    @Test
    fun `alarm at the exact current minute rolls to the next selected week`() {
        val monday = ZonedDateTime.of(2026, 8, 24, 7, 30, 0, 0, zone)
        val config = AlarmConfig(hour = 7, minute = 30, enabled = true, days = setOf(1))

        assertEquals(monday.plusWeeks(1), AlarmTimeCalculator.nextTrigger(config, monday))
    }

    @Test
    fun `enabled alarm without selected days has no trigger`() {
        val config = AlarmConfig(enabled = true, days = emptySet())

        assertNull(AlarmTimeCalculator.nextTrigger(config))
    }

    @Test
    fun `next trigger preserves the current time zone`() {
        val monday = ZonedDateTime.of(2026, 8, 24, 6, 0, 0, 0, zone)
        val config = AlarmConfig(hour = 7, minute = 30, enabled = true, days = setOf(1))

        assertEquals(zone, AlarmTimeCalculator.nextTrigger(config, monday)?.zone)
    }
}
