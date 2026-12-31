package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CveEntity::class,
        NewsArticleEntity::class,
        ChatMessageEntity::class,
        CheckupHistoryEntity::class,
        CheckupChecklistEntity::class,
        CheckupBadgeEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class ThreatLensDatabase : RoomDatabase() {
    abstract fun threatLensDao(): ThreatLensDao

    companion object {
        @Volatile
        private var instance: ThreatLensDatabase? = null

        fun getInstance(context: Context): ThreatLensDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ThreatLensDatabase::class.java,
                    "threatlens_intel.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
