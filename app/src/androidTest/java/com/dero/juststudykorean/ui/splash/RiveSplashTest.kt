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

/** design/splash.md: the seven Rive scenes load with the real runtime on the phone, with the colours of both themes, and a broken or missing one is skipped. */
@RunWith(AndroidJUnit4::class)
class RiveSplashTest {
    private val inst = InstrumentationRegistry.getInstrumentation()
    private val worker = startRive(inst.targetContext)!!

    @After
    fun close() = worker.release("RiveSplashTest", "done")

    @Test
    fun theSevenScenesLoadWithTheColoursOfBothThemes() = runBlocking<Unit> {
        for (name in SplashScenes.keys) {
            val scene = loadRiveScene(inst.targetContext, worker, listOf(name))
            assertNotNull(name, scene)
            assertEquals(name, scene!!.name)
            assertEquals("$name light", "Claro", scene.colors(dark = false).getName())
            assertEquals("$name dark", "Oscuro", scene.colors(dark = true).getName())
            scene.close()
        }
    }

    @Test
    fun aBrokenSceneIsSkipped() = runBlocking<Unit> {
        // The test APK carries splash/broken.riv: not a Rive file. It never throws, it gives null.
        assertNull(loadRiveScene(inst.context, worker, listOf("broken")))
        val scene = loadRiveScene(inst.targetContext, worker, listOf("missing", "2_pelota"))
        assertEquals("2_pelota", scene?.name)
        scene?.close()
    }
}
