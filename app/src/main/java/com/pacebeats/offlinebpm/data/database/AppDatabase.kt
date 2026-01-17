package com.pacebeats.offlinebpm.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Room database for storing audio features
 */
@Database(
    entities = [AudioFeaturesEntity::class],
    version = 2, // Updated for Essentia API schema
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    
    abstract fun audioFeaturesDao(): AudioFeaturesDao
    
    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null
        
        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "offlinebpm_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
