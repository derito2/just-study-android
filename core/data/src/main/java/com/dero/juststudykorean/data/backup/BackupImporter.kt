package com.dero.juststudykorean.data.backup

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.room3.useReaderConnection
import androidx.room3.withWriteTransaction
import androidx.sqlite.SQLiteStatement
import com.dero.juststudykorean.data.db.JustStudyDatabase
import dagger.hilt.android.qualifiers.ApplicationContext
import com.dero.juststudykorean.data.processing.ProcessingQueue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.long
import org.json.JSONException
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.DigestInputStream
import java.security.MessageDigest
import java.util.zip.ZipInputStream
import javax.inject.Inject

/**
 * Imports a `.jsbackup.zip` v1 chosen with SAF. First pass: manifest and the sha256 of every table, without
 * writing. Second pass: everything is replaced in one write transaction; any error rolls it all back, files too ([FilesSwap]).
 */
class BackupImporter @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val db: JustStudyDatabase,
    /** Stopped while everything is replaced (tests without PDFs being processed leave it out). */
    private val queue: ProcessingQueue? = null,
) {
    private class Bad(val error: BackupError) : Exception(error.name)

    /** [files]: zip entry → sha256 for extracted/ and pdfs/; [index]: the manifest's two maps, as they came. */
    private class Manifest(val rows: Map<String, Int>, val files: Map<String, String>, val index: JSONObject)

    /** The chosen file's size in bytes, 0 if the provider doesn't say (tests replace it). */
    internal var sizeOf: (Uri) -> Long = { u ->
        runCatching {
            context.contentResolver.query(u, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c -> if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else 0L }
        }.getOrNull() ?: 0L
    }

    /** Where the import is; only the tests change it, to see what a kill there leaves. */
    internal var onStep: (String) -> Unit = {}

    suspend fun import(uri: Uri): ImportResult = withContext(Dispatchers.IO) {
        // H-09: extracting to the staging folder needs about the backup's size again; say so before touching anything.
        val size = sizeOf(uri)
        if (size > 0 && context.filesDir.usableSpace < size * 2) return@withContext ImportResult.Failed(BackupError.NoSpace)
        val manifest = try {
            verify(uri)
        } catch (e: Bad) {
            return@withContext ImportResult.Failed(e.error)
        } catch (e: IOException) {
            return@withContext ImportResult.Failed(BackupError.NotABackup) // not a zip, or unreadable
        } catch (e: JSONException) {
            return@withContext ImportResult.Failed(BackupError.Corrupt) // a manifest entry of the wrong type
        }
        // D0224-2: a PDF being read now would leave its text in the imported document with its number.
        if (queue == null) replaceAll(uri, manifest) else queue.whileReplacing { replaceAll(uri, manifest) }
    }

    /** The import in the database: see [IMPORT_MARK]. */
    private suspend fun mark() = db.useReaderConnection { c -> c.usePrepared(IMPORT_MARK) { it.step(); it.getLong(0) } }

    private suspend fun replaceAll(uri: Uri, manifest: Manifest): ImportResult {
        // extracted/ and pdfs/ go to a staging folder; it replaces the old one only if the transaction commits.
        val files = FilesSwap(context.filesDir)
        val staging = files.staging
        return try {
            val next = mark().also(files::settle) + 1
            staging.mkdirs()
            db.withWriteTransaction {
                // D0212-6: Music too, also with a backup from before it (Replace everything: Music is left empty then).
                for (table in SCHEMA.keys + MUSIC_SCHEMA.keys) usePrepared("DELETE FROM ${BackupFormat.quote(table)}") { it.step() }
                // Phone-only tables: the notes index is rebuilt from the new extracted/, and no PDF is half processed.
                for (table in listOf("notes_fts", "processing_jobs")) usePrepared("DELETE FROM $table") { it.step() }
                zip(uri) { zis ->
                    while (true) {
                        val name = zis.nextEntry?.name ?: break
                        if (name in manifest.files) {
                            File(staging, name).apply { parentFile!!.mkdirs() }.outputStream().use { zis.copyTo(it) }
                            continue
                        }
                        val table = BackupFormat.tableOf(name) ?: BackupFormat.musicOf(name) ?: continue
                        val cols = (SCHEMA[table] ?: MUSIC_SCHEMA.getValue(table)).columns
                        val sql = "INSERT INTO ${BackupFormat.quote(table)} (${cols.joinToString { BackupFormat.quote(it.name) }}) " +
                            "VALUES (${cols.joinToString { "?" }})"
                        var rows = 0
                        usePrepared(sql) { st ->
                            zis.bufferedReader().lineSequence().forEach { line ->
                                bindRow(st, cols, line)
                                st.step(); st.reset(); st.clearBindings()
                                rows++
                            }
                        }
                        if (rows != manifest.rows.getValue(table)) throw Bad(BackupError.Corrupt)
                        onStep("table")
                    }
                }
                File(staging, BackupFormat.FILES_INDEX).writeText(manifest.index.toString())
                usePrepared("$IMPORT_MARK = $next") { it.step() }
                files.swap(next)
                onStep("swapped")
            }
            onStep("committed")
            ImportResult.Ok(tables = manifest.rows.size, rows = manifest.rows.values.sum())
        } catch (e: Bad) {
            ImportResult.Failed(e.error)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ImportResult.Failed(if (e.isNoSpace()) BackupError.NoSpace else BackupError.Corrupt) // else a bad row or value: rolled back
        } finally {
            // What can't be moved or deleted now is settled the next time the database opens.
            withContext(NonCancellable) { runCatching { files.settle(mark()) } }
        }
    }

    /** Reads the whole zip once without writing: manifest, tables and their sha256. */
    private fun verify(uri: Uri): Manifest {
        var manifestText: String? = null
        val shas = mutableMapOf<String, String>()
        val musicShas = mutableMapOf<String, String>()
        val others = mutableMapOf<String, String>() // extracted/, pdfs/ and anything else
        zip(uri) { zis ->
            while (true) {
                val name = zis.nextEntry?.name ?: break
                if (name == BackupFormat.MANIFEST) {
                    val bytes = ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    while (true) {
                        val n = zis.read(buffer).takeIf { it >= 0 } ?: break
                        bytes.write(buffer, 0, n)
                        if (bytes.size() > BackupFormat.MAX_MANIFEST_BYTES) throw Bad(BackupError.NotABackup)
                    }
                    manifestText = bytes.toString(Charsets.UTF_8.name())
                } else {
                    val digest = MessageDigest.getInstance("SHA-256")
                    DigestInputStream(zis, digest).copyTo(Discard) // InputStream.nullOutputStream is API 33; minSdk is 31
                    val sha = BackupFormat.sha256Hex(digest)
                    BackupFormat.tableOf(name)?.let { shas[it] = sha }
                        ?: BackupFormat.musicOf(name)?.let { musicShas[it] = sha }
                        ?: run { others[name] = sha }
                }
            }
        }
        val json = try {
            JSONObject(manifestText ?: throw Bad(BackupError.NotABackup))
        } catch (e: JSONException) {
            throw Bad(BackupError.NotABackup)
        }
        if (json.optString("format") != BackupFormat.FORMAT) throw Bad(BackupError.NotABackup)
        if (json.optInt("version") != BackupFormat.VERSION) throw Bad(BackupError.WrongVersion)
        if (json.optString("source_time_zone") != "UTC") throw Bad(BackupError.Corrupt)
        val tables = json.optJSONObject("tables") ?: throw Bad(BackupError.Corrupt)
        val listed = tables.keys().asSequence().toSet()
        if (listed != SCHEMA.keys || shas.keys != SCHEMA.keys) throw Bad(BackupError.Corrupt) // missing or unknown table
        val rows = linkedMapOf<String, Int>()
        for ((table, spec) in SCHEMA) {
            val info = tables.getJSONObject(table)
            val columns = info.getJSONArray("columns").let { a -> List(a.length()) { a.getString(it) }.toSet() }
            if (columns != spec.columns.map { it.name }.toSet()) throw Bad(BackupError.Corrupt)
            if (shas[table] != info.optString("sha256")) throw Bad(BackupError.ChecksumMismatch)
            rows[table] = info.getInt("rows")
        }
        // D0212-6: the Music section is optional (older backups have none), but if it is there it is whole and checked.
        val music = json.optJSONObject(BackupFormat.MUSIC_KEY)
        if (music == null) {
            if (musicShas.isNotEmpty()) throw Bad(BackupError.Corrupt)
        } else {
            if (music.keys().asSequence().toSet() != MUSIC_SCHEMA.keys || musicShas.keys != MUSIC_SCHEMA.keys) throw Bad(BackupError.Corrupt)
            for ((table, spec) in MUSIC_SCHEMA) {
                val info = music.getJSONObject(table)
                val columns = info.getJSONArray("columns").let { a -> List(a.length()) { a.getString(it) }.toSet() }
                if (columns != spec.columns.map { it.name }.toSet()) throw Bad(BackupError.Corrupt)
                if (musicShas[table] != info.optString("sha256")) throw Bad(BackupError.ChecksumMismatch)
                rows[table] = info.getInt("rows")
            }
        }
        // extracted/<document id>.json and pdfs/<name>: every one listed with its sha256, nothing unlisted.
        val extracted = json.optJSONObject("extracted") ?: JSONObject()
        val pdfs = json.optJSONObject("pdfs") ?: JSONObject()
        val files = mutableMapOf<String, String>()
        for ((map, entry) in listOf(extracted to BackupFormat::extractedEntry, pdfs to BackupFormat::pdfEntry)) {
            for (key in map.keys()) {
                if (!BackupFormat.isSafeName(key)) throw Bad(BackupError.Corrupt)
                files[entry(key)] = map.getString(key)
            }
        }
        if (others.keys != files.keys) throw Bad(BackupError.Corrupt)
        if (others != files) throw Bad(BackupError.ChecksumMismatch)
        return Manifest(rows, files, JSONObject().put("extracted", extracted).put("pdfs", pdfs))
    }

    private inline fun <T> zip(uri: Uri, block: (ZipInputStream) -> T): T {
        val input: InputStream = context.contentResolver.openInputStream(uri) ?: throw IOException("cannot open")
        return ZipInputStream(input.buffered()).use(block)
    }

    private fun bindRow(st: SQLiteStatement, cols: List<Col>, line: String) {
        val obj = Json.parseToJsonElement(line).jsonObject
        require(obj.keys == cols.map { it.name }.toSet()) { "columns differ in a row" }
        cols.forEachIndexed { i, col ->
            val index = i + 1
            val value = obj.getValue(col.name)
            if (value is JsonNull) {
                st.bindNull(index)
                return@forEachIndexed
            }
            val p = value as? JsonPrimitive
            when (col.kind) {
                Kind.INT -> st.bindLong(index, p!!.long)
                Kind.REAL -> st.bindDouble(index, p!!.double)
                Kind.TEXT -> st.bindText(index, p!!.also { require(it.isString) { "not text" } }.content)
                Kind.BOOL -> st.bindLong(index, if (p!!.boolean) 1L else 0L)
                Kind.DATETIME -> st.bindLong(index, BackupFormat.parseUtc(p!!.also { require(it.isString) }.content))
                Kind.JSON -> st.bindText(index, BackupFormat.pyJson(value))
            }
        }
    }

    private object Discard : OutputStream() {
        override fun write(b: Int) {}
        override fun write(b: ByteArray, off: Int, len: Int) {}
    }
}
