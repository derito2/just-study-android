package com.dero.juststudykorean.data.games

import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.backup.BackupExporter
import com.dero.juststudykorean.data.backup.ExportResult
import com.dero.juststudykorean.data.db.GameSessionsEntity
import com.dero.juststudykorean.data.golden.GoldenDb
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import com.dero.juststudykorean.data.db.GrammarDrillAttemptsEntity
import com.dero.juststudykorean.data.db.ListeningAttemptsEntity
import com.dero.juststudykorean.data.db.QuestionWordsEntity
import com.dero.juststudykorean.data.db.SongAnalysesEntity
import com.dero.juststudykorean.data.db.SongLinesEntity
import com.dero.juststudykorean.data.db.SongWordsEntity
import com.dero.juststudykorean.data.db.SongsEntity
import com.dero.juststudykorean.data.db.WordStateEntity
import com.dero.juststudykorean.data.db.MeaningDatabase
import com.dero.juststudykorean.data.meaning.MeaningEmbedder
import com.dero.juststudykorean.data.meaning.MeaningIndex
import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipFile

/** FASE_8_PLAN 6 (D8-3): Games' tables are not in the backup; exporting golden/db gives the same tables as before. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class BackupUnchangedTest : GoldenDb() {
    private fun sha(zip: File): Map<String, String> = ZipFile(zip).use { z ->
        z.entries().toList().filter { it.name.startsWith("tables/") }.associate { e ->
            e.name to MessageDigest.getInstance("SHA-256").digest(z.getInputStream(e).readBytes()).joinToString("") { "%02x".format(it) }
        }
    }

    @Test
    fun theExportedTablesKeepTheirSha256WithGamesRows() = runBlocking {
        db.gameSessionsDao().insert(GameSessionsEntity(1, 42, NOW.toEpochMilli(), null, 60, 3, 2, 2))
        // Phase 11 (H-03 B): word_state and question_words are phone-only too.
        db.wordStateDao().upsert(listOf(WordStateEntity("가방", 1, 2, 0, 0, 1, 1, null, false)))
        db.questionWordsDao().insert(listOf(QuestionWordsEntity(1, "가방")))
        // Phase 11 (PR 3): the labs' attempts are phone-only as well.
        db.grammarDrillAttemptsDao().insert(GrammarDrillAttemptsEntity(1, "-아서/어서", "먹다", "-어서", "Produce", "먹어서", true, NOW.toEpochMilli()))
        db.listeningAttemptsDao().insert(ListeningAttemptsEntity(1, "dictation", "가방", false, NOW.toEpochMilli()))
        // Phase 12 (D12-3): Music Study's songs, lines, analyses and word origins are phone-only too. Invented text (D12-8).
        val t = NOW.toEpochMilli()
        db.songsDao().insert(SongsEntity(1, "Test Song", "Test Artist", null, "paste", false, t, null))
        db.songLinesDao().insert(listOf(SongLinesEntity(1, 1, 0, "작은 고양이가 걸어요", false, "A small cat walks", t)))
        db.songAnalysesDao().insert(SongAnalysesEntity(1, 1, 0, 0, null, "meaning", false, "music-3", "- A cat walks.", t))
        db.songWordsDao().insert(SongWordsEntity(9_999_999, 1, 0, t))
        // 0.21.0 (D021-9, D021-17): the vectors of your notes live in meaning.db, phone-only; indexing them changes no backup table.
        val vectors = androidx.room3.Room.inMemoryDatabaseBuilder(context, MeaningDatabase::class.java).setDriver(androidx.sqlite.driver.AndroidSQLiteDriver()).build()
        db.notesFtsDao().insertAll(listOf(com.dero.juststudykorean.data.db.NotesFtsEntity(documentId = 1, chromaId = "1:1:0", page = 1, section = null, topic = "General", contentType = "vocabulary", textHash = "a", text = "가방 = bag")))
        val embedder = object : MeaningEmbedder {
            override val version = "test-model"
            override val loaded = true
            override fun warmUp() = Unit
            override suspend fun embed(texts: List<String>) = texts.map { floatArrayOf(1f, 0f) }
        }
        assertTrue(MeaningIndex(db, vectors, embedder).sync() > 0)
        vectors.close()
        val out = File(context.cacheDir, "export.jsbackup.zip")
        assertTrue(BackupExporter(context, db).export(Uri.fromFile(out)) is ExportResult.Ok)
        val exported = sha(out)
        assertEquals(18, exported.size)
        assertEquals(sha(file("fixture.jsbackup.zip")), exported)
    }
}
