package com.uplock.alarm.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.uplock.alarm.data.AlarmConfig
import com.uplock.alarm.data.ChallengeType
import com.uplock.alarm.ui.theme.UpLockTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AlarmRingingScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun nfcTaskRendersInstructionsAndEnablesReader() {
        val token = "uplock:nfc-test"
        var listeningToken: String? = null

        composeRule.setContent {
            UpLockTheme(darkAlarmScreen = true) {
                AlarmRingingScreen(
                    config = AlarmConfig(
                        configured = true,
                        challengeReady = true,
                        challengeType = ChallengeType.NFC,
                        challengeToken = token
                    ),
                    hasCameraPermission = false,
                    exitGuardReady = true,
                    onRequestCamera = {},
                    onChallengeCompleted = {},
                    onNfcListening = { enabled, candidate ->
                        if (enabled) listeningToken = candidate
                    }
                )
            }
        }

        composeRule.onNodeWithText("把手机贴近绑定的 NFC 标签").assertIsDisplayed()
        composeRule.onNodeWithText(
            "返回、音量或离开应用都不会停止；系统会带你回到任务页"
        ).assertIsDisplayed()
        composeRule.runOnIdle { assertEquals(token, listeningToken) }
    }

    @Test
    fun missingExitGuardPermissionShowsNotificationFallbackHonestly() {
        composeRule.setContent {
            UpLockTheme(darkAlarmScreen = true) {
                AlarmRingingScreen(
                    config = AlarmConfig(
                        configured = true,
                        challengeReady = true,
                        challengeType = ChallengeType.NFC,
                        challengeToken = "uplock:nfc-test"
                    ),
                    hasCameraPermission = false,
                    exitGuardReady = false,
                    onRequestCamera = {},
                    onChallengeCompleted = {},
                    onNfcListening = { _, _ -> }
                )
            }
        }

        composeRule.onNodeWithText(
            "返回和音量不会停止；离开后请从持续通知返回"
        ).assertIsDisplayed()
    }
}
