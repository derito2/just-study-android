package com.dero.juststudykorean.korean

import com.dero.juststudykorean.korean.teacher.MemoryStore
import com.dero.juststudykorean.korean.teacher.Teacher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** D0238-5: a point of your notes is found by its name, without the clarification or by any of its forms. Invented notes only. */
class TeacherNamesTest {
    private val names = listOf("놀다 (uses)", "받침 (final ㄱ)", "Loanwords (차용어)", "보다 (try / compare)", "매- (每) / 매X일 / 매X주", "김 / -(으)ㄴ 김", "이/가")
    private val teacher = Teacher(
        MemoryStore(
            names.mapIndexed { i, n -> Chunk(9, "notes.pdf", 1, i, "${i + 1}. $n", n, "grammar", "mixed", "${i + 1}. $n\nMeaning: meaning number $i\nExamples:\n저는 학교에 가요\nExplanation:\nEither is fine.") } +
                Chunk(9, "notes.pdf", 2, 20, "Words", "Words", "vocabulary", "mixed", "1. 이 = Tooth\n2. 우유 = Milk\n3. 놀이터 = Playground\n아이들이 놀이터에서 놀아요. = The children play at the playground."),
        ),
    )

    @Test
    fun theNotesAreReadAsPoints() = assertEquals(names, teacher.index().points.map { it.second.pattern })

    private fun finds(question: String, i: Int) = teacher.ask(question).let { a -> assertTrue("$question: ${a.promptVersion} ${a.answer}", a.promptVersion == "grammar.v1" && "meaning number $i" in a.answer) }

    @Test
    fun withoutTheClarification() {
        finds("What does 놀다 mean?", 0); finds("What does 받침 mean?", 1); finds("What does Loanwords mean?", 2); finds("What does 차용어 mean?", 2); finds("보다", 3)
    }

    @Test
    fun byAnyOfItsForms() {
        finds("What does 매- mean?", 4); finds("What does 매X일 mean?", 4); finds("What does 매X주 mean?", 4); finds("What does 김 mean?", 5); finds("What does -(으)ㄴ 김 mean?", 5)
    }

    @Test
    fun byItsWholeTitle() = names.forEachIndexed { i, n -> finds("What does $n mean?", i) }

    @Test
    fun aWordOfYoursComesBeforeAFormOfAPoint() {
        assertEquals("entry.v1", teacher.ask("What does 이 mean?").promptVersion)
        assertTrue("Tooth" in teacher.ask("What does 이 mean?").answer)
    }
}
