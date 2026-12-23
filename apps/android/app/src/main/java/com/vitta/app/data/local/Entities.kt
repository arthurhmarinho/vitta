package com.vitta.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

object SyncStatus {
    const val IN_PROGRESS = "IN_PROGRESS"
    const val PENDING = "PENDING"
    const val SYNCED = "SYNCED"
}

@Entity(tableName = "cached_workouts")
data class CachedWorkoutEntity(
    @PrimaryKey val id: String,
    val title: String,
    val coachName: String,
    val coachNote: String?,
    val estimatedMinutes: Int?,
    val sortOrder: Int,
    val updatedAt: String
)

@Entity(
    tableName = "cached_workout_exercises",
    foreignKeys = [
        ForeignKey(
            entity = CachedWorkoutEntity::class,
            parentColumns = ["id"],
            childColumns = ["workoutId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("workoutId")]
)
data class CachedWorkoutExerciseEntity(
    @PrimaryKey val id: String,
    val workoutId: String,
    val exerciseId: String,
    val exerciseName: String,
    val muscleGroup: String,
    val sortOrder: Int,
    val targetSets: Int,
    val targetReps: Int,
    val targetLoadKg: Double?,
    val targetRpe: Int?,
    val restSeconds: Int?,
    val notes: String?
)

/** Nomes de todos os exercícios conhecidos, mesmo fora dos treinos atuais. */
@Entity(tableName = "cached_exercises")
data class CachedExerciseEntity(
    @PrimaryKey val id: String,
    val name: String,
    val muscleGroup: String
)

@Entity(
    tableName = "local_sessions",
    indices = [Index("syncStatus"), Index("startedAt")]
)
data class LocalSessionEntity(
    @PrimaryKey val id: String,
    val workoutId: String?,
    val title: String,
    val startedAt: String,
    val completedAt: String?,
    val notes: String?,
    val painFlag: Boolean,
    val painNote: String?,
    val syncStatus: String
)

@Entity(
    tableName = "local_sets",
    foreignKeys = [
        ForeignKey(
            entity = LocalSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sessionId"), Index("exerciseId")]
)
data class LocalSetEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val exerciseId: String,
    val setNumber: Int,
    val loadKg: Double,
    val reps: Int,
    val rpe: Int?,
    val notes: String?,
    val performedAt: String
)
