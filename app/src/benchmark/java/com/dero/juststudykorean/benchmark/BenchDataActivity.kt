package com.dero.juststudykorean.benchmark

import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.dero.juststudykorean.data.backup.BackupImporter
import com.dero.juststudykorean.data.backup.ImportResult
import com.dero.juststudykorean.data.documents.DocumentIndexer
import com.dero.juststudykorean.data.flashcards.FlashcardRepository
import com.dero.juststudykorean.data.progress.WordProgress
import com.dero.juststudykorean.data.teacher.TeacherService
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.io.File
import java.util.zip.ZipFile
import javax.inject.Inject

/**
 * Benchmark build only (D021-16): fills the benchmark app from a backup the way Settings → Import backup does, and says
 * whether it holds one, so the macrobenchmark never measures an empty app. Started by the shell (DUMP); nothing in the log.
 * Extra "import": a backup's file name in this app's external files dir (tools/benchmark/import_backup.sh pushes it);
 * it is imported, then deleted, and up to [TEACHER_WORDS] card words that Teacher answers from your notes are written to
 * [TEACHER_FILE] for the fair Teacher flow (the same in every version: no dictionary, no model).
 * The candidates: card words, then Hangul words of your notes; only the 3 chosen leave this code, to the app's own dir.
 * Always: [DATA_FILE] with "notes_fts=N cards=N backup_cards=N" (or "error=…"): counts only.
 */
@AndroidEntryPoint
class BenchDataActivity : ComponentActivity() {
    @Inject lateinit var importer: BackupImporter
    @Inject lateinit var indexer: DocumentIndexer
    @Inject lateinit var words: WordProgress
    @Inject lateinit var flashcards: FlashcardRepository
    @Inject lateinit var teacher: TeacherService

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dir = getExternalFilesDir(null)!!
        val backup = intent.getStringExtra("import")?.let { File(dir, File(it).name) }
        lifecycleScope.launch {
            val state = runCatching {
                if (backup != null) importFrom(backup, dir)
                "notes_fts=${count("notes_fts")} cards=${count("flashcards")} backup_cards=${File(dir, EXPECTED_FILE).takeIf { it.exists() }?.readText()?.trim() ?: "unknown"}"
            }.getOrElse { "error=${it.javaClass.simpleName}" }
            File(dir, DATA_FILE).writeText(state)
            finish()
        }
    }

    private suspend fun importFrom(backup: File, dir: File) {
        // How many cards the backup brings: a backup may have none, but then none is no failure.
        val backupCards = ZipFile(backup).use { zip -> zip.getEntry("tables/flashcards.jsonl")?.let { e -> zip.getInputStream(e).bufferedReader().useLines { l -> l.count { it.isNotBlank() } } } ?: 0 }
        File(dir, EXPECTED_FILE).writeText("$backupCards")
        try {
            val result = importer.import(Uri.fromFile(backup))
            check(result is ImportResult.Ok) { "import failed" }
            // As SettingsViewModel.importNow: none of these is in the backup.
            indexer.rebuildIndex()
            words.rebuildWordState()
            flashcards.rebuildFsrs()
        } finally {
            backup.delete()
        }
        val cardWords = read { db -> db.rawQuery("SELECT korean_word FROM flashcards ORDER BY id", null).use { c -> buildList { while (c.moveToNext()) add(c.getString(0).trim()) } } }
        val noteWords = read { db -> db.rawQuery("SELECT text FROM notes_fts ORDER BY rowid LIMIT 200", null).use { c -> buildList { while (c.moveToNext()) addAll(HANGUL_WORD.findAll(c.getString(0)).map { it.value }) } } }
        val answered = mutableListOf<String>()
        for (w in (cardWords + noteWords).filter { it.isNotEmpty() && ' ' !in it }.distinct().take(CANDIDATES)) {
            if (answered.size == TEACHER_WORDS) break
            if (teacher.ask(question(w)).let { it.status == "answered" && it.sources.isNotEmpty() }) answered += w
        }
        File(dir, TEACHER_FILE).writeText(answered.joinToString("\n"))
    }

    /** The app's own database, read only (this build has no Room on its classpath). */
    private fun <T> read(block: (SQLiteDatabase) -> T): T =
        SQLiteDatabase.openDatabase(getDatabasePath("juststudy.db").path, null, SQLiteDatabase.OPEN_READONLY).use(block)

    private fun count(table: String) = read { db -> db.rawQuery("SELECT COUNT(*) FROM $table", null).use { it.moveToFirst(); it.getInt(0) } }

    companion object {
        const val DATA_FILE = "bench_data.txt"
        const val TEACHER_FILE = "bench_teacher.txt"
        const val EXPECTED_FILE = "bench_expected.txt"
        const val TEACHER_WORDS = 3
        private const val CANDIDATES = 60
        private val HANGUL_WORD = Regex("[가-힣]{2,4}")
        fun question(word: String) = "What does $word mean?"
    }
}
