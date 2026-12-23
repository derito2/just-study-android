package com.dero.juststudykorean.macrobenchmark

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.Until
import java.util.regex.Pattern

/** The benchmark app (its own data, filled from a backup): never your app. */
const val TARGET = "com.dero.juststudykorean.benchmark"

private val shell get() = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
private const val FILES = "/sdcard/Android/data/$TARGET/files"

private fun benchFile(name: String) = shell.executeShellCommand("cat $FILES/$name")

/**
 * D021-16: the benchmark app must hold the backup (tools/benchmark/import_backup.sh). An empty app measures something else
 * (0.21.0: it went unnoticed for a whole phase), so with no rows in Teacher's index, or fewer cards than the imported
 * backup has, nothing is measured.
 */
fun requireBackup() {
    shell.executeShellCommand("rm -f $FILES/bench_data.txt")
    shell.executeShellCommand("am start -W -n $TARGET/com.dero.juststudykorean.benchmark.BenchDataActivity")
    val state = (1..60).firstNotNullOfOrNull { benchFile("bench_data.txt").trim().takeIf { it.isNotEmpty() } ?: run { Thread.sleep(500); null } }.orEmpty()
    val count = { key: String -> Regex("$key=(\\d+)").find(state)?.groupValues?.get(1)?.toInt() ?: 0 }
    // An import that failed leaves Teacher's index empty, or fewer cards than the backup brought (a backup may bring none).
    check(count("notes_fts") > 0 && "backup_cards=" in state && count("cards") >= count("backup_cards")) {
        "The benchmark app has no backup (${state.ifEmpty { "no answer" }}): run tools/benchmark/import_backup.sh <backup> first. Nothing was measured."
    }
}

private fun any(text: String) = By.text(Pattern.compile("(?i)" + Pattern.quote(text)))
private fun anyDesc(text: String) = By.desc(Pattern.compile("(?i)" + Pattern.quote(text)))

/** By its text, or by its description (the bottom bar's tabs have only a description since phase 10). */
fun MacrobenchmarkScope.tap(text: String, timeoutMs: Long = 5_000): Boolean {
    repeat(2) {
        // The Korean-only buttons have their English as a description.
        val node = device.findObject(anyDesc(text)) ?: device.wait(Until.findObject(any(text)), timeoutMs) ?: device.findObject(anyDesc(text)) ?: return false
        try {
            node.click()
            device.waitForIdle()
            return true
        } catch (_: StaleObjectException) {
            // Recomposed between find and click (seen on the OPPO, phase 12): find it again once.
        }
    }
    return false
}

/** D0212-5: 20 tab changes in the bottom bar, each one letting the bubble slide and the icon pop (400 + 460 ms). */
fun MacrobenchmarkScope.tabs() {
    val order = listOf("Library", "Flashcards", "Quiz", "Teacher", "Dashboard")
    repeat(20) { i ->
        device.wait(Until.findObject(By.desc(order[i % order.size])), 5_000)?.click() ?: error("No tab ${order[i % order.size]}")
        android.os.SystemClock.sleep(900)
    }
}

/** design/deslizar-pantallas.md: from one of the five to the next with a finger ([dir] -1: to the one on the right), and its landing. */
fun MacrobenchmarkScope.slide(dir: Int) {
    val w = device.displayWidth
    val y = device.displayHeight / 2
    device.swipe(w / 2 - dir * w * 3 / 10, y, w / 2 + dir * w * 3 / 10, y, 40) // some 200 ms
    android.os.SystemClock.sleep(900)
}

/** 20 slides through the five, there and back. It ends where it started, or a slide was lost and the numbers aren't valid. */
fun MacrobenchmarkScope.slides() {
    device.wait(Until.findObject(By.desc("Dashboard")), 5_000)?.click() ?: error("No bar")
    android.os.SystemClock.sleep(900)
    repeat(20) { i ->
        slide(if (i % 8 < 4) -1 else 1)
        if (i % 8 == 3) check(device.findObject(By.desc("Teacher"))?.isSelected == true) { "A slide was lost" }
    }
}

/** Flashcards: the first deck (since D0202-13 the whole card opens it, "Open {name}"), then show and rate 10 cards (Good). */
fun MacrobenchmarkScope.flashcards() {
    tap("Flashcards")
    val deck = device.wait(Until.findObject(By.descStartsWith("Open ")), 5_000) ?: return
    deck.click()
    device.waitForIdle()
    repeat(10) {
        if (!press("Show answer") || !press("Good")) return
    }
    device.pressBack()
}

/**
 * 0.21.0 delivery: the 300 invented cards in 5 decks (tools/benchmark/invented_cards.py, never your data) must be in the
 * benchmark app, or the Flashcards flows measure an empty screen: nothing is measured.
 */
fun requireInventedCards() {
    requireBackup()
    val cards = Regex("cards=(\\d+)").find(benchFile("bench_data.txt"))?.groupValues?.get(1)?.toInt() ?: 0
    check(cards >= INVENTED_CARDS) { "The benchmark app has $cards cards, not the $INVENTED_CARDS invented ones: run tools/benchmark/invented_cards.py, then import_backup.sh. Nothing was measured." }
}

const val INVENTED_CARDS = 300

/** Flashcards' decks screen (0.21.0 delivery): open it, wait for the decks, scroll it down and up. */
fun MacrobenchmarkScope.decks() {
    tap("Flashcards")
    device.wait(Until.hasObject(By.descStartsWith("Open ")), 5_000)
    device.waitForIdle()
    // The list is recomposed while the decks come in: found again before every fling.
    for (d in listOf(androidx.test.uiautomator.Direction.DOWN, androidx.test.uiautomator.Direction.DOWN, androidx.test.uiautomator.Direction.UP, androidx.test.uiautomator.Direction.UP)) {
        runCatching { device.findObject(By.scrollable(true))?.apply { clearOfHeader(device) }?.fling(d) }
    }
}

/** Since D022-7 the list goes behind the header, and a fling that starts there moves nothing: starts well below it. */
private fun UiObject2.clearOfHeader(device: UiDevice) =
    setGestureMargins(device.displayWidth / 5, device.displayHeight / 5, device.displayWidth / 5, device.displayHeight / 5)

/** 0.21.2 PR D (D0212-10): a tab scrolled down and up, with its soft buttons and their shadows on screen. */
fun MacrobenchmarkScope.scrollTab(tab: String) {
    tap(tab)
    device.waitForIdle()
    for (d in listOf(androidx.test.uiautomator.Direction.DOWN, androidx.test.uiautomator.Direction.DOWN, androidx.test.uiautomator.Direction.UP, androidx.test.uiautomator.Direction.UP)) {
        runCatching { device.findObject(By.scrollable(true))?.apply { clearOfHeader(device) }?.fling(d) }
    }
}

/** Each run studies the next invented deck: a deck studied once has nothing due left. */
private var studyDeck = 0

/** A 20-card study session (0.21.0 delivery: FSRS, 0.20.2: SM-2): the next invented deck, 20 due cards shown and rated Good. */
fun MacrobenchmarkScope.study20() {
    tap("Flashcards")
    studyDeck = studyDeck % 5 + 1
    val deck = device.wait(Until.findObject(By.desc("Open Bench deck $studyDeck")), 5_000) ?: error("No Bench deck $studyDeck: the invented cards are missing.")
    deck.click()
    device.waitForIdle()
    var rated = 0
    repeat(20) { if (press("Show answer") && press("Good")) rated++ }
    check(rated == 20) { "Only $rated of 20 cards rated" }
    device.pressBack()
}

/** Clicks [text] (its words, or what TalkBack says) once it shows; the click lands even when the button is recomposed under it (StaleObjectException). */
private fun MacrobenchmarkScope.press(text: String): Boolean {
    // Sticker buttons join their words with a no-break space: any one character between the words.
    val words = text.split(" ").joinToString(".") { Pattern.quote(it) }
    val until = android.os.SystemClock.uptimeMillis() + 3_000
    var node = device.findObject(By.text(Pattern.compile("(?i)$words")))
    while (node == null && android.os.SystemClock.uptimeMillis() < until) {
        android.os.SystemClock.sleep(50)
        node = device.findObject(By.text(Pattern.compile("(?i)$words"))) ?: device.findObject(By.desc(Pattern.compile("(?i)$words(,.*)?")))
    }
    if (node == null) return false
    runCatching { node.click() }
    device.waitForIdle()
    return true
}

/** Quiz: a quiz from the saved form, 5 questions answered with the first option or a typed word. */
fun MacrobenchmarkScope.quiz() {
    tap("Quiz")
    if (!tap("Generate quiz", 5_000)) return
    repeat(5) {
        device.wait(Until.hasObject(any("Check").clickable(true)), 15_000)
        val option = device.findObject(By.res("option-1")) ?: device.findObject(any("1"))
        if (device.hasObject(any("Check"))) {
            device.findObject(By.clazz("android.widget.EditText"))?.text = "answer"
            tap("Check")
        } else option?.click()
        if (!tap("Next question", 3_000)) tap("See results", 3_000)
    }
    device.pressBack()
}

/** Teacher: 3 questions by the rules, each answered before the next. */
fun MacrobenchmarkScope.teacher() = ask(listOf("What does near mean?", "How do I say school?", "Example with because"))

/**
 * D021-16: Teacher with only questions your notes answer (the words [requireBackup] chose: a card word Teacher answers
 * from your notes), so every version does the same work: no dictionary, no model. Read on the phone, never written anywhere.
 */
fun MacrobenchmarkScope.teacherNotes() = ask(benchFile("bench_teacher.txt").lines().filter { it.isNotBlank() }
    .also { check(it.size == 3) { "No Teacher words: import the backup again with tools/benchmark/import_backup.sh." } }
    .map { "What does $it mean?" }) // the question BenchDataActivity.question checked

private fun MacrobenchmarkScope.ask(questions: List<String>) {
    tap("Teacher")
    for (q in questions) {
        device.wait(Until.hasObject(By.clazz("android.widget.EditText")), 5_000)
        // The field is recomposed while the previous answer comes in: look it up again right before typing.
        repeat(3) { runCatching { device.findObject(By.clazz("android.widget.EditText"))?.text = q }.onSuccess { return@repeat } }
        tap("Send")
        device.wait(Until.hasObject(anyDesc("Send").enabled(true)), 10_000)
    }
}

/** Pulls the bar up into the half moon (D022-11); false if it isn't there. */
private fun MacrobenchmarkScope.openMoon(): Boolean {
    val quiz = device.wait(Until.findObject(By.desc("Quiz")), 5_000)?.visibleCenter ?: return false
    device.swipe(device.displayWidth / 2, quiz.y, device.displayWidth / 2, quiz.y - device.displayHeight / 3, 12)
    return device.wait(Until.hasObject(By.desc("Close")), 3_000) && run { android.os.SystemClock.sleep(900); true }
}

/** Opens [name] from the half moon, turning its bottom layer if it isn't in sight. */
private fun MacrobenchmarkScope.openFromMoon(name: String): Boolean {
    if (!openMoon()) return false
    repeat(3) {
        device.findObject(By.desc(name))?.takeIf { it.visibleBounds.width() > 60 && it.visibleCenter.x in 60..device.displayWidth - 60 }?.let { it.click(); device.waitForIdle(); return true }
        val y = device.findObject(By.desc("Grammar Lab"))?.visibleCenter?.y ?: return false
        device.swipe(device.displayWidth * 7 / 10, y, device.displayWidth * 4 / 10, y, 20)
        android.os.SystemClock.sleep(700)
    }
    return false
}

/** PR B: the half moon opened and closed 20 times, each time until it rests. */
fun MacrobenchmarkScope.moon() = repeat(20) {
    check(openMoon()) { "The half moon did not open" }
    device.swipe(device.displayWidth / 2, device.displayHeight * 72 / 100, device.displayWidth / 2, device.displayHeight * 98 / 100, 12)
    check(device.wait(Until.gone(By.desc("Close")), 3_000)) { "The half moon did not close" }
    android.os.SystemClock.sleep(900)
}

/** PR C (D022-15): an icon of layer 3 taken to layer 1 and back, 6 times: the order ends as it was. */
fun MacrobenchmarkScope.swapIcons() {
    check(openMoon()) { "The half moon did not open" }
    val low = centerOf("Grammar Lab")
    val high = centerOf("Quiz")
    repeat(6) {
        device.drag(low.x, low.y, high.x, high.y, 60)
        android.os.SystemClock.sleep(1_200)
        val up = centerOf("Grammar Lab").y < low.y - 200
        check(up == (it % 2 == 0)) { "The icons did not swap" }
    }
}

/** Where [name] is; asked again if it was recomposed while being read (StaleObjectException). */
private fun MacrobenchmarkScope.centerOf(name: String): android.graphics.Point {
    repeat(5) { runCatching { return device.wait(Until.findObject(By.desc(name)), 3_000).visibleCenter }; android.os.SystemClock.sleep(200) }
    error("No $name")
}

/** Games (phase 8, task 11): Games (the opening), pause, resume, pause and end: the screen's transitions. */
fun MacrobenchmarkScope.games() {
    if (!openFromMoon("Games")) return
    device.wait(Until.hasObject(By.desc("Pause game")), 10_000)
    Thread.sleep(2_500) // the opening and the first round's entrance
    device.findObject(By.desc("Pause game"))?.click()
    if (!tap("Resume", 3_000)) return
    Thread.sleep(1_000)
    device.findObject(By.desc("Pause game"))?.click()
    if (!tap("End session", 3_000)) return
    device.wait(Until.hasObject(any("Nice session")), 5_000)
    device.pressBack()
}

/** Reader (phase 11, PR 8): the half moon → Reader, the 30-page document (tools/fixtures/long_pdf.py), then scroll it down and up. */
fun MacrobenchmarkScope.reader() {
    if (!openFromMoon("Reader")) return
    if (!tap("long", 5_000)) return
    device.wait(Until.hasObject(any("Page 1")), 5_000)
    val list = device.findObject(By.scrollable(true)) ?: return
    list.clearOfHeader(device)
    repeat(4) { list.fling(androidx.test.uiautomator.Direction.DOWN) }
    repeat(4) { list.fling(androidx.test.uiautomator.Direction.UP) }
    device.pressBack()
}

/** The benchmark song: 400 invented lines, never real lyrics (D12-8). */
private const val BENCH_SONG = "Benchmark Song"
private val BENCH_LINES = (1..400).joinToString("\n") { i -> if (i % 3 == 0) "line $i on a rainy day 비가 와요" else "$i 번째 줄 작은 고양이가 걸어요" }

/**
 * Music Study (phase 12, PR 3): the half moon → Music Study, the 400-line song (pasted the first time: songs are not
 * in the backup, D12-3), then scroll it down and up (FASE_12_PLAN PR 3: P90 ≤ 8.4 ms).
 */
fun MacrobenchmarkScope.music() {
    if (!openFromMoon("Music Study")) return
    if (!tap(BENCH_SONG, 3_000)) {
        if (!tap("Add a Song")) return
        if (!tap("Paste Lyrics")) return
        device.wait(Until.findObject(By.clazz("android.widget.EditText")), 5_000)?.text = BENCH_LINES
        if (!tap("Continue")) return
        device.wait(Until.findObject(By.clazz("android.widget.EditText")), 5_000)?.text = BENCH_SONG // Title, the first field
        if (!tap("Save", 5_000)) return
    }
    device.wait(Until.hasObject(By.textContains("of 400 reviewed")), 5_000)
    val list = device.findObject(By.scrollable(true)) ?: return
    list.clearOfHeader(device)
    repeat(4) { list.fling(androidx.test.uiautomator.Direction.DOWN) }
    repeat(4) { list.fling(androidx.test.uiautomator.Direction.UP) }
    device.pressBack()
}
