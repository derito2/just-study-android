package com.dero.juststudykorean.data.games

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.documents.DocumentFiles
import com.dero.juststudykorean.data.golden.GoldenDb
import com.dero.juststudykorean.data.notes.NotesSource
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * D-1, point 4 (design/games-ajustes-3.md): the bank is built again, without restarting, when a document is added,
 * reprocessed or deleted. An invented document: a copy of a golden one's pages with 5 invented words added as the template writes them.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class BankRefreshTest : GoldenDb() {
    private val invented = listOf("뀨뀨" to "Invented one", "뀨뀨뀨" to "Invented two", "쀼쀼" to "Invented three", "쀼쀼쀼" to "Invented four", "꺄꺄" to "Invented five")

    @Test
    fun addingReprocessingAndDeletingADocumentRebuildsTheBank() = runBlocking {
        val files = DocumentFiles(context)
        val provider = GameContentProvider(db, NotesSource(context), files)
        val before = provider.bank()
        assertTrue(invented.none { (k, _) -> before.isWord(k) })

        // Added: a golden document's pages with the 5 invented words.
        val source = db.documentsDao().all().filter { it.status == "ready" }.first { files.extracted(it.id).isFile }
        val id = db.documentsDao().all().maxOf { it.id } + 1
        val pages = Json.parseToJsonElement(files.extracted(source.id).readText()).jsonObject.getValue("pages").jsonArray
        fun write(extra: List<Pair<String, String>>) = files.writeExtracted(id, JsonObject(mapOf(
            "document_id" to JsonPrimitive(id),
            "pages" to JsonArray(pages.mapIndexed { i, p ->
                val o = p.jsonObject
                // the template's way: a Vocabulary section with numbered "Korean = English" entries, at the end of the first page
                val added = if (i == 0) "\n## Vocabulary" + extra.withIndex().joinToString("") { (n, w) -> "\n${n + 1}. ${w.first} = ${w.second}" } else ""
                JsonObject(o + ("text" to JsonPrimitive(o.getValue("text").jsonPrimitive.content + added)))
            }),
        )).toString())
        write(invented)
        db.documentsDao().insert(source.copy(id = id, originalName = "invented.pdf", storedName = "invented.pdf", sha256 = "0".repeat(64)))
        val added = provider.bank()
        assertEquals("every invented word reaches the bank", invented.size, invented.count { (k, _) -> added.isWord(k) })

        // Reprocessed: the file is written again, now with two of the words only.
        Thread.sleep(5) // a new modification time
        write(invented.take(2))
        val again = provider.bank()
        assertEquals(2, invented.count { (k, _) -> again.isWord(k) })

        // Deleted.
        db.documentsDao().delete(db.documentsDao().all().single { it.id == id })
        files.deleteExtracted(id)
        val after = provider.bank()
        assertTrue(invented.none { (k, _) -> after.isWord(k) })
        assertEquals(before.items.size, after.items.size)
    }
}
