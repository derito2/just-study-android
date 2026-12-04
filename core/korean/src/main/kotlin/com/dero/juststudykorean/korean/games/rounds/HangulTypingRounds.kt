package com.dero.juststudykorean.korean.games.rounds

import com.dero.juststudykorean.korean.games.RoundFactory
import com.dero.juststudykorean.korean.games.RoundSpec
import com.dero.juststudykorean.korean.games.syllables

/** GA-13: always from the meaning. Level 1: a word, no clock; 2: a word with the clock; 3: the clock, and a word or a short sentence (up to 10 blocks). */
val HangulTypingRounds = RoundFactory { ctx ->
    if (ctx.level == 3 && ctx.random.nextBoolean()) {
        ctx.pick(ctx.bank.sentences.filter { syllables(it.korean).size <= 10 }, 1).firstOrNull()
            ?.let { return@RoundFactory RoundSpec.HangulTyping(3, it) }
    }
    val item = ctx.pick(ctx.bank.words, 1).firstOrNull() ?: return@RoundFactory null
    RoundSpec.HangulTyping(ctx.level, item)
}
