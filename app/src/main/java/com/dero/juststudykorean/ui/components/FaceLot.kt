package com.dero.juststudykorean.ui.components

import kotlin.random.Random

/** Which of [size] drawings comes out: any, but never the last one again. It lives in memory, as long as the process. */
class FaceLot(private val size: Int, private val random: Random = Random.Default) {
    private var last = -1

    fun next(): Int {
        last = if (last < 0) random.nextInt(size) else (last + 1 + random.nextInt(size - 1)) % size
        return last
    }
}
