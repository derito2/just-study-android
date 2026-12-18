package com.dero.juststudykorean.data.dictionary

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import com.dero.juststudykorean.korean.lemmas
import com.dero.juststudykorean.korean.morph.Morph
import com.dero.juststudykorean.korean.morph.RulesMorph
import com.dero.juststudykorean.korean.morph.dictionaryForm
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

// D021-16 (0.21.0 PR D): 한국어기초사전 in English, a read-only base apart from juststudy.db (assets/dictionary.db, built by
// tools/dictionary/build_dictionary.py). Never part of the backup and never mixed with your notes (D021-7).

/** One headword: [senses] are its English translations ("eat; have"), best first; [level] 초급, 중급, 고급 or null. */
data class DictEntry(
    val lemma: String, val pos: String?, val level: String?, val hanja: String?, val senses: List<String>, val definition: String?, val example: String?,
)

/** "학교 · school" (the first two senses). */
fun DictEntry.line(): String = "$lemma · ${senses.take(2).joinToString("; ")}"

const val DICTIONARY_MAX = 3

@Singleton
class Dictionary(private val open: () -> SQLiteDatabase) {
    @Inject constructor(@ApplicationContext context: Context) : this({ openAsset(context) })

    private val lock = Mutex()
    private var db: SQLiteDatabase? = null

    private suspend fun <T> query(block: (SQLiteDatabase) -> T): T = withContext(Dispatchers.IO) {
        val base = lock.withLock {
            db ?: run {
                val start = System.nanoTime()
                open().also { db = it; Log.i("JustStudy", "dictionary_open ms=${(System.nanoTime() - start) / 1_000_000}") }
            }
        }
        block(base)
    }

    /**
     * The entries of a Korean word, conjugated or not (사세요, 학교에서): the word itself; the analyzer's dictionary form
     * that the dictionary has; without its particle; else a verb of the dictionary the rules conjugate into it.
     */
    suspend fun korean(word: String, morph: Morph = RulesMorph): List<DictEntry> = query { db ->
        val w = word.trim(' ', '.', ',', '!', '?', '"', '\'')
        if (w.isEmpty()) return@query emptyList()
        entries(db, w).ifEmpty {
            val form = morph.dictionaryForm(w) { has(db, it) }
            form?.let { f -> entries(db, f.lemma).ifEmpty { f.related.firstNotNullOfOrNull { r -> entries(db, r).ifEmpty { null } } } }.orEmpty()
        }.ifEmpty {
            ENDINGS.filter { w.length > it.length && w.endsWith(it) }.firstNotNullOfOrNull { entries(db, w.dropLast(it.length)).ifEmpty { null } }.orEmpty()
        }.ifEmpty {
            lemmas(w, verbsNear(db, w)).firstNotNullOfOrNull { entries(db, it).ifEmpty { null } }.orEmpty()
        }
    }

    /** Korean words for an English word or short phrase ("school", "to go"): a translation that is exactly it first. */
    suspend fun english(text: String): List<DictEntry> = query { db ->
        val words = WORD.findAll(text.lowercase()).map { it.value }.toList().let { if (it.firstOrNull() == "to" && it.size > 1) it.drop(1) else it }
        if (words.isEmpty() || words.size > 6) return@query emptyList()
        search(db, words).ifEmpty { if (words.last().length > 3 && words.last().endsWith("s")) search(db, words.dropLast(1) + words.last().dropLast(1)) else emptyList() }
    }

    private fun search(db: SQLiteDatabase, words: List<String>): List<DictEntry> {
        val phrase = words.joinToString(" ")
        val ids = db.rawQuery(
            "SELECT f.entry_id, f.english, e.level FROM english_fts f JOIN entries e ON e.id = f.entry_id WHERE english_fts MATCH ? LIMIT 400",
            arrayOf("\"$phrase\""),
        ).use { c -> buildList { while (c.moveToNext()) add(Triple(c.getLong(0), c.getString(1), c.getString(2))) } }
        return ids.sortedWith(compareBy({ (_, en, _) -> englishRank(en, phrase) }, { (_, _, level) -> levelRank(level) }, { (_, en, _) -> en.length }))
            .map { it.first }.distinct().take(DICTIONARY_MAX).mapNotNull { entry(db, it) }
    }

    private fun has(db: SQLiteDatabase, lemma: String) =
        db.rawQuery("SELECT 1 FROM entries WHERE lemma = ? LIMIT 1", arrayOf(lemma)).use { it.moveToFirst() }

    private fun entries(db: SQLiteDatabase, lemma: String): List<DictEntry> =
        db.rawQuery("SELECT id, level, homonym FROM entries WHERE lemma = ?", arrayOf(lemma)).use { c ->
            buildList { while (c.moveToNext()) add(Triple(c.getLong(0), c.getString(1), c.getInt(2))) }
        }.sortedWith(compareBy({ levelRank(it.second) }, { it.third })).take(DICTIONARY_MAX).mapNotNull { entry(db, it.first) }

    private fun entry(db: SQLiteDatabase, id: Long): DictEntry? {
        val senses = db.rawQuery("SELECT english, definition FROM senses WHERE entry_id = ? ORDER BY n", arrayOf(id.toString())).use { c ->
            buildList { while (c.moveToNext()) add(c.getString(0) to c.getString(1)) }
        }
        return db.rawQuery("SELECT lemma, pos, level, hanja, example FROM entries WHERE id = ?", arrayOf(id.toString())).use { c ->
            if (!c.moveToFirst()) null else DictEntry(c.getString(0), c.getString(1), c.getString(2), c.getString(3), senses.map { it.first }, senses.firstOrNull()?.second, c.getString(4))
        }
    }

    /** Verbs and adjectives whose first syllable has the word's first consonant and vowel (들어요 -> 듣다, 바빠요 -> 바쁘다). */
    private fun verbsNear(db: SQLiteDatabase, word: String): Set<String> {
        val c = word.first()
        if (c !in '가'..'힣') return emptySet()
        val from = '가' + (c - '가') / 28 * 28
        return db.rawQuery(
            "SELECT lemma FROM entries WHERE lemma >= ? AND lemma < ? AND pos IN ('verb', 'adjective') AND lemma LIKE '%다'",
            arrayOf(from.toString(), (from + 28).toString()),
        ).use { cur -> buildSet { while (cur.moveToNext()) add(cur.getString(0)) } }
    }

    companion object {
        private val WORD = Regex("[a-z0-9']+")

        /** Particles and the copula, longest first: 학교에서 -> 학교, 학생이에요 -> 학생. */
        private val ENDINGS = listOf(
            "입니다", "이에요", "에서는", "에서도", "에서", "에게", "한테", "까지", "부터", "처럼", "으로", "이랑", "이다", "예요",
            "은", "는", "이", "가", "을", "를", "에", "의", "도", "만", "와", "과", "로", "랑",
        )

        internal fun levelRank(level: String?) = when (level) { "초급" -> 0; "중급" -> 1; "고급" -> 2; else -> 3 }

        /** 0: one of the translations is exactly [phrase] ("eat; have" for "eat"); 1: one starts with it; 2: it is inside. */
        internal fun englishRank(english: String, phrase: String): Int {
            val items = english.lowercase().split(';', ',').map { it.trim() }
            return when {
                items.any { it == phrase || it == "to $phrase" } -> 0
                items.any { it.startsWith("$phrase ") } -> 1
                else -> 2
            }
        }

        /** Copies the asset once per installed version to noBackupFilesDir (SQLite can't read inside the APK) and opens it read-only. */
        private fun openAsset(context: Context): SQLiteDatabase {
            val stamp = context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime
            val dir = context.noBackupFilesDir
            val file = File(dir, "dictionary-$stamp.db")
            if (!file.exists()) {
                dir.listFiles { f -> f.name.startsWith("dictionary-") }?.forEach { it.delete() }
                val tmp = File(dir, "dictionary.tmp")
                context.assets.open("dictionary.db").use { input -> tmp.outputStream().use { input.copyTo(it) } }
                check(tmp.renameTo(file)) { "dictionary copy failed" }
            }
            return SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS)
        }
    }
}
