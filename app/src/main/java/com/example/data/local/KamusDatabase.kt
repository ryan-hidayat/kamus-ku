package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [DictionaryEntryEntity::class, SearchHistoryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class KamusDatabase : RoomDatabase() {
    abstract fun dictionaryDao(): DictionaryDao

    companion object {
        @Volatile
        private var INSTANCE: KamusDatabase? = null

        fun getInstance(context: Context): KamusDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KamusDatabase::class.java,
                    "kamusku_offline.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
