package com.dero.juststudykorean.data.backup

import androidx.room3.RoomDatabase
import androidx.sqlite.SQLiteConnection
import java.io.File
import java.io.IOException

/** The number of the last import in this database. In the file's header: it commits or rolls back with the import's rows. */
internal const val IMPORT_MARK = "PRAGMA application_id"

/**
 * D0224-1: the PDFs and texts of a backup and its database change together, even if the phone kills the app half way.
 * The files before are set aside as `backup-files.old-N` until import N is known to be in the database, or not.
 */
internal class FilesSwap(private val filesDir: File) {
    private val dir = File(filesDir, BackupFormat.FILES_DIR)
    /** The backup's files, while they are being read. */
    val staging = File(filesDir, "${BackupFormat.FILES_DIR}.new")

    /** The last thing of import [mark]'s transaction. */
    fun swap(mark: Long) {
        dir.mkdirs() // nothing yet: an empty folder, so there is always one to go back to
        move(dir, File(filesDir, OLD + mark))
        move(staging, dir)
    }

    /** After an import, and when the database opens: with import N in it ([mark] ≥ N) the old files go; without it, they come back. */
    fun settle(mark: Long) {
        for (old in filesDir.listFiles { f -> f.name.startsWith(OLD) }.orEmpty()) {
            val import = old.name.removePrefix(OLD).toLongOrNull() ?: continue
            if (import > mark) {
                staging.deleteRecursively()
                if (dir.exists()) move(dir, staging)
                move(old, dir)
            } else old.deleteRecursively()
        }
        staging.deleteRecursively()
    }

    private fun move(from: File, to: File) { if (!from.renameTo(to)) throw IOException("cannot move the backup files") }

    /** Settles an import cut short as the database opens, before anything reads it or its files. */
    class OnOpen(private val filesDir: File) : RoomDatabase.Callback() {
        override suspend fun onOpen(connection: SQLiteConnection) =
            FilesSwap(filesDir).settle(connection.prepare(IMPORT_MARK).use { it.step(); it.getLong(0) })
    }

    private companion object { const val OLD = "${BackupFormat.FILES_DIR}.old-" }
}
