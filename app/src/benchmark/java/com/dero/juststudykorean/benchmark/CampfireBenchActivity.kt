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
import com.dero.juststudykorean.data.games.SessionSummary
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay

/**
 * Benchmark build only (GA-34): Games on a Word Match round with a streak of 15, so the macrobenchmark can measure the
 * scene with the biggest campfire (no session reaches 15 by itself in a test). Invented words; nothing is saved.
 * Extra "light": the light theme (phase 17, the sunset). Extra "streak" (phase 19C): 16 for the run to the city; 15 by default.
 * Extra "canvas" (phase 19C): the Canvas scene instead of Rive.
 * Phase 19C-2: extra "opening" (ms): the opening plays and the session is ready after that long (0: at once, A8; 1000: asleep, then
 * awake). Extra "ended" ("won", "fewer" or "zero"): the summary of 10 rounds with 7 or 3 won, or of none. Extra "game" ("memory",
 * "builder", "path", "sentence", "hangman" or "recall"; Word Match by default): that round, with invented words, to see the 5 touches of D19-12.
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
        val opening = intent.getIntExtra("opening", -1).coerceAtMost(10_000) // -1: no opening
        val ended = intent.getStringExtra("ended")
        val school = words[2]
        val cat = words[4]
        val sentence = GameItem("s:저는학교에가요", ItemKind.SENTENCE, "저는 학교에 가요.", listOf("저는 학교에 가요."), "I go to school", "저는학교에가요".map { it.toString() }, 1, "bench", 1)
        val picked = when (intent.getStringExtra("game")) {
            "memory" -> RoundSpec.MemoryFlip(1, words.take(4), words.take(4).indices.flatMap { listOf(it to false, it to true) }.shuffled(kotlin.random.Random(3)), 4, 1000)
            "builder" -> RoundSpec.HangulBuilder(1, school, 1, listOf('ㄱ', 'ㅛ'), listOf('ㅛ', 'ㅋ', 'ㄱ', 'ㅠ'))
            "path" -> RoundSpec.WordPath(1, cat, 3, listOf("고", "양", "이", "사", "과", "우", "유", "학", "교"), listOf(0, 1, 2))
            "sentence" -> RoundSpec.SentenceBuilder(1, sentence, listOf("가요", "저는", "학교에"), listOf("저는", "학교에", "가요"), ".", emptyList())
            "hangman" -> RoundSpec.Hangman(1, school, false, school.blocks, listOf("학", "교", "사", "과", "우", "유"))
            "recall" -> RoundSpec.WordRecall(1, words.take(5), words.take(5).reversed())
            else -> round
        }
        val playing = SessionState.Playing(SessionRef(1, 1, 3), picked)
        setContent {
            var state by remember { mutableStateOf<SessionState>(if (opening > 0) SessionState.Preparing else playing) }
            LaunchedEffect(Unit) { if (opening > 0) { delay(opening.toLong()); state = playing } }
            val (rounds, won) = when (ended) { "won" -> 10 to 7; "fewer" -> 10 to 3; "zero" -> 0 to 0; else -> 0 to 0 }
            JustStudyTheme(darkTheme = if (light) false else androidx.compose.foundation.isSystemInDarkTheme()) {
                if (ended != null) GamesContent(
                    SessionState.Ended(SessionSummary(rounds.toLong(), won.toLong(), 5, 300)), SessionCounts(rounds = rounds, won = won),
                    false, {}, {}, {}, {}, {}, {}, {}, {}, {}, openingAtStart = false, riveScene = !canvas,
                )
                else GamesContent(state, SessionCounts(streak = streak), false, {}, {}, {}, {}, {}, {}, {}, {}, {}, openingAtStart = opening >= 0, riveScene = !canvas)
            }
        }
    }
}
