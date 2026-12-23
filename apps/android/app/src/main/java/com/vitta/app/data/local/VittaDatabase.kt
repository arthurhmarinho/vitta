package com.vitta.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        CachedWorkoutEntity::class,
        CachedWorkoutExerciseEntity::class,
        LocalSessionEntity::class,
        LocalSetEntity::class,
        CachedExerciseEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class VittaDatabase : RoomDatabase() {
    abstract fun workoutDao(): WorkoutDao
    abstract fun sessionDao(): SessionDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `cached_exercises` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `muscleGroup` TEXT NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("INSERT OR IGNORE INTO `cached_exercises` SELECT `exerciseId`, `exerciseName`, `muscleGroup` FROM `cached_workout_exercises`")
            }
        }

        @Volatile
        private var instance: VittaDatabase? = null

        fun getInstance(context: Context): VittaDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    VittaDatabase::class.java,
                    "vitta.db"
                ).addMigrations(MIGRATION_1_2).build().also { instance = it }
            }
        }
    }
}
