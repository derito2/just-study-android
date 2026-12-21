package com.dero.juststudykorean.data.backup

/**
 * D0212-6 (replaces D12-3): the four Music Study tables (data/db/MusicTables.kt) in the backup's `phone/music/`.
 * Dates stay epoch millis (INT), as the phone keeps them. song_words is where a saved card came from; the cards are in the 18.
 */
val MUSIC_SCHEMA: LinkedHashMap<String, TableSpec> = linkedMapOf(
    "songs" to TableSpec(listOf(Col("id", Kind.INT), Col("title", Kind.TEXT), Col("artist", Kind.TEXT), Col("album", Kind.TEXT), Col("source", Kind.TEXT), Col("favorite", Kind.BOOL), Col("created_at", Kind.INT), Col("opened_at", Kind.INT)), listOf("id")),
    "song_lines" to TableSpec(listOf(Col("id", Kind.INT), Col("song_id", Kind.INT), Col("position", Kind.INT), Col("text", Kind.TEXT), Col("stanza_break", Kind.BOOL), Col("user_translation", Kind.TEXT), Col("reviewed_at", Kind.INT)), listOf("id")),
    "song_analyses" to TableSpec(listOf(Col("id", Kind.INT), Col("song_id", Kind.INT), Col("first_line", Kind.INT), Col("last_line", Kind.INT), Col("word", Kind.TEXT), Col("action", Kind.TEXT), Col("with_context", Kind.BOOL), Col("prompt_version", Kind.TEXT), Col("result", Kind.TEXT), Col("created_at", Kind.INT)), listOf("id")),
    "song_words" to TableSpec(listOf(Col("flashcard_id", Kind.INT), Col("song_id", Kind.INT), Col("line_position", Kind.INT), Col("created_at", Kind.INT)), listOf("flashcard_id")),
)
