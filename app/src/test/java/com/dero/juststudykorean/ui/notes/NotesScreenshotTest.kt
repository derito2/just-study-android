package com.dero.juststudykorean.ui.notes

import com.dero.juststudykorean.ui.testing.WithBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.notes.ExistingNote
import com.dero.juststudykorean.data.reader.NoteExample
import com.dero.juststudykorean.korean.notes.NoteEntry
import com.dero.juststudykorean.korean.notes.NoteKind
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.ZoneId

/** design/notes.md 2–4 (FASE_14_PLAN PR 3, rules only), light and dark, at 411 dp. Invented notes only (D14-8). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class NotesScreenshotTest {
    private val day = 1_764_633_600_000L // 2025-12-02 UTC
    private val list = NotesUi(
        loading = false,
        entries = listOf(
            NoteEntry(NoteKind.Word, "사과", "apple", created = day),
            NoteEntry(NoteKind.Grammar, "-아서/어서", "so, because", created = day + 86_400_000),
            NoteEntry(NoteKind.Sentence, "주말에 영화를 봤어요.", "I watched a movie on the weekend", created = day + 2 * 86_400_000),
            NoteEntry(NoteKind.Word, "다락", "a very small room under the roof of a traditional house", created = day + 3 * 86_400_000),
        ),
    )
    private val fromNotes = listOf(NoteExample("사과를 샀어요 = I bought apples", "Korean_Notes.pdf", 4), NoteExample("사과가 달아요", "Food.pdf", 2))
    private val word = NoteItem(NoteKind.Word, "사과", "apple", "a fruit at the market", fromNotes = fromNotes, picked = setOf(0))
    private val sentence = NoteItem(NoteKind.Sentence, "같이 먹을까요?", "Shall we eat together?", note = "polite and friendly")
    private val grammar = NoteItem(NoteKind.Grammar, "-지만", "but", structure = "- A/V + 지만", explanation = "It joins two opposite ideas.")
    private val inGrammar = grammar.copy(existing = ExistingNote(3, "Grammar_1.pdf", 5))
    private val wordHad = word.copy(existing = ExistingNote(2, "Korean_Notes.pdf", 4))
    private val batch = SuggestUi(listOf(word, NoteItem(NoteKind.Word, "하마"), inGrammar, NoteItem(NoteKind.Word, "buy milk")))

    private fun snap(name: String, dark: Boolean, content: @Composable () -> Unit) =
        captureRoboImage("src/test/screenshots/$name${if (dark) "_dark" else ""}.png") {
            CompositionLocalProvider(LocalFrozenMotion provides true) { JustStudyTheme(darkTheme = dark) { content() } }
        }

    private fun both(name: String, content: @Composable () -> Unit) { snap(name, false, content); snap(name, true, content) }
    private fun suggest(name: String, ui: SuggestUi) = both(name) { NoteSuggestContent(ui, SuggestActions()) }

    @Test fun empty() = both("notes_empty") { NotesContent(NotesUi(loading = false), false, NotesActions()) }
    @Test fun notesList() = both("notes_list") { NotesContent(list, true, NotesActions(), ZoneId.of("UTC")) }
    @Test fun write() = both("note_write") { NoteWriteContent(WriteUi("사과 = apple\n\n-지만\n\n같이 먹을까요?"), {}, {}, {}) }
    @Test fun suggestWord() = suggest("note_suggest_word", SuggestUi(listOf(word)))
    @Test fun suggestSentence() = suggest("note_suggest_sentence", SuggestUi(listOf(sentence)))
    @Test fun suggestGrammar() = suggest("note_suggest_grammar", SuggestUi(listOf(grammar)))
    @Test fun alreadyInGrammar() = suggest("note_suggest_in_grammar", SuggestUi(listOf(inGrammar)))
    @Test fun alreadyAWord() = suggest("note_suggest_word_had", SuggestUi(listOf(wordHad)))
    @Test fun batchOfFour() = suggest("note_suggest_batch", batch)
    @Test fun nanoProposes() = suggest(
        "note_suggest_nano",
        SuggestUi(listOf(NoteItem(NoteKind.Sentence, "비가 와요", "It is raining", "Said when you look outside.", ai = setOf(AiField.Meaning, AiField.Context)))),
    )
    @Test fun nanoGrammar() = suggest(
        "note_suggest_nano_grammar",
        SuggestUi(listOf(grammar.copy(explanation = "It joins two ideas that contrast.", ai = setOf(AiField.Explanation)))),
    )
    @Test fun nanoThinkingAndOff() = suggest(
        "note_suggest_nano_states",
        SuggestUi(listOf(NoteItem(NoteKind.Word, "기린", "giraffe", thinking = true), NoteItem(NoteKind.Word, "하마", aiOff = true))),
    )

    @Test fun withTheBar() = both("bar_notes") { WithBar { NotesContent(list, false, NotesActions(), ZoneId.of("UTC")) } }
}
