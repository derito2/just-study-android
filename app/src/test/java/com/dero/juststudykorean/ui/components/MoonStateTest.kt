package com.dero.juststudykorean.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** design/barra-media-luna.md 1, 3 and 4: the catalog, the measures and the motion of the half moon, without a screen. */
class MoonStateTest {
    private val bar = 112f // 68 dp and the system buttons
    private fun moon(marked: BarDestination? = BarDestination.Library) = MoonState().apply { current = marked; measure(412f, 892f, bar) }
    private fun MoonState.settle(): Int { var n = 0; while (running) { advance(1 / 120f); check(++n < 1_000) { "it never rests" } }; return n }
    private fun MoonState.at(k: Int) = MoonPlace().also { place(k, it) }

    @Test
    fun the14IconsAreThereOnceWithoutSettingsQuizGuideOrMore() {
        val all = BarDestination.entries
        assertEquals(14, all.size)
        assertEquals(14, all.map { it.id }.toSet().size)
        assertEquals(com.dero.juststudykorean.ui.navigation.TopLevel.entries.toSet(), all.mapNotNull { it.target }.toSet())
        assertEquals(listOf("Games"), all.filter { it.target == null }.map { it.spoken })
        assertTrue(all.none { it.spoken in listOf("Settings", "Quiz Guide", "More") })
        assertEquals(listOf("Dash", "Library", "Flash", "Quiz", "Teacher", "Games", "Grammar", "Calendar", "LLab", "GLab", "Mistakes", "Reader", "MStudy", "Notes"), all.map { it.label })
        assertEquals(listOf("Listening Lab", "Grammar Lab", "My Mistakes", "Reader", "Music Study", "Notes"), all.drop(8).map { it.spoken }) // TalkBack: in full
    }

    @Test
    fun closedItIsTheBar() {
        val m = moon()
        m.freeze(0f)
        assertEquals(780f, m.edge(300f), 0.01f) // flat
        assertEquals(780f + 33f, m.edge(m.bubbleX), 0.01f) // the notch under the bubble: 2 dp down, radius 22 + 9
        for (k in 0 until 5) { assertEquals((k + 0.5f) * 412f / 5, m.at(k).x, 0.01f); assertEquals(806f, m.at(k).y, 0.01f) }
        for (k in 5 until 14) assertEquals(0f, m.at(k).alpha, 0f)
    }

    @Test
    fun openItHasTheDesignsMeasures() {
        val m = moon()
        m.freeze(1f)
        assertEquals(780f - 44f - 206f, m.edge(206f), 0.01f)
        val top = m.at(2)
        assertEquals(206f, top.x, 0.01f); assertEquals(736f - 166f, top.y, 0.01f)
        val middle = m.at(6)
        assertEquals(206f, middle.x, 0.01f); assertEquals(736f - 86f, middle.y, 0.01f)
        val bottom = m.at(9) // the second of layer 3 starts in the middle
        assertEquals(206f, bottom.x, 0.01f); assertEquals(782f, bottom.y, 0.01f)
        assertEquals("five of layer 3 are seen", 5, (8 until 14).count { m.at(it).alpha > 0.9f })
    }

    @Test
    fun theMiddleGoesAheadOfTheSides() {
        val m = moon(null)
        m.freeze(0.4f)
        assertTrue(780f - m.edge(206f) > 3 * (780f - m.edge(4f)))
    }

    @Test
    fun lettingGoGoesBySpeedAndThenByPlace() {
        assertTrue(MoonState.opens(from = 0f, at = 0.1f, speed = -0.4f))
        assertFalse(MoonState.opens(from = 0f, at = 0.9f, speed = 0.4f))
        assertTrue(MoonState.opens(from = 0f, at = 0.33f, speed = 0f))
        assertFalse(MoonState.opens(from = 0f, at = 0.31f, speed = 0f))
        assertTrue(MoonState.opens(from = 1f, at = 0.73f, speed = 0f))
        assertFalse(MoonState.opens(from = 1f, at = 0.71f, speed = 0f))
    }

    @Test
    fun itFollowsTheFingerAndResistsPastTheEnd() {
        val m = moon()
        m.pullStart(206f)
        m.pullTo(0f, 112.5f, 206f)
        repeat(60) { m.advance(1 / 120f) }
        assertEquals(0.5f, m.p, 0.01f)
        m.pullTo(0f, 600f, 206f)
        repeat(60) { m.advance(1 / 120f) }
        assertTrue(m.p in 1.05f..1.14f)
        assertFalse(m.open)
    }

    @Test
    fun itOpensClosesAndThenTheLoopStops() {
        val m = moon()
        m.openAll()
        var highest = 0f
        while (m.running) { m.advance(1 / 120f); highest = maxOf(highest, m.wave.maxOf { abs(it) }) }
        assertTrue(m.open && m.visible)
        assertEquals(1f, m.p, 0f)
        assertTrue("$highest", highest in 1f..34f)
        m.close()
        assertTrue(m.settle() < 360) // under 3 s
        assertFalse(m.open || m.visible)
        assertEquals(0f, m.p, 0f)
    }

    @Test
    fun layerThreeTurnsAllTheWayRoundAndStopsOnAnIcon() {
        val m = moon()
        m.freeze(1f)
        val middle = mutableListOf<Int>()
        repeat(6) { m.turnBy(1); m.settle(); middle += (8 until 14).single { abs(m.at(it).x - 206f) < 0.1f } }
        assertEquals(listOf(10, 11, 12, 13, 8, 9), middle)
        // With a finger and its speed: it always ends with an icon in the middle.
        m.turnTo(m.wheel, -130f)
        m.advance(1 / 60f)
        m.turnEnd(-1.3f)
        m.settle()
        assertEquals(1, (8 until 14).count { abs(m.at(it).x - 206f) < 0.1f })
    }

    @Test
    fun withoutAnimationsItJumps() {
        val m = moon().apply { reduce = true }
        m.openAll()
        assertEquals(1f, m.p, 0f)
        assertEquals(1, m.settle())
        assertTrue(m.wave.all { it == 0f } && m.clock > 1f && BarDestination.entries.all { m.popOf(it) == 1f })
        m.close()
        m.settle()
        assertFalse(m.visible)
    }

    // Games has no bar: closed, the moon's bar goes down instead of vanishing.
    @Test
    fun overAScreenWithoutBarItGoesDownAndAway() {
        val m = moon()
        m.freeze(1f)
        m.leaving = true
        m.close()
        m.settle()
        assertEquals(1f, m.gone, 0f)
        assertFalse(m.visible)
    }

    // PR C (D022-15): swapping.

    private fun MoonState.drag(from: Int, x: Float, y: Float) {
        check(lift(from, at(from).x, at(from).y))
        carry(x, y)
        repeat(60) { advance(1 / 120f) }
    }

    @Test
    fun swappingKeepsThe14WithoutRepeating() {
        var saved = emptyList<BarDestination>()
        val m = MoonState { saved = it }.apply { current = BarDestination.Library; measure(412f, 892f, bar); freeze(1f) }
        fun swap(a: Int, b: Int) {
            val (one, other) = m.slots[a] to m.slots[b]
            m.drag(a, m.at(b).x, m.at(b).y)
            assertEquals(b, m.over)
            m.drop()
            m.settle()
            assertEquals(listOf(other, one), listOf(m.slots[a], m.slots[b]))
            assertEquals(14, m.slots.toSet().size)
            assertEquals(m.slots, saved)
        }
        swap(1, 4) // in a layer
        swap(6, 2) // between layers
        swap(9, 3)
        swap(5, 10)
    }

    @Test
    fun lettingGoElsewhereOrWithoutMovingChangesNothing() {
        var saves = 0
        val m = MoonState { saves++ }.apply { measure(412f, 892f, bar); freeze(1f) }
        m.drag(6, 206f, 300f)
        assertEquals(-1, m.over)
        m.drop()
        m.settle()
        m.drag(6, m.at(6).x + 5f, m.at(6).y) // held, but still
        m.drop()
        m.settle()
        m.drag(6, m.at(2).x, m.at(2).y)
        m.close() // Back while it is held
        m.settle()
        assertEquals(BarDestination.entries, m.slots)
        assertEquals(0, saves)
        assertEquals(null, m.lifted)
    }

    // D0214-10
    @Test
    fun dashboardStaysInTheFirstPlace() {
        var saves = 0
        val m = MoonState { saves++ }.apply { measure(412f, 892f, bar); freeze(1f) }
        assertEquals(false, m.lift(0, m.at(0).x, m.at(0).y))
        assertEquals(null, m.lifted)
        m.drag(1, m.at(0).x, m.at(0).y) // another over it
        assertEquals(-1, m.over)
        m.drop()
        m.settle()
        assertEquals(BarDestination.entries, m.slots)
        assertEquals(0, saves)
    }

    @Test
    fun nearASideLayerThreeTurnsAndThenStopsOnAnIcon() = listOf(false, true).forEach { still ->
        val m = moon().apply { reduce = still; freeze(1f) }
        val before = m.wheel
        m.lift(9, m.at(9).x, m.at(9).y)
        m.carry(400f, 800f)
        repeat(120) { m.advance(1 / 120f) }
        assertTrue("${m.wheel}", m.wheel > before + 1f && m.wheel < before + 8f)
        m.carry(206f, 300f)
        m.drop()
        m.settle()
        assertEquals(1, (8 until 14).count { abs(m.at(it).x - 206f) < 0.1f })
    }

    @Test
    fun outOfLayerOneTheBarIsPlainAndBackThereItHasItsBubble() {
        val m = moon().apply { freeze(1f) }
        m.drag(1, m.at(6).x, m.at(6).y); m.drop(); m.settle()
        assertEquals(0f, m.bubbleGrown, 0f)
        m.drag(6, m.at(3).x, m.at(3).y); m.drop(); m.settle()
        assertEquals(1f, m.bubbleGrown, 0f)
        assertEquals(3f, m.bubble, 0f)
    }

    @Test
    fun aBadSavedOrderRepairsItself() {
        val first = BarDestination.entries.map { it.id }
        assertEquals(BarDestination.entries, BarDestination.order(emptyList()))
        assertEquals("dash", first.first())
        assertEquals(listOf("dash") + first.drop(1).reversed(), BarDestination.order(first.reversed()).map { it.id }) // saved before D0214-10
        val repaired = BarDestination.order(listOf("music", "gone", "", "music", "quiz")).map { it.id }
        assertEquals(listOf("dash", "music", "quiz") + (first - "dash" - "music" - "quiz"), repaired)
    }
}
