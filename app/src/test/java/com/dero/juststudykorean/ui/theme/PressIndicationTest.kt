package com.dero.juststudykorean.ui.theme

import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.ui.testing.RegisterComponentActivity
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** D0229-1: pressing paints no box; what is inside shrinks to 0.97 and comes back. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class PressIndicationTest {
    @get:Rule(order = 0) val activity = RegisterComponentActivity()
    @get:Rule(order = 1) val compose = createComposeRule()
    private val resolver = ApplicationProvider.getApplicationContext<android.content.Context>().contentResolver

    @After fun on() { Settings.Global.putFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) }

    /** White box, red inside, 10 dp of white around: the colours along the middle row. */
    private fun row(): List<Color> = compose.onNodeWithTag("box").captureToImage().toPixelMap().let { p -> List(p.width) { p[it, p.height / 2] } }
    private fun red(row: List<Color>) = row.count { it == Color.Red }

    private fun show() = compose.setContent {
        JustStudyTheme(darkTheme = false) {
            Box(Modifier.size(220.dp).testTag("box").background(Color.White).clickable {}.padding(10.dp)) { Box(Modifier.fillMaxSize().background(Color.Red)) }
        }
    }

    @Test
    fun itShrinksWithoutABoxAndComesBack() {
        show()
        val before = row()
        compose.onNodeWithTag("box").performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(500)
        val pressed = row()
        assertEquals(red(before) * 0.97f, red(pressed).toFloat(), 2f)
        assertEquals(Color.White, pressed.first()) // no grey over what doesn't shrink
        compose.onNodeWithTag("box").performTouchInput { up() }
        compose.mainClock.advanceTimeBy(500)
        assertEquals(before, row())
    }

    @Test
    fun withAnimationsRemovedNothingMoves() {
        Settings.Global.putFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        show()
        val before = row()
        compose.onNodeWithTag("box").performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(500)
        assertEquals(before, row())
        compose.onNodeWithTag("box").performTouchInput { up() }
    }

    /** Material's own IconButton only knows the ripple, so it would answer with nothing: the app has its own. */
    @Test
    fun noScreenBringsTheGreyBack() {
        val ui = File("src/main/java/com/dero/juststudykorean")
        assertTrue("run from the app module", ui.isDirectory)
        val bad = Regex("""material3\.(IconButton|ripple|ListItem|Button|OutlinedButton|FilterChip|DropdownMenuItem)\b""")
        assertEquals(emptyList<String>(), ui.walkTopDown().filter { it.extension == "kt" && bad.containsMatchIn(it.readText()) }.map { it.name }.toList())
    }
}
