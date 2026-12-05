package com.dero.juststudykorean.ui.games

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.ui.games.stage.GameStage
import com.dero.juststudykorean.ui.games.stage.LocalStageTime
import com.dero.juststudykorean.ui.games.stage.STAGE_DP
import com.dero.juststudykorean.ui.games.stage.StageScope
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** GA-34: the campfire at each state, 2…15: in motion at one instant (light and dark) and with Remove animations. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h300dp-420dpi")
class CampfireScreenshotTest {
    private fun snap(name: String, streak: Int, dark: Boolean, still: Boolean) {
        val scope = StageScope().apply { this.streak = streak; fire = streak }
        captureRoboImage("src/test/screenshots/$name.png") {
            CompositionLocalProvider(LocalFrozenMotion provides true, LocalStageTime provides if (still) null else 1.0f) {
                JustStudyTheme(darkTheme = dark) { GameStage(scope, null, 0, Modifier.fillMaxWidth().height(STAGE_DP.dp)) }
            }
        }
    }

    @Test fun inMotion() { for (n in 2..15) snap("campfire_$n", n, dark = false, still = false) }
    @Test fun inMotionDark() { for (n in 2..15) snap("campfire_${n}_dark", n, dark = true, still = false) }
    @Test fun removeAnimations() { for (n in 2..15) snap("campfire_${n}_still", n, dark = false, still = true) }
}
