package com.dero.juststudykorean.ui.splash

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

/** Phase 19B: the 12 Rive scenes (D19-22: no photo_05) load with the real runtime on the phone, and a broken or missing one is skipped. */
@RunWith(AndroidJUnit4::class)
class RiveSplashTest {
    private val inst = InstrumentationRegistry.getInstrumentation()
    private val worker = startRive(inst.targetContext)!!

    @After
    fun close() = worker.release("RiveSplashTest", "done")

    @Test
    fun theTwelveScenesLoad() = runBlocking<Unit> {
        val names = riveSceneNames(inst.targetContext).sorted()
        assertEquals(listOf("flash1", "flash2", "flash3") + ((1..10) - 5).map { "photo_%02d".format(it) }, names)
        for (name in names) {
            val scene = loadRiveScene(inst.targetContext, worker, listOf(name))
            assertNotNull(name, scene)
            assertEquals(name, scene!!.name)
            scene.close()
        }
    }

    @Test
    fun aBrokenSceneIsSkipped() = runBlocking<Unit> {
        // The test APK carries splash/broken.riv: not a Rive file. It never throws, it gives null.
        assertNull(loadRiveScene(inst.context, worker, listOf("broken")))
        val scene = loadRiveScene(inst.targetContext, worker, listOf("missing", "flash1"))
        assertEquals("flash1", scene?.name)
        scene?.close()
    }
}
