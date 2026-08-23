package com.uplock.alarm.alarm

enum class AlarmTriggerKind(
    val requestCode: Int,
    val rescheduleAfterDelivery: Boolean
) {
    SCHEDULED(requestCode = 7301, rescheduleAfterDelivery = true),
    TEST(requestCode = 7303, rescheduleAfterDelivery = false);

    companion object {
        fun fromTestFlag(isTest: Boolean): AlarmTriggerKind = if (isTest) TEST else SCHEDULED
    }
}
