package com.dero.juststudykorean.benchmark

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.dero.juststudykorean.data.games.SessionRef
import com.dero.juststudykorean.data.games.SessionState
import com.dero.juststudykorean.korean.games.GameItem
import com.dero.juststudykorean.korean.games.ItemKind
import com.dero.juststudykorean.korean.games.RoundSpec
import com.dero.juststudykorean.ui.games.GamesContent
import com.dero.juststudykorean.ui.games.SessionCounts
import com.dero.juststudykorean.ui.theme.JustStudyTheme

/**
 * Benchmark build only (GA-34): Games on a Word Match round with a streak of 15, so the macrobenchmark can measure the
 * scene with the biggest campfire (no session reaches 15 by itself in a test). Invented words; nothing is saved.
 * Extra "light": the light theme (phase 17, the sunset). Extra "streak" (phase 19C): 16 for the run to the city; 15 by default.
 * Extra "canvas" (phase 19C): the Canvas scene instead of Rive.
 */
class CampfireBenchActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val words = listOf("사과" to "Apple", "우유" to "Milk", "학교" to "School", "친구" to "Friend", "고양이" to "Cat")
            .map { (k, m) -> GameItem("w:$k", ItemKind.WORD, k, listOf(k), m, k.map { it.toString() }, 1, "bench", 1) }
        val round = RoundSpec.WordMatch(1, words, listOf(2, 0, 4, 1, 3), listOf(1, 3, 0, 4, 2))
        val streak = intent.getIntExtra("streak", 15).coerceIn(0, 40)
        val canvas = intent.getBooleanExtra("canvas", false) // phase 19C: the Canvas scene of before, to compare
        val light = intent.getBooleanExtra("light", false) // phase 17: the sunset scene, whatever the phone's theme
        setContent {
            JustStudyTheme(darkTheme = if (light) false else androidx.compose.foundation.isSystemInDarkTheme()) {
                GamesContent(SessionState.Playing(SessionRef(1, 1, 3), round), SessionCounts(streak = streak), false, {}, {}, {}, {}, {}, {}, {}, {}, {}, openingAtStart = false, riveScene = !canvas)
            }
        }
    }
}
