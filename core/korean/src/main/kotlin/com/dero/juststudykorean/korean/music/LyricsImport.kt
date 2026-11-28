package com.dero.juststudykorean.korean.music

import java.text.Normalizer

// Music Study's import (FASE_12_PLAN PR 1 task 3, design/music.md §3): pasted text, a .txt or a PDF's text, as lines.

const val MAX_SONG_LINES = 400

data class ImportedLyrics(val title: String?, val artist: String?, val lines: List<LyricLine>)

/** NoText and Unreadable come from a PDF or a file (design/music.md §3.1's errors). */
enum class LyricsError { Empty, TooLong, NoText, Unreadable }

sealed interface LyricsResult {
    data class Ok(val lyrics: ImportedLyrics) : LyricsResult
    data class Error(val reason: LyricsError) : LyricsResult
}

private val ZERO_WIDTH = Regex("[\\u200b\\u200c\\u200d\\u2060\\ufeff]")
private val SPACES = Regex("[\\s\\u00a0\\u3000]+")

/**
 * NFC, any line end, runs of spaces as one; an empty line is a stanza break (several count once). [withHeader]: a
 * first line "Title - Artist" fills those fields and leaves the lyrics (a .txt or PDF, not pasted text).
 */
fun parseLyrics(text: String, withHeader: Boolean): LyricsResult {
    val all = Normalizer.normalize(text, Normalizer.Form.NFC).replace(ZERO_WIDTH, "").split("\r\n", "\r", "\n")
        .map { it.replace(SPACES, " ").trim() }
        .dropWhile { it.isEmpty() }
    val header = all.firstOrNull()?.takeIf { withHeader && " - " in it }?.split(" - ", limit = 2)
    val lines = mutableListOf<LyricLine>()
    var gap = false
    for (line in if (header != null) all.drop(1) else all) {
        if (line.isEmpty()) gap = lines.isNotEmpty() else lines += LyricLine(line, gap).also { gap = false }
    }
    return when {
        lines.isEmpty() -> LyricsResult.Error(LyricsError.Empty)
        lines.size > MAX_SONG_LINES -> LyricsResult.Error(LyricsError.TooLong)
        else -> LyricsResult.Ok(ImportedLyrics(header?.get(0)?.trim()?.ifEmpty { null }, header?.get(1)?.trim()?.ifEmpty { null }, lines))
    }
}
