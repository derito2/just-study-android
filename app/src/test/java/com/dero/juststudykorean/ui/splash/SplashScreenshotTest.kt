package com.dero.juststudykorean.ui.splash

import androidx.compose.runtime.CompositionLocalProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import com.dero.juststudykorean.ui.flashcards.ChannelToleranceComparator
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** design/splash.md §6: the public scenes are read without error and a broken SVG never throws; captures at both OPPO densities (2.625 and 3.07). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class SplashScreenshotTest {
    private val allScenes = File("src/main/assets/splash").listFiles { f -> f.name.endsWith(".svg") }!!.sortedBy { it.name }
    private val publicScenes = allScenes.filter { it.name.startsWith("flash") }

    /** Every scene in the assets: the 3 public ones in CI; on the owner's Mac also the private ones (out of git). */
    @Test
    fun everySceneIsRead() {
        assertEquals(listOf("flash1.svg", "flash2.svg", "flash3.svg"), publicScenes.map { it.name })
        for (file in allScenes) {
            val scene = readScene(file.inputStream())
            assertNotNull(file.name, scene)
            assertTrue(file.name, scene!!.layers.size in 1..16)
            assertTrue(file.name, scene.layers.sumOf { it.paths.size } <= 700)
            assertTrue(file.name, file.length() <= 250_000)
        }
    }

    @Test
    fun aBrokenSceneReturnsNullInsteadOfThrowing() {
        for (bad in listOf("", "<svg", "<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 10 10'/>", "<svg viewBox='0 0 1080 2400'><g id='a'><path fill='#000000'/></g></svg>", "<svg viewBox='0 0 1080 2400'><g id='a'><path d='M 1 1 L 5")) {
            assertNull(bad, readScene(bad.byteInputStream()))
        }
    }

    // Gradients are rounded 1–2 steps apart on Linux (CI) and macOS (measured: at most 2/255, never visible). Only these captures ignore that.
    private val gradientRounding = RoborazziOptions(
        compareOptions = RoborazziOptions.CompareOptions(imageComparator = ChannelToleranceComparator(maxSteps = 4), changeThreshold = 0.001f),
    )

    private fun snap(name: String, file: String = "flash1.svg") {
        val scene = readScene(File("src/main/assets/splash/$file").inputStream())
        assertEquals(true, scene != null)
        captureRoboImage("src/test/screenshots/$name.png", roborazziOptions = gradientRounding) {
            CompositionLocalProvider(LocalFrozenMotion provides true) {
                JustStudyTheme(darkTheme = false) { SplashContent(scene, still = true) { 0.6f } }
            }
        }
    }

    @Test
    fun splash() = snap("splash")

    @Test
    @Config(qualifiers = "w411dp-h905dp-491dpi")
    fun splashDense() = snap("splash_3_07")

    @Test fun flash2() = snap("splash_flash2", "flash2.svg")

    @Test
    @Config(qualifiers = "w411dp-h905dp-491dpi")
    fun flash2Dense() = snap("splash_flash2_3_07", "flash2.svg")

    @Test fun flash3() = snap("splash_flash3", "flash3.svg")

    @Test
    @Config(qualifiers = "w411dp-h905dp-491dpi")
    fun flash3Dense() = snap("splash_flash3_3_07", "flash3.svg")
}
