package com.dero.juststudykorean.ui.navigation

/** The destinations of the bottom bar (design/shell.md; D0212-7: five, Games and Grammar back in More for now). */
enum class TopLevel { Dashboard, Library, Flashcards, Quiz, Teacher }

/** What MoreSheet opens on top of the current destination, with a back arrow. No Progress screen, as in the web. */
enum class MoreDestination { Calendar, QuizGuide, Settings, Grammar }
