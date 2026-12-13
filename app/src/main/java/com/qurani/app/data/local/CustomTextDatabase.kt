package com.qurani.app.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "custom_texts")
data class CustomTextEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String,
    val body: String,
    val languageCode: String = "ar",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "recitation_sessions")
data class RecitationSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val surahNumber: Int,
    val ayahCount: Int,
    val durationSeconds: Int,
    val xpEarned: Int,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "ayah_weak_areas")
data class AyahWeakAreaEntity(
    @PrimaryKey val ayahKey: String, // e.g. "2:255"
    val surahNumber: Int,
    val ayahNumber: Int,
    val pageNumber: Int,
    val mistakeCount: Int,
    val nextReviewMillis: Long
)

@Entity(tableName = "ayah_bookmarks")
data class BookmarkEntity(
    @PrimaryKey val ayahKey: String, // e.g. "2:255"
    val surahNumber: Int,
    val ayahNumber: Int,
    val pageNumber: Int,
    val colorHex: Long = 0xFFD4AF37,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "ayah_notes")
data class AyahNoteEntity(
    @PrimaryKey val ayahKey: String, // e.g. "2:255"
    val surahNumber: Int,
    val ayahNumber: Int,
    val pageNumber: Int,
    val noteText: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Dao
interface CustomTextDao {
    @Query("SELECT * FROM custom_texts ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<CustomTextEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: CustomTextEntity): Long

    @Update
    suspend fun update(item: CustomTextEntity)

    @Delete
    suspend fun delete(item: CustomTextEntity)
}

@Dao
interface RecitationStatsDao {
    @Query("SELECT * FROM recitation_sessions ORDER BY timestampMillis DESC")
    fun observeSessions(): Flow<List<RecitationSessionEntity>>

    @Insert
    suspend fun insertSession(session: RecitationSessionEntity)
}

@Dao
interface AyahWeakAreaDao {
    @Query("SELECT * FROM ayah_weak_areas ORDER BY mistakeCount DESC, nextReviewMillis ASC")
    fun observeWeakAreas(): Flow<List<AyahWeakAreaEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: AyahWeakAreaEntity)

    @Query("DELETE FROM ayah_weak_areas WHERE ayahKey = :ayahKey")
    suspend fun markMastered(ayahKey: String)
}

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM ayah_bookmarks ORDER BY createdAt DESC")
    fun observeBookmarks(): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: BookmarkEntity)

    @Query("DELETE FROM ayah_bookmarks WHERE ayahKey = :ayahKey")
    suspend fun remove(ayahKey: String)
}

@Dao
interface AyahNoteDao {
    @Query("SELECT * FROM ayah_notes ORDER BY updatedAt DESC")
    fun observeNotes(): Flow<List<AyahNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: AyahNoteEntity)

    @Query("DELETE FROM ayah_notes WHERE ayahKey = :ayahKey")
    suspend fun remove(ayahKey: String)
}

@Database(
    entities = [
        CustomTextEntity::class,
        RecitationSessionEntity::class,
        AyahWeakAreaEntity::class,
        BookmarkEntity::class,
        AyahNoteEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class QuraniDatabase : RoomDatabase() {
    abstract fun customTextDao(): CustomTextDao
    abstract fun recitationStatsDao(): RecitationStatsDao
    abstract fun ayahWeakAreaDao(): AyahWeakAreaDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun ayahNoteDao(): AyahNoteDao

    companion object {
        @Volatile
        private var INSTANCE: QuraniDatabase? = null

        fun getInstance(context: Context): QuraniDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    QuraniDatabase::class.java,
                    "qurani_local.db"
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
        }
    }
}
