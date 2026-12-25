package com.duebook.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [LedgerEntity::class, LedgerEntryEntity::class, ProfileEntity::class],
    version = 3,
    exportSchema = false
)
@TypeConverters(DueBookTypeConverters::class)
abstract class DueBookDatabase : RoomDatabase() {
    abstract fun dueBookDao(): DueBookDao

    companion object {
        @Volatile
        private var INSTANCE: DueBookDatabase? = null

        fun getInstance(context: Context): DueBookDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DueBookDatabase::class.java,
                    "duebook_local.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
