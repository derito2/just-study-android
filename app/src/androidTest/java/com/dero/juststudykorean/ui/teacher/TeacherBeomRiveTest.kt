package com.dero.juststudykorean.ui.teacher

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.dero.juststudykorean.MainActivity
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

/** D0220: Teacher's Beom loads on the phone, his inputs exist, and each face and what he does draw their own frame. */
@RunWith(AndroidJUnit4::class)
class TeacherBeomRiveTest {
    @get:org.junit.Rule val compose = createAndroidComposeRule<MainActivity>() // its content is replaced by Beom alone
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private var rive: TeacherRive? = null

    @After
    fun close() { rive?.let { r -> compose.runOnUiThread { r.close() } } }

    @Test
    fun eachFaceAndMoodDraws() {
        val r = runBlocking { loadTeacherRive(context) }
        assertNotNull("the .riv loads", r); rive = r; r!!
        val actor = runBlocking { openTeacherActor(r, 3, BeomMood.Think, peek = false) }!!
        runBlocking { withTimeout(3_000) { assertEquals(3f, actor.vm.getNumberFlow("cara").first()); for (i in listOf("piensa", "habla", "listo")) actor.vm.getBooleanFlow(i).first() } }
        compose.runOnUiThread { actor.close() }
        var mood by mutableStateOf(BeomMood.Think)
        var face by mutableIntStateOf(1)
        compose.runOnUiThread { compose.activity.setContent {
            CompositionLocalProvider(LocalFrozenMotion provides true) {
                JustStudyTheme(darkTheme = true) { Box(Modifier.fillMaxSize().wrapContentSize()) { key(face) { TeacherBeom(r, face, mood) } } }
            }
        } }
        fun frame(): Int {
            compose.waitForIdle(); Thread.sleep(400); compose.waitForIdle()
            val b = compose.onRoot().captureToImage().asAndroidBitmap()
            var h = 17
            for (y in 0 until b.height step 2) for (x in 0 until b.width step 2) h = 31 * h + b.getPixel(x, y)
            return h
        }
        val seen = mutableSetOf(frame())
        for (f in 2..7) { compose.runOnUiThread { face = f }; assertTrue("face $f", seen.add(frame())) }
        for (m in listOf(BeomMood.Answer, BeomMood.Rest)) { compose.runOnUiThread { mood = m }; assertTrue(m.name, seen.add(frame())) }
    }
}
