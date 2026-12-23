package com.dero.juststudykorean.ui.components

import com.dero.juststudykorean.ui.navigation.TopLevel

/**
 * The 14 icons of the bar and its half moon (design/barra-media-luna.md 1), in their first order: places 0–4 are layer 1
 * (the closed bar), 5–7 layer 2 and 8–13 layer 3. [id] is stable; [spoken]: what TalkBack says; [target] null: Games,
 * which opens on top of the current destination, without the bar.
 */
enum class BarDestination(val id: String, val label: String, val icon: Lucide, val target: TopLevel?, val spoken: String = label) {
    Dashboard("dash", "Dash", Lucide.LayoutGrid, TopLevel.Dashboard, "Dashboard"),
    Library("library", "Library", Lucide.BookText, TopLevel.Library),
    Flashcards("flash", "Flash", Lucide.Layers, TopLevel.Flashcards, "Flashcards"),
    Quiz("quiz", "Quiz", Lucide.Rocket, TopLevel.Quiz),
    Teacher("teacher", "Teacher", Lucide.GraduationCap, TopLevel.Teacher),
    Games("games", "Games", Lucide.Gamepad2, null),
    Grammar("grammar", "Grammar", Lucide.Languages, TopLevel.Grammar),
    Calendar("calendar", "Calendar", Lucide.CalendarDays, TopLevel.Calendar),
    Listening("listening", "LLab", Lucide.Headphones, TopLevel.Listening, "Listening Lab"),
    GrammarLab("grammarlab", "GLab", Lucide.Dumbbell, TopLevel.GrammarLab, "Grammar Lab"),
    Mistakes("mistakes", "Mistakes", Lucide.NotebookPen, TopLevel.Mistakes, "My Mistakes"),
    Reader("reader", "Reader", Lucide.BookOpen, TopLevel.Reader),
    Music("music", "MStudy", Lucide.Music, TopLevel.Music, "Music Study"),
    Notes("notes", "Notes", Lucide.StickyNote, TopLevel.Notes);

    companion object {
        /** The places of the closed bar. */
        const val InBar = 5

        /** The saved order: unknown and repeated ids go away, and those missing go at the end. Dashboard is always the first (D0214-10). */
        fun order(ids: List<String>): List<BarDestination> = (listOf(Dashboard) + ids.mapNotNull { id -> entries.firstOrNull { it.id == id } } + entries).distinct()
    }
}
