package com.dero.juststudykorean.ui.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.emptyFlow
import com.dero.juststudykorean.data.ai.NotesAi
import com.dero.juststudykorean.ai.NanoStatus
import com.dero.juststudykorean.ai.NanoState
import com.dero.juststudykorean.ai.NanoModel
import com.dero.juststudykorean.ai.NanoGate
import com.dero.juststudykorean.ai.AppForeground
import com.dero.juststudykorean.data.documents.DocumentFiles
import com.dero.juststudykorean.data.documents.DocumentIndexer
import com.dero.juststudykorean.data.documents.DocumentRepository
import com.dero.juststudykorean.data.notes.ExistingNote
import com.dero.juststudykorean.data.notes.NotesBook
import com.dero.juststudykorean.data.notes.NotesPdfWriter
import com.dero.juststudykorean.data.processing.ProcessingQueue
import com.dero.juststudykorean.data.reader.NoteExample
import com.dero.juststudykorean.data.reader.ReaderRepository
import com.dero.juststudykorean.data.teacher.TeacherService
import com.dero.juststudykorean.korean.extractPairs
import com.dero.juststudykorean.korean.notes.NoteEntry
import com.dero.juststudykorean.korean.notes.NoteKind
import com.dero.juststudykorean.ui.testing.GoldenApp
import com.dero.juststudykorean.ui.testing.finish
import com.dero.juststudykorean.ui.testing.idleUntil
import com.dero.juststudykorean.korean.notes.NoteTemplate
import com.dero.juststudykorean.pdf.PageContent
import com.dero.juststudykorean.pdf.ParsedDocument
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import java.io.File

/** FASE_14_PLAN PR 3: Write a Note → Where It Goes by rules, on the synthetic fixture (never your notes, D14-8). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], shadows = [TextPdf::class], instrumentedPackages = ["com.dero.juststudykorean.data.notes"])
class NotesFlowTest {
    private val app = GoldenApp()
    private val files = DocumentFiles(app.context)
    private var full = false
    private val indexer = DocumentIndexer(app.db, app.clock, app.progress, app.notes, files)
    private val queue = ProcessingQueue(app.db, app.clock, app.progress, files, indexer, reader = { pdf -> if (full) throw java.io.IOException("No space left on device") else read(pdf) })
    private val book = NotesBook(
        app.context, app.db, app.clock, app.notes, files, DocumentRepository(app.db, app.clock, app.notes, files, indexer, app.flashcards, queue),
        queue, app.flashcards, app.prefs, NotesPdfWriter(),
    )
    private val reader = ReaderRepository(app.db, files, app.flashcards, TeacherService(app.db))
    private val draft = NotesDraft()
    private val vms = mutableListOf<ViewModel>()

    /** Closed before the database: their work still going would fail the next test (A17). */
    private fun <T : ViewModel> T.kept() = also { vms += it }

    /** Nano on the JVM: [reply] for each prompt (invented answers); Unavailable when [status] says so. */
    private class Fake(val status: NanoStatus = NanoStatus.Available, val reply: (String) -> String = { "" }) : NanoModel {
        val asked = mutableListOf<String>()
        override suspend fun status() = status
        override fun download() = emptyFlow<NanoStatus>()
        override suspend fun generate(system: String, prompt: String, maxTokens: Int, temperature: Float?) = reply(prompt).also { asked += prompt }
    }

    private fun ai(model: Fake): NotesAi {
        AppForeground.visible = true
        val state = NanoState(model).also { it.refresh() }
        runTest { state.status.first { it == model.status } }
        return NotesAi(NanoGate(model, state) { false })
    }

    private val off = ai(Fake(NanoStatus.Unavailable))

    /** The gate's 2 s between calls is a delay on the main looper: Robolectric's clock moves only when told. */
    private fun advance() = org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(250))

    @After
    fun close() {
        vms.forEach { it.finish() }
        app.close()
    }

    @Test
    fun checkSplitsSortsAndFindsWhatYouHave() {
        val pattern = runBlocking { app.db.grammarPointsDao().all().first() }.pattern
        val word = runBlocking { app.db.documentsDao().all().filter { it.status == "ready" }.flatMap(app.notes::chunks).flatMap(::extractPairs).first { ' ' !in it.korean }.korean }
        val vm = NoteWriteViewModel(book, reader, draft).kept()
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
        val vm = NoteWriteViewModel(book, reader, draft).kept()
        vm.setText((1..11).joinToString("\n\n") { "사과 $it" })
        assertTrue(vm.state.value.tooMany && !vm.state.value.canCheck)
        vm.setText("only English")
        assertTrue(vm.state.value.noKorean && !vm.state.value.canCheck)
    }

    @Test
    fun addTakesOnlyTheReadyOnesAndTheRestStay() {
        draft.items = listOf(NoteItem(NoteKind.Word, "기린", "giraffe"), NoteItem(NoteKind.Word, "하마"), NoteItem(NoteKind.Grammar, "-지만", "but", existing = ExistingNote(1, "a.pdf", 2)))
        val vm = NoteSuggestViewModel(book, draft, off).kept()
        vm.add()
        assertEquals("on screen until they are saved", 3, vm.state.value.items.size)
        idleUntil { !vm.state.value.saving }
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

    @Test
    fun nanoFillsOnlyWhatIsMissingInOrderAndAddWaitsForYou() {
        val model = Fake { p ->
            if ("\"기린\"" in p) "{\"context\": \"At the zoo.\"}"
            else "{\"kind\": \"sentence\", \"meaning\": \"It is raining\", \"context\": \"Said when you look outside.\"}"
        }
        draft.items = listOf(NoteItem(NoteKind.Word, "기린", "giraffe", key = 0), NoteItem(NoteKind.Word, "비가 와요", key = 1, kindByRules = false))
        val vm = NoteSuggestViewModel(book, draft, ai(model)).kept()
        idleUntil(20_000) { advance(); vm.state.value.items.all { !it.thinking } && vm.state.value.items[1].ai.isNotEmpty() }
        val (giraffe, rain) = vm.state.value.items
        assertEquals("your meaning stays yours", "giraffe", giraffe.meaning)
        assertEquals(setOf(AiField.Context), giraffe.ai)
        assertEquals(NoteKind.Sentence, rain.kind)
        assertEquals("It is raining" to setOf(AiField.Meaning, AiField.Context), rain.meaning to rain.ai)
        assertTrue("in order", model.asked[0].contains("기린") && model.asked[1].contains("비가 와요"))
        assertEquals("Add waits for your decision (D14-3)", listOf(ItemStatus.NeedsYou, ItemStatus.NeedsYou), vm.state.value.items.map { it.status })

        vm.decide(0, AiField.Context, clear = false)
        vm.decide(1, AiField.Meaning, clear = false)
        vm.decide(1, AiField.Context, clear = true)
        val (kept, cleared) = vm.state.value.items
        assertEquals("At the zoo." to ItemStatus.Ready, kept.context to kept.status)
        assertEquals("" to ItemStatus.Ready, cleared.context to cleared.status)
    }

    @Test
    fun whenNanoCantHelpTheFieldsStayYours() {
        draft.items = listOf(NoteItem(NoteKind.Word, "기린", key = 0))
        val unavailable = NoteSuggestViewModel(book, draft, off).kept()
        idleUntil { unavailable.state.value.items[0].aiOff }
        val korean = NoteSuggestViewModel(book, draft, ai(Fake { "{\"meaning\": \"기린\", \"context\": \"기린\"}" })).kept()
        idleUntil(20_000) { advance(); korean.state.value.items[0].aiOff }
        assertEquals("nothing with Hangul passes", "" to emptySet<AiField>(), korean.state.value.items[0].meaning to korean.state.value.items[0].ai)
    }

    private fun suggest(vararg pieces: String): NoteSuggestViewModel {
        val write = NoteWriteViewModel(book, reader, draft).kept()
        write.setText(pieces.joinToString("\n\n"))
        write.check()
        idleUntil { write.state.value.checked }
        return NoteSuggestViewModel(book, draft, off).kept()
    }

    @Test
    fun aNoteThatCouldNotBeSavedIsStillOnScreen() {
        val vm = suggest("기린 = giraffe")
        full = true
        vm.add()
        idleUntil { vm.state.value.error != null }
        assertEquals("Couldn't save your notes. Nothing changed." to listOf("기린"), vm.state.value.error to vm.state.value.items.map { it.korean })
        assertEquals(null, draft.snackbar)
        full = false
        vm.add()
        idleUntil { vm.state.value.done }
        assertEquals(listOf("기린"), runBlocking { book.entries() }.map { it.korean })
        assertEquals("nothing left to write again", "", NoteWriteViewModel(book, reader, draft).kept().state.value.text)
    }

    /** You leave while it saves and it fails: My Notes says so and Write a Note opens with the text. */
    @Test
    fun ifYouLeftAndItCouldNotBeSavedTheTextWaitsInWriteANote() {
        val said = mutableListOf<String>()
        val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined)
        scope.launch { book.messages.collect { said += it } }
        val vm = suggest("기린 = giraffe")
        full = true
        vm.add()
        vm.viewModelScope.cancel() // the screen goes
        idleUntil { said.isNotEmpty() }
        scope.cancel()
        assertEquals(listOf("Couldn't save your notes. Nothing changed."), said)
        assertEquals("기린 = giraffe", NoteWriteViewModel(book, reader, draft).kept().state.value.text)
    }

    @Test
    fun backKeepsTheTextAndWhatYouFilledIn() {
        val vm = suggest("기린 = giraffe", "하마")
        vm.update(1) { it.copy(meaning = "hippo") }
        vm.toWrite()
        val write = NoteWriteViewModel(book, reader, draft).kept()
        assertEquals("기린 = giraffe\n\n하마", write.state.value.text)
        write.check()
        idleUntil { write.state.value.checked }
        assertEquals(listOf("giraffe", "hippo"), draft.items.map { it.meaning })
        assertEquals("only once", "", NoteWriteViewModel(book, reader, draft).kept().state.value.text)
    }

    /** What was already added doesn't come back with the text: it would be added twice. */
    @Test
    fun backAfterAddingSomeBringsOnlyTheRest() {
        val vm = suggest("기린 = giraffe", "하마")
        vm.add()
        idleUntil { !vm.state.value.saving }
        vm.toWrite()
        assertEquals("하마", draft.text)
    }

    @Test
    fun discardAsksWhenThereAreNotesAndLeavesNothing() {
        val vm = suggest("기린 = giraffe")
        assertTrue(vm.state.value.asks)
        assertFalse("editing without changes", SuggestUi(vm.state.value.items, editing = true).asks)
        vm.discard()
        assertTrue(vm.state.value.done)
        assertEquals("", NoteWriteViewModel(book, reader, draft).kept().state.value.text)
    }

    /** What [TextPdf] wrote, as the reader gives it: a page per note, after the cover. */
    private fun read(pdf: File): ParsedDocument {
        val pages = pdf.readText().removePrefix("%PDF-1.4\n").split("\u000c").mapIndexed { i, t -> PageContent(i + 1, t, emptyList(), t.lines().first().removePrefix("## "), emptyList(), 0, t.length) }
        return ParsedDocument(pages.size, pages, pages.sumOf { it.charCount }, 0, 0, emptyList())
    }
}

/** Robolectric can't write a PDF: the notes as text, a form feed between pages. */
@Implements(NotesPdfWriter::class)
class TextPdf {
    @Implementation
    fun write(entries: List<NoteEntry>, out: File) =
        out.writeText("%PDF-1.4\n" + (listOf("Notes") + entries.map { e -> NoteTemplate.render(e).let { (listOf("## " + it[0]) + it.drop(1)).joinToString("\n") } }).joinToString("\u000c"))
}
