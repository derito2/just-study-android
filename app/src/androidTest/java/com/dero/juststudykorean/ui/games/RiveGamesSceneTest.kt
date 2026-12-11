package com.dero.juststudykorean.ui.games

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.activity.compose.setContent
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.dero.juststudykorean.MainActivity
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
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
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Phase 19C (D19-24, 19C-2): the Games .riv loads on the phone, every input the app writes exists, and each state draws (the game, the opening, the end). */
@RunWith(AndroidJUnit4::class)
class RiveGamesSceneTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>() // its content is replaced by the scene alone (no test-only activity)
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private var rive: GamesRive? = null

    @After
    fun close() { rive?.let { r -> compose.runOnUiThread { r.close() } } }

    private val numbers = listOf("beom/fire", "deung/fire", "dal/fire", "fire/streak", "beom/look", "dal/mood", "lanterns", "full", "beom/ending", "deung/ending")
    private val flags = listOf("beom/attention", "deung/attention", "deung/streakFlame", "deung/nervous", "beom/present", "deung/present",
        "beom/awake", "deung/awake", "dal/awake") +
        (1..5).flatMap { listOf("l$it/lit", "l$it/last") }
    private val triggers = listOf(
        "beom/correct", "beom/wrong", "beom/next", "beom/streak", "beom/glance", "beom/lost", "deung/correct", "deung/wrong",
        "deung/defend", "deung/lostBig", "dal/laugh", "dal/settle", "fire/lost", "fire/lostBig",
        "beom/sessionEnd", "deung/sessionEnd", "dal/bye", "petals", "backdrop/sway",
    )

    @Test
    fun everyInputTheAppWritesExists() = runBlocking<Unit> {
        val r = loadGamesRive(context)
        assertNotNull("the .riv loads", r); rive = r; r!!
        for (p in numbers) withTimeout(3_000) { r.vm.getNumberFlow("scene/$p").first() }
        for (p in flags) withTimeout(3_000) { r.vm.getBooleanFlow("scene/$p").first() }
        for (p in PaletteColors) withTimeout(3_000) { r.palette.getColorFlow(p).first() }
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
     * Motion off: each state's fixed frame differs from the one before (fire 2, 15, 16, the big douse, wet, 3, lanterns, dusk, A14;
     * 19C-2: the opening asleep, waking, away and A8; the petals and the sway; the summary's three endings). The opening and the end
     * write what the app writes with motion on, then the machine settles 400 ms.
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
        step("lanterns") { scope.lanterns = 3 to 2 }
        step("five lanterns") { scope.lanterns = 5 to 5 }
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
}
