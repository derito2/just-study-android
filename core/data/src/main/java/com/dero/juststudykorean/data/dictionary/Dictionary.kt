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
     * The entries of a Korean word, conjugated or not (사세요, 학교에서): the word itself; else, as in D021-15, the rules first:
     * a verb of the dictionary they conjugate into it (the analyzer's if it is one of them, else the most basic level); else
     * the analyzer's dictionary form that the dictionary has (or the plain verb of an honorific). A word of 2+ syllables before a
     * particle goes before the verbs.
     */
    suspend fun korean(word: String, morph: Morph = RulesMorph): List<DictEntry> = query { db ->
        val w = word.trim(' ', '.', ',', '!', '?', '"', '\'')
        if (w.isEmpty()) return@query emptyList()
        // A word of 2+ syllables before a particle (잡지를 is 잡지, not 잡다); 가는 is left to the verbs.
        fun withoutParticle(minStem: Int) = ENDINGS.filter { w.length - it.length >= minStem && w.endsWith(it) }
            .firstNotNullOfOrNull { entries(db, w.dropLast(it.length)).ifEmpty { null } }.orEmpty()
        entries(db, w).ifEmpty { withoutParticle(2) }.ifEmpty {
            val rules = lemmas(w, verbsNear(db, w))
            val form = morph.dictionaryForm(w) { has(db, it) }
            val verb = form?.lemma?.takeIf { it in rules } ?: rules.minByOrNull { lemma -> entries(db, lemma).minOfOrNull { levelRank(it.level) } ?: 4 }
            when {
                verb != null -> entries(db, verb)
                form != null -> entries(db, form.lemma).ifEmpty { form.related.firstNotNullOfOrNull { r -> entries(db, r).ifEmpty { null } }.orEmpty() }
                else -> emptyList()
            }
        }.ifEmpty { withoutParticle(1) }
    }

    /** Korean words for an English word or short phrase ("school", "to go"): a translation that is exactly it first. */
    suspend fun english(text: String): List<DictEntry> = query { db ->
        val words = WORD.findAll(text.lowercase()).map { it.value }.toList().let { if (it.firstOrNull() == "to" && it.size > 1) it.drop(1) else it }
        if (words.isEmpty() || words.size > 6) return@query emptyList()
        search(db, words).ifEmpty { if (words.last().length > 3 && words.last().endsWith("s")) search(db, words.dropLast(1) + words.last().dropLast(1)) else emptyList() }
    }

    private class Hit(val id: Long, val n: Int, val english: String, val level: String?, val lemma: String, val definition: String?, val first: String?)

    /**
     * Same order for every English search (D021-16): the most basic level; honorific words (생신, 진지, 댁…) after the plain one;
     * the word is the entry's first meaning (its first translation, or its first definition starts with it: 닫다 "To close…");
     * then the translation's place in its list, the shortest headword, an exact translation, the most senses with it, the fewest translations (씻다 "wash" before 감다 "wash; bathe").
     */
    private fun search(db: SQLiteDatabase, words: List<String>): List<DictEntry> {
        val phrase = words.joinToString(" ")
        val hits = db.rawQuery(
            "SELECT f.entry_id, f.n, f.english, e.level, e.lemma, s.definition, d.definition FROM english_fts f JOIN entries e ON e.id = f.entry_id " +
                "LEFT JOIN senses s ON s.entry_id = f.entry_id AND s.n = f.n LEFT JOIN senses d ON d.entry_id = f.entry_id AND d.n = 1 WHERE english_fts MATCH ? LIMIT 400",
            arrayOf("\"$phrase\""),
        ).use { c -> buildList { while (c.moveToNext()) add(Hit(c.getLong(0), c.getInt(1), c.getString(2), c.getString(3), c.getString(4), c.getString(5), c.getString(6))) } }
        return hits.groupBy { it.id }.values.sortedWith(
            compareBy<List<Hit>>(
                { levelRank(it[0].level) },
                { e -> e.any { honorific(it.definition) } },
                { e -> e.none { it.n == 1 } && !firstMeaning(e[0].first, phrase) },
                { e -> e.minOf { place(it.english, phrase) } },
                { it[0].lemma.length },
                { e -> e.minOf { englishRank(it.english, phrase) } },
                { e -> -e.count { englishRank(it.english, phrase) == 0 } },
                { e -> e.filter { englishRank(it.english, phrase) == 0 }.minOfOrNull { items(it.english).size } ?: 99 },
            ),
        ).map { it[0] }.distinctBy { it.lemma }.take(DICTIONARY_MAX).mapNotNull { entry(db, it.id) }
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

    /**
     * The verbs and adjectives a conjugated word can come from: the ones whose first syllable has its first consonant and vowel
     * (들어요 -> 듣다, 바빠요 -> 바쁘다), and the one-syllable stems with its first consonant, whose vowel can change (써요 -> 쓰다).
     */
    private fun verbsNear(db: SQLiteDatabase, word: String): Set<String> {
        val c = word.first()
        if (c !in '가'..'힣') return emptySet()
        val syllable = '가' + (c - '가') / 28 * 28
        val consonant = '가' + (c - '가') / 588 * 588
        return db.rawQuery(
            "SELECT lemma FROM entries WHERE pos IN ('verb', 'adjective') AND lemma LIKE '%다' AND " +
                "((lemma >= ? AND lemma < ?) OR (lemma >= ? AND lemma < ? AND length(lemma) = 2))",
            arrayOf(syllable.toString(), (syllable + 28).toString(), consonant.toString(), (consonant + 588).toString()),
        ).use { cur -> buildSet { while (cur.moveToNext()) add(cur.getString(0)) } }
    }

    companion object {
        private val WORD = Regex("[a-z0-9']+")

        /** Particles and the copula, longest first: 학교에서 -> 학교, 학생이에요 -> 학생. */
        private val ENDINGS = listOf(
            "입니다", "이에요", "에서는", "에서도", "에서", "에게", "한테", "까지", "부터", "처럼", "으로", "이랑", "이다", "예요",
            "은", "는", "이", "가", "을", "를", "에", "의", "도", "만", "와", "과", "로", "랑",
        )

        /** krdict marks honorific senses in English as Korean marks them (높임말로, 높이는 말로): "(honorific)", "(polite form)", "(formal, … raising)". */
        private val HONORIFIC = Regex("""\((?:honorific|(?:very )?polite form|formal, [a-z -]*raising)\)""", RegexOption.IGNORE_CASE)
        internal fun honorific(definition: String?) = definition != null && HONORIFIC.containsMatchIn(definition)

        /** The first definition opens with the word: "To close something…" for "close". */
        internal fun firstMeaning(definition: String?, phrase: String) = definition?.lowercase()?.let { it.startsWith("to $phrase ") || it.startsWith("$phrase ") } == true

        internal fun levelRank(level: String?) = when (level) { "초급" -> 0; "중급" -> 1; "고급" -> 2; else -> 3 }

        private fun items(english: String) = english.lowercase().split(';').map { it.trim() }

        /** Where [phrase] is in the list of translations ("have; eat": 1 for "eat"); 9 if it is not one of them. */
        internal fun place(english: String, phrase: String) = items(english).indexOfFirst { it == phrase || it == "to $phrase" }.let { if (it < 0) 9 else it }

        /** 0: one of the translations is exactly [phrase] ("eat; have" for "eat"); 1: one starts with it; 2: it is inside. */
        internal fun englishRank(english: String, phrase: String): Int {
            val items = items(english)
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
