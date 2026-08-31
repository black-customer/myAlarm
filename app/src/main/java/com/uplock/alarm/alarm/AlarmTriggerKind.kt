package com.uplock.alarm.alarm

enum class AlarmTriggerKind(
    val requestCode: Int,
    val rescheduleAfterDelivery: Boolean
) {
    SCHEDULED(requestCode = AlarmRequestCodes.SCHEDULED_ALARM, rescheduleAfterDelivery = true),
    TEST(requestCode = AlarmRequestCodes.TEST_ALARM, rescheduleAfterDelivery = false);

    companion object {
        fun fromTestFlag(isTest: Boolean): AlarmTriggerKind = if (isTest) TEST else SCHEDULED
    }
}
