package com.dero.juststudykorean.data.db

import androidx.room3.ColumnInfo
import androidx.room3.Dao
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.Upsert
import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

// Phase 21 (D021-9, D021-14): FSRS's state per card, database v9. Phone-only: not in the backup (BackupSchema does not
// list it), which stays v1. A cache of flashcard_reviews: FlashcardRepository.rebuildFsrs() writes it again from them.

/** [state]: FsrsPhase.code (1 Learning, 2 Review, 3 Relearning); [step] null in Review; [lastReview] epoch millis. */
@Entity(tableName = "fsrs_state")
data class FsrsStateEntity(
    @PrimaryKey @ColumnInfo(name = "card_id") val cardId: Long,
    @ColumnInfo(name = "stability") val stability: Double,
    @ColumnInfo(name = "difficulty") val difficulty: Double,
    @ColumnInfo(name = "state") val state: Int,
    @ColumnInfo(name = "step") val step: Int?,
    @ColumnInfo(name = "last_review") val lastReview: Long,
)

@Dao
interface FsrsStateDao {
    @Upsert suspend fun upsert(rows: List<FsrsStateEntity>)
    @Query("SELECT * FROM fsrs_state WHERE card_id IN (:cardIds)") suspend fun of(cardIds: List<Long>): List<FsrsStateEntity>
    @Query("SELECT COUNT(*) FROM fsrs_state") suspend fun count(): Int
    /** The last review of a few cards (index flashcard_id, reviewed_at: it does not grow with the history). */
    @Query("SELECT flashcard_id AS flashcardId, MAX(reviewed_at) AS reviewedAt FROM flashcard_reviews WHERE flashcard_id IN (:cardIds) GROUP BY flashcard_id")
    suspend fun lastReviews(cardIds: List<Long>): List<LastReview>
    @Query("DELETE FROM fsrs_state WHERE card_id IN (:cardIds)") suspend fun delete(cardIds: List<Long>)
    @Query("DELETE FROM fsrs_state") suspend fun deleteAll()
}

/** v8 → v9 only adds fsrs_state, empty: the imported data is not touched (MigrationTest). */
val MIGRATION_8_9 = object : Migration(8, 9) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `fsrs_state` (`card_id` INTEGER NOT NULL, `stability` REAL NOT NULL, `difficulty` REAL NOT NULL, " +
                "`state` INTEGER NOT NULL, `step` INTEGER, `last_review` INTEGER NOT NULL, PRIMARY KEY(`card_id`))",
        )
    }
}
