package com.dero.juststudykorean.korean

import org.junit.Assert.assertEquals
import org.junit.Test

/** D0237-2: 추가 (it went in the same version) wrote "Korean = English" at the end of the page, which may be a particles group. */
class AddedWordsTest {
    private val page1 = "## Particles 1\n은/는\nTopic\n저는 학생이에요. — I am a student.\n(으)로\nBy, with\n버스로 가요. — I go by bus.\n도\nAlso, too\n물도 마셔요. — I drink water too.\n" +
        "## Particles 2\n의\nPossessive\n누나의 가방 — My sister's bag\n만\nOnly\n물만 마셔요. — I only drink water.\n에다(가)\nOnto\n벽에다가 그려요. — I draw on the wall."
    private fun chunks(added: String) = chunkDocument(1, "t.pdf", listOf(ExtractedPage(1, null, page1 + added), ExtractedPage(2, null, "## Words\n1. 사과 = Apple")))
    private val added = "\n는 = topic\n로 = by\n에다 = onto\n만 = only\n버스 = bus\n누나 = older sister"

    @Test
    fun theLastParticleKeepsItsExampleClean() {
        val (before, now) = chunks("") to chunks(added)
        assertEquals(6, before.flatMap(::extractGrammar).size)
        assertEquals(before.flatMap(::extractGrammar), now.flatMap(::extractGrammar)) // Quiz, cards, Games and Teacher
        assertEquals(before.flatMap(::referencePoints), now.flatMap(::referencePoints)) // the Grammar screen
    }

    @Test
    fun yourWordsStayAndAParticleAlreadyReadIsNotRepeated() {
        assertEquals(listOf("버스" to "bus", "누나" to "older sister", "사과" to "Apple"), chunks(added).flatMap(::extractPairs).map { it.korean to it.english })
    }
}
