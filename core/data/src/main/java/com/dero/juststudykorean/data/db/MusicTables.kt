package com.dero.juststudykorean.data.db

import androidx.room3.ColumnInfo
import androidx.room3.Dao
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.Insert
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

// Phase 12 (FASE_12_PLAN PR 1): Music Study, database v8. Since 0.21.2 (D0212-6, replaces D12-3) in the backup's
// phone/music/ (data/backup/MusicBackupSchema.kt). Lyrics are never logged (D12-8).

/** [source]: paste, txt or pdf. Dates in epoch millis; [openedAt] null until the song is first opened. */
@Entity(tableName = "songs")
data class SongsEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: Long,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "artist") val artist: String?,
    @ColumnInfo(name = "album") val album: String?,
    @ColumnInfo(name = "source") val source: String,
    @ColumnInfo(name = "favorite") val favorite: Boolean,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "opened_at") val openedAt: Long?,
)

/** One line of a song, in [position] order (0…). [stanzaBreak]: an empty gap comes before this line. */
@Entity(tableName = "song_lines", indices = [Index("song_id")])
data class SongLinesEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: Long,
    @ColumnInfo(name = "song_id") val songId: Long,
    @ColumnInfo(name = "position") val position: Int,
    @ColumnInfo(name = "text") val text: String,
    @ColumnInfo(name = "stanza_break") val stanzaBreak: Boolean,
    @ColumnInfo(name = "user_translation") val userTranslation: String?,
    @ColumnInfo(name = "reviewed_at") val reviewedAt: Long?,
)

/** A cached Nano analysis. Cache key: song + [firstLine]…[lastLine] (positions) + word + action + context + prompt version. */
@Entity(tableName = "song_analyses", indices = [Index("song_id")])
data class SongAnalysesEntity(
    @PrimaryKey @ColumnInfo(name = "id") val id: Long,
    @ColumnInfo(name = "song_id") val songId: Long,
    @ColumnInfo(name = "first_line") val firstLine: Int,
    @ColumnInfo(name = "last_line") val lastLine: Int,
    @ColumnInfo(name = "word") val word: String?,
    @ColumnInfo(name = "action") val action: String,
    @ColumnInfo(name = "with_context") val withContext: Boolean,
    @ColumnInfo(name = "prompt_version") val promptVersion: String,
    @ColumnInfo(name = "result") val result: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
)

/** A Song Words row (design/music.md 6.2). */
data class SongWord(val cardId: Long, val korean: String, val meaning: String, val songId: Long, val songTitle: String?, val line: Int)

/** Where a saved card came from (D12-7). Stays when the song is deleted: then it shows "(deleted song)". */
@Entity(tableName = "song_words", indices = [Index("song_id")])
data class SongWordsEntity(
    @PrimaryKey @ColumnInfo(name = "flashcard_id") val flashcardId: Long,
    @ColumnInfo(name = "song_id") val songId: Long,
    @ColumnInfo(name = "line_position") val linePosition: Int,
    @ColumnInfo(name = "created_at") val createdAt: Long,
)

/** My Songs' row: a song with its line count and how many are reviewed. */
data class SongSummary(val id: Long, val title: String, val artist: String?, val album: String?, val favorite: Boolean, val lines: Int, val reviewed: Int)

@Dao
interface SongsDao {
    /** Opened songs first, by the last opening; then the never opened, newest first (design/music.md 2). */
    @Query(
        "SELECT s.id, s.title, s.artist, s.album, s.favorite, (SELECT COUNT(*) FROM song_lines l WHERE l.song_id = s.id) AS lines, " +
            "(SELECT COUNT(*) FROM song_lines l WHERE l.song_id = s.id AND l.reviewed_at IS NOT NULL) AS reviewed " +
            "FROM songs s ORDER BY s.opened_at IS NULL, s.opened_at DESC, s.created_at DESC, s.id DESC",
    )
    suspend fun summaries(): List<SongSummary>
    @Insert suspend fun insert(row: SongsEntity)
    @Query("SELECT COALESCE(MAX(id), 0) FROM songs") suspend fun maxId(): Long
    @Query("SELECT * FROM songs ORDER BY id") suspend fun all(): List<SongsEntity>
    @Query("SELECT * FROM songs WHERE id = :id") suspend fun get(id: Long): SongsEntity?
    @Query("UPDATE songs SET title = :title, artist = :artist, album = :album WHERE id = :id")
    suspend fun rename(id: Long, title: String, artist: String?, album: String?)
    @Query("UPDATE songs SET favorite = :favorite WHERE id = :id") suspend fun setFavorite(id: Long, favorite: Boolean)
    @Query("UPDATE songs SET opened_at = :at WHERE id = :id") suspend fun setOpened(id: Long, at: Long)
    @Query("DELETE FROM songs WHERE id = :id") suspend fun delete(id: Long)
}

@Dao
interface SongLinesDao {
    @Insert suspend fun insert(rows: List<SongLinesEntity>)
    @Query("SELECT COALESCE(MAX(id), 0) FROM song_lines") suspend fun maxId(): Long
    @Query("SELECT * FROM song_lines WHERE song_id = :songId ORDER BY position") suspend fun of(songId: Long): List<SongLinesEntity>
    @Query("UPDATE song_lines SET user_translation = :text WHERE song_id = :songId AND position = :position")
    suspend fun setTranslation(songId: Long, position: Int, text: String?)
    @Query("UPDATE song_lines SET reviewed_at = :at WHERE song_id = :songId AND position BETWEEN :first AND :last AND reviewed_at IS NULL")
    suspend fun markReviewed(songId: Long, first: Int, last: Int, at: Long)
    @Query("SELECT COUNT(*) FROM song_lines WHERE song_id = :songId AND reviewed_at IS NOT NULL") suspend fun reviewed(songId: Long): Int
    @Query("SELECT COUNT(*) FROM song_lines WHERE song_id = :songId") suspend fun count(songId: Long): Int
    @Query("DELETE FROM song_lines WHERE song_id = :songId") suspend fun deleteOf(songId: Long)
}

@Dao
interface SongAnalysesDao {
    @Insert suspend fun insert(row: SongAnalysesEntity)
    @Query("SELECT COALESCE(MAX(id), 0) FROM song_analyses") suspend fun maxId(): Long
    @Query(
        "SELECT * FROM song_analyses WHERE song_id = :songId AND first_line = :first AND last_line = :last AND word IS :word " +
            "AND action = :action AND with_context = :withContext AND prompt_version = :version ORDER BY id DESC LIMIT 1",
    )
    suspend fun cached(songId: Long, first: Int, last: Int, word: String?, action: String, withContext: Boolean, version: String): SongAnalysesEntity?
    @Query("SELECT COUNT(*) FROM song_analyses WHERE song_id = :songId") suspend fun count(songId: Long): Int
    @Query("DELETE FROM song_analyses WHERE song_id = :songId") suspend fun deleteOf(songId: Long)
}

@Dao
interface SongWordsDao {
    @Insert suspend fun insert(row: SongWordsEntity)
    @Query("SELECT * FROM song_words ORDER BY created_at DESC, flashcard_id DESC") suspend fun all(): List<SongWordsEntity>
    @Query("DELETE FROM song_words WHERE flashcard_id = :cardId") suspend fun delete(cardId: Long)
    /** Song Words' rows: the card's Korean and meaning, and the song's title (null: the song was deleted). */
    @Query(
        "SELECT w.flashcard_id AS cardId, f.korean_word AS korean, f.translation AS meaning, w.song_id AS songId, s.title AS songTitle, w.line_position AS line " +
            "FROM song_words w JOIN flashcards f ON f.id = w.flashcard_id LEFT JOIN songs s ON s.id = w.song_id ORDER BY w.created_at DESC, w.flashcard_id DESC",
    )
    suspend fun rows(): List<SongWord>
    @Query("SELECT COUNT(*) FROM song_words w JOIN flashcards f ON f.id = w.flashcard_id") suspend fun count(): Int
}

/** v7 → v8 only creates Music Study's four tables and their indices, empty. */
val MIGRATION_7_8 = object : Migration(7, 8) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `songs` (`id` INTEGER NOT NULL, `title` TEXT NOT NULL, `artist` TEXT, `album` TEXT, `source` TEXT NOT NULL, " +
                "`favorite` INTEGER NOT NULL, `created_at` INTEGER NOT NULL, `opened_at` INTEGER, PRIMARY KEY(`id`))",
        )
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `song_lines` (`id` INTEGER NOT NULL, `song_id` INTEGER NOT NULL, `position` INTEGER NOT NULL, `text` TEXT NOT NULL, " +
                "`stanza_break` INTEGER NOT NULL, `user_translation` TEXT, `reviewed_at` INTEGER, PRIMARY KEY(`id`))",
        )
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_song_lines_song_id` ON `song_lines` (`song_id`)")
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `song_analyses` (`id` INTEGER NOT NULL, `song_id` INTEGER NOT NULL, `first_line` INTEGER NOT NULL, " +
                "`last_line` INTEGER NOT NULL, `word` TEXT, `action` TEXT NOT NULL, `with_context` INTEGER NOT NULL, `prompt_version` TEXT NOT NULL, " +
                "`result` TEXT NOT NULL, `created_at` INTEGER NOT NULL, PRIMARY KEY(`id`))",
        )
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_song_analyses_song_id` ON `song_analyses` (`song_id`)")
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `song_words` (`flashcard_id` INTEGER NOT NULL, `song_id` INTEGER NOT NULL, `line_position` INTEGER NOT NULL, " +
                "`created_at` INTEGER NOT NULL, PRIMARY KEY(`flashcard_id`))",
        )
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_song_words_song_id` ON `song_words` (`song_id`)")
    }
}
