package com.uplock.alarm

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.uplock.alarm.alarm.AlarmScheduler
import com.uplock.alarm.alarm.AlarmScheduling
import com.uplock.alarm.data.AlarmConfig
import com.uplock.alarm.data.AlarmConfigStore
import com.uplock.alarm.data.AlarmRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: AlarmConfigStore = AlarmRepository(application)
    private val scheduler: AlarmScheduling = AlarmScheduler(application)

    val config = repository.config.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AlarmConfig()
    )

    fun save(config: AlarmConfig) {
        viewModelScope.launch {
            val normalized = config.copy(
                challengeToken = config.challengeToken.ifBlank { AlarmRepository.newChallengeToken() }
            )
            repository.save(normalized)
            if (normalized.enabled) scheduler.schedule(normalized) else scheduler.cancel()
        }
    }

    fun setEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setEnabled(enabled)
            val updated = repository.config.first().copy(enabled = enabled)
            if (enabled) scheduler.schedule(updated) else scheduler.cancel()
        }
    }
}
