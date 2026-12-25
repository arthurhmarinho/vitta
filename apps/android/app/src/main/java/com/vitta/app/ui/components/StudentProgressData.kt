package com.vitta.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.vitta.app.data.local.CachedExerciseEntity
import com.vitta.app.data.local.CachedWorkoutEntity
import com.vitta.app.data.local.LocalSessionEntity
import com.vitta.app.data.local.LocalSetEntity
import com.vitta.app.data.repository.WorkoutRepository
import com.vitta.app.util.ProgressCalculator
import com.vitta.app.util.StudentProgress

data class StudentProgressData(val sessions: List<LocalSessionEntity>, val progress: StudentProgress)

/** Progresso do aluno a partir do Room, sem internet. Nulo enquanto o banco não respondeu. */
@Composable
fun rememberStudentProgress(repository: WorkoutRepository): StudentProgressData? {
    val sessions by remember(repository) { repository.observeCompletedSessions() }
        .collectAsState(initial = null as List<LocalSessionEntity>?)
    val sets by remember(repository) { repository.observeCompletedSets() }
        .collectAsState(initial = null as List<LocalSetEntity>?)
    val exercises by remember(repository) { repository.observeExerciseNames() }
        .collectAsState(initial = null as List<CachedExerciseEntity>?)
    val workouts by remember(repository) { repository.observeWorkouts() }
        .collectAsState(initial = null as List<CachedWorkoutEntity>?)

    return remember(sessions, sets, exercises, workouts) {
        val loadedSessions = sessions ?: return@remember null
        val loadedSets = sets ?: return@remember null
        val loadedExercises = exercises ?: return@remember null
        val titles = workouts?.associate { it.id to it.title } ?: return@remember null
        StudentProgressData(
            loadedSessions,
            ProgressCalculator.buildProgress(loadedSessions, loadedSets, loadedExercises, titles)
        )
    }
}
