package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        GestureMappingEntity::class,
        ExecutionLogEntity::class,
        PracticeStatEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class GestureDatabase : RoomDatabase() {
    abstract fun gestureDao(): GestureDao

    companion object {
        @Volatile
        private var instance: GestureDatabase? = null

        fun getInstance(context: Context): GestureDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    GestureDatabase::class.java,
                    "gesturex_local.db"
                ).build().also { instance = it }
            }
        }
    }
}
