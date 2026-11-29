package com.dero.juststudykorean.data.music

import com.dero.juststudykorean.ai.AiRequest
import com.dero.juststudykorean.ai.AiUse
import com.dero.juststudykorean.ai.NanoGate
import com.dero.juststudykorean.korean.ai.MusicAction
import com.dero.juststudykorean.korean.ai.MusicSelection
import com.dero.juststudykorean.korean.ai.musicProblems
import com.dero.juststudykorean.korean.ai.musicPrompt
import javax.inject.Inject
import javax.inject.Singleton

/** One tab's result (design/music.md 5's states). */
sealed interface Analysis {
    data class Ok(val text: String) : Analysis
    data object NoNano : Analysis
    data object Busy : Analysis
    data object Failed : Analysis
}

private fun MusicAction.use() = when (this) {
    MusicAction.Meaning -> AiUse.MusicMeaning
    MusicAction.Translation -> AiUse.MusicTranslation
    MusicAction.Grammar -> AiUse.MusicGrammar
    MusicAction.Words -> AiUse.MusicWords
    MusicAction.Explain -> AiUse.MusicExplain
}

/**
 * Music Study's analyses (FASE_12_PLAN PR 4): only through NanoGate, each prompt versioned with its validator; what
 * fails the validator is never shown nor kept. Kept in song_analyses (phone-only, D12-3); an opened analysis reviews its lines.
 */
@Singleton
class MusicAi @Inject constructor(private val gate: NanoGate, private val songs: SongRepository) {
    fun ready() = gate.ready()

    /** [first]..[last]: the lines' positions; [word]: a word's analysis; [songLines]: the whole song (the validator's "continues"). */
    suspend fun analyze(
        songId: Long, first: Int, last: Int, word: String?, action: MusicAction, withContext: Boolean, sel: MusicSelection, songLines: List<String>,
    ): Analysis {
        val key = action.name.lowercase()
        songs.cachedAnalysis(songId, first, last, word, key, withContext, action.version)?.let {
            songs.markReviewed(songId, first, last)
            return Analysis.Ok(it)
        }
        val prompt = musicPrompt(action, sel)
        val text = gate.ask(AiRequest(action.use(), action.version, prompt, prompt, action.maxTokens)) { out -> out.takeIf { musicProblems(action, it, sel, songLines).isEmpty() } }
            ?: return when (gate.lastResult) {
                "busy", "pdf_queued", "stuck" -> Analysis.Busy
                "unavailable", "background" -> Analysis.NoNano
                else -> Analysis.Failed
            }
        songs.saveAnalysis(songId, first, last, word, key, withContext, action.version, text)
        songs.markReviewed(songId, first, last)
        return Analysis.Ok(text)
    }
}
