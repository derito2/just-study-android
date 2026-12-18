package com.dero.juststudykorean.data.dictionary

import android.database.sqlite.SQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.korean.morph.Morph
import com.dero.juststudykorean.korean.morph.Reading
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File

/** The mini base built by tools/dictionary/build_dictionary.py from tools/dictionary/fixtures/mini.xml. */
fun miniDictionary() = Dictionary {
    val file = File.createTempFile("dictionary", ".db").apply { deleteOnExit() }
    Dictionary::class.java.getResourceAsStream("/dictionary-mini.db")!!.use { input -> file.outputStream().use { input.copyTo(it) } }
    SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY)
}

/** D021-16: the dictionary on a mini base built by tools/dictionary/build_dictionary.py from tools/dictionary/fixtures/mini.xml. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class DictionaryTest {
    private val dictionary = miniDictionary()

    private fun lemmas(entries: List<DictEntry>) = entries.map { it.lemma }

    @Test
    fun koreanToEnglishPutsTheBeginnerHomonymFirst() = runBlocking {
        val found = dictionary.korean("먹다")
        assertEquals(listOf("먹다", "먹다"), lemmas(found))
        assertEquals(listOf("eat; have; consume", "drink; have"), found[0].senses)
        assertEquals("초급", found[0].level)
        assertEquals("먹다 · eat; have; consume; drink; have", found[0].line())
        assertEquals("學校", dictionary.korean("학교").single().hanja)
    }

    @Test
    fun aParticleOrTheCopulaComesOff() = runBlocking {
        assertEquals(listOf("학교"), lemmas(dictionary.korean("학교에서")))
        assertEquals(listOf("학교"), lemmas(dictionary.korean("학교예요.")))
        assertEquals(listOf("학교"), lemmas(dictionary.korean("학교가"))) // not a verb 학교가다
    }

    @Test
    fun aConjugatedWordFindsItsVerbByTheRules() = runBlocking {
        assertEquals("먹다", dictionary.korean("먹었어요").first().lemma)
        assertEquals("바쁘다", dictionary.korean("바빠요").first().lemma)
        assertEquals("가다", dictionary.korean("가요").first().lemma)
        assertEquals("듣다", dictionary.korean("들어요").first().lemma) // the stem's last consonant changes
        assertEquals("가다", dictionary.korean("가는").first().lemma) // a verb, not 가 + 는
    }

    @Test
    fun theAnalyzerChoosesAReadingTheDictionaryHas() = runBlocking {
        val kiwi = object : Morph {
            override fun readings(text: String, start: Int, end: Int) = when (text) {
                "들었어" -> listOf(Reading("들다"), Reading("듣다"))
                "학교에서" -> listOf(Reading("학교"))
                else -> emptyList()
            }
        }
        // The rules first (D021-15): 들었어 is 듣다 by the rules even if the analyzer read 들다 first.
        assertEquals("듣다", dictionary.korean("들었어", kiwi).first().lemma)
        assertEquals("학교", dictionary.korean("학교에서", kiwi).first().lemma)
        // An honorific the analyzer misses comes from the table: 계세요 -> 계시다.
        assertEquals("계시다", dictionary.korean("계세요", kiwi).first().lemma)
    }

    @Test
    fun englishToKoreanPutsTheExactTranslationFirst() = runBlocking {
        assertEquals("학교", dictionary.english("school").first().lemma)
        assertEquals(listOf("학교", "초등학교", "통학"), lemmas(dictionary.english("school")))
        assertEquals("가다", dictionary.english("to go").first().lemma)
        assertEquals("학교", dictionary.english("schools").first().lemma)
        assertEquals("초등학교", dictionary.english("elementary school").first().lemma)
    }

    @Test
    fun nothingFoundIsEmptyAndOddInputDoesNotBreak() = runBlocking {
        assertTrue(dictionary.korean("외계어").isEmpty()) // no English: not in the base
        assertTrue(dictionary.korean("").isEmpty())
        assertTrue(dictionary.english("\"*) OR NEAR(").isEmpty())
        assertTrue(dictionary.english("zzzz").isEmpty())
    }
}
