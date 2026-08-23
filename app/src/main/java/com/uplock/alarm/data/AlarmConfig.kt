package com.uplock.alarm.data

import java.time.DayOfWeek

enum class ChallengeType { QR, NFC }

data class AlarmConfig(
    val hour: Int = 7,
    val minute: Int = 30,
    val enabled: Boolean = false,
    val days: Set<Int> = setOf(
        DayOfWeek.MONDAY.value,
        DayOfWeek.TUESDAY.value,
        DayOfWeek.WEDNESDAY.value,
        DayOfWeek.THURSDAY.value,
        DayOfWeek.FRIDAY.value
    ),
    val challengeType: ChallengeType = ChallengeType.QR,
    val challengeToken: String = "",
    val challengeLabel: String = "洗手台",
    val challengeReady: Boolean = false,
    val configured: Boolean = false
)
