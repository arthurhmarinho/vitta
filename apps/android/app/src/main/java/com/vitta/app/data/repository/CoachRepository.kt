package com.vitta.app.data.repository

import com.vitta.app.data.remote.ApiResponse
import com.vitta.app.data.remote.CoachInviteDto
import com.vitta.app.data.remote.CreateInviteRequest
import com.vitta.app.data.remote.CreateWorkoutRequest
import com.vitta.app.data.remote.ExerciseDto
import com.vitta.app.data.remote.NetworkClientFactory
import com.vitta.app.data.remote.ProgressData
import com.vitta.app.data.remote.StudentRosterDto
import com.vitta.app.data.remote.UpdateWeeklyGoalRequest
import com.vitta.app.data.remote.VittaApi
import com.vitta.app.data.remote.WorkoutDto
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import retrofit2.Response

class CoachRepository(
    private val vittaApi: VittaApi,
    private val json: Json = NetworkClientFactory.json
) {
    suspend fun getStudents(status: String = "active"): Result<List<StudentRosterDto>> = runCatching {
        val response = vittaApi.getStudents(status)
        if (!response.isSuccessful) {
            error(parseVittaError(response, "Não foi possível carregar a turma."))
        }
        val body = response.body()
        if (body == null || !body.ok || body.data == null) {
            error(body?.error?.message ?: "Não foi possível carregar a turma.")
        }
        body.data.students
    }

    suspend fun updateWeeklyGoal(studentId: String, goal: Int): Result<Unit> = runCatching {
        val response = vittaApi.updateStudent(studentId, UpdateWeeklyGoalRequest(goal))
        if (!response.isSuccessful) {
            error(parseVittaError(response, "Não foi possível salvar a frequência."))
        }
        val body = response.body()
        if (body == null || !body.ok) {
            error(body?.error?.message ?: "Não foi possível salvar a frequência.")
        }
    }

    suspend fun getInvites(): Result<List<CoachInviteDto>> = runCatching {
        val response = vittaApi.getInvites()
        if (!response.isSuccessful) {
            error(parseVittaError(response, "Não foi possível carregar os convites."))
        }
        val body = response.body()
        if (body == null || !body.ok || body.data == null) {
            error(body?.error?.message ?: "Não foi possível carregar os convites.")
        }
        body.data.invites
    }

    suspend fun createInvite(maxUses: Int = 5, expiresInDays: Int = 7): Result<CoachInviteDto> = runCatching {
        val response = vittaApi.createInvite(
            CreateInviteRequest(maxUses = maxUses, expiresInDays = expiresInDays)
        )
        if (!response.isSuccessful) {
            error(parseVittaError(response, "Não foi possível gerar o código de convite."))
        }
        val body = response.body()
        if (body == null || !body.ok || body.data == null) {
            error(body?.error?.message ?: "Não foi possível gerar o código de convite.")
        }
        body.data.invite
    }

    suspend fun getExercises(query: String? = null): Result<List<ExerciseDto>> = runCatching {
        val normalizedQuery = query?.trim()?.takeIf { it.isNotEmpty() }
        val response = vittaApi.getExercises(normalizedQuery)
        if (!response.isSuccessful) {
            error(parseVittaError(response, "Não foi possível carregar a biblioteca de exercícios."))
        }
        val body = response.body()
        if (body == null || !body.ok || body.data == null) {
            error(body?.error?.message ?: "Não foi possível carregar a biblioteca de exercícios.")
        }
        body.data.exercises
    }

    suspend fun createWorkout(request: CreateWorkoutRequest): Result<WorkoutDto> = runCatching {
        val response = vittaApi.createWorkout(request)
        if (!response.isSuccessful) {
            error(parseVittaError(response, "Não foi possível enviar o treino."))
        }
        val body = response.body()
        if (body == null || !body.ok || body.data == null) {
            error(body?.error?.message ?: "Não foi possível enviar o treino.")
        }
        body.data.workout
    }

    suspend fun getStudentProgress(studentId: String, weeks: Int = 8): Result<ProgressData> = runCatching {
        val response = vittaApi.getProgress(studentId = studentId, weeks = weeks)
        if (!response.isSuccessful) {
            error(parseVittaError(response, "Não foi possível carregar o progresso do aluno."))
        }
        val body = response.body()
        if (body == null || !body.ok || body.data == null) {
            error(body?.error?.message ?: "Não foi possível carregar o progresso do aluno.")
        }
        body.data
    }

    private fun parseVittaError(response: Response<*>, fallback: String): String {
        val raw = runCatching { response.errorBody()?.string() }.getOrNull() ?: return fallback
        return runCatching {
            val parsed = json.decodeFromString<ApiResponse<JsonElement>>(raw)
            parsed.error?.message ?: fallback
        }.getOrDefault(fallback)
    }
}
