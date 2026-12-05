package com.dero.juststudykorean.korean.games.rounds

import com.dero.juststudykorean.korean.games.GameItem
import com.dero.juststudykorean.korean.games.RoundFactory
import com.dero.juststudykorean.korean.games.RoundSpec

/**
 * Level 1: 3 words; 2: 4; 3: 5. Words of 1–3 blocks, each with a different first block. GA-35: the tray also brings
 * words that did not come (GA-40: level 1: 4; 2 and 3: 5), by the same rules, all shuffled together.
 */
val WordRecallRounds = RoundFactory { ctx ->
    val n = level(ctx, 3, 4, 5)
    val extra = level(ctx, 4, 5, 5)
    val chosen = mutableListOf<GameItem>()
    for (item in ctx.pick(ctx.bank.words.filter { it.blocks.size in 1..3 }, Int.MAX_VALUE)) {
        if (chosen.none { it.blocks.first() == item.blocks.first() || it.korean == item.korean }) chosen += item
        if (chosen.size == n + extra) break
    }
    if (chosen.size < n + extra) return@RoundFactory null
    val sequence = chosen.take(n)
    val tiles = shuffledNotSame(chosen, ctx.random)!!.toMutableList()
    // The sequence never shows in its order among the tiles: swap two of its words if it does.
    if (tiles.filter { it in sequence } == sequence) {
        val a = tiles.indexOf(sequence[0]); val b = tiles.indexOf(sequence[1])
        tiles[a] = sequence[1]; tiles[b] = sequence[0]
    }
    RoundSpec.WordRecall(ctx.level, sequence, tiles)
}
