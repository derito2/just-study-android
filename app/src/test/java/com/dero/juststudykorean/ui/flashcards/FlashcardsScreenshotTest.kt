package com.dero.juststudykorean.ui.flashcards

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dero.juststudykorean.data.db.FlashcardsEntity
import com.dero.juststudykorean.data.flashcards.CardDetails
import com.dero.juststudykorean.data.flashcards.CardSource
import com.dero.juststudykorean.data.flashcards.Deck
import com.dero.juststudykorean.data.flashcards.FlashcardStats
import com.dero.juststudykorean.data.flashcards.LastCard
import com.dero.juststudykorean.data.flashcards.StudyCard
import com.dero.juststudykorean.data.prefs.CardDirection
import com.dero.juststudykorean.data.prefs.DecksLayout
import com.dero.juststudykorean.ui.components.JsBottomBar
import com.dero.juststudykorean.ui.navigation.TopLevel
import com.dero.juststudykorean.korean.Rating
import com.dero.juststudykorean.korean.flashcards.Cloze
import com.dero.juststudykorean.ui.components.SheetHeader
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LocalFrozenMotion
import com.dropbox.differ.ImageComparator
import com.dropbox.differ.Mask
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Test
import kotlin.math.abs
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Flashcards with fixed fake data, at 411 dp. Compare with design/png/flashcards-*.png. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h905dp-420dpi")
class FlashcardsScreenshotTest {
    private fun deck(id: Long, name: String, total: Int, new: Int, learning: Int, due: Int, word: String?, custom: Boolean = false) =
        Deck(id, custom, false, emptyList(), name, total, new, learning, due, new + due, null, word?.let { LastCard(it, "") }, null)

    // D0202-14: Beom's four poses, one per deck: due (waves), never studied (curious), only New (lurks), nothing (rests).
    private val decks = listOf(
        deck(1, "Unit 3 · At school", 120, 12, 5, 8, "도서관"),
        deck(2, "Lesson 5 · Verbs", 86, 30, 2, 4, null),
        deck(-1, "Practice: -아서/어서", 10, 10, 0, 0, "바빠서", custom = true),
        deck(3, "Café and food", 64, 0, 0, 0, "메뉴판"),
    )
    private val ui = DecksUi(decks, FlashcardStats(475, 48, 12, 0, 305, null))

    private fun card(front: String, back: String, roman: String?, example: String? = null, exampleEn: String? = null) =
        FlashcardsEntity(7, null, front, back, front, back, roman, example, null, 1, 2.5, 0, 0, 0, "1:4:0", exampleEn, null, null)

    private val near = StudyCard(card("근처", "near, nearby", "geuncheo"), true, CardDirection.KoToEn)
    private val library = StudyCard(card("도서관", "library", null).copy(id = 8, sourceChunkId = "1:2:0"), false, CardDirection.EnToKo)
    private val details = mapOf(
        7L to CardDetails(examples = listOf("학교 근처에 살아요." to "I live near the school.")),
        8L to CardDetails(examples = listOf("도서관에서 공부해요." to "I study at the library.")),
    )
    private val sources = mapOf(7L to CardSource("Unit 3 · At school", 4), 8L to CardSource("Unit 3 · At school", 2))

    // Edit mode greys out the buttons: their small semi-transparent Korean text is antialiased a bit differently
    // on Linux (CI) and macOS (up to 8/255 per channel, invisible). Only these two captures ignore differences that
    // small and still allow at most 0.1 % of changed pixels; every other capture stays exact.
    private val koreanAlphaTolerance = RoborazziOptions(
        compareOptions = RoborazziOptions.CompareOptions(imageComparator = ChannelToleranceComparator(maxSteps = 8), changeThreshold = 0.001f),
    )

    @Test
    fun toleranceIgnoresOnlySmallChanges() {
        fun image(vararg grey: Int) = object : com.dropbox.differ.Image {
            override val width = grey.size
            override val height = 1
            override fun getPixel(x: Int, y: Int) = com.dropbox.differ.Color(grey[x] / 255f, grey[x] / 255f, grey[x] / 255f, 1f)
        }
        val result = ChannelToleranceComparator(maxSteps = 8).compare(image(100, 100, 100), image(100, 108, 109), null)
        org.junit.Assert.assertEquals(1, result.pixelDifferences) // 8 steps ignored, 9 counted
    }

    private fun snap(name: String, fontScale: Float = 1f, bar: Boolean = true, options: RoborazziOptions = RoborazziOptions(), dark: Boolean = false, content: @Composable () -> Unit) =
        captureRoboImage("src/test/screenshots/$name.png", options) {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale), LocalFrozenMotion provides true) {
                JustStudyTheme(darkTheme = dark) {
                    Column(Modifier.fillMaxSize()) {
                        Box(Modifier.weight(1f)) { content() }
                        if (bar) JsBottomBar(current = TopLevel.Flashcards, onSelect = {})
                    }
                }
            }
        }

    @Composable
    private fun Decks(ui: DecksUi, editing: Boolean = false, merge: Pair<Int, Int>? = null, layout: DecksLayout = DecksLayout.Grid, createOpen: Boolean = false) = DecksContent(
        ui, 90, remember { SnackbarHostState() }, {}, {}, {}, {}, { _, _ -> }, {}, { _, _ -> true }, {}, {},
        editingAtStart = editing, mergeAtStart = merge, mergeNameAtStart = if (merge != null) "School + -아서" else "", layout = layout,
        createOpenAtStart = createOpen,
    )

    @Composable
    private fun Study(
        ui: StudyUi, direction: CardDirection = CardDirection.KoToEn, typing: Boolean = false,
        gap: Boolean = false, listen: Boolean = false, voiceReady: Boolean = false, pinned: Boolean = gap || listen || typing,
    ) = StudyContent(ui, "Unit 3 · At school.pdf", direction, typing, 90, {}, {}, {}, {}, {}, {}, gap = gap, listen = listen, voiceReady = voiceReady, pinned = pinned)

    // F2 (design/beta.md 2): Fill the Gap and Listen Only, front and back, light and dark.
    private val gap = mapOf(7L to Cloze("학교 ", "에 살아요.", "근처", "I live near the school."))
    private fun gapUi(flipped: Boolean) = StudyUi(loading = false, queue = List(12) { near }, flipped = flipped, details = details, sources = sources, clozes = gap)

    @Test
    fun gapFront() = snap("flashcards_gap_front", bar = false) { Study(gapUi(false), gap = true, voiceReady = true) }

    @Test
    fun gapFrontDark() = snap("flashcards_gap_front_dark", bar = false, dark = true) { Study(gapUi(false), gap = true, voiceReady = true) }

    @Test
    fun gapBack() = snap("flashcards_gap_back", bar = false) { Study(gapUi(true), gap = true, voiceReady = true) }

    @Test
    fun gapBackDark() = snap("flashcards_gap_back_dark", bar = false, dark = true) { Study(gapUi(true), gap = true, voiceReady = true) }

    // design/beta.md 2.2: an example without a translation shows the card's meaning instead.
    private fun gapUiNoTranslation() = gapUi(false).copy(clozes = mapOf(7L to Cloze("학교 ", "에 살아요.", "근처", null)))

    @Test
    fun gapFrontNoTranslation() = snap("flashcards_gap_front_meaning", bar = false) { Study(gapUiNoTranslation(), gap = true, voiceReady = true) }

    @Test
    fun gapFrontNoTranslationDark() = snap("flashcards_gap_front_meaning_dark", bar = false, dark = true) { Study(gapUiNoTranslation(), gap = true, voiceReady = true) }

    @Test
    fun listenFront() = snap("flashcards_listen_front", bar = false) { Study(gapUi(false), listen = true, voiceReady = true) }

    @Test
    fun listenFrontDark() = snap("flashcards_listen_front_dark", bar = false, dark = true) { Study(gapUi(false), listen = true, voiceReady = true) }

    @Test
    fun listenBack() = snap("flashcards_listen_back", bar = false) { Study(gapUi(true), listen = true, voiceReady = true) }

    @Test
    fun listenBackDark() = snap("flashcards_listen_back_dark", bar = false, dark = true) { Study(gapUi(true), listen = true, voiceReady = true) }

    @Test
    fun decks() = snap("flashcards_decks") { Decks(ui) }

    @Test
    fun decksEdit() = snap("flashcards_decks_edit", options = koreanAlphaTolerance) { Decks(ui, editing = true) }

    // design/ajustes.md AJ-25..AJ-29: both layouts and edit mode, light and dark.
    @Test
    fun decksDark() = snap("flashcards_decks_dark", dark = true) { Decks(ui) }

    @Test
    fun decksEditDark() = snap("flashcards_decks_edit_dark", options = koreanAlphaTolerance, dark = true) { Decks(ui, editing = true) }

    @Test
    fun decksList() = snap("flashcards_decks_list") { Decks(ui, layout = DecksLayout.List) }

    @Test
    fun decksListDark() = snap("flashcards_decks_list_dark", dark = true) { Decks(ui, layout = DecksLayout.List) }

    // D0202-2: Create flashcards folded above the decks (the four above), and open, in the grid and the list.
    @Test
    fun decksCreateOpen() = snap("flashcards_decks_create_open") { Decks(ui, createOpen = true) }

    @Test
    fun decksCreateOpenDark() = snap("flashcards_decks_create_open_dark", dark = true) { Decks(ui, createOpen = true) }

    @Test
    fun decksListCreateOpen() = snap("flashcards_decks_list_create_open") { Decks(ui, layout = DecksLayout.List, createOpen = true) }

    @Test
    fun decksListCreateOpenDark() = snap("flashcards_decks_list_create_open_dark", dark = true) { Decks(ui, layout = DecksLayout.List, createOpen = true) }

    @Test
    fun decksListEdit() = snap("flashcards_decks_list_edit", options = koreanAlphaTolerance) { Decks(ui, editing = true, layout = DecksLayout.List) }

    @Test
    fun decksListEditDark() = snap("flashcards_decks_list_edit_dark", options = koreanAlphaTolerance, dark = true) { Decks(ui, editing = true, layout = DecksLayout.List) }

    @Test
    fun mergeDialog() = snap("flashcards_merge", options = koreanAlphaTolerance) { Decks(ui, editing = true, merge = 0 to 2) }

    @Test
    fun decksAt130Percent() = snap("flashcards_decks_130", fontScale = 1.3f) { Decks(ui) }

    // D0202-14: the longest name and word at 130 %: Beom never covers the text.
    private val longest = DecksUi(listOf(
        deck(1, "A very long deck name that never fits on one line", 120, 12, 5, 8, "아르바이트생이었어요"),
        deck(2, "Another long name for a deck of verbs", 86, 0, 0, 0, "기다리겠습니다"),
    ), FlashcardStats(206, 12, 8, 5, 100, null))

    @Test
    fun decksLongAt130() = snap("flashcards_decks_long_130", fontScale = 1.3f) { Decks(longest) }

    @Test
    fun decksListLongAt130() = snap("flashcards_decks_list_long_130", fontScale = 1.3f) { Decks(longest, layout = DecksLayout.List) }

    @Test
    fun front() = snap("flashcards_front", bar = false) {
        Study(StudyUi(loading = false, queue = List(12) { near }, details = details, sources = sources))
    }

    @Test
    fun back() = snap("flashcards_back", bar = false) {
        Study(StudyUi(loading = false, queue = List(12) { near }, flipped = true, details = details, sources = sources))
    }

    /** design/botones.md 4: a card in Korean and one in English, front and back. */
    @Test
    fun oneLanguage() {
        for (korean in listOf(true, false)) for (flipped in listOf(false, true)) for (dark in listOf(false, true)) {
            val card = near.saying(korean)
            snap("flashcards_${if (korean) "ko" else "en"}_${if (flipped) "back" else "front"}${if (dark) "_dark" else ""}", bar = false, dark = dark) {
                Study(StudyUi(loading = false, queue = List(12) { card }, flipped = flipped, details = details.mapKeys { card.card.id }, sources = sources.mapKeys { card.card.id }))
            }
        }
    }

    @Test
    fun typedAlmost() = snap("flashcards_typed", bar = false) {
        Study(StudyUi(loading = false, queue = List(11) { library }, flipped = true, typed = "도서간", details = details, sources = sources), CardDirection.EnToKo, typing = true)
    }

    @Test
    fun noCardsDue() = snap("flashcards_none_due", bar = false) { Study(StudyUi(loading = false)) }

    @Test
    fun noCardsDueDark() = snap("flashcards_none_due_dark", bar = false, dark = true) { Study(StudyUi(loading = false)) }

    // D0230-3…5: the line, the options over the card and in their sheet, and the end of a session.
    private val halfway = StudyUi(loading = false, queue = List(4) { near.saying(true) }, details = details, sources = sources, reviewed = 8, progress = 8f / 12)

    @Test
    fun progressLine() = snap("flashcards_progress", bar = false) { Study(halfway) }

    @Test
    fun progressLineDark() = snap("flashcards_progress_dark", bar = false, dark = true) { Study(halfway) }

    @Test
    fun optionsPinned() = snap("flashcards_options_pinned", bar = false) { Study(halfway, pinned = true) }

    @Test
    fun optionsPinnedDark() = snap("flashcards_options_pinned_dark", bar = false, dark = true) { Study(halfway, pinned = true) }

    @Composable
    private fun Sheet() = Column(Modifier.background(MaterialTheme.colorScheme.surface)) {
        SheetHeader(null, null)
        StudyOptionsTitle {}
        StudyOptions(halfway, CardDirection.KoToEn, typeAnswer = false, gap = false, listen = false, voiceReady = false, voiceMissing = true, {}, {}, {}, {})
    }

    @Test
    fun optionsSheet() = snap("flashcards_options_sheet", bar = false) { Sheet() }

    @Test
    fun optionsSheetDark() = snap("flashcards_options_sheet_dark", bar = false, dark = true) { Sheet() }

    @Test
    fun optionsSheetAt130() = snap("flashcards_options_sheet_130", fontScale = 1.3f, bar = false) { Sheet() }

    private val rated = listOf(Rating.Again to 2, Rating.Hard to 1, Rating.Good to 6, Rating.Easy to 3).flatMap { (r, n) -> List(n) { r } }
    private val done = StudyUi(loading = false, reviewed = 14, progress = 1f, firstRatings = rated.withIndex().associate { (i, r) -> i.toLong() to r }, back = 2 to "10 min")

    @Test
    fun sessionDone() = snap("flashcards_done", bar = false) { Study(done) }

    @Test
    fun sessionDoneDark() = snap("flashcards_done_dark", bar = false, dark = true) { Study(done) }

    @Test
    fun sessionDoneAt130() = snap("flashcards_done_130", fontScale = 1.3f, bar = false) { Study(done) }

    @Test
    @Config(sdk = [36], qualifiers = "w905dp-h411dp-420dpi")
    fun sessionDoneOnItsSide() = snap("flashcards_done_land", bar = false) { Study(done.copy(back = null)) }
}

/** A pixel counts as changed only if one of its channels moved more than [maxSteps] of 255. */
internal class ChannelToleranceComparator(private val maxSteps: Int) : ImageComparator {
    private fun steps(a: Float, b: Float) = Math.round(abs(a - b) * 255f) // differ's channels are byte / 255f

    override fun compare(left: com.dropbox.differ.Image, right: com.dropbox.differ.Image, diff: Mask?): ImageComparator.ComparisonResult {
        val w = minOf(left.width, right.width)
        val h = minOf(left.height, right.height)
        var changed = maxOf(left.width, right.width) * maxOf(left.height, right.height) - w * h // a size change counts fully
        for (y in 0 until h) for (x in 0 until w) {
            val a = left.getPixel(x, y)
            val b = right.getPixel(x, y)
            if (maxOf(steps(a.r, b.r), steps(a.g, b.g), steps(a.b, b.b), steps(a.a, b.a)) > maxSteps) {
                changed++
                diff?.setValue(x, y, 1f)
            }
        }
        return ImageComparator.ComparisonResult(changed, maxOf(left.width, right.width) * maxOf(left.height, right.height), w, h)
    }
}
