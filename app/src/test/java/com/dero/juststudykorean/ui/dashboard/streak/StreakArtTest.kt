package com.dero.juststudykorean.ui.dashboard.streak

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.ui.theme.DarkJustStudyColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Proxy
import kotlin.math.abs

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class StreakArtTest {
    private val levels = 0..8
    private fun art(level: Int, w: Float = 184f, h: Float = 80f) = StreakArt(w, h, level, streakInk(level, DarkJustStudyColors, dark = true))

    private fun draw(canvas: Canvas, art: StreakArt, scene: StreakScene, t: Float) = CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, canvas, Size(416f, 244f)) {
        scale(2f, Offset.Zero) { translate(12f, 14f) { with(art) { back(scene, t); front(scene, t) } } }
    }

    /** Skia ignores what isn't a number without a word, so every number and every path is looked at on its way to the canvas. */
    @Test
    fun everyPointIsANumber() {
        var where = ""
        val real = Canvas(ImageBitmap(416, 244))
        val watched = Proxy.newProxyInstance(Canvas::class.java.classLoader, arrayOf(Canvas::class.java)) { _, method, args ->
            for (a in args.orEmpty()) when (a) {
                is Float -> assertTrue("$where ${method.name}", a.isFinite())
                is Long -> assertTrue("$where ${method.name}", Float.fromBits((a shr 32).toInt()).isFinite() && Float.fromBits(a.toInt()).isFinite()) // Offset, packed
                is Path -> if (!a.isEmpty) a.getBounds().let { b ->
                    assertTrue("$where ${method.name} $b", listOf(b.left, b.top, b.right, b.bottom).all(Float::isFinite) && (b.width > 0 || b.height > 0)) // not finite: Skia says it measures nothing
                }
            }
            try { method.invoke(real, *args.orEmpty()) } catch (e: InvocationTargetException) { throw e.targetException }
        } as Canvas
        for ((w, h) in listOf(184f to 80f, 183.5f to 81f, 160f to 104f)) for (level in levels) for (scene in StreakScene.entries) {
            val art = art(level, w, h)
            for (i in 0..52) { where = "$scene, level $level, ${i * .05f} s, $w × $h:"; draw(watched, art, scene, i * .05f) }
        }
    }

    private fun pixels(art: StreakArt, scene: StreakScene, t: Float) = ImageBitmap(416, 244).let { image ->
        draw(Canvas(image), art, scene, t)
        IntArray(416 * 244).also { image.asAndroidBitmap().getPixels(it, 0, 416, 0, 0, 416, 244) }
    }

    /** Nothing jumps when the scene ends and its still drawing stays. */
    @Test
    fun theLastFrameIsTheStillDrawing() {
        for (level in levels) for (scene in StreakScene.entries) {
            val art = art(level)
            val last = pixels(art, scene, STREAK_END - .001f)
            val still = pixels(art, scene, STREAK_END)
            val changed = last.indices.count { i -> (0..24 step 8).any { abs((last[i] ushr it and 255) - (still[i] ushr it and 255)) > 48 } }
            assertTrue("$scene, level $level: $changed pixels", changed <= 12)
        }
    }

    @Test
    fun fiveEndInTheCenterAndTwoAtTheRight() = assertEquals(listOf(StreakScene.Frame, StreakScene.ZipLine), StreakScene.entries.filter { it.side })
}
