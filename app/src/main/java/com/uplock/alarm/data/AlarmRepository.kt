package com.uplock.alarm.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.alarmDataStore by preferencesDataStore(name = "alarm_settings")

class AlarmRepository(private val context: Context) {
    private object Keys {
        val hour = intPreferencesKey("hour")
        val minute = intPreferencesKey("minute")
        val enabled = booleanPreferencesKey("enabled")
        val days = stringPreferencesKey("days")
        val challengeType = stringPreferencesKey("challenge_type")
        val challengeToken = stringPreferencesKey("challenge_token")
        val challengeLabel = stringPreferencesKey("challenge_label")
        val challengeReady = booleanPreferencesKey("challenge_ready")
        val configured = booleanPreferencesKey("configured")
    }

    val config: Flow<AlarmConfig> = context.alarmDataStore.data.map { prefs ->
        AlarmConfig(
            hour = prefs[Keys.hour] ?: 7,
            minute = prefs[Keys.minute] ?: 30,
            enabled = prefs[Keys.enabled] ?: false,
            days = prefs[Keys.days]
                ?.split(',')
                ?.mapNotNull(String::toIntOrNull)
                ?.filter { it in 1..7 }
                ?.toSet()
                ?.takeIf { it.isNotEmpty() }
                ?: AlarmConfig().days,
            challengeType = runCatching {
                ChallengeType.valueOf(prefs[Keys.challengeType] ?: ChallengeType.QR.name)
            }.getOrDefault(ChallengeType.QR),
            challengeToken = prefs[Keys.challengeToken] ?: "",
            challengeLabel = prefs[Keys.challengeLabel] ?: "洗手台",
            challengeReady = prefs[Keys.challengeReady] ?: false,
            configured = prefs[Keys.configured] ?: false
        )
    }

    suspend fun save(config: AlarmConfig) {
        val token = config.challengeToken.ifBlank { newChallengeToken() }
        context.alarmDataStore.edit { prefs ->
            prefs[Keys.hour] = config.hour
            prefs[Keys.minute] = config.minute
            prefs[Keys.enabled] = config.enabled
            prefs[Keys.days] = config.days.sorted().joinToString(",")
            prefs[Keys.challengeType] = config.challengeType.name
            prefs[Keys.challengeToken] = token
            prefs[Keys.challengeLabel] = config.challengeLabel
            prefs[Keys.challengeReady] = config.challengeReady
            prefs[Keys.configured] = config.configured
        }
    }

    suspend fun setEnabled(enabled: Boolean) {
        context.alarmDataStore.edit { it[Keys.enabled] = enabled }
    }

    companion object {
        fun newChallengeToken(): String = "uplock:${UUID.randomUUID()}"
    }
}
