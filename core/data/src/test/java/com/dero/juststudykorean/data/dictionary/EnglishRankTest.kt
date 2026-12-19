package com.dero.juststudykorean.data.dictionary

import android.database.sqlite.SQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File

/** D021-16: English → Korean on the real dictionary.db, the same 50 words measured on the phone (docs/poc/13-diccionario.md). */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class EnglishRankTest {
    private val dictionary = Dictionary { SQLiteDatabase.openDatabase(File("../../app/src/main/assets/dictionary.db").path, null, SQLiteDatabase.OPEN_READONLY) }

    private val words = listOf(
        "apple" to "사과",
        "milk" to "우유",
        "sea" to "바다",
        "train" to "기차",
        "umbrella" to "우산",
        "bed" to "침대",
        "refrigerator" to "냉장고",
        "bicycle" to "자전거",
        "airport" to "공항",
        "hospital" to "병원",
        "bank" to "은행",
        "library" to "도서관",
        "market" to "시장",
        "bag" to "가방",
        "glasses" to "안경",
        "window" to "창문",
        "chair" to "의자",
        "gift" to "선물",
        "birthday" to "생일",
        "weekend" to "주말",
        "weather" to "날씨",
        "song" to "노래",
        "homework" to "숙제",
        "exam" to "시험",
        "travel" to "여행",
        "photo" to "사진",
        "letter" to "편지",
        "wash" to "씻다",
        "laugh" to "웃다",
        "cry" to "울다",
        "open" to "열다",
        "close" to "닫다",
        "sell" to "팔다",
        "rest" to "쉬다",
        "borrow" to "빌리다",
        "hot" to "덥다",
        "cold" to "춥다",
        "sick" to "아프다",
        "pretty" to "예쁘다",
        "walk" to "걷다",
        "listen" to "듣다",
        "help" to "돕다",
        "make" to "만들다",
        "economy" to "경제",
        "culture" to "문화",
        "history" to "역사",
        "environment" to "환경",
        "experience" to "경험",
        "plan" to "계획",
        "habit" to "습관",
    )

    @Test
    fun theExpectedWordIsFirstIn45AndInTheTop3In48() = runBlocking {
        val found = words.map { (english, korean) -> korean to dictionary.english(english).map { it.lemma } }
        val first = found.count { (korean, lemmas) -> lemmas.firstOrNull() == korean }
        val top3 = found.count { (korean, lemmas) -> korean in lemmas }
        println("english first=$first top3=$top3")
        assertTrue("first $first of 50: ${found.filter { it.second.firstOrNull() != it.first }}", first >= 45)
        assertTrue("top 3 $top3 of 50", top3 >= 48)
    }

    @Test
    fun honorificsComeAfterTheirPlainWord() = runBlocking {
        for ((english, plain, honorific) in listOf(Triple("birthday", "생일", "생신"), Triple("age", "나이", "연세"), Triple("name", "이름", "성함"))) {
            val lemmas = dictionary.english(english).map { it.lemma }
            assertEquals("$english: $lemmas", plain, lemmas.first())
            if (honorific in lemmas) assertTrue("$english: $lemmas", lemmas.indexOf(honorific) > lemmas.indexOf(plain))
        }
    }
}
