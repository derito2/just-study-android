package com.dero.juststudykorean.ui.music

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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

/**
 * The lyrics on their way from Add a Song to the editor (Screen.MusicEdit(null)).
 * shortcut: in memory only, so a process death on the editor loses the import; save to a file if that ever bites.
 */
@Singleton
class MusicDraft @Inject constructor() {
    var lyrics: ImportedLyrics? = null
    var source: SongSource = SongSource.Paste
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

data class ImportUi(val pasting: Boolean = false, val text: String = "", val busy: Boolean = false, val error: LyricsError? = null, val ready: Boolean = false)

/** design/music.md 3.1: paste, a .txt or a PDF (SAF, no permissions). Lyrics are never logged (D12-8). */
@HiltViewModel
class MusicImportViewModel @Inject constructor(@ApplicationContext private val context: Context, private val draft: MusicDraft) : ViewModel() {
    private val _state = MutableStateFlow(ImportUi())
    val state = _state.asStateFlow()

    fun startPaste() { _state.value = _state.value.copy(pasting = true) }
    fun setText(t: String) { _state.value = _state.value.copy(text = t) }
    fun tryAgain() { _state.value = _state.value.copy(error = null) }
    fun consumed() { _state.value = _state.value.copy(ready = false) }

    fun paste(text: String) = take(SongSource.Paste) { parseLyrics(text, withHeader = false) }

    fun txt(uri: Uri) = take(SongSource.Txt) {
        // InputStream.readNBytes needs API 33 (minSdk 31): read through a bounded stream instead.
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.buffered().let { s -> ByteArray(MAX_TXT_BYTES).let { b -> b.copyOf(s.readFully(b)) } } }
        if (bytes == null || bytes.size >= MAX_TXT_BYTES) LyricsResult.Error(LyricsError.Unreadable) else parseLyrics(bytes.decodeToString(), withHeader = true)
    }

    fun pdf(uri: Uri) = take(SongSource.Pdf) {
        val file = File(context.cacheDir, "music-import.pdf")
        try {
            val copied = context.contentResolver.openInputStream(uri)?.use { input -> file.outputStream().use { input.copyTo(it) } }
            if (copied == null || copied > MAX_PDF_BYTES) LyricsResult.Error(LyricsError.Unreadable) else readLyricsPdf(file)
        } finally {
            file.delete()
        }
    }

    private fun take(source: SongSource, read: () -> LyricsResult) = viewModelScope.launch {
        _state.value = _state.value.copy(busy = true, error = null)
        val r = withContext(Dispatchers.IO) { runCatching(read).getOrElse { LyricsResult.Error(LyricsError.Unreadable) } }
        when (r) {
            is LyricsResult.Ok -> { draft.lyrics = r.lyrics; draft.source = source; _state.value = _state.value.copy(busy = false, ready = true) }
            is LyricsResult.Error -> _state.value = _state.value.copy(busy = false, error = r.reason)
        }
    }
}
