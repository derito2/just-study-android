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

    /** D0212-10: the soft blue and green pill, at rest, pressed and disabled (Fix stays a sticker, for comparison). */
    @Test
    fun softButtons() = snap("softbuttons") {
        for (c in listOf(StickerColor.Action, StickerColor.Go)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StickerButton("Save", {}, Modifier, "저장", c, StickerSize.Default, enabled = true, forcePressed = false)
                StickerButton("Save", {}, Modifier, "저장", c, StickerSize.Default, enabled = true, forcePressed = true)
                StickerButton("Save", {}, Modifier, "저장", c, StickerSize.Default, enabled = false, forcePressed = false)
            }
        }
        StickerButton("Send", {}, Modifier.width(48.dp), null, StickerColor.Go, StickerSize.Default, enabled = true, forcePressed = false, icon = Lucide.SendHorizontal, shape = androidx.compose.foundation.shape.CircleShape, iconSize = 22.dp)
        StickerButton("Fix", {}, Modifier, "고치기", StickerColor.Fix, StickerSize.Default, enabled = true, forcePressed = false)
    }

    /** D0212-13: Progress's selector, flat pills in Korean, the chosen one blue (Day, then Year). */
    @Test
    fun progressPills() = snap("progresspills") {
        SlidingPills(listOf("일", "주", "월", "년"), listOf("Day", "Week", "Month", "Year"), 0, {})
        SlidingPills(listOf("일", "주", "월", "년"), listOf("Day", "Week", "Month", "Year"), 3, {})
        StickerButton("Details", {}, Modifier, "자세히", StickerColor.Gray, StickerSize.Small, enabled = true, forcePressed = false, koreanOnly = true, flat = true)
        StickerButton("Delete", {}, Modifier, "삭제", StickerColor.Danger, StickerSize.Small, enabled = true, forcePressed = false, koreanOnly = true, flat = true)
    }

    @Test
    fun resultBanners() = snap("resultbanner") {
        ResultBanner(BannerTone.Correct, "Correct!", ko = "정답!") { Text("Your answer: 도서관", color = com.dero.juststudykorean.ui.theme.JustStudyTheme.colors.fillInk) }
        ResultBanner(BannerTone.Wrong, "Not quite") {
            Text("Your answer: to be tall", color = JustStudyTheme.colors.fillMuted)
            Text("Correct answer: to be short", color = JustStudyTheme.colors.fillInk)
        }
        ResultBanner(BannerTone.Neutral, "Compare it with your notes") { Text("The order of your notes is shown below.", color = JustStudyTheme.colors.fillInk) }
        ResultBanner(BannerTone.Warn, "Not enough space on the phone.", icon = Lucide.BadgeAlert, action = { StickerButton("Try again", {}, color = StickerColor.Gray, size = StickerSize.Small) }) {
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
