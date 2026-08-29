package com.uplock.alarm.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.alarmDataStore by preferencesDataStore(name = "alarm_settings")

internal class AlarmRepository(
    private val dataStore: DataStore<Preferences>,
    private val tokenFactory: () -> String = ::newChallengeToken
) : AlarmConfigStore {
    constructor(context: Context) : this(context.alarmDataStore)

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

    override val config: Flow<AlarmConfig> = dataStore.data.map { prefs ->
        val defaults = AlarmConfig()
        AlarmConfig(
            hour = prefs.safeValue(Keys.hour)?.takeIf { it in 0..23 } ?: defaults.hour,
            minute = prefs.safeValue(Keys.minute)?.takeIf { it in 0..59 } ?: defaults.minute,
            enabled = prefs.safeValue(Keys.enabled) ?: false,
            days = prefs.safeValue(Keys.days)
                ?.split(',')
                ?.mapNotNull(String::toIntOrNull)
                ?.filter { it in 1..7 }
                ?.toSet()
                ?.takeIf { it.isNotEmpty() }
                ?: defaults.days,
            challengeType = runCatching {
                ChallengeType.valueOf(
                    prefs.safeValue(Keys.challengeType) ?: defaults.challengeType.name
                )
            }.getOrDefault(ChallengeType.QR),
            challengeToken = prefs.safeValue(Keys.challengeToken) ?: "",
            challengeLabel = prefs.safeValue(Keys.challengeLabel)
                ?.takeIf(String::isNotBlank)
                ?: defaults.challengeLabel,
            challengeReady = prefs.safeValue(Keys.challengeReady) ?: false,
            configured = prefs.safeValue(Keys.configured) ?: false
        )
    }

    override suspend fun save(config: AlarmConfig) {
        val token = config.challengeToken.ifBlank(tokenFactory)
        dataStore.edit { prefs ->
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

    override suspend fun setEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.enabled] = enabled }
    }

    companion object {
        fun newChallengeToken(): String = "uplock:${UUID.randomUUID()}"
    }
}

private inline fun <reified T> Preferences.safeValue(key: Preferences.Key<T>): T? =
    asMap()[key] as? T
