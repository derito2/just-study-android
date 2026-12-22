package com.dero.juststudykorean.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import com.dero.juststudykorean.ui.theme.Tokens
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** design/polish.md 8: the common components in all their variants, light and dark, at 411 dp. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class CommonComponentsScreenshotTest {
    private fun snap(name: String, content: @Composable () -> Unit) {
        for (dark in listOf(false, true)) {
            captureRoboImage("src/test/screenshots/${name}_${if (dark) "dark" else "light"}.png") {
                CompositionLocalProvider(LocalFrozenMotion provides true) {
                    JustStudyTheme(darkTheme = dark) {
                        Column(Modifier.width(Tokens.ScreenW).background(MaterialTheme.colorScheme.background).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { content() }
                    }
                }
            }
        }
    }

    /** design/botones.md 1: the three looks in their five colours, at rest, pressed and disabled. */
    @Test
    fun soft() = looks(ButtonLook.Soft, "soft")

    @Test
    fun jelly() = looks(ButtonLook.Jelly, "jelly")

    @Test
    fun jellyRound() = looks(ButtonLook.JellyRound, "jellyround")

    private fun looks(look: ButtonLook, name: String) = snap("look_$name") {
        for (c in StickerColor.entries) Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StickerButton("Save", {}, Modifier, "저장", c, StickerSize.Default, enabled = true, forcePressed = false, look = look)
            StickerButton("Save", {}, Modifier, "저장", c, StickerSize.Default, enabled = true, forcePressed = true, look = look)
            StickerButton("Save", {}, Modifier, null, c, StickerSize.Small, enabled = false, forcePressed = false, look = look)
            StickerButton("Mic", {}, Modifier, null, c, StickerSize.Small, enabled = true, forcePressed = false, icon = Lucide.Mic, look = look)
        }
        Row { IconAction(Lucide.Volume2, "Listen", {}, color = StickerColor.Action); IconAction(Lucide.Minus, "Fewer", {}); IconAction(Lucide.Plus, "More", {}, enabled = false); IconAction(Lucide.Info, "Details", {}) }
    }

    /** D0212-13: Progress's selector, 1B pills in Korean, the chosen one blue (Day, then Year). */
    @Test
    fun progressPills() = snap("progresspills") {
        SlidingPills(listOf("일", "주", "월", "년"), listOf("Day", "Week", "Month", "Year"), 0, {})
        SlidingPills(listOf("일", "주", "월", "년"), listOf("Day", "Week", "Month", "Year"), 3, {})
    }

    @Test
    fun resultBanners() = snap("resultbanner") {
        ResultBanner(BannerTone.Correct, "Correct!", ko = "정답!") { Text("Your answer: 도서관", color = com.dero.juststudykorean.ui.theme.JustStudyTheme.colors.fillInk) }
        ResultBanner(BannerTone.Wrong, "Not quite") {
            Text("Your answer: to be tall", color = JustStudyTheme.colors.fillMuted)
            Text("Correct answer: to be short", color = JustStudyTheme.colors.fillInk)
        }
        ResultBanner(BannerTone.Neutral, "Compare it with your notes") { Text("The order of your notes is shown below.", color = JustStudyTheme.colors.fillInk) }
        ResultBanner(BannerTone.Warn, "Not enough space on the phone.", icon = Lucide.BadgeAlert, action = { StickerButton("Try again", {}, color = StickerColor.Gray, size = StickerSize.Small, ko = "다시 시도", koreanOnly = true, look = ButtonLook.Soft) }) {
            Text("Free up some space and try again.", color = JustStudyTheme.colors.fillInk)
        }
    }

    @Test
    fun pills() = snap("pill") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("Queued", PillTone.Neutral)
            Pill("Processing", PillTone.Info)
            Pill("Ready", PillTone.Correct, icon = Lucide.Check)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("Failed", PillTone.Wrong)
            Pill("Not supported", PillTone.Warn)
            Pill("213 cards", PillTone.Neutral)
        }
    }
}
