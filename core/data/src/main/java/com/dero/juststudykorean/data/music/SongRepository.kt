package com.dero.juststudykorean.data.music

import androidx.room3.withWriteTransaction
import com.dero.juststudykorean.data.db.JustStudyDatabase
import com.dero.juststudykorean.data.db.SongAnalysesEntity
import com.dero.juststudykorean.data.db.SongLinesEntity
import com.dero.juststudykorean.data.db.SongSummary
import com.dero.juststudykorean.data.db.SongsEntity
import com.dero.juststudykorean.data.time.AppClock
import com.dero.juststudykorean.korean.music.LyricLine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

enum class SongSource { Paste, Txt, Pdf }

data class SongProgress(val reviewed: Int, val total: Int)

/**
 * Music Study's songs (FASE_12_PLAN PR 1): phone-only tables, never in the backup (D12-3). Deleting a song never
 * touches the cards saved from it (D12-7). Lyrics are never logged (D12-8).
 */
@Singleton
class SongRepository @Inject constructor(private val db: JustStudyDatabase, private val clock: AppClock) {
    private fun now() = clock.now().toEpochMilli()

    suspend fun songs(): List<SongsEntity> = withContext(Dispatchers.IO) { db.songsDao().all() }
    suspend fun summaries(): List<SongSummary> = withContext(Dispatchers.IO) { db.songsDao().summaries() }
    suspend fun song(id: Long): SongsEntity? = withContext(Dispatchers.IO) { db.songsDao().get(id) }
    suspend fun lines(songId: Long): List<SongLinesEntity> = withContext(Dispatchers.IO) { db.songLinesDao().of(songId) }

    suspend fun create(title: String, artist: String?, album: String?, source: SongSource, lines: List<LyricLine>): Long = withContext(Dispatchers.IO) {
        db.withWriteTransaction {
            val id = db.songsDao().maxId() + 1
            db.songsDao().insert(SongsEntity(id, title, artist, album, source.name.lowercase(), false, now(), null))
            insertLines(id, lines.map { it to null })
            id
        }
    }

    suspend fun rename(id: Long, title: String, artist: String?, album: String?) = withContext(Dispatchers.IO) { db.songsDao().rename(id, title, artist, album) }
    suspend fun setFavorite(id: Long, favorite: Boolean) = withContext(Dispatchers.IO) { db.songsDao().setFavorite(id, favorite) }
    suspend fun open(id: Long) = withContext(Dispatchers.IO) { db.songsDao().setOpened(id, now()) }

    /**
     * The editor's result. A line whose text didn't change keeps your translation and its review; the cached analyses
     * go, since they point at positions that may have moved.
     */
    suspend fun replaceLines(songId: Long, lines: List<LyricLine>) = withContext(Dispatchers.IO) {
        db.withWriteTransaction {
            val old = db.songLinesDao().of(songId).groupBy { it.text }.mapValues { it.value.toMutableList() }
            db.songLinesDao().deleteOf(songId)
            db.songAnalysesDao().deleteOf(songId)
            insertLines(songId, lines.map { it to old[it.text]?.removeFirstOrNull() })
        }
    }

    suspend fun setTranslation(songId: Long, position: Int, text: String?) = withContext(Dispatchers.IO) {
        db.songLinesDao().setTranslation(songId, position, text?.trim()?.ifEmpty { null })
    }

    suspend fun markReviewed(songId: Long, first: Int, last: Int) = withContext(Dispatchers.IO) { db.songLinesDao().markReviewed(songId, first, last, now()) }

    suspend fun progress(songId: Long): SongProgress = withContext(Dispatchers.IO) {
        SongProgress(db.songLinesDao().reviewed(songId), db.songLinesDao().count(songId))
    }

    /** A saved analysis for that cache key, or null (FASE_12_PLAN PR 1: song + range + word + action + context + version). */
    suspend fun cachedAnalysis(songId: Long, first: Int, last: Int, word: String?, action: String, withContext: Boolean, version: String): String? =
        withContext(Dispatchers.IO) { db.songAnalysesDao().cached(songId, first, last, word, action, withContext, version)?.result }

    suspend fun saveAnalysis(songId: Long, first: Int, last: Int, word: String?, action: String, withContext: Boolean, version: String, result: String) =
        withContext(Dispatchers.IO) {
            db.withWriteTransaction {
                db.songAnalysesDao().insert(SongAnalysesEntity(db.songAnalysesDao().maxId() + 1, songId, first, last, word, action, withContext, version, result, now()))
            }
        }

    /** The song, its lines and its analyses in one transaction; song_words and the cards stay. */
    suspend fun delete(id: Long) = withContext(Dispatchers.IO) {
        db.withWriteTransaction {
            db.songLinesDao().deleteOf(id)
            db.songAnalysesDao().deleteOf(id)
            db.songsDao().delete(id)
        }
    }

    private suspend fun insertLines(songId: Long, lines: List<Pair<LyricLine, SongLinesEntity?>>) {
        val first = db.songLinesDao().maxId() + 1
        db.songLinesDao().insert(
            lines.mapIndexed { i, (l, was) -> SongLinesEntity(first + i, songId, i, l.text, l.stanzaBreak && i > 0, was?.userTranslation, was?.reviewedAt) },
        )
    }
}
