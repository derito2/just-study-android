package com.dero.juststudykorean.data.flashcards

import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.backup.BackupExporter
import com.dero.juststudykorean.data.backup.SCHEMA
import com.dero.juststudykorean.data.db.FlashcardReviewsEntity
import com.dero.juststudykorean.data.golden.GoldenDb
import com.dero.juststudykorean.data.notes.NotesSource
import com.dero.juststudykorean.data.progress.ProgressRepository
import com.dero.juststudykorean.korean.FsrsCard
import com.dero.juststudykorean.korean.FsrsPhase
import com.dero.juststudykorean.korean.Rating
import com.dero.juststudykorean.korean.fsrsReplay
import com.dero.juststudykorean.korean.fsrsReview
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File
import java.util.zip.ZipFile

/** D021-14: fsrs_state replayed from the golden SM-2 history (invented data), due_at untouched, reviews through FSRS. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class FsrsRebuildTest : GoldenDb() {
    private val cards by lazy { FlashcardRepository(db, clock, ProgressRepository(db, clock), NotesSource(context)) }

    private fun history(reviews: List<FlashcardReviewsEntity>) =
        reviews.sortedWith(compareBy({ it.reviewedAt }, { it.id })).map { Rating.valueOf(it.rating.replaceFirstChar(Char::uppercase)) to it.reviewedAt }

    @Test
    fun sm2HistoryBecomesFsrsStateAndNoDueAtChanges() = runBlocking {
        val before = db.flashcardsDao().all().associate { it.id to it.dueAt }
        val reviews = db.flashcardReviewsDao().all().groupBy { it.flashcardId }
        assertTrue("the fixture has a review history", reviews.size >= 3)
        assertEquals(reviews.size, cards.rebuildFsrs())
        val rows = db.fsrsStateDao().of(reviews.keys.toList()).associateBy { it.cardId }
        for ((id, rs) in reviews) {
            val want = fsrsReplay(history(rs))
            val row = rows.getValue(id)
            assertEquals("card $id", want, FsrsCard(FsrsPhase.of(row.state), row.step, row.stability, row.difficulty, row.lastReview))
        }
        assertEquals(before, db.flashcardsDao().all().associate { it.id to it.dueAt }) // no flood of reviews
        assertEquals(rows.size, cards.rebuildFsrs()) // a second time gives the same
    }

    @Test
    fun aMissingRowIsReplayedFromTheHistory() = runBlocking {
        val (id, rs) = db.flashcardReviewsDao().all().groupBy { it.flashcardId }.entries.first()
        assertEquals(0, db.fsrsStateDao().count())
        assertEquals(fsrsReplay(history(rs)), cards.fsrsStates(listOf(id)).getValue(id))
        val unseen = db.flashcardsDao().all().first { c -> db.flashcardReviewsDao().all().none { it.flashcardId == c.id } }
        assertEquals(FsrsCard(), cards.fsrsStates(listOf(unseen.id)).getValue(unseen.id))
    }

    @Test
    fun aReviewGoesThroughFsrsAndKeepsTheOldColumnsFilled() = runBlocking {
        cards.rebuildFsrs()
        val card = db.flashcardsDao().all().first { c -> db.flashcardReviewsDao().all().none { it.flashcardId == c.id } }
        val now = clock.now().toEpochMilli()
        val good = cards.review(card.id, Rating.Good, 1000, retention = 90)
        val want = fsrsReview(FsrsCard(), Rating.Good, now, fsrsConfig(card.id, FsrsCard(), 90))
        assertEquals(want.intervalMinutes, good.dueInMinutes)
        val after = db.flashcardsDao().all().first { it.id == card.id }
        assertEquals(card.ease, after.ease, 0.0) // ease stays as it was
        assertEquals(want.intervalMinutes / 60, after.intervalHours)
        assertEquals(card.repetitions + 1, after.repetitions)
        assertEquals(now + want.intervalMinutes * 60_000, after.dueAt)
        val row = db.fsrsStateDao().of(listOf(card.id)).single()
        assertEquals(now, row.lastReview)
        assertEquals(FsrsPhase.Review.code, row.state)
        // Again goes to the 10 min step: repetitions back to 0, so Learning and the 20 min look-ahead still see it
        clock.instant = clock.instant.plusSeconds(3 * 86_400)
        val again = cards.review(card.id, Rating.Again, 1000)
        assertEquals(10L, again.dueInMinutes)
        assertEquals(0L, db.flashcardsDao().all().first { it.id == card.id }.repetitions)
        assertEquals(FsrsPhase.Relearning.code, db.fsrsStateDao().of(listOf(card.id)).single().state)
    }

    @Test
    fun theBackupStaysTheSame18Tables() = runBlocking {
        cards.rebuildFsrs()
        val out = File(context.cacheDir, "fsrs.jsbackup.zip")
        BackupExporter(context, db).export(Uri.fromFile(out))
        val tables = ZipFile(out).use { z -> z.entries().asSequence().map { it.name }.filter { it.startsWith("tables/") }.map { it.removePrefix("tables/").removeSuffix(".jsonl") }.toSet() }
        assertEquals(18, SCHEMA.size)
        assertEquals(SCHEMA.keys, tables) // fsrs_state is phone-only
    }
}
