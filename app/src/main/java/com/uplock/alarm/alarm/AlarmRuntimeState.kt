package com.uplock.alarm.alarm

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object AlarmRuntimeState {
    private val mutableRinging = MutableStateFlow(false)

    val ringing: StateFlow<Boolean> = mutableRinging.asStateFlow()

    internal fun markRinging(ringing: Boolean) {
        mutableRinging.value = ringing
    }
}
