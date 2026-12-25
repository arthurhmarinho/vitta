package com.vitta.app.data.repository

import com.vitta.app.data.remote.ApiResponse
import com.vitta.app.data.remote.AssignWorkoutRequest
import com.vitta.app.data.remote.CoachInviteDto
import com.vitta.app.data.remote.CreateInviteRequest
import com.vitta.app.data.remote.CreateWorkoutRequest
import com.vitta.app.data.remote.ExerciseDto
import com.vitta.app.data.remote.NetworkClientFactory
import com.vitta.app.data.remote.ProgressData
import com.vitta.app.data.remote.StudentRosterDto
import com.vitta.app.data.remote.UpdateExerciseRequest
import com.vitta.app.data.remote.UpdateWeeklyGoalRequest
import com.vitta.app.data.remote.VittaApi
import com.vitta.app.data.remote.WorkoutDto
import com.vitta.app.data.remote.WorkoutExerciseDto
import com.vitta.app.data.remote.WorkoutExerciseInputDto
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.put
import retrofit2.Response

/** [status] é o HTTP, para a tela distinguir "o treino mudou" (404) sem ler a mensagem. */
class VittaApiException(val status: Int, message: String) : Exception(message)

class CoachRepository(
    private val vittaApi: VittaApi,
    private val json: Json = NetworkClientFactory.json
) {
    suspend fun getStudents(status: String = "active"): Result<List<StudentRosterDto>> = attempt {
        data("Não foi possível carregar a turma.") { vittaApi.getStudents(status) }.students
    }

    suspend fun updateWeeklyGoal(studentId: String, goal: Int): Result<Unit> = attempt {
        call("Não foi possível salvar a frequência.") {
            vittaApi.updateStudent(studentId, UpdateWeeklyGoalRequest(goal))
        }
        Unit
    }

    suspend fun getInvites(): Result<List<CoachInviteDto>> = attempt {
        data("Não foi possível carregar os convites.") { vittaApi.getInvites() }.invites
    }

    suspend fun createInvite(maxUses: Int = 5, expiresInDays: Int = 7): Result<CoachInviteDto> = attempt {
        data("Não foi possível gerar o código de convite.") {
            vittaApi.createInvite(CreateInviteRequest(maxUses = maxUses, expiresInDays = expiresInDays))
        }.invite
    }

    suspend fun getExercises(query: String? = null): Result<List<ExerciseDto>> = attempt {
        data("Não foi possível carregar a biblioteca de exercícios.") {
            vittaApi.getExercises(query?.trim()?.takeIf { it.isNotEmpty() })
        }.exercises
    }

    suspend fun getWorkouts(studentId: String? = null, templates: Boolean? = null): Result<List<WorkoutDto>> = attempt {
        data("Não foi possível carregar os treinos.") { vittaApi.getWorkouts(studentId, templates) }.workouts
    }

    suspend fun getWorkout(workoutId: String): Result<WorkoutDto> = attempt {
        data("Não foi possível carregar o treino.") { vittaApi.getWorkout(workoutId) }.workout
    }

    suspend fun createWorkout(request: CreateWorkoutRequest): Result<WorkoutDto> = attempt {
        data("Não foi possível salvar o treino.") { vittaApi.createWorkout(request) }.workout
    }

    /** Sem student_id, sort_order e is_active: editar não muda dono, ordem nem situação. */
    suspend fun updateWorkout(
        workoutId: String,
        title: String,
        coachNote: String?,
        estimatedMinutes: Int?,
        exercises: List<WorkoutExerciseInputDto>
    ): Result<WorkoutDto> = attempt {
        // JsonNull explícito: um campo omitido no PATCH não é apagado.
        val body = buildJsonObject {
            put("title", title)
            put("coach_note", coachNote)
            put("estimated_minutes", estimatedMinutes)
            put("exercises", json.encodeToJsonElement(exercises))
        }
        data("Não foi possível salvar o treino.") { vittaApi.updateWorkout(workoutId, body) }.workout
    }

    suspend fun updateExercise(
        item: WorkoutExerciseDto,
        request: UpdateExerciseRequest
    ): Result<WorkoutExerciseDto> = attempt {
        data("Não foi possível salvar o exercício.") {
            vittaApi.updateWorkoutExercise(item.workoutId, item.id, request)
        }.exercise.copy(exercise = item.exercise) // a resposta vem sem o nome
    }

    suspend fun sendWorkout(workoutId: String, studentId: String): Result<WorkoutDto> = attempt {
        data("Não foi possível enviar o treino.") {
            vittaApi.assignWorkout(workoutId, AssignWorkoutRequest(studentId))
        }.workout
    }

    suspend fun saveToLibrary(workout: WorkoutDto): Result<WorkoutDto> = createWorkout(
        CreateWorkoutRequest(
            studentId = null,
            title = workout.title,
            coachNote = workout.coachNote,
            estimatedMinutes = workout.estimatedMinutes,
            exercises = workout.exercises.map {
                WorkoutExerciseInputDto(
                    exerciseId = it.exerciseId,
                    targetSets = it.targetSets,
                    targetReps = it.targetReps,
                    targetLoadKg = it.targetLoadKg,
                    targetRpe = it.targetRpe,
                    restSeconds = it.restSeconds,
                    notes = it.notes
                )
            }
        )
    )

    suspend fun deleteWorkout(workoutId: String): Result<Unit> = attempt {
        call("Não foi possível excluir o treino.") { vittaApi.deleteWorkout(workoutId) }
        Unit
    }

    suspend fun getStudentProgress(studentId: String, weeks: Int = 8): Result<ProgressData> = attempt {
        data("Não foi possível carregar o progresso do aluno.") {
            vittaApi.getProgress(studentId = studentId, weeks = weeks)
        }
    }

    /** runCatching que não engole o cancelamento: a busca cancelada não vira erro na tela. */
    private inline fun <T> attempt(block: () -> T): Result<T> =
        runCatching(block).onFailure { if (it is CancellationException) throw it }

    private suspend fun <T> call(fallback: String, request: suspend () -> Response<ApiResponse<T>>): ApiResponse<T> {
        val response = try {
            request()
        } catch (e: IOException) {
            error("Sem conexão. $fallback")
        }
        if (!response.isSuccessful) {
            throw VittaApiException(response.code(), parseVittaError(response, fallback))
        }
        val body = response.body()
        if (body == null || !body.ok) {
            error(body?.error?.message ?: fallback)
        }
        return body
    }

    private suspend fun <T> data(fallback: String, request: suspend () -> Response<ApiResponse<T>>): T =
        call(fallback, request).data ?: error(fallback)

    private fun parseVittaError(response: Response<*>, fallback: String): String {
        val raw = runCatching { response.errorBody()?.string() }.getOrNull() ?: return fallback
        return runCatching {
            val parsed = json.decodeFromString<ApiResponse<JsonElement>>(raw)
            parsed.error?.message ?: fallback
        }.getOrDefault(fallback)
    }
}
