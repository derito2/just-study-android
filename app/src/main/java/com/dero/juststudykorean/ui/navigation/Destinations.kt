package com.dero.juststudykorean.ui.navigation

/** The 13 destinations with their own stack and the bottom bar (design/barra-media-luna.md 2, D022-1). The bar shows the first five. */
enum class TopLevel { Dashboard, Library, Flashcards, Quiz, Teacher, Grammar, Calendar, Listening, GrammarLab, Mistakes, Reader, Music, Notes }

/** What MoreSheet opens on top of the current destination, with the bar and without an arrow (D022-2). No Progress screen, as in the web. */
enum class MoreDestination { QuizGuide, Settings }
