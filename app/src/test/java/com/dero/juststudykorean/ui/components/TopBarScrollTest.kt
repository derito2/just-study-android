package com.dero.juststudykorean.ui.components

import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** D0212-1: a screen whose top bar has no subtitle still scrolls (the bar must not swallow the scroll; found on the phone). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class TopBarScrollTest {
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

    @OptIn(ExperimentalMaterial3Api::class)
    private fun scrollsWith(subtitle: String?) {
        val list = androidx.compose.foundation.lazy.LazyListState()
        compose.setContent {
            JustStudyTheme(darkTheme = false) {
                val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
                Column(Modifier.fillMaxSize().nestedScroll(scroll.nestedScrollConnection)) {
                    JsTopBar("Library", "자료실", scroll, onMore = {}, onBack = null, subtitle = subtitle)
                    LazyColumn(Modifier.testTag("list"), state = list) {
                        items(40) { Text("Row $it", Modifier.height(80.dp)) }
                    }
                }
            }
        }
        compose.onNodeWithTag("list").performTouchInput { swipeUp() }
        compose.waitForIdle()
        assertTrue("the list moved: ${list.firstVisibleItemIndex}", list.firstVisibleItemIndex > 0)
    }

    @Test fun withoutSubtitle() = scrollsWith(null)
    @Test fun withSubtitle() = scrollsWith("Your songs, only on this phone.")
}
