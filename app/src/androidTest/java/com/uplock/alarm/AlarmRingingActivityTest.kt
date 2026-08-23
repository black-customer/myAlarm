package com.uplock.alarm

import android.view.KeyEvent
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AlarmRingingActivityTest {
    @Test
    fun backAndVolumeDoNotFinishRingingActivity() {
        ActivityScenario.launch(AlarmRingingActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.onBackPressedDispatcher.onBackPressed()
                assertFalse(activity.isFinishing)

                val volumeHandled = activity.dispatchKeyEvent(
                    KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_VOLUME_DOWN)
                )
                assertTrue(volumeHandled)
                assertFalse(activity.isFinishing)
            }
        }
    }
}
