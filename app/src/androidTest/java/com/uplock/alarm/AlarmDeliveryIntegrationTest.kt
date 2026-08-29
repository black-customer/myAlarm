package com.uplock.alarm

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import com.uplock.alarm.alarm.AlarmNotificationPolicy
import com.uplock.alarm.alarm.AlarmNotificationFactory
import com.uplock.alarm.alarm.AlarmRingingService
import com.uplock.alarm.alarm.AlarmRuntimeState
import com.uplock.alarm.alarm.AlarmScheduler
import com.uplock.alarm.alarm.AlarmTriggerKind
import com.uplock.alarm.data.AlarmConfig
import com.uplock.alarm.data.AlarmRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AlarmDeliveryIntegrationTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @After
    fun cleanup() {
        context.stopService(android.content.Intent(context, AlarmRingingService::class.java))
        waitUntil(timeoutMillis = 5_000) {
            !AlarmRuntimeState.ringing.value && AlarmRuntimeState.resources.value.allReleased
        }
        AlarmRuntimeState.markRinging(false)
        AlarmRuntimeState.markResources(com.uplock.alarm.alarm.AlarmResourceState())
        AlarmScheduler(context).cancelTest()
        runBlocking { AlarmRepository(context).save(AlarmConfig()) }
        finishRingingActivities()
    }

    @Test
    fun scheduledAndTestOperationsUseDifferentBroadcastPendingIntents() {
        val scheduler = AlarmScheduler(context)
        val scheduled = scheduler.alarmPendingIntent(AlarmTriggerKind.SCHEDULED)
        val test = scheduler.alarmPendingIntent(AlarmTriggerKind.TEST)

        assertNotEquals(scheduled, test)
        assertTrue(scheduled.isBroadcast)
        assertTrue(test.isBroadcast)
    }

    @Test
    fun alarmNotificationChannelAndEntryPointsStayHighPriorityAndNonDismissive() {
        AlarmNotificationPolicy.ensureChannel(context)
        val manager = context.getSystemService(NotificationManager::class.java)
        val channel = manager.getNotificationChannel(AlarmNotificationPolicy.CHANNEL_ID)

        assertNotNull(channel)
        assertTrue(channel.importance >= NotificationManager.IMPORTANCE_HIGH)

        val notification = AlarmNotificationFactory.create(context)
        assertEquals(Notification.CATEGORY_ALARM, notification.category)
        assertTrue(notification.flags and Notification.FLAG_ONGOING_EVENT != 0)
        assertNotNull(notification.contentIntent)
        assertTrue(notification.contentIntent.isActivity)
        assertNotNull(notification.fullScreenIntent)
        assertTrue(notification.fullScreenIntent.isActivity)
        assertEquals(1, notification.actions.size)
        assertTrue(notification.actions.single().actionIntent.isActivity)
    }

    @Test
    fun alarmManagerTestDeliveryStartsRingingServiceAndNotification() {
        grantAlarmTestAccess()
        val scheduler = AlarmScheduler(context)
        scheduler.cancelTest()
        AlarmRuntimeState.markRinging(false)

        val triggerAtMillis = scheduler.scheduleTest(delayMillis = 3_000)

        assertNotNull(triggerAtMillis)
        val manager = context.getSystemService(NotificationManager::class.java)
        waitUntil(timeoutMillis = 10_000) {
            AlarmRuntimeState.ringing.value && manager.activeNotifications.any {
                it.id == AlarmNotificationPolicy.NOTIFICATION_ID
            }
        }
        assertTrue(AlarmRuntimeState.ringing.value)
        assertTrue(
            manager.activeNotifications.any {
                it.id == AlarmNotificationPolicy.NOTIFICATION_ID
            }
        )
    }

    @Test
    fun launchingAppWhileRingingRedirectsToChallengeActivity() {
        startRingingWithPersistedToken("uplock:recreation-credential")

        ActivityScenario.launch(MainActivity::class.java).use {
            waitUntil(timeoutMillis = 5_000) {
                resumedActivities().any { activity -> activity is AlarmRingingActivity }
            }
            assertTrue(resumedActivities().any { activity -> activity is AlarmRingingActivity })
            assertFalse(resumedActivities().any { activity -> activity is MainActivity })
        }

        finishRingingActivities()

        ActivityScenario.launch(MainActivity::class.java).use {
            waitUntil(timeoutMillis = 5_000) {
                resumedActivities().any { activity -> activity is AlarmRingingActivity }
            }
            assertTrue(resumedActivities().any { activity -> activity is AlarmRingingActivity })
            assertFalse(resumedActivities().any { activity -> activity is MainActivity })
        }
    }

    @Test
    fun blankAndWrongCredentialCannotStopRingingService() {
        val expectedToken = "uplock:service-credential"
        startRingingWithPersistedToken(expectedToken)

        sendDismissCandidate("")
        assertRingingContinues()

        sendDismissCandidate("uplock:wrong-credential")
        assertRingingContinues()
    }

    @Test
    fun exactPersistedCredentialStopsServiceOnceAndClearsNotification() {
        val expectedToken = "uplock:service-credential"
        startRingingWithPersistedToken(expectedToken)
        grantExitGuardAccess()
        context.startService(
            Intent(context, AlarmRingingService::class.java)
                .setAction(AlarmRingingService.ACTION_SHOW_EXIT_GUARD)
        )
        waitUntil(timeoutMillis = 5_000) {
            AlarmRuntimeState.resources.value.exitGuardVisible
        }
        assertTrue(AlarmRuntimeState.resources.value.exitGuardVisible)

        sendDismissCandidate(expectedToken)

        val manager = context.getSystemService(NotificationManager::class.java)
        waitUntil(timeoutMillis = 5_000) {
            !AlarmRuntimeState.ringing.value &&
                AlarmRuntimeState.resources.value.allReleased &&
                manager.activeNotifications.none { it.id == AlarmNotificationPolicy.NOTIFICATION_ID }
        }
        assertFalse(AlarmRuntimeState.ringing.value)
        assertFalse(
            manager.activeNotifications.any { it.id == AlarmNotificationPolicy.NOTIFICATION_ID }
        )
        assertTrue(AlarmRuntimeState.resources.value.allReleased)

        sendDismissCandidate(expectedToken)
        Thread.sleep(300)
        assertFalse(AlarmRuntimeState.ringing.value)
        assertFalse(
            manager.activeNotifications.any { it.id == AlarmNotificationPolicy.NOTIFICATION_ID }
        )
    }

    private fun startRingingWithPersistedToken(token: String) {
        grantAlarmTestAccess()
        runBlocking {
            AlarmRepository(context).save(
                AlarmConfig(
                    challengeToken = token,
                    challengeReady = true,
                    configured = true
                )
            )
        }
        ContextCompat.startForegroundService(
            context,
            Intent(context, AlarmRingingService::class.java)
                .setAction(AlarmRingingService.ACTION_START)
        )
        val manager = context.getSystemService(NotificationManager::class.java)
        waitUntil(timeoutMillis = 5_000) {
            AlarmRuntimeState.ringing.value &&
                AlarmRuntimeState.resources.value.soundActive &&
                AlarmRuntimeState.resources.value.vibrationActive &&
                AlarmRuntimeState.resources.value.wakeLockHeld &&
                manager.activeNotifications.any { it.id == AlarmNotificationPolicy.NOTIFICATION_ID }
        }
        assertTrue(AlarmRuntimeState.ringing.value)
        assertTrue(AlarmRuntimeState.resources.value.soundActive)
        assertTrue(AlarmRuntimeState.resources.value.vibrationActive)
        assertTrue(AlarmRuntimeState.resources.value.wakeLockHeld)
    }

    private fun sendDismissCandidate(candidate: String) {
        context.startService(
            Intent(context, AlarmRingingService::class.java)
                .setAction(AlarmRingingService.ACTION_DISMISS_COMPLETED)
                .putExtra(AlarmRingingService.EXTRA_CHALLENGE_TOKEN, candidate)
        )
    }

    private fun assertRingingContinues() {
        Thread.sleep(300)
        val manager = context.getSystemService(NotificationManager::class.java)
        assertTrue(AlarmRuntimeState.ringing.value)
        assertTrue(AlarmRuntimeState.resources.value.soundActive)
        assertTrue(AlarmRuntimeState.resources.value.vibrationActive)
        assertTrue(AlarmRuntimeState.resources.value.wakeLockHeld)
        assertTrue(
            manager.activeNotifications.any { it.id == AlarmNotificationPolicy.NOTIFICATION_ID }
        )
    }

    private fun resumedActivities(): Collection<android.app.Activity> {
        var activities: Collection<android.app.Activity> = emptyList()
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            activities = ActivityLifecycleMonitorRegistry.getInstance()
                .getActivitiesInStage(Stage.RESUMED)
        }
        return activities
    }

    private fun finishRingingActivities() {
        var activities: List<AlarmRingingActivity> = emptyList()
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            activities = ActivityLifecycleMonitorRegistry.getInstance()
                .getActivitiesInStage(Stage.RESUMED)
                .filterIsInstance<AlarmRingingActivity>()
            activities.forEach { it.finishAndRemoveTask() }
        }
        InstrumentationRegistry.getInstrumentation().waitForIdleSync()
        waitUntil(timeoutMillis = 5_000) { activities.all { it.isDestroyed } }
    }

    private fun grantAlarmTestAccess() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            instrumentation.uiAutomation.executeShellCommand(
                "appops set ${context.packageName} SCHEDULE_EXACT_ALARM allow"
            ).close()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            instrumentation.uiAutomation.executeShellCommand(
                "pm grant ${context.packageName} android.permission.POST_NOTIFICATIONS"
            ).close()
        }
        Thread.sleep(200)
    }

    private fun grantExitGuardAccess() {
        InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(
            "appops set ${context.packageName} SYSTEM_ALERT_WINDOW allow"
        ).close()
        Thread.sleep(200)
    }

    private fun waitUntil(timeoutMillis: Long, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMillis
        while (System.currentTimeMillis() < deadline && !condition()) {
            Thread.sleep(50)
        }
    }
}
