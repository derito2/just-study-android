package com.dero.juststudykorean.ui.components

import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.ui.navigation.TopLevel
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.Tokens
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** D0212-5: the bubble 150 ms after Dash → Quiz: half way with motion, already at Quiz with "Remove animations". */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class BottomBarMotionScreenshotTest {
    @get:Rule(order = 0)
    val activity = object : ExternalResource() {
        override fun before() {
            val context = ApplicationProvider.getApplicationContext<android.app.Application>()
            val name = ComponentName(context.packageName, ComponentActivity::class.java.name)
            shadowOf(context.packageManager).apply {
                addActivityIfNotPresent(name)
                addIntentFilterForActivity(name, IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) })
            }
        }
    }

    @get:Rule(order = 1)
    val compose = createComposeRule()

    private fun midway(name: String, reduce: Boolean, dark: Boolean) {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, if (reduce) 0f else 1f)
        var current by mutableStateOf(TopLevel.Dashboard)
        compose.setContent {
            JustStudyTheme(darkTheme = dark) {
                Box(Modifier.width(Tokens.ScreenW).background(MaterialTheme.colorScheme.background).padding(top = 28.dp)) {
                    JsBottomBar(current = current, onSelect = {})
                }
            }
        }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        current = TopLevel.Quiz
        androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications() // with the clock paused nothing else sends it
        compose.mainClock.advanceTimeBy(150)
        compose.onNodeWithContentDescription("Quiz").assertIsSelected()
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Test fun slidingLight() = midway("bottombar_sliding_light", reduce = false, dark = false)
    @Test fun slidingDark() = midway("bottombar_sliding_dark", reduce = false, dark = true)
    @Test fun reduceMotionLight() = midway("bottombar_reduce_light", reduce = true, dark = false)
    @Test fun reduceMotionDark() = midway("bottombar_reduce_dark", reduce = true, dark = true)
}
