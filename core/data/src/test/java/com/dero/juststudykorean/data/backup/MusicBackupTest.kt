package com.dero.juststudykorean.data.backup

import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.db.SongAnalysesEntity
import com.dero.juststudykorean.data.db.SongLinesEntity
import com.dero.juststudykorean.data.db.SongWordsEntity
import com.dero.juststudykorean.data.db.SongsEntity
import com.dero.juststudykorean.data.golden.GoldenDb
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

/** D0212-6: Music Study's four tables travel in `phone/music/`, an optional section of the v1 backup. Invented songs only. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class MusicBackupTest : GoldenDb() {
    private val t = NOW.toEpochMilli()

    private fun twoSongs() = runBlocking {
        db.songsDao().insert(SongsEntity(1, "Test Song", "Test Artist", null, "paste", true, t, t + 5))
        db.songsDao().insert(SongsEntity(2, "Second Song", null, "Album", "txt", false, t + 1, null))
        db.songLinesDao().insert(
            listOf(
                SongLinesEntity(1, 1, 0, "작은 고양이가 걸어요", false, "A small cat walks", t),
                SongLinesEntity(2, 1, 1, "비가 와요", true, null, null),
                SongLinesEntity(3, 2, 0, "학교에 가요", false, null, null),
            ),
        )
        db.songAnalysesDao().insert(SongAnalysesEntity(1, 1, 0, 1, null, "meaning", true, "music-3", "- A cat walks.", t))
        db.songWordsDao().insert(SongWordsEntity(9_999_999, 1, 0, t))
    }

    private fun export(name: String): File = File(context.cacheDir, name).also {
        assertTrue(runBlocking { BackupExporter(context, db).export(Uri.fromFile(it)) } is ExportResult.Ok)
    }

    private fun import(zip: File) = runBlocking { BackupImporter(context, db).import(Uri.fromFile(zip)) }

    private fun shas(zip: File): Map<String, String> = ZipFile(zip).use { z ->
        z.entries().toList().filter { it.name.endsWith(".jsonl") }.associate { e ->
            e.name to MessageDigest.getInstance("SHA-256").digest(z.getInputStream(e).readBytes()).joinToString("") { "%02x".format(it) }
        }
    }

    private fun songs() = runBlocking { db.songsDao().all() }

    /** A copy of [zip] with [entry]'s bytes replaced. */
    private fun withEntry(zip: File, entry: String, bytes: ByteArray): File = File(context.cacheDir, "changed.zip").also { out ->
        ZipFile(zip).use { z ->
            ZipOutputStream(out.outputStream()).use { zos ->
                for (e in z.entries()) {
                    zos.putNextEntry(ZipEntry(e.name))
                    zos.write(if (e.name == entry) bytes else z.getInputStream(e).readBytes())
                    zos.closeEntry()
                }
            }
        }
    }

    @Test
    fun exportImportIsIdenticalTableByTable() {
        twoSongs()
        val first = export("first.jsbackup.zip")
        val music = shas(first).keys.filter { it.startsWith("phone/music/") }.sorted()
        assertEquals(MUSIC_SCHEMA.keys.map { BackupFormat.musicEntry(it) }.sorted(), music)
        runBlocking { db.songsDao().delete(1) }
        val result = import(first)
        assertTrue(result is ImportResult.Ok)
        assertEquals(22, (result as ImportResult.Ok).tables)
        assertEquals(shas(first), shas(export("second.jsbackup.zip"))) // the 18 and the 4, byte for byte
        assertEquals(listOf(1L, 2L), songs().map { it.id }) // ids kept
    }

    @Test
    fun theEighteenTablesStayAsBefore() {
        twoSongs()
        val tables = shas(export("new.jsbackup.zip")).filterKeys { it.startsWith("tables/") }
        assertEquals(shas(file("fixture.jsbackup.zip")), tables)
    }

    // A backup from before D0212-6 has no Music section: it imports, and Replace everything leaves Music empty.
    @Test
    fun anOldBackupImportsAndEmptiesMusic() {
        twoSongs()
        assertTrue(import(file("fixture.jsbackup.zip")) is ImportResult.Ok)
        assertEquals(emptyList<SongsEntity>(), songs())
        assertEquals(0, runBlocking { db.songLinesDao().count(1) })
    }

    @Test
    fun aDamagedMusicSectionChangesNothing() {
        twoSongs()
        val zip = export("good.jsbackup.zip")
        runBlocking { db.songsDao().delete(2) }
        val before = songs()
        assertEquals(ImportResult.Failed(BackupError.ChecksumMismatch), import(withEntry(zip, BackupFormat.musicEntry("songs"), "{}\n".toByteArray())))
        assertEquals(before, songs())
    }

    @Test
    fun aMusicTableMissingFromTheManifestIsCorrupt() {
        twoSongs()
        val zip = export("good.jsbackup.zip")
        val manifest = ZipFile(zip).use { z -> z.getInputStream(z.getEntry(BackupFormat.MANIFEST)).readBytes().decodeToString() }
        val cut = org.json.JSONObject(manifest).apply { getJSONObject(BackupFormat.MUSIC_KEY).remove("song_words") }
        assertEquals(ImportResult.Failed(BackupError.Corrupt), import(withEntry(zip, BackupFormat.MANIFEST, cut.toString().toByteArray())))
        assertEquals(2, songs().size)
    }
}
