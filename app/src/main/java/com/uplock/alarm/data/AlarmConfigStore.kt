package com.uplock.alarm.data

import kotlinx.coroutines.flow.Flow

internal interface AlarmConfigStore {
    val config: Flow<AlarmConfig>

    suspend fun save(config: AlarmConfig)

    suspend fun setEnabled(enabled: Boolean)
}
