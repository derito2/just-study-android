package com.dero.juststudykorean.ui.games

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.games.SessionState
import com.dero.juststudykorean.korean.games.CrossEntry
import com.dero.juststudykorean.korean.games.RoundSpec
import com.dero.juststudykorean.korean.games.wordleJamo
import com.dero.juststudykorean.ui.games.GamesScreenshotTest.Companion.Games
import com.dero.juststudykorean.ui.games.GamesScreenshotTest.Companion.REF
import com.dero.juststudykorean.ui.games.GamesScreenshotTest.Companion.snap
import com.dero.juststudykorean.ui.games.minigames.CrosswordGame
import com.dero.juststudykorean.ui.games.minigames.HangulWordleGame
import com.dero.juststudykorean.ui.games.minigames.GamesSpeech
import com.dero.juststudykorean.ui.games.minigames.LocalGamesSpeech
import com.dero.juststudykorean.ui.testing.FakeKoreanSpeech
import com.dero.juststudykorean.korean.games.RunnerQuestion
import com.dero.juststudykorean.korean.grammar.Ending
import androidx.compose.runtime.CompositionLocalProvider
import com.dero.juststudykorean.ui.games.stage.StageScope
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** design/beta.md 7 (FASE_11_PLAN PR 10 and 11): Hangul Wordle, Crossword, Conjugation Runner and Speak It, in the scene and mid-round, light and dark. Invented content. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class NewGamesScreenshotTest {
    private val school = GameFixtures.school
    private val wordle = RoundSpec.HangulWordle(2, school, wordleJamo("학교", 5)!!, 6, null)
    private val cross = RoundSpec.Crossword(
        2, 3, 3,
        listOf(
            CrossEntry(school, 0, 0, true, 1), CrossEntry(GameFixtures.word("교실", "Classroom"), 0, 1, false, 2),
            CrossEntry(GameFixtures.word("실수", "Mistake"), 1, 1, true, 3), CrossEntry(GameFixtures.word("수박", "Watermelon"), 1, 2, false, 4),
        ),
        emptySet(),
    )

    @Composable
    private fun Board(content: @Composable () -> Unit) = Box(Modifier.background(MaterialTheme.colorScheme.background).padding(16.dp)) { content() }

    @Test fun wordle() = snap("games_hangul_wordle") { Games(SessionState.Playing(REF, wordle)) }
    @Test fun wordleDark() = snap("games_hangul_wordle_dark", dark = true) { Games(SessionState.Playing(REF, wordle)) }
    @Test fun wordleGuesses() = snap("games_hangul_wordle_guesses") { Board { HangulWordleGame(wordle.copy(level = 1, firstSyllable = "학"), false, {}, StageScope(), initial = listOf("가족", "학과")) } }
    @Test fun wordleGuessesDark() = snap("games_hangul_wordle_guesses_dark", dark = true) { Board { HangulWordleGame(wordle, false, {}, StageScope(), initial = listOf("가족", "학과")) } }
    @Test fun crossword() = snap("games_crossword") { Games(SessionState.Playing(REF, cross)) }
    @Test fun crosswordDark() = snap("games_crossword_dark", dark = true) { Games(SessionState.Playing(REF, cross)) }
    @Test fun crosswordFilled() = snap("games_crossword_filled") { Board { CrosswordGame(cross, false, {}, StageScope(), initial = mapOf(0 to "학", 1 to "교", 4 to "실")) } }
    @Test fun crosswordOpen() = snap("games_crossword_open") { Board { CrosswordGame(cross, false, {}, StageScope(), initial = mapOf(0 to "학")) } }
    @Test fun crosswordOpenDark() = snap("games_crossword_open_dark", dark = true) { Board { CrosswordGame(cross, false, {}, StageScope(), initial = mapOf(0 to "학")) } }
    @Test fun crosswordFilledDark() = snap("games_crossword_filled_dark", dark = true) { Board { CrosswordGame(cross, false, {}, StageScope(), initial = mapOf(0 to "학", 1 to "교", 4 to "실")) } }

    // D0201-10: six words (the most), with the longest clue of the goldens' length (invented text), light, dark and at 130 %.
    private val longClue = "To be careful about something and pay close attention"
    private val six: RoundSpec.Crossword = run {
        val bank = com.dero.juststudykorean.korean.games.GameBank(listOf(
            "가방" to "Bag", "가수" to "Singer", "가구" to "Furniture", "수박" to "Watermelon", "박수" to "Applause", "수영" to "Swimming",
            "영어" to "English", "어머니" to "Mother", "머리" to "Head", "리본" to "Ribbon", "사자" to "Lion", "자리" to "Seat",
            "기차" to "Train", "차표" to "Ticket", "표지" to "Cover", "지도" to "Map", "도시" to "City", "시계" to "Clock",
        ).map { (k, m) -> GameFixtures.word(k, m) }, emptyList())
        val spec = (0 until 500).firstNotNullOf { seed ->
            (com.dero.juststudykorean.korean.games.rounds.CrosswordRounds.build(com.dero.juststudykorean.korean.games.RoundContext(bank, 2, kotlin.random.Random(seed))) as RoundSpec.Crossword?)
                ?.takeIf { it.entries.size == 6 }
        }
        spec.copy(entries = spec.entries.mapIndexed { i, e -> if (i == 0) e.copy(item = e.item.copy(meaning = longClue)) else e })
    }
    @Test fun crosswordSix() = snap("games_crossword_six") { Games(SessionState.Playing(REF, six)) }
    @Test fun crosswordSixDark() = snap("games_crossword_six_dark", dark = true) { Games(SessionState.Playing(REF, six)) }
    @Test fun crosswordSix130() = snap("games_crossword_six_130", fontScale = 1.3f) { Games(SessionState.Playing(REF, six)) }

    // D0201-9: Same or different, answered, with a long word and the longest meaning: cards that grow, never cut.
    private val sameLong = RoundSpec.SoundDetective.SameOrDifferent(1, com.dero.juststudykorean.korean.games.SoundWord("조심스럽다", longClue, null, true), com.dero.juststudykorean.korean.games.SoundWord("풀", "Grass", null, true), "the first sound", 0.85f, 700)
    @Test fun soundSameAnswered() = snap("games_sound_same_answered") { Board { androidx.compose.foundation.layout.Column { com.dero.juststudykorean.ui.games.minigames.SameOrDifferent(sameLong, com.dero.juststudykorean.ui.games.pieces.Speaker(null), true, false) { _, _ -> } } } }
    @Test fun soundSameAnswered130() = snap("games_sound_same_answered_130", fontScale = 1.3f) { Board { androidx.compose.foundation.layout.Column { com.dero.juststudykorean.ui.games.minigames.SameOrDifferent(sameLong, com.dero.juststudykorean.ui.games.pieces.Speaker(null), true, false) { _, _ -> } } } }
    @Test fun soundSameAnsweredDark() = snap("games_sound_same_answered_dark", dark = true) { Board { androidx.compose.foundation.layout.Column { com.dero.juststudykorean.ui.games.minigames.SameOrDifferent(sameLong, com.dero.juststudykorean.ui.games.pieces.Speaker(null), true, false) { _, _ -> } } } }

    private val runner = RoundSpec.ConjugationRunner(1, listOf(RunnerQuestion(GameFixtures.word("먹다", "To eat"), Ending.PoliteAeo, listOf("먹아요", "먹어요", "먹었어요", "먹고", "먹으면"), "먹어요")), 7000) // GA-41: 5 options
    private val speak = RoundSpec.SpeakIt(1, school)

    @Composable
    private fun WithSpeech(content: @Composable () -> Unit) = CompositionLocalProvider(LocalGamesSpeech provides GamesSpeech(FakeKoreanSpeech())) { content() }

    @Test fun conjugationRunner() = snap("games_conjugation_runner") { Games(SessionState.Playing(REF, runner)) }
    @Test fun conjugationRunnerDark() = snap("games_conjugation_runner_dark", dark = true) { Games(SessionState.Playing(REF, runner)) }
    @Test fun speakIt() = snap("games_speak_it") { WithSpeech { Games(SessionState.Playing(REF, speak)) } }
    @Test fun speakItDark() = snap("games_speak_it_dark", dark = true) { WithSpeech { Games(SessionState.Playing(REF, speak)) } }
}
