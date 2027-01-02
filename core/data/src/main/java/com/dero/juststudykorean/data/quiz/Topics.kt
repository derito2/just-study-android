package com.dero.juststudykorean.data.quiz

import com.dero.juststudykorean.data.db.JustStudyDatabase
import com.dero.juststudykorean.data.db.TopicsEntity
import com.dero.juststudykorean.data.progress.ProgressRepository
import com.dero.juststudykorean.korean.Chunk
import com.dero.juststudykorean.korean.coach.topicName

/** The topic of a chunk's questions and cards (quiz_service.topic_for): the one [topicName] says. */
internal class Topics(private val db: JustStudyDatabase, private val progress: ProgressRepository) {
    private val cache = HashMap<String, Long>()

    suspend fun idFor(chunk: Chunk): Long = idFor(topicName(chunk), if (chunk.contentType in setOf("grammar", "vocabulary")) chunk.contentType else "other")

    /** The topic called [name], whatever its case; a new one of [category] if there is none. */
    suspend fun idFor(name: String, category: String): Long {
        val key = name.lowercase()
        return cache.getOrPut(key) {
            db.topicsDao().all().sortedBy { it.id }.firstOrNull { it.name.lowercase() == key }?.id
                ?: TopicsEntity(progress.nextId("topics"), name, category, null)
                    .also { db.topicsDao().insert(it) }.id
        }
    }
}
