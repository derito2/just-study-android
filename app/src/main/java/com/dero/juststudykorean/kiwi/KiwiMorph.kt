package com.dero.juststudykorean.kiwi

import com.dero.juststudykorean.korean.grammar.WordKind
import com.dero.juststudykorean.nlp.NlpClient
import com.dero.juststudykorean.nlp.NlpService
import com.dero.juststudykorean.korean.morph.Morph
import com.dero.juststudykorean.korean.morph.Reading
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton
import kr.pe.bab2min.Kiwi
import kr.pe.bab2min.Kiwi.POSTag

/**
 * D021-15: Kiwi's readings (top 3) of a word; none while it loads or if it failed (the rules answer then). D021-17: Kiwi
 * runs in the :nlp process (NlpService); this asks it over Binder and never waits for it to start.
 */
@Singleton
class KiwiMorph @Inject constructor(private val nlp: NlpClient) : Morph {
    override fun warmUp() = nlp.warmKiwi()

    override fun readings(text: String, start: Int, end: Int): List<Reading> {
        if (start < 0 || end > text.length || start >= end) return emptyList()
        val packed = nlp.now { it.readings(text, start, end) } ?: return emptyList()
        if (packed.isEmpty()) return emptyList()
        return packed.split(NlpService.RECORD).mapNotNull { r ->
            val f = r.split(NlpService.FIELD)
            if (f.size != 3) null else Reading(f[0], f[1].takeIf { it.isNotEmpty() }?.let { WordKind.valueOf(it) }, f[2].toBoolean())
        }
    }

    companion object {
        const val TOP_N = 3
        private val OPTION = Kiwi.AnalyzeOption(Kiwi.Match.allWithNormalizing)

        /** Kiwi in this same process (tests that measure Kiwi itself; the app uses the :nlp process). */
        fun inProcess(holder: KiwiHolder): Morph = object : Morph {
            override fun warmUp() = holder.warmUp()
            override fun readings(text: String, start: Int, end: Int) = analyze(holder, text, start, end)
        }

        /** In the process that holds Kiwi: its readings of the word at [start, end); none while it loads. */
        fun analyze(holder: KiwiHolder, text: String, start: Int, end: Int): List<Reading> {
            if (start < 0 || end > text.length || start >= end) return emptyList()
            val results = holder.withKiwi { it.analyze(text, TOP_N, OPTION) } ?: return emptyList()
            return results.mapNotNull { reading(it.tokens, start, end) }.distinctBy { it.lemma }
        }

        private fun nounLike(tag: Int) = tag == POSTag.nng.toInt() || tag == POSTag.nnp.toInt() || tag == POSTag.nnb.toInt() ||
            tag == POSTag.np.toInt() || tag == POSTag.nr.toInt() || tag == POSTag.xr.toInt()

        private fun kind(tag: Int) = when (tag) {
            POSTag.vv.toInt(), POSTag.xsv.toInt() -> WordKind.Verb
            POSTag.va.toInt(), POSTag.xsa.toInt() -> WordKind.Adjective
            else -> null
        }

        /**
         * The dictionary form of the word at [start, end) in one analysis (PoC 12, docs/poc/12-kiwi.md): a verb or
         * adjective is its stem + 다 (추워요 -> 춥/VA-I -> 춥다); a noun or adverb + 하/되, or a noun + verb, is one verb
         * (공부했어요 -> 공부하다, 잘해요 -> 잘하다, 배고파요 -> 배고프다); 님 stays on its noun (선생님), the plural 들
         * does not; a noun with a particle or the copula is the noun (학교에서 -> 학교).
         */
        fun reading(tokens: Array<Kiwi.Token>, start: Int, end: Int): Reading? {
            for (i in tokens.indices) {
                val t = tokens[i]
                if (t.position < start || t.position >= end) continue
                val tag = t.tag.toInt() and 0x7F // the high bit marks an irregular stem (VV-I)
                val irregular = t.tag.toInt() and 0x80 != 0
                val next = tokens.getOrNull(i + 1)?.takeIf { it.position < end }
                val nt = next?.let { it.tag.toInt() and 0x7F } ?: -1
                val nIrregular = next != null && next.tag.toInt() and 0x80 != 0
                if (nounLike(tag) || tag == POSTag.mag.toInt()) {
                    if (nt == POSTag.xsv.toInt() || nt == POSTag.xsa.toInt()) return Reading(t.form + next!!.form + "다", kind(nt), nIrregular)
                    if (tag == POSTag.mag.toInt()) return Reading(t.form)
                    if (nt == POSTag.vv.toInt() || nt == POSTag.va.toInt()) return Reading(t.form + next!!.form + "다", kind(nt), nIrregular)
                    if (nt == POSTag.xsn.toInt() && next!!.form != "들") return Reading(t.form + next.form)
                    return Reading(t.form)
                }
                if (tag == POSTag.vv.toInt() || tag == POSTag.va.toInt() || tag == POSTag.vx.toInt() || tag == POSTag.vcn.toInt()) {
                    return Reading(t.form + "다", kind(tag), irregular)
                }
            }
            return null
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class MorphModule {
    @Binds abstract fun morph(kiwi: KiwiMorph): Morph
}
