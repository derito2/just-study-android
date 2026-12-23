package com.dero.juststudykorean.processing

import android.content.Intent
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.db.MeaningDatabase
import com.dero.juststudykorean.data.documents.DocumentFiles
import com.dero.juststudykorean.data.documents.DocumentIndexer
import com.dero.juststudykorean.data.meaning.MeaningEmbedder
import com.dero.juststudykorean.data.meaning.MeaningIndex
import com.dero.juststudykorean.data.processing.ProcessingQueue
import com.dero.juststudykorean.ui.testing.GoldenApp
import com.dero.juststudykorean.ui.testing.idleUntil
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** D0213-6: the service after a PDF is ready, while it prepares the search by meaning. No PDF is read: the queue is what counts. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class ProcessingServiceTest {
    private val app = GoldenApp()
    private val files = DocumentFiles(app.context)
    private val queue = ProcessingQueue(app.db, app.clock, app.progress, files, DocumentIndexer(app.db, app.clock, app.progress, app.notes, files)) { error("not parsed in this test") }
    private val vectors = Room.inMemoryDatabaseBuilder(app.context, MeaningDatabase::class.java).setDriver(AndroidSQLiteDriver()).build()
    private val embedder = object : MeaningEmbedder {
        override val version = "test"
        override val loaded = true
        override fun warmUp() = Unit
        override suspend fun embed(texts: List<String>): List<FloatArray>? = null
    }
    private val preparing = CompletableDeferred<Unit>()
    private val prepared = CompletableDeferred<Unit>()
    private val controller = Robolectric.buildService(ProcessingService::class.java)
    private val service = controller.get().also {
        it.queue = queue
        it.meaning = MeaningIndex(app.db, vectors, embedder) { preparing.complete(Unit); prepared.await(); emptyList() }
    }

    @After
    fun close() { prepared.complete(Unit); controller.destroy(); vectors.close(); app.close() }

    private fun upload(name: String) = runBlocking { queue.upload("%PDF-1.4\n% $name\n".byteInputStream(), "$name.pdf") }
    private fun waiting() = runBlocking { queue.hasWork() }

    @Test
    fun aPdfUploadedWhileTheSearchIsPreparedDoesNotWait() {
        upload("first")
        service.onStartCommand(Intent(), 0, 1)
        idleUntil { preparing.isCompleted }
        assertFalse(waiting())
        upload("second")
        service.onStartCommand(Intent(), 0, 2)
        idleUntil { !waiting() }
        assertFalse("the search is still being prepared", prepared.isCompleted)
        assertFalse(shadowOf(service).isStoppedBySelf)
        prepared.complete(Unit)
        idleUntil { shadowOf(service).isStoppedBySelf }
        assertFalse(waiting())
    }
}
