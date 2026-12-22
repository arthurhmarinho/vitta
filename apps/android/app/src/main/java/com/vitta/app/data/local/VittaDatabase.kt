package com.vitta.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CachedWorkoutEntity::class,
        CachedWorkoutExerciseEntity::class,
        LocalSessionEntity::class,
        LocalSetEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class VittaDatabase : RoomDatabase() {
    abstract fun workoutDao(): WorkoutDao
    abstract fun sessionDao(): SessionDao

    companion object {
        @Volatile
        private var instance: VittaDatabase? = null

        fun getInstance(context: Context): VittaDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    VittaDatabase::class.java,
                    "vitta.db"
                ).build().also { instance = it }
            }
        }
    }
}
