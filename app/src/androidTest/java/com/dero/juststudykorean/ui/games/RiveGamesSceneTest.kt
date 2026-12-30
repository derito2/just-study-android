package com.dero.juststudykorean.ui.games

import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.activity.compose.setContent
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import app.rive.Fit
import app.rive.RenderBuffer
import com.dero.juststudykorean.MainActivity
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.dero.juststudykorean.ui.games.stage.DeungColors
import com.dero.juststudykorean.ui.games.stage.FireColors
import com.dero.juststudykorean.ui.games.stage.GamesRive
import com.dero.juststudykorean.ui.games.stage.PaletteColors
import com.dero.juststudykorean.ui.games.stage.RiveGameStage
import com.dero.juststudykorean.ui.games.stage.StageEvent
import com.dero.juststudykorean.ui.games.stage.StageScope
import com.dero.juststudykorean.ui.games.stage.loadGamesRive
import com.dero.juststudykorean.ui.games.stage.riveStreak
import com.dero.juststudykorean.ui.games.stage.Opening
import com.dero.juststudykorean.ui.games.stage.RiveInput
import com.dero.juststudykorean.ui.games.stage.ending
import com.dero.juststudykorean.ui.games.stage.riveCast
import com.dero.juststudykorean.ui.games.stage.riveEnding
import com.dero.juststudykorean.ui.games.stage.riveFull
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.abs
import kotlin.time.Duration.Companion.nanoseconds

/** Phase 19C (D19-24, 19C-2): the Games .riv loads on the phone, every input the app writes exists, and each state draws (the game, the opening, the end). */
@RunWith(AndroidJUnit4::class)
class RiveGamesSceneTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>() // its content is replaced by the scene alone (no test-only activity)
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private var rive: GamesRive? = null

    @After
    fun close() { rive?.let { r -> compose.runOnUiThread { r.close() } } }

    private val numbers = listOf("beom/fire", "deung/fire", "dal/fire", "fire/streak", "beom/look", "deung/mirada", "dal/mood", "lanterns", "full", "beom/ending", "deung/ending")
    private val flags = listOf("beom/attention", "deung/attention", "deung/streakFlame", "deung/nervous", "beom/present", "deung/present",
        "beom/awake", "deung/awake", "dal/awake") +
        (1..3).flatMap { listOf("l$it/lit", "l$it/still") }
    private val triggers = listOf(
        "beom/correct", "beom/wrong", "beom/next", "beom/streak", "beom/glance", "beom/lost", "beom/lastLife", "deung/correct", "deung/wrong",
        "deung/defend", "deung/lost", "deung/lostBig", "dal/laugh", "dal/settle", "fire/lost", "fire/lostBig",
        "beom/sessionEnd", "deung/sessionEnd", "dal/bye", "petals", "backdrop/sway",
    )

    @Test
    fun everyInputTheAppWritesExists() = runBlocking<Unit> {
        val r = loadGamesRive(context)
        assertNotNull("the .riv loads", r); rive = r; r!!
        for (p in numbers) withTimeout(3_000) { r.vm.getNumberFlow("scene/$p").first() }
        for (p in flags) withTimeout(3_000) { r.vm.getBooleanFlow("scene/$p").first() }
        for (p in PaletteColors) withTimeout(3_000) { r.palette.getColorFlow(p).first() }
        for (p in FireColors) withTimeout(3_000) { r.vm.getColorFlow("scene/fire/$p").first() }
        for (p in DeungColors) withTimeout(3_000) { r.vm.getColorFlow("scene/deung/$p").first() }
        withTimeout(3_000) { r.palette.getNumberFlow("dusk").first() }
        for (p in triggers) { // a trigger exists when firing it reaches a collector
            val got = async { withTimeout(3_000) { r.vm.getTriggerFlow("scene/$p").first() } }
            kotlinx.coroutines.delay(100)
            r.vm.fireTrigger("scene/$p")
            got.await()
        }
        // The check means something: a path that is not in the file fails.
        assertTrue(runCatching { withTimeout(3_000) { r.vm.getNumberFlow("scene/beom/nope").first() } }.isFailure)
    }

    /**
     * Motion off: each state's fixed frame differs from the one before (fire 2, 15, 16, the big douse, wet, 3, the buildings, dusk, A14;
     * 19C-2: the opening asleep, waking, away and A8; the petals and the sway; the summary's three endings). The opening and the end
     * write what the app writes with motion on, then the machine settles.
     */
    @Test
    fun eachStateDraws() {
        val r = runBlocking { loadGamesRive(context) }!!; rive = r
        val scope = StageScope()
        var dark by mutableStateOf(true)
        var full by mutableStateOf(0f)
        compose.runOnUiThread { compose.activity.setContent {
            CompositionLocalProvider(LocalFrozenMotion provides true) {
                JustStudyTheme(darkTheme = dark) { RiveGameStage(scope, r, height = 905.dp, strip = 216.dp, full = { full }) }
            }
        } }
        fun frame(): Int {
            compose.waitForIdle(); Thread.sleep(400); compose.waitForIdle()
            val b = compose.onRoot().captureToImage().asAndroidBitmap()
            var h = 17
            for (y in 0 until b.height step 6) for (x in 0 until b.width step 6) h = 31 * h + b.getPixel(x, y)
            return h
        }
        var prev = 0
        fun step(name: String, change: () -> Unit) {
            compose.runOnUiThread(change)
            val now = frame(); assertNotEquals(name, prev, now); prev = now
        }
        prev = frame()
        var streak = 0
        fun streakTo(n: Int, lost: Boolean = false) { scope.rive!!.write(riveStreak(streak, n, lost)); streak = n }
        step("fire 2") { streakTo(2) }
        step("fire 15") { streakTo(15) }
        step("16") { streakTo(16) }
        step("big douse") { streakTo(0, lost = true) }
        val wet = prev
        step("wet at 2") { streakTo(2) }
        step("relit at 3") { streakTo(3) }
        step("three buildings") { scope.lanterns = 3 to 3 }
        step("the tower goes dark") { scope.lanterns = 3 to 2 }
        step("the palace goes dark") { scope.lanterns = 3 to 1 }
        step("the neon goes dark") { scope.lanterns = 3 to 0 }
        step("a new round lights them") { scope.lanterns = 3 to 3 }
        step("no chances") { scope.lanterns = null }
        step("dusk") { dark = false }
        step("night") { dark = true }
        step("A14 still") { scope.send(StageEvent.DalLaughs) }
        step("laugh settles with the card") { scope.send(StageEvent.NextRound) }
        step("petals") { scope.rive!!.write(listOf(RiveInput.Fire("petals"))) }
        step("sway") { scope.rive!!.write(listOf(RiveInput.Fire("backdrop/sway"))) }
        // The opening (D19-15, D19-20) on the whole screen.
        step("opening") { full = 1f; scope.rive!!.write(riveFull(1)) }
        step("asleep") { scope.rive!!.write(riveCast(Opening.Asleep, entering = true, ready = false)) }
        step("wakes") { scope.rive!!.write(riveCast(Opening.Asleep, entering = true, ready = true)) }
        step("away") { scope.rive!!.write(riveCast(Opening.Enter, entering = true, ready = true)) }
        step("A8") { scope.rive!!.write(riveCast(Opening.Enter, entering = false, ready = true)) }
        step("game") { full = 0f; scope.rive!!.write(riveFull(0)) }
        // The end (D19-16): the summary's zoom and the three endings.
        step("summary") { full = 1f; scope.rive!!.write(riveFull(2)) }
        step("won") { scope.rive!!.write(riveEnding(ending(10, 6), still = false)) }
        step("fewer") { scope.rive!!.write(riveEnding(ending(10, 5), still = false)) }
        step("no rounds") { scope.rive!!.write(riveEnding(ending(0, 0), still = false)) }
        assertNotEquals(0, wet)
        assertEquals(true, scope.rive?.still)
    }

    @Test
    fun theCampfireFollowsTheStreakAtNight() = campfire(dark = true, flame = listOf(0xFFB457, 0xFFD27A, 0xFFE3A0), stone = 0x31528F)

    @Test
    fun theCampfireFollowsTheStreakAtDusk() = campfire(dark = false, flame = listOf(0x5EC8FF, 0x8ADAFF, 0xB9EBFF), stone = 0x8F6273)

    /**
     * The one campfire, with the theme's own colours: 0 to 16 step by step; Beom's departure and first lap at 16 (360 frames), where its stones never
     * move and its flame never goes; 16 to 0 to 3; 5 to 0. Drawn off screen at one pixel per unit of the Tall artboard (the scene
     * starts at y 1418, 2 units per dp: the campfire's base is at 208, 1750), so the numbers do not depend on the phone.
     */
    private fun campfire(dark: Boolean, flame: List<Int>, stone: Int) {
        val r = runBlocking { loadGamesRive(context) }!!; rive = r
        val scope = StageScope()
        compose.runOnUiThread { compose.activity.setContent {
            CompositionLocalProvider(LocalFrozenMotion provides true) {
                JustStudyTheme(darkTheme = dark) { RiveGameStage(scope, r, height = 905.dp, strip = 216.dp) }
            }
        } }
        compose.waitForIdle(); Thread.sleep(400); compose.waitForIdle() // the view has bound the view model
        val buffer = RenderBuffer(822, 1810, r.worker)
        val bitmap = Bitmap.createBitmap(822, 1810, Bitmap.Config.ARGB_8888)
        fun pixels(x: IntRange, y: IntRange): IntArray {
            val w = x.last - x.first + 1; val h = y.last - y.first + 1
            return IntArray(w * h).also { bitmap.getPixels(it, 0, w, x.first, y.first, w, h) }
        }
        fun near(a: Int, b: Int, by: Int) = listOf(16, 8, 0).all { abs((a shr it and 255) - (b shr it and 255)) <= by }
        fun draw(change: () -> Unit) = compose.runOnUiThread { change(); buffer.render(r.artboard, r.stateMachine, Fit.Contain()).copyInto(bitmap) }
        fun flamePixels() = pixels(176..239, 1618..1747).count { p -> flame.any { near(p, it, 24) } }
        fun fire() = pixels(170..239, 1690..1775)
        fun stones() = pixels(120..295, 1750..1775).map { near(it, stone, 4) }
        var streak = 0
        fun streakTo(n: Int, lost: Boolean = false) { draw { scope.rive!!.write(riveStreak(streak, n, lost)) }; streak = n }
        try {
            streakTo(0)
            val out = fire()
            fun burning() = fire().zip(out).count { (now, before) -> !near(now, before, 16) } > 300
            for (n in 1..16) {
                streakTo(n)
                assertEquals("something burns at $n", n >= 2, burning())
                if (n >= 4) assertTrue("a flame at $n", flamePixels() >= 10)
            }
            // Beom sits in front of a stone and then runs past them all: the frame with him away has the most stone.
            val lap = List(360) { draw { r.stateMachine.advance((1_000_000_000L / 60).nanoseconds) }; stones() to flamePixels() }
            val base = lap.maxBy { (now, _) -> now.count { it } }.first; val seen = base.count { it }
            assertTrue("the stones at 16: $seen", seen > 500)
            lap.forEachIndexed { f, (now, flames) ->
                assertTrue("the stones moved, frame $f", now.indices.count { now[it] && !base[it] } <= 15)
                assertTrue("no flame, frame $f", flames >= 100)
            }
            val whole = lap.count { (now, _) -> now.count { it } > seen * 0.95 } // Beom covers them only while he is there
            assertTrue("the stones are whole in $whole frames of 360", whole >= 100)
            streakTo(0, lost = true); assertFalse("out after 16", burning())
            streakTo(3); assertTrue("relit at 3", burning())
            streakTo(5); assertTrue("a flame at 5", burning() && flamePixels() >= 10)
            streakTo(0, lost = true); assertFalse("out after 5", burning())
        } finally { compose.runOnUiThread { buffer.close() } }
    }
}
