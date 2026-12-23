package com.vitta.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {
    @Query("SELECT * FROM cached_workouts ORDER BY sortOrder ASC, updatedAt DESC")
    fun observeWorkouts(): Flow<List<CachedWorkoutEntity>>

    @Query("SELECT * FROM cached_workouts ORDER BY sortOrder ASC, updatedAt DESC")
    suspend fun getWorkouts(): List<CachedWorkoutEntity>

    @Query("SELECT * FROM cached_workouts WHERE id = :workoutId LIMIT 1")
    suspend fun getWorkoutById(workoutId: String): CachedWorkoutEntity?

    @Query("SELECT * FROM cached_workout_exercises WHERE workoutId = :workoutId ORDER BY sortOrder ASC")
    fun observeExercises(workoutId: String): Flow<List<CachedWorkoutExerciseEntity>>

    @Query("SELECT * FROM cached_workout_exercises WHERE workoutId = :workoutId ORDER BY sortOrder ASC")
    suspend fun getExercisesForWorkout(workoutId: String): List<CachedWorkoutExerciseEntity>

    @Query("SELECT * FROM cached_exercises ORDER BY name ASC")
    fun observeExerciseNames(): Flow<List<CachedExerciseEntity>>

    @Upsert
    suspend fun upsertExerciseNames(exercises: List<CachedExerciseEntity>)

    @Query("DELETE FROM cached_exercises")
    suspend fun clearExerciseNames()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkouts(workouts: List<CachedWorkoutEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercises(exercises: List<CachedWorkoutExerciseEntity>)

    @Query("DELETE FROM cached_workouts")
    suspend fun clearWorkouts()

    @Query("DELETE FROM cached_workout_exercises")
    suspend fun clearExercises()

    @Transaction
    suspend fun replaceAll(
        workouts: List<CachedWorkoutEntity>,
        exercises: List<CachedWorkoutExerciseEntity>
    ) {
        clearExercises()
        clearWorkouts()
        if (workouts.isNotEmpty()) {
            insertWorkouts(workouts)
        }
        if (exercises.isNotEmpty()) {
            insertExercises(exercises)
        }
    }
}
