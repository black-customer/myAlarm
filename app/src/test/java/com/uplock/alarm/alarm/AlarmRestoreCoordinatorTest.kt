package com.uplock.alarm.alarm

import com.uplock.alarm.data.AlarmConfig
import com.uplock.alarm.data.AlarmConfigStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class AlarmRestoreCoordinatorTest {
    @Test
    fun `scheduled delivery arranges next enabled occurrence but test delivery does not`() = runBlocking {
        val config = AlarmConfig(enabled = true)
        val scheduling = FakeScheduling()
        val coordinator = AlarmRestoreCoordinator(FakeConfigStore(config), scheduling)

        coordinator.onAlarmDelivered(AlarmTriggerKind.TEST)
        assertEquals(emptyList<AlarmConfig>(), scheduling.scheduled)

        coordinator.onAlarmDelivered(AlarmTriggerKind.SCHEDULED)
        assertEquals(listOf(config), scheduling.scheduled)
    }

    @Test
    fun `disabled alarm is never restored or rescheduled after delivery`() = runBlocking {
        val scheduling = FakeScheduling()
        val coordinator = AlarmRestoreCoordinator(
            FakeConfigStore(AlarmConfig(enabled = false)),
            scheduling
        )

        coordinator.onAlarmDelivered(AlarmTriggerKind.SCHEDULED)
        for (action in AlarmRestoreCoordinator.RESTORE_ACTIONS) {
            coordinator.onSystemRestore(action)
        }

        assertEquals(emptyList<AlarmConfig>(), scheduling.scheduled)
    }

    @Test
    fun `every supported system action restores exactly once and unknown action is ignored`() = runBlocking {
        val config = AlarmConfig(enabled = true)
        val scheduling = FakeScheduling()
        val coordinator = AlarmRestoreCoordinator(FakeConfigStore(config), scheduling)

        for (action in AlarmRestoreCoordinator.RESTORE_ACTIONS) {
            coordinator.onSystemRestore(action)
        }
        coordinator.onSystemRestore(null)
        coordinator.onSystemRestore("com.uplock.alarm.UNKNOWN")

        assertEquals(
            List(AlarmRestoreCoordinator.RESTORE_ACTIONS.size) { config },
            scheduling.scheduled
        )
    }

    private class FakeConfigStore(initial: AlarmConfig) : AlarmConfigStore {
        private val state = MutableStateFlow(initial)
        override val config: Flow<AlarmConfig> = state

        override suspend fun save(config: AlarmConfig) {
            state.value = config
        }

        override suspend fun setEnabled(enabled: Boolean) {
            state.value = state.value.copy(enabled = enabled)
        }
    }

    private class FakeScheduling : AlarmScheduling {
        val scheduled = mutableListOf<AlarmConfig>()

        override fun canScheduleExact(): Boolean = true

        override fun schedule(config: AlarmConfig): Boolean {
            scheduled += config
            return true
        }

        override fun scheduleTest(delayMillis: Long): Long = delayMillis

        override fun cancel() = Unit

        override fun cancelTest() = Unit
    }
}
