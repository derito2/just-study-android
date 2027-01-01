package com.dero.juststudykorean.data.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.dero.juststudykorean.data.progress.TimelineUnit
import com.dero.juststudykorean.korean.Scheduling
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

enum class ThemeMode { System, Light, Dark }
enum class CardDirection { KoToEn, EnToKo, Both }

/** F1 (design/beta.md 8): the Daily Reminder, off by default, at [minuteOfDay] (8:00 PM). */
data class Reminder(val on: Boolean = false, val minuteOfDay: Int = 20 * 60)

/** design/ajustes.md AJ-32: the most questions a quiz can ask for; a larger saved count reads as this. */
const val QUIZ_MAX_COUNT = 25
const val RETENTION_DEFAULT = 90
val RETENTION_RANGE = 80..95

/** design/ajustes.md AJ-25: how Flashcards shows the decks; stored as `grid` | `list`. */
enum class DecksLayout { Grid, List }

/** The New quiz form (design/quiz.md A.2), kept between sessions. An empty [documentIds] means all documents. */
data class QuizForm(
    val count: Int = 5,
    val documentIds: Set<Long> = emptySet(),
    val types: Set<String> = setOf("ko_to_en", "write_ko", "vocab_recognition", "en_to_ko", "fill_blank", "multiple_choice", "grammar_selection"),
    val levels: Set<Int> = setOf(1, 2),
)

/** The user's choices, in DataStore Preferences (app private storage). */
@Singleton
class UserPrefs @Inject constructor(private val store: DataStore<Preferences>) {
    val themeMode: Flow<ThemeMode> = store.data.map { it[THEME].toEnum(ThemeMode.System) }
    val cardDirection: Flow<CardDirection> = store.data.map { it[CARD_DIRECTION].toEnum(CardDirection.KoToEn) }
    val typeAnswer: Flow<Boolean> = store.data.map { it[TYPE_ANSWER] ?: false }
    /** Dashboard: the chart's period, and the streak seen on the last visit (for the bump when it grows). */
    val chartUnit: Flow<TimelineUnit> = store.data.map { it[CHART_UNIT].toEnum(TimelineUnit.Day) }
    val lastStreak: Flow<Int> = store.data.map { it[LAST_STREAK] ?: 0 }
    val quizForm: Flow<QuizForm> = store.data.map {
        val d = QuizForm()
        QuizForm(
            (it[QUIZ_COUNT] ?: d.count).coerceIn(1, QUIZ_MAX_COUNT),
            it[QUIZ_DOCS]?.split(",")?.mapNotNull(String::toLongOrNull)?.toSet() ?: d.documentIds,
            it[QUIZ_TYPES]?.split(",")?.filter(String::isNotEmpty)?.toSet() ?: d.types,
            it[QUIZ_LEVELS]?.split(",")?.mapNotNull(String::toIntOrNull)?.toSet() ?: d.levels,
        )
    }
    /** Review options (Again in minutes; Hard, Good and Easy in hours): the web kept them in data/flashcard_options.json. */
    val scheduling: Flow<Scheduling> = store.data.map {
        val d = Scheduling()
        Scheduling(it[AGAIN] ?: d.againMinutes, it[HARD] ?: d.hardHours, it[GOOD] ?: d.goodHours, it[EASY] ?: d.easyHours)
    }

    /** Games (design/games.md 9): the clock of the typing games; on by default. */
    val decksLayout: Flow<DecksLayout> = store.data.map { if (it[DECKS_LAYOUT] == "list") DecksLayout.List else DecksLayout.Grid }
    /** D022-15: the ids of the bar's 14 icons in the owner's order; empty: never changed. The bar repairs it. Not in the backup. */
    val barOrder: Flow<List<String>> = store.data.map { it[BAR_ORDER]?.split(",").orEmpty() }
    suspend fun setBarOrder(ids: List<String>) { store.edit { it[BAR_ORDER] = ids.joinToString(",") } }
    suspend fun setDecksLayout(layout: DecksLayout) { store.edit { it[DECKS_LAYOUT] = layout.name.lowercase() } }
    val typingTimer: Flow<Boolean> = store.data.map { it[TYPING_TIMER] ?: true }
    suspend fun setTypingTimer(on: Boolean) { store.edit { it[TYPING_TIMER] = on } }

    /** D10-3: the Korean voice says the word at the end of each Games round. On by default. */
    val gamesSpeakWord: Flow<Boolean> = store.data.map { it[GAMES_SPEAK_WORD] ?: true }
    suspend fun setGamesSpeakWord(on: Boolean) { store.edit { it[GAMES_SPEAK_WORD] = on } }
    /** Speak It (PR 11): you refused the microphone in Games; it leaves the draw until Android says it is granted. */
    val gamesMicDenied: Flow<Boolean> = store.data.map { it[GAMES_MIC_DENIED] ?: false }
    suspend fun setGamesMicDenied(on: Boolean) { store.edit { it[GAMES_MIC_DENIED] = on } }

    val reminder: Flow<Reminder> = store.data.map { Reminder(it[REMINDER_ON] ?: false, it[REMINDER_MINUTE] ?: Reminder().minuteOfDay) }
    suspend fun setReminder(r: Reminder) { store.edit { it[REMINDER_ON] = r.on; it[REMINDER_MINUTE] = r.minuteOfDay } }

    /** R1-14: repeats you skipped ("{document}:{kind}:{text}"), not asked again when the document is reprocessed. */
    val skippedDuplicates: Flow<Set<String>> = store.data.map { it[SKIPPED_DUPLICATES].orEmpty() }
    suspend fun addSkippedDuplicates(keys: Collection<String>) { store.edit { it[SKIPPED_DUPLICATES] = it[SKIPPED_DUPLICATES].orEmpty() + keys } }

    suspend fun setThemeMode(mode: ThemeMode) { store.edit { it[THEME] = mode.name } }
    suspend fun setCardDirection(direction: CardDirection) { store.edit { it[CARD_DIRECTION] = direction.name } }
    suspend fun setTypeAnswer(on: Boolean) { store.edit { it[TYPE_ANSWER] = on } }
    /** F2 (design/beta.md 2.1): Fill the Gap and Listen Only in a review session; both off, the session is as before. */
    val gapCards: Flow<Boolean> = store.data.map { it[GAP_CARDS] ?: false }
    val listenCards: Flow<Boolean> = store.data.map { it[LISTEN_CARDS] ?: false }
    suspend fun setGapCards(on: Boolean) { store.edit { it[GAP_CARDS] = on } }
    suspend fun setListenCards(on: Boolean) { store.edit { it[LISTEN_CARDS] = on } }
    /** D0230-4: the study options stay over the card (closed lock); put away until you lock them. */
    val studyOptionsPinned: Flow<Boolean> = store.data.map { it[STUDY_OPTIONS_PINNED] ?: false }
    suspend fun setStudyOptionsPinned(on: Boolean) { store.edit { it[STUDY_OPTIONS_PINNED] = on } }
    /**
     * D0231-3: which questions of a quiz were to be said out loud ("run:question", ids only), so a quiz left half way
     * neither counts them as left nor asks them typed. Kept while the run is one of the last [SPOKEN_RUNS].
     */
    val quizSpoken: Flow<Map<Long, Set<Long>>> = store.data.map { p ->
        p[QUIZ_SPOKEN].orEmpty().map { it.split(":") }.groupBy({ it[0].toLong() }, { it[1].toLong() }).mapValues { it.value.toSet() }
    }
    /** D0240: a deleted PDF is not chosen in the quiz form; what you said aloud in quizzes that are gone is forgotten. */
    suspend fun forgetDocument(id: Long, quizzes: Set<Long>) {
        store.edit { p ->
            p[QUIZ_DOCS]?.let { docs -> p[QUIZ_DOCS] = docs.split(",").filter { it != "$id" }.joinToString(",") }
            p[QUIZ_SPOKEN]?.let { said -> p[QUIZ_SPOKEN] = said.filter { it.substringBefore(":").toLong() in quizzes }.toSet() }
        }
    }
    suspend fun addQuizSpoken(runId: Long, ids: Set<Long>) {
        store.edit { p -> p[QUIZ_SPOKEN] = p[QUIZ_SPOKEN].orEmpty().filter { it.substringBefore(":").toLong() in runId - SPOKEN_RUNS until runId }.toSet() + ids.map { "$runId:$it" } }
    }
    /** Grammar Lab (design/beta.md 3): the system keyboard instead of HangulKeys. */
    val labSystemKeyboard: Flow<Boolean> = store.data.map { it[LAB_SYSTEM_KEYBOARD] ?: false }
    suspend fun setLabSystemKeyboard(on: Boolean) { store.edit { it[LAB_SYSTEM_KEYBOARD] = on } }
    /** Listening Lab (design/beta.md 4): the mode (Dictation, Shadowing, HandsFree) and the speed, remembered. */
    /** design/music.md 2: My Songs' filter (a SongFilter name). */
    val musicFilter: Flow<String> = store.data.map { it[MUSIC_FILTER] ?: "All" }
    suspend fun setMusicFilter(name: String) { store.edit { it[MUSIC_FILTER] = name } }
    /** design/music.md 4: the song reader's font size (16, 18, 20 or 22 sp). */
    val musicFontSize: Flow<Int> = store.data.map { it[MUSIC_FONT_SIZE] ?: 16 }
    suspend fun setMusicFontSize(sp: Int) { store.edit { it[MUSIC_FONT_SIZE] = sp } }
    /** design/music.md 5: Include Nearby Lines (off by default). */
    val musicContext: Flow<Boolean> = store.data.map { it[MUSIC_CONTEXT] ?: false }
    suspend fun setMusicContext(on: Boolean) { store.edit { it[MUSIC_CONTEXT] = on } }
    val listeningMode: Flow<String> = store.data.map { it[LISTENING_MODE] ?: "Dictation" }
    val listeningRate: Flow<Float> = store.data.map { it[LISTENING_RATE] ?: 1f }
    suspend fun setListeningMode(mode: String) { store.edit { it[LISTENING_MODE] = mode } }
    suspend fun setListeningRate(rate: Float) { store.edit { it[LISTENING_RATE] = rate } }
    /** FASE_14_PLAN PR 2: the Notes document's id (after a backup import it is found again by its name). */
    val notesDocumentId: Flow<Long?> = store.data.map { it[NOTES_DOCUMENT] }
    suspend fun setNotesDocumentId(id: Long) { store.edit { it[NOTES_DOCUMENT] = id } }
    /** When each note was added, in page order ("t1,t2,…", epoch ms): the PDF has no place for it. */
    val notesCreated: Flow<List<Long>> = store.data.map { p -> p[NOTES_CREATED].orEmpty().split(',').mapNotNull { it.toLongOrNull() } }
    suspend fun setNotesCreated(times: List<Long>) { store.edit { it[NOTES_CREATED] = times.joinToString(",") } }
    /** Phase 11 (H-03 B): word_state was written from the sources on v6; until then WordProgress computes on the fly. */
    val wordStateBuiltV6: Flow<Boolean> = store.data.map { it[WORD_STATE_BUILT_V6] ?: false }
    suspend fun setWordStateBuiltV6(built: Boolean) { store.edit { it[WORD_STATE_BUILT_V6] = built } }
    /** D021-14: FSRS's desired retention in percent, 80 to 95 (90 by default). The old [scheduling] is no longer read. */
    val retention: Flow<Int> = store.data.map { (it[FSRS_RETENTION] ?: RETENTION_DEFAULT).coerceIn(RETENTION_RANGE) }
    suspend fun setRetention(percent: Int) { store.edit { it[FSRS_RETENTION] = percent.coerceIn(RETENTION_RANGE) } }
    /** D021-14: fsrs_state was written from the whole review history once (first open on 0.21). */
    val fsrsBuilt: Flow<Boolean> = store.data.map { it[FSRS_BUILT] ?: false }
    suspend fun setFsrsBuilt(built: Boolean) { store.edit { it[FSRS_BUILT] = built } }
    /** D0236-6: the READER_VERSION your documents were last read with. */
    val readerVersion: Flow<Int> = store.data.map { it[READER] ?: 0 }
    suspend fun setReaderVersion(version: Int) { store.edit { it[READER] = version } }
    suspend fun setChartUnit(unit: TimelineUnit) { store.edit { it[CHART_UNIT] = unit.name } }
    suspend fun setLastStreak(days: Int) { store.edit { it[LAST_STREAK] = days } }
    suspend fun setQuizForm(f: QuizForm) {
        store.edit {
            it[QUIZ_COUNT] = f.count; it[QUIZ_DOCS] = f.documentIds.joinToString(",")
            it[QUIZ_TYPES] = f.types.joinToString(","); it[QUIZ_LEVELS] = f.levels.joinToString(",")
        }
    }
    suspend fun setScheduling(s: Scheduling) {
        store.edit { it[AGAIN] = s.againMinutes; it[HARD] = s.hardHours; it[GOOD] = s.goodHours; it[EASY] = s.easyHours }
    }

    private companion object {
        val THEME = stringPreferencesKey("theme_mode")
        val BAR_ORDER = stringPreferencesKey("bar_order")
        val READER = intPreferencesKey("reader_version")
        val DECKS_LAYOUT = stringPreferencesKey("decks_layout")
        val SKIPPED_DUPLICATES = stringSetPreferencesKey("skipped_duplicates")
        val GAMES_SPEAK_WORD = booleanPreferencesKey("games_speak_word")
        val GAMES_MIC_DENIED = booleanPreferencesKey("games_mic_denied")
        val REMINDER_ON = booleanPreferencesKey("reminder_on")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val TYPING_TIMER = booleanPreferencesKey("typing_timer")
        val CARD_DIRECTION = stringPreferencesKey("card_direction")
        val TYPE_ANSWER = booleanPreferencesKey("type_answer")
        val GAP_CARDS = booleanPreferencesKey("gap_cards")
        val QUIZ_SPOKEN = stringSetPreferencesKey("quiz_spoken")
        const val SPOKEN_RUNS = 100
        val STUDY_OPTIONS_PINNED = booleanPreferencesKey("study_options_pinned")
        val LISTEN_CARDS = booleanPreferencesKey("listen_cards")
        val LAB_SYSTEM_KEYBOARD = booleanPreferencesKey("lab_system_keyboard")
        val LISTENING_MODE = stringPreferencesKey("listening_mode")
        val MUSIC_FILTER = stringPreferencesKey("music_filter")
        val NOTES_DOCUMENT = longPreferencesKey("notes_document_id")
        val NOTES_CREATED = stringPreferencesKey("notes_created")
        val MUSIC_FONT_SIZE = intPreferencesKey("music_font_size")
        val MUSIC_CONTEXT = booleanPreferencesKey("music_context")
        val LISTENING_RATE = floatPreferencesKey("listening_rate")
        val WORD_STATE_BUILT_V6 = booleanPreferencesKey("wordStateBuiltV6")
        val FSRS_RETENTION = intPreferencesKey("fsrs_retention")
        val FSRS_BUILT = booleanPreferencesKey("fsrs_built")
        val CHART_UNIT = stringPreferencesKey("chart_unit")
        val LAST_STREAK = intPreferencesKey("last_streak")
        val QUIZ_COUNT = intPreferencesKey("quiz_count")
        val QUIZ_DOCS = stringPreferencesKey("quiz_documents")
        val QUIZ_TYPES = stringPreferencesKey("quiz_types")
        val QUIZ_LEVELS = stringPreferencesKey("quiz_levels")
        val AGAIN = intPreferencesKey("again_minutes")
        val HARD = intPreferencesKey("hard_hours")
        val GOOD = intPreferencesKey("good_hours")
        val EASY = intPreferencesKey("easy_hours")
    }
}

// An unknown stored name (an enum renamed later) falls back to the default instead of crashing.
private inline fun <reified E : Enum<E>> String?.toEnum(default: E): E = enumValues<E>().firstOrNull { it.name == this } ?: default
