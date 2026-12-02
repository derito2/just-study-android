package com.dero.juststudykorean.ui.notes

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.documents.DocumentFiles
import com.dero.juststudykorean.data.documents.DocumentIndexer
import com.dero.juststudykorean.data.documents.DocumentRepository
import com.dero.juststudykorean.data.notes.ExistingNote
import com.dero.juststudykorean.data.notes.NotesBook
import com.dero.juststudykorean.data.notes.NotesPdfWriter
import com.dero.juststudykorean.data.processing.MuPdfReader
import com.dero.juststudykorean.data.processing.ProcessingQueue
import com.dero.juststudykorean.data.reader.NoteExample
import com.dero.juststudykorean.data.reader.ReaderRepository
import com.dero.juststudykorean.data.teacher.TeacherService
import com.dero.juststudykorean.korean.extractPairs
import com.dero.juststudykorean.korean.notes.NoteEntry
import com.dero.juststudykorean.korean.notes.NoteKind
import com.dero.juststudykorean.ui.testing.GoldenApp
import com.dero.juststudykorean.ui.testing.idleUntil
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** FASE_14_PLAN PR 3: Write a Note → Where It Goes by rules, on the synthetic fixture (never your notes, D14-8). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class NotesFlowTest {
    private val app = GoldenApp()
    private val files = DocumentFiles(app.context)
    private val indexer = DocumentIndexer(app.db, app.clock, app.progress, app.notes, files)
    private val queue = ProcessingQueue(app.db, app.clock, app.progress, files, indexer, reader = MuPdfReader())
    private val book = NotesBook(
        app.context, app.db, app.clock, app.notes, files, DocumentRepository(app.db, app.clock, app.notes, files, indexer, app.flashcards, queue),
        queue, app.flashcards, app.prefs, NotesPdfWriter(),
    )
    private val reader = ReaderRepository(app.db, files, app.flashcards, TeacherService(app.db))
    private val draft = NotesDraft()

    @After
    fun close() = app.close()

    @Test
    fun checkSplitsSortsAndFindsWhatYouHave() {
        val pattern = runBlocking { app.db.grammarPointsDao().all().first() }.pattern
        val word = runBlocking { app.db.documentsDao().all().filter { it.status == "ready" }.flatMap(app.notes::chunks).flatMap(::extractPairs).first { ' ' !in it.korean }.korean }
        val vm = NoteWriteViewModel(book, reader, draft)
        vm.setText("기린 = giraffe\n\n$pattern\n\n어디에 가요?\n\n$word\n\nno korean here")
        assertTrue(vm.state.value.canCheck)
        vm.check()
        idleUntil { vm.state.value.checked }
        val items = draft.items
        assertEquals(listOf(NoteKind.Word, NoteKind.Grammar, NoteKind.Sentence, NoteKind.Word, NoteKind.Word), items.map { it.kind })
        assertEquals("giraffe", items[0].meaning)
        assertEquals(listOf(ItemStatus.Ready, ItemStatus.InGrammar, ItemStatus.NeedsYou, ItemStatus.NeedsYou, ItemStatus.NeedsYou), items.map { it.status })
        assertNotNull("your word is already in your notes", items[3].existing)
    }

    @Test
    fun writeRefusesMoreThanTenAndNoKorean() {
        val vm = NoteWriteViewModel(book, reader, draft)
        vm.setText((1..11).joinToString("\n\n") { "사과 $it" })
        assertTrue(vm.state.value.tooMany && !vm.state.value.canCheck)
        vm.setText("only English")
        assertTrue(vm.state.value.noKorean && !vm.state.value.canCheck)
    }

    @Test
    fun addTakesOnlyTheReadyOnesAndTheRestStay() {
        draft.items = listOf(NoteItem(NoteKind.Word, "기린", "giraffe"), NoteItem(NoteKind.Word, "하마"), NoteItem(NoteKind.Grammar, "-지만", "but", existing = ExistingNote(1, "a.pdf", 2)))
        val vm = NoteSuggestViewModel(book, draft)
        vm.add()
        assertEquals(listOf("하마", "-지만"), vm.state.value.items.map { it.korean })
        assertFalse(vm.state.value.done)
        assertEquals("Added to Notes. It shows up in Flashcards, Games and Grammar in a moment.", draft.snackbar)
    }

    @Test
    fun eachKindSavesItsOwnFields() {
        val ex = listOf(NoteExample("기린이 커요 = The giraffe is tall", "a.pdf", 3))
        val word = NoteItem(NoteKind.Word, " 기린 ", "giraffe", "zoo", "x", "y", "tall", ex, setOf(0), "기린을 봤어요 → I saw a giraffe\nno korean")
        assertEquals(
            NoteEntry(NoteKind.Word, "기린", "giraffe", "zoo", examples = listOf("기린이 커요" to "The giraffe is tall", "기린을 봤어요" to "I saw a giraffe"), note = "tall"),
            word.entry(),
        )
        assertEquals(NoteEntry(NoteKind.Sentence, "기린", "giraffe", "zoo", note = "tall"), word.copy(kind = NoteKind.Sentence).entry())
        val grammar = NoteItem(NoteKind.Grammar, "-지만", "but", "ctx", "- A/V + 지만\n", "It joins.", "n")
        assertEquals(NoteEntry(NoteKind.Grammar, "-지만", "but", structure = listOf("A/V + 지만"), explanation = "It joins."), grammar.entry())
        assertEquals(grammar.entry(), NoteItem.of(grammar.entry()).entry())
    }

    @Test
    fun aGrammarPointWithOnlyAMeaningNeedsMore() {
        val bare = NoteItem(NoteKind.Grammar, "-(으)ㄹ 뻔하다", "almost did")
        assertEquals(ItemStatus.NeedsYou, bare.status)
        assertEquals("Add a structure, an explanation or an example.", bare.needs)
        assertEquals(ItemStatus.Ready, bare.copy(explanation = "Something nearly happened.").status)
    }
}
