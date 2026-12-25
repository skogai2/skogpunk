package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        QuestEntity::class,
        ModMutatorEntity::class,
        EventLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SkogDatabase : RoomDatabase() {
    abstract fun dao(): SkogDao

    companion object {
        @Volatile
        private var INSTANCE: SkogDatabase? = null

        fun getInstance(context: Context): SkogDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    SkogDatabase::class.java,
                    "skog_arcade.db"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
