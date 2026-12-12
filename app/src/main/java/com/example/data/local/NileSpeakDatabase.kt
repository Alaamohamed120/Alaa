package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "downloaded_units")
data class DownloadedUnitEntity(
    @PrimaryKey val unitId: String,
    val levelId: String,
    val downloadedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "cached_lesson_progress")
data class CachedLessonProgressEntity(
    @PrimaryKey val lessonId: String,
    val unitId: String,
    val levelId: String,
    val bestScore: Int,
    val completed: Boolean,
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Dao
interface OfflineStudyDao {
    @Query("SELECT * FROM downloaded_units")
    fun observeDownloadedUnits(): Flow<List<DownloadedUnitEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun markUnitDownloaded(entity: DownloadedUnitEntity)

    @Query("DELETE FROM downloaded_units WHERE unitId = :unitId")
    suspend fun removeDownloadedUnit(unitId: String)

    @Query("SELECT * FROM cached_lesson_progress")
    fun observeCachedProgress(): Flow<List<CachedLessonProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(entity: CachedLessonProgressEntity)
}

@Database(
    entities = [DownloadedUnitEntity::class, CachedLessonProgressEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class NileSpeakDatabase : RoomDatabase() {
    abstract fun offlineStudyDao(): OfflineStudyDao

    companion object {
        @Volatile
        private var instance: NileSpeakDatabase? = null

        fun getInstance(context: Context): NileSpeakDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    NileSpeakDatabase::class.java,
                    "nilespeak_offline.db"
                ).build().also { instance = it }
            }
    }
}
