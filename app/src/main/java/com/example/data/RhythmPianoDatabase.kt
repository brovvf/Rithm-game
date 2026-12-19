package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [SongEntity::class], version = 1, exportSchema = false)
abstract class RhythmPianoDatabase : RoomDatabase() {
    abstract fun songDao(): SongDao

    companion object {
        @Volatile
        private var INSTANCE: RhythmPianoDatabase? = null

        fun getInstance(context: Context): RhythmPianoDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RhythmPianoDatabase::class.java,
                    "rhythm_piano.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
