package com.dero.juststudykorean.korean.games

import kotlin.random.Random

// D0201-11: Memory Flip's last pair opens Beom's question ("Let's see if you learned"). Pure, tested on the JVM.

/** The streak (before the round) from which Beom asks two questions instead of one. */
const val BEOM_TWO_QUESTIONS_AT = 10

/**
 * One of Beom's questions about the round's words. [item]: the asked word (an index of the round's items); [koreanAsks]: the word
 * shows in Korean and the options are meanings, else the meaning shows and the options are Korean; [options]: 3 item indexes,
 * the answer and 2 other pairs of the round, shuffled.
 */
data class BeomQuestion(val item: Int, val koreanAsks: Boolean, val options: List<Int>)

/** 1 question, or 2 (different words) when the streak before this round is [BEOM_TWO_QUESTIONS_AT] or more. */
fun beomQuestionCount(streakBefore: Int) = if (streakBefore >= BEOM_TWO_QUESTIONS_AT) 2 else 1

/**
 * The questions of a round. The options come from the round itself, whose words already have different senses
 * (distinctSenses); a shown text that repeats the answer's is skipped anyway, so two options never read the same.
 */
fun beomQuestions(spec: RoundSpec.MemoryFlip, count: Int, random: Random): List<BeomQuestion> {
    val items = spec.items
    return items.indices.shuffled(random).take(count).map { asked ->
        val koreanAsks = random.nextBoolean()
        fun shown(i: Int) = if (koreanAsks) items[i].meaning else items[i].korean
        val others = items.indices.filter { it != asked }.shuffled(random).distinctBy { shown(it) }.filter { shown(it) != shown(asked) }.take(2)
        BeomQuestion(asked, koreanAsks, (others + asked).shuffled(random))
    }
}

/**
 * The round's result once Beom's questions are answered ([picks]: the item chosen for each question, in order; it stops at the
 * first wrong one). All right: won, [RoundResult.asked] the asked words. A wrong one: lost; that word is failed and the ribbon
 * shows (your pick, the answer). [failed]: the words already failed on the board (3 wrong tries).
 */
fun beomResult(spec: RoundSpec.MemoryFlip, attempts: Int, failed: List<String>, questions: List<BeomQuestion>, picks: List<Int>): RoundResult {
    val asked = questions.take(picks.size).map { spec.items[it.item].key }
    val wrong = questions.zip(picks).firstOrNull { (q, p) -> q.item != p }
        ?: return RoundResult(Outcome.WON, attempts, 0, spec.targets, failed, asked = asked)
    val (q, pick) = wrong
    val answer = spec.items[q.item]
    val yours = if (q.koreanAsks) spec.items[pick].meaning else spec.items[pick].korean
    return RoundResult(
        Outcome.LOST, attempts + 1, 0, spec.targets, (listOf(answer.key) + failed).distinct(),
        errors = listOf(yours to "${answer.korean} — ${answer.meaning}"), asked = asked,
    )
}
