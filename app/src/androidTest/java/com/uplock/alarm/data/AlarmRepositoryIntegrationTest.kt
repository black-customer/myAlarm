package com.uplock.alarm.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class AlarmRepositoryIntegrationTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val stores = mutableListOf<TestStore>()

    @After
    fun cleanup() = runBlocking {
        stores.forEach { it.close() }
        stores.map(TestStore::file).distinct().forEach(File::delete)
    }

    @Test
    fun savedConfigurationSurvivesRepositoryAndDataStoreRecreation() = runBlocking {
        val file = isolatedStoreFile()
        val saved = AlarmConfig(
            hour = 6,
            minute = 42,
            enabled = true,
            days = setOf(1, 3, 7),
            challengeType = ChallengeType.NFC,
            challengeToken = "uplock:persisted-token",
            challengeLabel = "厨房",
            challengeReady = true,
            configured = true
        )
        val firstStore = createStore(file)
        AlarmRepository(firstStore.dataStore).save(saved)
        firstStore.close()

        val recreatedStore = createStore(file)
        val recreated = AlarmRepository(recreatedStore.dataStore).config.first()

        assertEquals(saved, recreated)
    }

    @Test
    fun malformedLegacyFieldsFallBackWithoutResettingCredentialOrEnablingAlarm() = runBlocking {
        val store = createStore(isolatedStoreFile())
        store.dataStore.edit { preferences ->
            preferences[intPreferencesKey("hour")] = 99
            preferences[intPreferencesKey("minute")] = -1
            preferences[stringPreferencesKey("enabled")] = "corrupt"
            preferences[stringPreferencesKey("days")] = "2,9,not-a-day"
            preferences[stringPreferencesKey("challenge_type")] = "UNKNOWN_TYPE"
            preferences[stringPreferencesKey("challenge_token")] = "uplock:legacy-token"
            preferences[stringPreferencesKey("challenge_label")] = ""
            preferences[stringPreferencesKey("challenge_ready")] = "corrupt"
            preferences[booleanPreferencesKey("configured")] = true
        }

        val restored = AlarmRepository(store.dataStore).config.first()

        assertEquals(7, restored.hour)
        assertEquals(30, restored.minute)
        assertEquals(setOf(2), restored.days)
        assertEquals(ChallengeType.QR, restored.challengeType)
        assertEquals("uplock:legacy-token", restored.challengeToken)
        assertEquals("洗手台", restored.challengeLabel)
        assertFalse(restored.challengeReady)
        assertFalse(restored.enabled)
    }

    @Test
    fun setEnabledChangesOnlyEnabledFlag() = runBlocking {
        val store = createStore(isolatedStoreFile())
        val repository = AlarmRepository(store.dataStore)
        val configured = AlarmConfig(
            hour = 5,
            minute = 55,
            enabled = true,
            days = setOf(4, 5),
            challengeType = ChallengeType.QR,
            challengeToken = "uplock:unchanged-token",
            challengeLabel = "洗手台",
            challengeReady = true,
            configured = true
        )
        repository.save(configured)

        repository.setEnabled(false)

        assertEquals(configured.copy(enabled = false), repository.config.first())
    }

    @Test
    fun blankCredentialUsesInjectedTokenFactoryExactlyOnce() = runBlocking {
        val store = createStore(isolatedStoreFile())
        var tokenRequests = 0
        val repository = AlarmRepository(store.dataStore) {
            tokenRequests++
            "uplock:generated-token"
        }

        repository.save(AlarmConfig(challengeToken = ""))

        assertEquals("uplock:generated-token", repository.config.first().challengeToken)
        assertEquals(1, tokenRequests)
    }

    private fun isolatedStoreFile(): File = context.preferencesDataStoreFile(
        "alarm-repository-test-${UUID.randomUUID()}"
    )

    private fun createStore(file: File): TestStore {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val dataStore = PreferenceDataStoreFactory.create(scope = scope) { file }
        return TestStore(file, dataStore, scope).also(stores::add)
    }

    private data class TestStore(
        val file: File,
        val dataStore: DataStore<Preferences>,
        val scope: CoroutineScope
    ) {
        suspend fun close() {
            scope.cancel()
            scope.coroutineContext[Job]?.join()
        }
    }
}
