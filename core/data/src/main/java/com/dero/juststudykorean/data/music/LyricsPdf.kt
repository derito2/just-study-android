package com.dero.juststudykorean.data.music

import com.dero.juststudykorean.korean.music.LyricsError
import com.dero.juststudykorean.korean.music.LyricsResult
import com.dero.juststudykorean.korean.music.parseLyrics
import com.dero.juststudykorean.pdf.ParsedDocument
import com.dero.juststudykorean.pdf.PdfError
import com.dero.juststudykorean.pdf.PdfParser
import java.io.File

/** A PDF's lyrics through :core:pdf (design/music.md §3.1): no text (or a scan) is NoText; corrupt or locked, Unreadable. */
fun readLyricsPdf(file: File): LyricsResult = try {
    lyricsOf(PdfParser.parse(file))
} catch (e: PdfError.Corrupt) {
    LyricsResult.Error(LyricsError.Unreadable)
} catch (e: PdfError) {
    LyricsResult.Error(LyricsError.NoText)
}

internal fun lyricsOf(doc: ParsedDocument): LyricsResult = parseLyrics(doc.pages.joinToString("\n") { it.text }, withHeader = false)
