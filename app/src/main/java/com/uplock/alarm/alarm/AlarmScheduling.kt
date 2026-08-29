package com.uplock.alarm.alarm

import com.uplock.alarm.data.AlarmConfig

internal interface AlarmScheduling {
    fun canScheduleExact(): Boolean

    fun schedule(config: AlarmConfig): Boolean

    fun scheduleTest(delayMillis: Long = DEFAULT_TEST_DELAY_MILLIS): Long?

    fun cancel()

    fun cancelTest()

    companion object {
        const val DEFAULT_TEST_DELAY_MILLIS = 60_000L
    }
}
