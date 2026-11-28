package com.dero.juststudykorean.data.music

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.dero.juststudykorean.korean.music.LyricsError
import com.dero.juststudykorean.korean.music.LyricsResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** FASE_12_PLAN PR 1 task 3: a PDF's text goes through :core:pdf (MuPDF needs the phone). Synthetic PDFs, no lyrics. */
@RunWith(AndroidJUnit4::class)
class LyricsPdfTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    private fun pdf(path: String): File {
        val out = File(instrumentation.targetContext.cacheDir, path.substringAfterLast('/'))
        instrumentation.context.assets.open(path).use { input -> out.outputStream().use(input::copyTo) }
        return out
    }

    @Test
    fun aTextPdfGivesLinesAndTheOthersAnError() {
        val ok = readLyricsPdf(pdf("pdfs/Korean_Notes_Example.pdf"))
        assertTrue(ok is LyricsResult.Ok && ok.lyrics.lines.isNotEmpty())
        for (f in listOf("blank.pdf", "scanned.pdf", "short_text.pdf", "text_and_image.pdf")) {
            assertEquals(f, LyricsResult.Error(LyricsError.NoText), readLyricsPdf(pdf("pdfs/errors/$f")))
        }
        for (f in listOf("corrupt.pdf", "user_password.pdf")) {
            assertEquals(f, LyricsResult.Error(LyricsError.Unreadable), readLyricsPdf(pdf("pdfs/errors/$f")))
        }
    }
}
