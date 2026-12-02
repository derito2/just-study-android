package com.dero.juststudykorean.data.notes

import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.dero.juststudykorean.korean.notes.NOTE_BODY_SIZE
import com.dero.juststudykorean.korean.notes.NoteEntry
import com.dero.juststudykorean.korean.notes.layoutNote
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

private const val A4_WIDTH = 595
private const val A4_HEIGHT = 842
private const val MARGIN = 40f

/** Hangul syllables and jamo: drawn on their own (see [drawLine]). */
private val HANGUL_RUN = Regex("[\\u1100-\\u11ff\\u3130-\\u318f\\uac00-\\ud7a3]+|[^\\u1100-\\u11ff\\u3130-\\u318f\\uac00-\\ud7a3]+")

/**
 * Measured on the OPPO (PdfDocument + MuPDF): in one drawText, the spaces and punctuation next to Hangul go out in the
 * Korean fallback font without their Unicode ("사과를샀어요�"), so each run is drawn alone in its own font. Spaces at
 * a run's edges never reach the PDF either; MuPDF finds them only from a gap of two spaces, so that is the gap left.
 */
private fun drawLine(canvas: android.graphics.Canvas, text: String, x: Float, y: Float, paint: Paint) {
    val space = paint.measureText(" ")
    var at = x
    for (run in HANGUL_RUN.findAll(text).map { it.value }) {
        val core = run.trim(' ')
        if (core.isEmpty()) { at += paint.measureText(run) + space; continue }
        val lead = run.takeWhile { it == ' ' }
        if (lead.isNotEmpty()) at += paint.measureText(lead) + space
        canvas.drawText(core, at, y, paint)
        at += paint.measureText(core)
        val trail = run.takeLastWhile { it == ' ' }
        if (trail.isNotEmpty()) at += paint.measureText(trail) + space
    }
}

/**
 * Page 1: the reader rejects a PDF whose fullest page has under 50 characters (as a scan), so this short text keeps a
 * Notes document with one short note readable. It has no Korean: no card, no grammar point comes from it.
 */
val NOTES_COVER = listOf(
    "These are the notes you wrote in Just Study, one note on each page from the next one on.",
    "Words, sentences and grammar rules you add in Beta, Notes go to Flashcards, Games, Grammar and the Quiz.",
    "To change one, edit it in Notes: the app writes this document again.",
)

/** The Notes document (FASE_14_PLAN PR 2 task 3, D14-7): A4, the system's fonts (Korean by fallback), one note per page. */
@Singleton
class NotesPdfWriter @Inject constructor() {
    fun write(entries: List<NoteEntry>, out: File) {
        val body = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.DEFAULT } // never bold: a short bold line is a heading
        val title = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.DEFAULT_BOLD }
        val width = A4_WIDTH - 2 * MARGIN
        val measure = { s: String, size: Float -> body.textSize = size; body.measureText(s) }
        val pdf = PdfDocument()
        try {
            val pages = listOf(NOTES_COVER.map { it to NOTE_BODY_SIZE }) + entries.map { e -> layoutNote(e, width, measure).map { it.text to it.size } }
            for ((i, lines) in pages.withIndex()) {
                val page = pdf.startPage(PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, i + 1).create())
                var y = MARGIN
                for ((j, line) in lines.withIndex()) {
                    val (text, size) = line
                    val paint = if (i > 0 && j == 0) title else body
                    paint.textSize = size
                    y += size * 1.5f
                    drawLine(page.canvas, text, MARGIN, y, paint)
                }
                pdf.finishPage(page)
            }
            out.outputStream().use(pdf::writeTo)
        } finally {
            pdf.close()
        }
    }
}
