package com.dero.juststudykorean.ui.music

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dero.juststudykorean.data.music.SongRepository
import com.dero.juststudykorean.data.music.SongSource
import com.dero.juststudykorean.data.music.readLyricsPdf
import com.dero.juststudykorean.korean.music.ImportedLyrics
import com.dero.juststudykorean.korean.music.LyricsError
import com.dero.juststudykorean.korean.music.LyricsResult
import com.dero.juststudykorean.korean.music.parseLyrics
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/** 400 lines of lyrics are far below this; more is not a song (a trust boundary: the file is any file you pick). */
const val MAX_TXT_BYTES = 256 * 1024
private const val MAX_PDF_BYTES = 20L * 1024 * 1024
/** FASE_14_PLAN §5: more picked at once imports none. */
const val MAX_PICK = 20

/**
 * The lyrics on their way from Add a Song to the editor (Screen.MusicEdit(null)).
 * shortcut: in memory only, so a process death on the editor loses the import; save to a file if that ever bites.
 */
@Singleton
class MusicDraft @Inject constructor() {
    var lyrics: ImportedLyrics? = null
    var source: SongSource = SongSource.Paste
    /** My Songs' ResultBanner after a several-file import (FASE_14_PLAN §5); My Songs takes it once. */
    var banner: String? = null
}

/** FASE_14_PLAN §5: "Added 2 songs. 1 couldn't be read: name.txt". */
fun importedBanner(added: Int, failed: List<String>): String {
    val songs = if (added == 1) "Added 1 song." else "Added $added songs."
    return if (failed.isEmpty()) songs else "$songs ${failed.size} couldn't be read: ${failed.joinToString(", ")}"
}

/** Fills [b] until the stream ends; how many bytes were read. */
private fun java.io.InputStream.readFully(b: ByteArray): Int {
    var n = 0
    while (n < b.size) { val r = read(b, n, b.size - n); if (r < 0) break; n += r }
    return n
}

fun LyricsError.message(): String = when (this) {
    LyricsError.NoText -> "This PDF has no text. Paste the lyrics instead."
    LyricsError.Empty, LyricsError.Unreadable -> "This file has no lyrics I can read."
    LyricsError.TooLong -> "Too long for one song (max 400 lines)."
}

data class ImportUi(
    val pasting: Boolean = false,
    val text: String = "",
    val busy: Boolean = false,
    val error: LyricsError? = null,
    val ready: Boolean = false,
    /** Several files: "Reading 2 of 5…". */
    val progress: Pair<Int, Int>? = null,
    val tooMany: Boolean = false,
    /** Several files saved: back to My Songs. */
    val done: Boolean = false,
)

/** design/music.md 3.1: paste, a .txt or a PDF (SAF, no permissions). Lyrics are never logged (D12-8). */
@HiltViewModel
class MusicImportViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val draft: MusicDraft,
    private val repo: SongRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(ImportUi())
    val state = _state.asStateFlow()

    fun startPaste() { _state.value = _state.value.copy(pasting = true) }
    fun setText(t: String) { _state.value = _state.value.copy(text = t) }
    fun tryAgain() { _state.value = _state.value.copy(error = null, tooMany = false) }
    fun consumed() { _state.value = _state.value.copy(ready = false, done = false) }

    fun paste(text: String) = take(SongSource.Paste) { parseLyrics(text, withHeader = false) }

    fun txt(uris: List<Uri>) = pick(uris, SongSource.Txt, ::readTxt)
    fun pdf(uris: List<Uri>) = pick(uris, SongSource.Pdf, ::readPdf)

    private fun readTxt(uri: Uri): LyricsResult {
        // InputStream.readNBytes needs API 33 (minSdk 31): read through a bounded stream instead.
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.buffered().let { s -> ByteArray(MAX_TXT_BYTES).let { b -> b.copyOf(s.readFully(b)) } } }
        return if (bytes == null || bytes.size >= MAX_TXT_BYTES) LyricsResult.Error(LyricsError.Unreadable) else parseLyrics(bytes.decodeToString(), withHeader = true)
    }

    private fun readPdf(uri: Uri): LyricsResult {
        val file = File(context.cacheDir, "music-import.pdf")
        return try {
            val copied = context.contentResolver.openInputStream(uri)?.use { input -> file.outputStream().use { input.copyTo(it) } }
            if (copied == null || copied > MAX_PDF_BYTES) LyricsResult.Error(LyricsError.Unreadable) else readLyricsPdf(file)
        } finally {
            file.delete()
        }
    }

    /** One file opens the editor, as before; several are saved straight to My Songs (FASE_14_PLAN §5). */
    private fun pick(uris: List<Uri>, source: SongSource, read: (Uri) -> LyricsResult) {
        when {
            uris.isEmpty() -> Unit
            uris.size > MAX_PICK -> _state.value = _state.value.copy(tooMany = true, error = null)
            uris.size == 1 -> take(source) { read(uris[0]) }
            else -> several(uris, source, read)
        }
    }

    private fun several(uris: List<Uri>, source: SongSource, read: (Uri) -> LyricsResult) = viewModelScope.launch {
        var added = 0
        val failed = mutableListOf<String>()
        for ((i, uri) in uris.withIndex()) {
            _state.value = _state.value.copy(busy = true, error = null, tooMany = false, progress = i + 1 to uris.size)
            val name = withContext(Dispatchers.IO) { nameOf(uri) }
            val r = withContext(Dispatchers.IO) { runCatching { read(uri) }.getOrElse { LyricsResult.Error(LyricsError.Unreadable) } }
            if (r is LyricsResult.Ok) {
                // A PDF never has a header (withHeader = false): its title is the file's name.
                repo.create(r.lyrics.title ?: name.substringBeforeLast('.').ifBlank { name }, r.lyrics.artist, null, source, r.lyrics.lines)
                added++
            } else {
                failed += name // shown on screen only, never logged
            }
        }
        draft.banner = importedBanner(added, failed)
        _state.value = _state.value.copy(busy = false, progress = null, done = true)
    }

    private fun nameOf(uri: Uri): String =
        runCatching { context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(0) else null } }
            .getOrNull() ?: uri.lastPathSegment ?: "file"

    private fun take(source: SongSource, read: () -> LyricsResult) = viewModelScope.launch {
        _state.value = _state.value.copy(busy = true, error = null)
        val r = withContext(Dispatchers.IO) { runCatching(read).getOrElse { LyricsResult.Error(LyricsError.Unreadable) } }
        when (r) {
            is LyricsResult.Ok -> { draft.lyrics = r.lyrics; draft.source = source; _state.value = _state.value.copy(busy = false, ready = true) }
            is LyricsResult.Error -> _state.value = _state.value.copy(busy = false, error = r.reason)
        }
    }
}
