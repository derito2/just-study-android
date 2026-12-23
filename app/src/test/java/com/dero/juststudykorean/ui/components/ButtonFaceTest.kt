package com.dero.juststudykorean.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.ui.testing.RegisterComponentActivity
import com.dero.juststudykorean.ui.theme.DarkJustStudyColors
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LightJustStudyColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** design/botones.md 1 and 3: colours, movement, heights, TalkBack and the Send icon. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class ButtonFaceTest {
    @get:Rule(order = 0) val activity = RegisterComponentActivity()
    @get:Rule(order = 1) val compose = createComposeRule()

    private fun themed(content: @Composable () -> Unit) = compose.setContent { JustStudyTheme(darkTheme = false) { content() } }

    private fun contrast(a: Color, b: Color): Float { val (l, d) = listOf(a.luminance(), b.luminance()).sortedDescending(); return (l + 0.05f) / (d + 0.05f) }

    /** 4.5:1 at rest on every plain background a button sits on. While pressed the design's own colours leave three under it (3.9 or more): noted for the owner. */
    @Test
    fun theLettersCanBeRead() {
        val low = mutableListOf<String>()
        compose.setContent {
            for (dark in listOf(false, true)) JustStudyTheme(darkTheme = dark) {
                val c = if (dark) DarkJustStudyColors else LightJustStudyColors
                for (color in StickerColor.entries) {
                    val p = buttonPaint(color)
                    for ((name, back) in listOf("background" to c.background, "surface" to c.surface, "canvas" to c.canvas)) for ((state, face) in listOf("rest" to p.face, "pressed" to p.pressed)) {
                        val r = contrast(p.ink, face.compositeOver(back))
                        val known = state == "pressed" && (if (dark) color == StickerColor.Fix else color == StickerColor.Go || color == StickerColor.Danger)
                        if (r < (if (known) 3.9f else 4.5f)) low += "$color ${if (dark) "dark" else "light"} $state on $name: %.2f".format(r)
                    }
                }
            }
        }
        compose.waitForIdle()
        assertEquals("", low.distinct().joinToString("\n"))
    }

    @Test
    fun theBounceGoesThroughTheDesignsSteps() {
        assertEquals(ButtonPose(5f, 1.05f, 0.86f), bouncePose(ButtonLook.Jelly, 0f))
        assertEquals(ButtonPose(-4f, 0.94f, 1.09f), bouncePose(ButtonLook.JellyRound, 0.28f))
        assertEquals(ButtonPose(1f, 1.035f, 0.96f), bouncePose(ButtonLook.Jelly, 0.52f))
        assertEquals(ButtonPose(0f, 1f, 1f), bouncePose(ButtonLook.Jelly, 1f))
        assertEquals(ButtonPose(0f, 0.9f, 0.9f), bouncePose(ButtonLook.Soft, 0f))
        assertEquals(1.02f, bouncePose(ButtonLook.Soft, 0.6f).x, 0.001f)
        assertEquals(ButtonPose(0f, 1f, 1f), bouncePose(ButtonLook.Soft, 1f))
    }

    @Test
    fun theHeightsAreTheOnesBefore() {
        themed {
            Column {
                for (look in ButtonLook.entries) for (size in StickerSize.entries) StickerButton("Go", {}, Modifier.testTag("$look$size"), size = size, icon = Lucide.Check, look = look)
            }
        }
        for (look in ButtonLook.entries) for ((size, h) in listOf(StickerSize.Large to 56.dp, StickerSize.Default to 48.dp, StickerSize.Small to 39.dp)) compose.onNodeWithTag("$look$size").assertHeightIsEqualTo(h)
    }

    @Test
    fun aQuickTapActsOnceAndAtOnce() {
        var taps = 0
        themed { Column { for (look in ButtonLook.entries) StickerButton(look.name, { taps++ }, look = look) } }
        compose.mainClock.autoAdvance = false
        ButtonLook.entries.forEachIndexed { i, look ->
            compose.onNodeWithText(look.name.uppercase()).performTouchInput { click() }
            compose.mainClock.advanceTimeBy(100) // still pressed on screen, and long before the jelly rests
            assertEquals(i + 1, taps)
        }
        compose.mainClock.advanceTimeBy(1_000)
        assertEquals(3, taps)
    }

    @Test
    fun talkBackSaysTheEnglish() {
        themed {
            Column {
                StickerButton("Next", {}, ko = "다음", koreanOnly = true, look = ButtonLook.JellyRound)
                StickerButton("Go to Library", {}, ko = "자료실로", look = ButtonLook.Jelly)
                IconAction(Lucide.Info, "Details", {})
            }
        }
        compose.onNodeWithContentDescription("Next").assertExists()
        compose.onNodeWithText("GO TO LIBRARY").assertExists()
        compose.onNodeWithContentDescription("Details").assertExists()
        for (ko in listOf("다음", "자료실로")) compose.onNodeWithText(ko, useUnmergedTree = true).assertDoesNotExist() // seen, never said
    }
}
