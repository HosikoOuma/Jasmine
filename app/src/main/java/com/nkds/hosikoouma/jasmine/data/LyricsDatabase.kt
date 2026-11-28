package com.nkds.hosikoouma.jasmine.data

import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Entity(tableName = "lyrics_cache")
data class LyricsCacheEntity(
    @PrimaryKey val trackId: String,
    val plainLyrics: String?,
    val syncedLyrics: String?,
    val lyricsFile: String? = null,
    @ColumnInfo(defaultValue = "0")
    val wordSyncChecked: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Dao
interface LyricsDao {
    @Query("SELECT * FROM lyrics_cache WHERE trackId = :id")
    suspend fun getLyrics(id: String): LyricsCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLyrics(lyrics: LyricsCacheEntity)

    @Query("DELETE FROM lyrics_cache WHERE trackId = :id")
    suspend fun deleteLyrics(id: String)
}

@Database(entities = [LyricsCacheEntity::class], version = 2)
abstract class LyricsDatabase : RoomDatabase() {
    abstract fun lyricsDao(): LyricsDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE lyrics_cache ADD COLUMN lyricsFile TEXT")
                db.execSQL("ALTER TABLE lyrics_cache ADD COLUMN wordSyncChecked INTEGER NOT NULL DEFAULT 0")
            }
        }
    }
}
