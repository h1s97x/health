package com.zenkit.health.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [StepDayEntity::class], version = 1, exportSchema = false)
abstract class HealthDatabase : RoomDatabase() {
    abstract fun stepDao(): StepDao

    companion object {
        fun build(context: Context): HealthDatabase = Room.databaseBuilder(
            context.applicationContext,
            HealthDatabase::class.java,
            "health.db",
        ).build()
    }
}
