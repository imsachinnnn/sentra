package com.sentra.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [Contact::class], version = 1, exportSchema = false)
abstract class SentraDatabase : RoomDatabase() {

    abstract fun contactDao(): ContactDao

    companion object {
        @Volatile
        private var INSTANCE: SentraDatabase? = null

        fun getDatabase(context: Context): SentraDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    SentraDatabase::class.java,
                    "sentra_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
