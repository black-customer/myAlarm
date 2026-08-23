package com.uplock.alarm.alarm

import com.uplock.alarm.data.AlarmConfig
import java.time.ZonedDateTime

object AlarmTimeCalculator {
    fun nextTrigger(config: AlarmConfig, now: ZonedDateTime = ZonedDateTime.now()): ZonedDateTime? {
        if (!config.enabled || config.days.isEmpty()) return null

        for (offset in 0..7) {
            val date = now.toLocalDate().plusDays(offset.toLong())
            if (date.dayOfWeek.value !in config.days) continue
            val candidate = date.atTime(config.hour, config.minute).atZone(now.zone)
            if (candidate.isAfter(now)) return candidate
        }
        return null
    }
}
