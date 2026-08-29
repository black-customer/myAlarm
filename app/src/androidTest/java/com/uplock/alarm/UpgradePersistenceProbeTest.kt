package com.uplock.alarm

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.uplock.alarm.alarm.AlarmScheduler
import com.uplock.alarm.data.AlarmConfig
import com.uplock.alarm.data.AlarmRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

@Retention(AnnotationRetention.RUNTIME)
@Target(AnnotationTarget.CLASS)
annotation class GuardedDeviceProbe

@GuardedDeviceProbe
@RunWith(AndroidJUnit4::class)
class UpgradePersistenceProbeTest {
    private val context: Context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun seedVersionTwoFixture() = runBlocking {
        withRawStore { store ->
            store.edit { preferences ->
                preferences[HOUR] = 6
                preferences[MINUTE] = 17
                preferences[ENABLED] = true
                preferences[DAYS] = "1,4,7"
                preferences[CHALLENGE_TYPE] = "NFC"
                preferences[CHALLENGE_TOKEN] = EXPECTED_TOKEN
                preferences[CHALLENGE_LABEL] = "升级保留探针"
                preferences[CHALLENGE_READY] = true
                preferences[CONFIGURED] = true
            }
            assertEquals(EXPECTED_TOKEN, store.data.first()[CHALLENGE_TOKEN])
        }
    }

    @Test
    fun verifyVersionThreeFixture() = runBlocking {
        val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)

        assertEquals(3L, packageInfo.longVersionCode)
        withRawStore { store ->
            val preferences = store.data.first()
            assertEquals(6, preferences[HOUR])
            assertEquals(17, preferences[MINUTE])
            assertEquals(true, preferences[ENABLED])
            assertEquals("1,4,7", preferences[DAYS])
            assertEquals("NFC", preferences[CHALLENGE_TYPE])
            assertEquals(EXPECTED_TOKEN, preferences[CHALLENGE_TOKEN])
            assertEquals("升级保留探针", preferences[CHALLENGE_LABEL])
            assertEquals(true, preferences[CHALLENGE_READY])
            assertEquals(true, preferences[CONFIGURED])
        }
    }

    @Test
    fun scheduleProcessRestartFixture() = runBlocking {
        AlarmRepository(context).save(
            AlarmConfig(
                challengeToken = PROCESS_RESTART_TOKEN,
                challengeReady = true,
                configured = true
            )
        )
        AlarmScheduler(context).cancelTest()
        assertNotNull(AlarmScheduler(context).scheduleTest(delayMillis = 2_000L))
    }

    private suspend fun withRawStore(
        block: suspend (androidx.datastore.core.DataStore<androidx.datastore.preferences.core.Preferences>) -> Unit
    ) {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val store = PreferenceDataStoreFactory.create(scope = scope) {
            context.preferencesDataStoreFile("alarm_settings")
        }
        try {
            block(store)
        } finally {
            scope.cancel()
        }
    }

    private companion object {
        const val EXPECTED_TOKEN = "uplock:upgrade-probe-token"
        const val PROCESS_RESTART_TOKEN = "uplock:process-restart-probe-token"
        val HOUR = intPreferencesKey("hour")
        val MINUTE = intPreferencesKey("minute")
        val ENABLED = booleanPreferencesKey("enabled")
        val DAYS = stringPreferencesKey("days")
        val CHALLENGE_TYPE = stringPreferencesKey("challenge_type")
        val CHALLENGE_TOKEN = stringPreferencesKey("challenge_token")
        val CHALLENGE_LABEL = stringPreferencesKey("challenge_label")
        val CHALLENGE_READY = booleanPreferencesKey("challenge_ready")
        val CONFIGURED = booleanPreferencesKey("configured")
    }
}
