package com.uplock.alarm.alarm

// 请求码数值是持久化契约，发布后不得更改，否则升级后已排定的 PendingIntent 无法匹配或取消。
internal object AlarmRequestCodes {
    const val NOTIFICATION_ID = 7300
    const val SCHEDULED_ALARM = 7301
    const val OPEN_CHALLENGE = 7302
    const val TEST_ALARM = 7303
    const val SHOW_ALARM_ACTIVITY = 7304
}
