package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [PostEntity::class, PeerEntity::class, TransferLogEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class OxyzDatabase : RoomDatabase() {
    abstract fun oxyzDao(): OxyzDao

    companion object {
        @Volatile
        private var INSTANCE: OxyzDatabase? = null

        fun getInstance(context: Context): OxyzDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    OxyzDatabase::class.java,
                    "oxyz_mesh.db",
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
