package com.dero.juststudykorean.data.notes

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.dero.juststudykorean.korean.ExtractedPage
import com.dero.juststudykorean.korean.chunkDocument
import com.dero.juststudykorean.korean.notes.NoteTemplate
import com.dero.juststudykorean.pdf.PdfParser
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * FASE_14_PLAN PR 2 task 4, on the phone: render → PDF (PdfDocument, the system's Korean font) → PdfParser (MuPDF) →
 * the reader gives the 30 invented notes back the same, in the 3 kinds. Never the owner's notes (D14-8).
 */
@RunWith(AndroidJUnit4::class)
class NotesPdfRoundTripTest {
    @Test
    fun thirtyNotesComeBackTheSameThroughAPdf() {
        val entries = NOTES_30.map(NoteTemplate::normalize)
        val file = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "notes-round-trip.pdf")
        try {
            NotesPdfWriter().write(entries, file)
            val parsed = PdfParser.parse(file)
            assertEquals(entries.size + 1, parsed.pageCount)
            val pages = parsed.pages.map { p -> ExtractedPage(p.pageNumber, p.section, p.text, p.tables.map { it.text }) }
            val chunks = chunkDocument(7, "Notes.pdf", pages)
            val back = (2..parsed.pageCount).map { n -> NoteTemplate.read(chunks.filter { it.pageNumber == n }) }
            val diffs = entries.zip(back).filter { (e, b) -> e != b }.map { (e, b) -> "$e\n  → $b" }
            assertEquals(diffs.joinToString("\n"), 0, diffs.size)
            assertEquals("the cover is no note", null, NoteTemplate.read(chunks.filter { it.pageNumber == 1 }))
        } finally {
            file.delete()
        }
    }
}
