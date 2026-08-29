package com.uplock.alarm.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.uplock.alarm.data.AlarmConfig
import com.uplock.alarm.data.ChallengeType
import com.uplock.alarm.ui.theme.UpLockTheme
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UpLockAppTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val readiness = SystemReadiness(
        exactAlarm = true,
        notifications = true,
        camera = true,
        fullScreen = true,
        exitGuardReady = true,
        nfcAvailable = true,
        nfcEnabled = true
    )

    private fun showApp(
        config: AlarmConfig,
        readiness: SystemReadiness = this.readiness,
        onRequestExitGuard: () -> Unit = {},
        onPreviewAlarm: () -> Unit = {},
        onScheduleRealTest: () -> Unit = {}
    ) {
        composeRule.setContent {
            UpLockTheme {
                UpLockApp(
                    config = config,
                    readiness = readiness,
                    onSave = {},
                    onToggle = {},
                    onShareQr = {},
                    onWriteNfc = { _, _ -> },
                    onRequestExactAlarm = {},
                    onRequestNotifications = {},
                    onRequestCamera = {},
                    onRequestFullScreen = {},
                    onRequestExitGuard = onRequestExitGuard,
                    onOpenNfc = {},
                    onPreviewAlarm = onPreviewAlarm,
                    onScheduleRealTest = onScheduleRealTest
                )
            }
        }
    }

    @Test
    fun configuredAlarmShowsHomeAndOpensEditor() {
        showApp(configuredConfig())

        composeRule.onNodeWithText("停止任务").assertIsDisplayed()
        composeRule.onNodeWithText("修改闹钟").performClick()
        composeRule.onNodeWithText("1 / 3").assertIsDisplayed()
        composeRule.onNodeWithText("你要几点起身？").assertIsDisplayed()
    }

    @Test
    fun unconfiguredAlarmStartsInFirstSetup() {
        showApp(AlarmConfig())

        composeRule.onNodeWithText("第一次设置").assertIsDisplayed()
        composeRule.onNodeWithText("1 / 3").assertIsDisplayed()
    }

    @Test
    fun backFromEditReturnsToHomeInsteadOfClosingApp() {
        showApp(configuredConfig())

        composeRule.onNodeWithText("修改闹钟").performClick()
        composeRule.onNodeWithText("你要几点起身？").assertIsDisplayed()
        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }

        composeRule.onNodeWithText("停止任务").assertIsDisplayed()
    }

    @Test
    fun backInsideEditReturnsToPreviousSetupStep() {
        showApp(configuredConfig())

        composeRule.onNodeWithText("修改闹钟").performClick()
        composeRule.onNodeWithText("继续").performClick()
        composeRule.onNodeWithText("2 / 3").assertIsDisplayed()
        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }

        composeRule.onNodeWithText("1 / 3").assertIsDisplayed()
        composeRule.onNodeWithText("你要几点起身？").assertIsDisplayed()
    }

    @Test
    fun previewAndRealTestHaveSeparateActions() {
        var previewCount = 0
        var realTestCount = 0
        showApp(
            config = configuredConfig(),
            onPreviewAlarm = { previewCount++ },
            onScheduleRealTest = { realTestCount++ }
        )

        composeRule.onNodeWithText("立即试响声音和停止页").performClick()
        composeRule.onNodeWithText("1 分钟后真实测试").performClick()

        composeRule.runOnIdle {
            assertEquals(1, previewCount)
            assertEquals(1, realTestCount)
        }
    }

    @Test
    fun missingExitGuardPermissionShowsDegradedStateAndBlocksRealTest() {
        var requestCount = 0
        showApp(
            config = configuredConfig(),
            readiness = readiness.copy(exitGuardReady = false),
            onRequestExitGuard = { requestCount++ }
        )

        composeRule.onNodeWithText(
            "防退出保护未开启，响铃时仍可能离开停止页。"
        ).assertIsDisplayed()
        composeRule.onNodeWithText("1 分钟后真实测试").assertIsNotEnabled()
        composeRule.onNodeWithText("防退出保护").performClick()
        composeRule.runOnIdle { assertEquals(1, requestCount) }
    }

    @Test
    fun nfcHelpOpensHardwareInstructionsAndRebindingStep() {
        showApp(configuredConfig(challengeType = ChallengeType.NFC))

        composeRule.onNodeWithText("NFC 使用说明 / 重新绑定").performClick()

        composeRule.onNodeWithText("2 / 3").assertIsDisplayed()
        composeRule.onNodeWithText(
            "购买关键词：NTAG213 / 215 / 216 可写 NFC 标签或贴纸"
        ).assertIsDisplayed()
        composeRule.onNodeWithText(
            "不要尝试写入银行卡、身份证、公交卡或门禁卡。"
        ).assertIsDisplayed()
    }

    private fun configuredConfig(challengeType: ChallengeType = ChallengeType.QR) = AlarmConfig(
        enabled = true,
        configured = true,
        challengeReady = true,
        challengeToken = "uplock:test",
        challengeType = challengeType
    )
}
