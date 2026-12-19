package com.dero.juststudykorean.data.db

import androidx.room3.ColumnInfo
import androidx.room3.Dao
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.Upsert
import android.content.Context
import androidx.room3.Database
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

// 0.21.0 (D021-9, D021-17): the vectors of your notes, in their own database (meaning.db): a cache MeaningIndex.sync()
// writes again from notes_fts, so it needs no migration and is never in the backup. Not in juststudy.db: Room's schema
// check of a 33rd table there no longer fits in one JVM method.

/** [chunkId]: notes_fts.chroma_id and [textHash] its text_hash; [vector]: float32, little-endian; [modelVersion]: which model wrote it. */
@Entity(tableName = "note_vectors")
class NoteVectorsEntity(
    @PrimaryKey @ColumnInfo(name = "chunk_id") val chunkId: String,
    @ColumnInfo(name = "text_hash") val textHash: String,
    @ColumnInfo(name = "model_version") val modelVersion: String,
    @ColumnInfo(name = "vector") val vector: ByteArray,
)

class VectorKey(val chunkId: String, val textHash: String, val modelVersion: String)

@Dao
interface NoteVectorsDao {
    @Upsert suspend fun upsert(rows: List<NoteVectorsEntity>)
    @Query("SELECT chunk_id AS chunkId, text_hash AS textHash, model_version AS modelVersion FROM note_vectors") suspend fun keys(): List<VectorKey>
    @Query("SELECT * FROM note_vectors") suspend fun all(): List<NoteVectorsEntity>
    @Query("DELETE FROM note_vectors WHERE chunk_id IN (:chunkIds)") suspend fun delete(chunkIds: List<String>)
    @Query("SELECT COUNT(*) FROM note_vectors") suspend fun count(): Int
}

/**
 * D021-17: one vector per word of All vocabulary, as the short text "{korean} = {english}" ("Similar meaning");
 * [wordKey]: the word's norm(korean); [textHash]: of that text (a new meaning, a new vector).
 */
@Entity(tableName = "word_vectors")
class WordVectorsEntity(
    @PrimaryKey @ColumnInfo(name = "word_key") val wordKey: String,
    @ColumnInfo(name = "text_hash") val textHash: String,
    @ColumnInfo(name = "model_version") val modelVersion: String,
    @ColumnInfo(name = "vector") val vector: ByteArray,
)

class WordVectorKey(val wordKey: String, val textHash: String, val modelVersion: String)

@Dao
interface WordVectorsDao {
    @Upsert suspend fun upsert(rows: List<WordVectorsEntity>)
    @Query("SELECT word_key AS wordKey, text_hash AS textHash, model_version AS modelVersion FROM word_vectors") suspend fun keys(): List<WordVectorKey>
    @Query("SELECT * FROM word_vectors") suspend fun all(): List<WordVectorsEntity>
    @Query("DELETE FROM word_vectors WHERE word_key IN (:wordKeys)") suspend fun delete(wordKeys: List<String>)
    @Query("SELECT COUNT(*) FROM word_vectors") suspend fun count(): Int
}

/** v2: word_vectors (a cache: the destructive fallback starts it empty). */
@Database(entities = [NoteVectorsEntity::class, WordVectorsEntity::class], version = 2, exportSchema = true)
abstract class MeaningDatabase : RoomDatabase() {
    abstract fun noteVectorsDao(): NoteVectorsDao
    abstract fun wordVectorsDao(): WordVectorsDao
}

@Module
@InstallIn(SingletonComponent::class)
object MeaningDbModule {
    /** A cache: a new schema simply starts it empty again. */
    @Provides
    @Singleton
    fun meaningDatabase(@ApplicationContext context: Context): MeaningDatabase =
        Room.databaseBuilder(context, MeaningDatabase::class.java, "meaning.db").setDriver(BundledSQLiteDriver())
            .fallbackToDestructiveMigration(dropAllTables = true).build()
}
