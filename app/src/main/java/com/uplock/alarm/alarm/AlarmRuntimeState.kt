package com.uplock.alarm.alarm

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object AlarmRuntimeState {
    private val mutableRinging = MutableStateFlow(false)
    private val mutableResources = MutableStateFlow(AlarmResourceState())

    val ringing: StateFlow<Boolean> = mutableRinging.asStateFlow()
    internal val resources: StateFlow<AlarmResourceState> = mutableResources.asStateFlow()

    internal fun markRinging(ringing: Boolean) {
        mutableRinging.value = ringing
    }

    internal fun markResources(resources: AlarmResourceState) {
        mutableResources.value = resources
    }
}

internal data class AlarmResourceState(
    val soundActive: Boolean = false,
    val vibrationActive: Boolean = false,
    val wakeLockHeld: Boolean = false,
    val exitGuardVisible: Boolean = false
) {
    val allReleased: Boolean
        get() = !soundActive && !vibrationActive && !wakeLockHeld && !exitGuardVisible
}
