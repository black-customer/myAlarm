package com.uplock.alarm.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.uplock.alarm.data.AlarmConfig
import com.uplock.alarm.data.ChallengeType
import com.uplock.alarm.ui.theme.UpLockTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UpLockAppTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val readiness = SystemReadiness(
        exactAlarm = true,
        notifications = true,
        camera = true,
        fullScreen = true,
        nfcAvailable = true,
        nfcEnabled = true
    )

    @Test
    fun configuredAlarmShowsHomeAndOpensEditor() {
        composeRule.setContent {
            UpLockTheme {
                UpLockApp(
                    config = AlarmConfig(
                        enabled = true,
                        configured = true,
                        challengeReady = true,
                        challengeToken = "uplock:test",
                        challengeType = ChallengeType.QR
                    ),
                    readiness = readiness,
                    onSave = {},
                    onToggle = {},
                    onShareQr = {},
                    onWriteNfc = { _, _ -> },
                    onRequestExactAlarm = {},
                    onRequestNotifications = {},
                    onRequestCamera = {},
                    onRequestFullScreen = {},
                    onOpenNfc = {},
                    onTestAlarm = {}
                )
            }
        }

        composeRule.onNodeWithText("停止任务").assertIsDisplayed()
        composeRule.onNodeWithText("修改闹钟").performClick()
        composeRule.onNodeWithText("1 / 3").assertIsDisplayed()
        composeRule.onNodeWithText("你要几点起身？").assertIsDisplayed()
    }

    @Test
    fun unconfiguredAlarmStartsInFirstSetup() {
        composeRule.setContent {
            UpLockTheme {
                UpLockApp(
                    config = AlarmConfig(),
                    readiness = readiness,
                    onSave = {},
                    onToggle = {},
                    onShareQr = {},
                    onWriteNfc = { _, _ -> },
                    onRequestExactAlarm = {},
                    onRequestNotifications = {},
                    onRequestCamera = {},
                    onRequestFullScreen = {},
                    onOpenNfc = {},
                    onTestAlarm = {}
                )
            }
        }

        composeRule.onNodeWithText("第一次设置").assertIsDisplayed()
        composeRule.onNodeWithText("1 / 3").assertIsDisplayed()
    }
}
