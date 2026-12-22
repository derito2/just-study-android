package com.dero.juststudykorean.ui.components

import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** A capture slower than the 300 ms never ended: the endless bar came in and drew frames until memory ran out (7 min in CI). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class LoadingStateTest {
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

    private fun after300ms(frozen: Boolean) {
        compose.mainClock.autoAdvance = false
        compose.setContent { CompositionLocalProvider(LocalFrozenMotion provides frozen) { JustStudyTheme(darkTheme = false) { LoadingState() } } }
        compose.mainClock.advanceTimeBy(1_000)
    }

    @Test fun showsAfterTheDelay() { after300ms(frozen = false); compose.onNodeWithText("Loading…").assertExists() }
    @Test fun neverStartsWithFrozenMotion() { after300ms(frozen = true); compose.onNodeWithText("Loading…").assertDoesNotExist() }
}
