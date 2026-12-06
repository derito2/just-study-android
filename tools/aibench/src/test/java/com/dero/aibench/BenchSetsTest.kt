package com.dero.aibench

import com.dero.juststudykorean.korean.ai.MusicAction
import com.dero.juststudykorean.korean.ai.MusicSelection
import com.dero.juststudykorean.korean.ai.judgeApproves
import com.dero.juststudykorean.korean.ai.judgePrompt
import com.dero.juststudykorean.korean.ai.musicPrompt
import com.dero.juststudykorean.korean.ai.teacherPrompt
import com.dero.juststudykorean.korean.ai.validTeacher
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Phase 18 §1: the sets have the plan's sizes, and every prompt is the app's own (D18-5). */
class BenchSetsTest {
    @Test fun theSetsHaveThePlansSizes() {
        assertEquals(20, TEACHER.size)
        assertEquals(10, JUDGE.count { it.right })
        assertEquals(10, JUDGE.count { !it.right })
        assertEquals(30, WORDS.distinct().size)
        assertEquals(70, cases().size)
        assertEquals(70, cases().map { it.use + it.id }.distinct().size)
    }

    @Test fun thePromptsAreTheAppsOwn() {
        val c = cases()
        assertEquals(teacherPrompt(TEACHER[0].question, TEACHER[0].sources), c.first { it.id == "t1" }.prompt)
        val j = JUDGE[3]
        assertEquals(judgePrompt(j.asked, j.correct, j.given), c.first { it.id == "j4" }.prompt)
        // The app's Explain (music-3e) is music-3's first sentence: with EXAMPLES_V3 it is music-3 again.
        val explain = musicPrompt(MusicAction.Explain, MusicSelection("학교", null, null, emptyList()))
        assertTrue(explain.endsWith("Explain it to a beginner in at most 2 sentences after 'Explanation:'."))
        assertEquals(explain + EXAMPLES_V3, c.first { it.id == "e1" }.prompt)
    }

    @Test fun examplesV3IsVerbatimFromPoc7() {
        val poc = File("../../docs/poc/7-music.md").readText()
        assertTrue(poc.contains("Explain it to a beginner in at most 2 sentences after 'Explanation:'." + EXAMPLES_V3.replace("\n", "\\n")))
    }

    @Test fun eachTeacherItemCanBeAnsweredValidly() {
        // A model answer that only uses its fragment and cites [1] passes the app's validator: the sets are fair.
        val ok = "This is explained in your notes, so read the example there carefully [1]."
        TEACHER.forEach { assertNotNull(it.question, validTeacher(ok, it.sources)) }
        assertEquals(null, validTeacher("NOT_FOUND", TEACHER[0].sources))
    }

    @Test fun theJudgeAndTheExamplesAreScoredAsTheAppWould() {
        val yes = cases().first { it.id == "j1" }
        val no = cases().first { it.id == "j11" }
        assertTrue(yes.check("YES, it means the same."))
        assertFalse(no.check("YES, close enough."))
        assertTrue(no.check("NO. A pear is another fruit."))
        assertTrue(judgeApproves("YES", "an apple"))
        val e = cases().first { it.id == "e1" }
        assertTrue(e.check("Explanation: School.\nExample 1: 학교에 가요. = I go to school.\nExample 2: 학교가 커요. = The school is big."))
        assertFalse(e.check("Explanation: School.\nExample 1: hakgyo = school"))
    }
}
