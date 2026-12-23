package com.dero.juststudykorean.ui.testing

import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runAndroidComposeUiTest
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import org.robolectric.Shadows.shadowOf

/** The blur rounds a few pixels by 1/255 more on CI than on the Mac: up to 1 pixel in 10,000 may differ. */
private val ScrolledOptions = RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.0001f))

/** design/cabecera-borrosa.md: [content] over the plain bar, light and dark, after a finger moved it [up] dp: what passes behind the title. */
@OptIn(ExperimentalTestApi::class, ExperimentalRoborazziApi::class)
fun captureScrolled(name: String, fontScale: Float = 1f, up: Int = 200, content: @Composable () -> Unit) = listOf(false, true).forEach { dark ->
    val context = ApplicationProvider.getApplicationContext<android.app.Application>()
    val activity = ComponentName(context.packageName, ComponentActivity::class.java.name)
    shadowOf(context.packageManager).apply {
        addActivityIfNotPresent(activity)
        addIntentFilterForActivity(activity, IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) })
    }
    runAndroidComposeUiTest<ComponentActivity> {
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale), LocalFrozenMotion provides true) {
                JustStudyTheme(darkTheme = dark) { WithBar(content) }
            }
        }
        // Slow, so that it stops where the finger does.
        onRoot().performTouchInput { swipe(Offset(4.dp.toPx(), centerY + up.dp.toPx() / 2), Offset(4.dp.toPx(), centerY - up.dp.toPx() / 2), 2_000) }
        waitForIdle()
        onRoot().captureRoboImage("src/test/screenshots/header_$name${if (dark) "_dark" else ""}.png", ScrolledOptions)
    }
}
