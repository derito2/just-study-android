package com.dero.juststudykorean.ui.splash

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** design/splash.md: without Rive, the still title on the app theme's plain background. The scenes themselves are only drawn on the phone (RiveSplashTest). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class SplashScreenshotTest {
    private fun snap(name: String, dark: Boolean) =
        captureRoboImage("src/test/screenshots/$name.png") { JustStudyTheme(darkTheme = dark) { SplashContent(dark, title = true) } }

    @Test fun titleLight() = snap("splash_title_light", dark = false)

    @Test fun titleDark() = snap("splash_title_dark", dark = true)
}
