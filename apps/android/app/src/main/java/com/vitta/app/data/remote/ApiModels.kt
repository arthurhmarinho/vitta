package com.vitta.app.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// --- Supabase GoTrue DTOs ---

@Serializable
data class SignInRequest(
    val email: String,
    val password: String
)

@Serializable
data class SignUpRequest(
    val email: String,
    val password: String,
    val data: SignUpMetadata
)

@Serializable
data class SignUpMetadata(
    @SerialName("full_name") val fullName: String,
    val role: String = "student"
)

@Serializable
data class RefreshTokenRequest(
    @SerialName("refresh_token") val refreshToken: String
)

@Serializable
data class AuthUserDto(
    val id: String,
    val email: String? = null
)

@Serializable
data class AuthSessionResponse(
    @SerialName("access_token") val accessToken: String? = null,
    @SerialName("refresh_token") val refreshToken: String? = null,
    val user: AuthUserDto? = null
)

@Serializable
data class SupabaseErrorResponse(
    val msg: String? = null,
    val message: String? = null,
    @SerialName("error_description") val errorDescription: String? = null
)

// --- Vitta API Envelope & DTOs ---

@Serializable
data class ApiResponse<T>(
    val ok: Boolean,
    val data: T? = null,
    val error: ApiErrorDto? = null
)

@Serializable
data class ApiErrorDto(
    val code: String = "UNKNOWN",
    val message: String = "Erro inesperado."
)

@Serializable
data class MeData(
    val user: AuthUserDto,
    val profile: ProfileDto
)

@Serializable
data class ProfileDto(
    val id: String,
    val role: String,
    @SerialName("full_name") val fullName: String = "",
    val handle: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null
)

@Serializable
data class WorkoutsData(
    val workouts: List<WorkoutDto> = emptyList()
)

@Serializable
data class WorkoutDto(
    val id: String,
    @SerialName("coach_id") val coachId: String,
    @SerialName("student_id") val studentId: String? = null,
    val title: String,
    @SerialName("coach_note") val coachNote: String? = null,
    @SerialName("estimated_minutes") val estimatedMinutes: Int? = null,
    @SerialName("sort_order") val sortOrder: Int = 0,
    @SerialName("is_active") val isActive: Boolean = true,
    @SerialName("updated_at") val updatedAt: String = "",
    val exercises: List<WorkoutExerciseDto> = emptyList(),
    val coach: ProfileSummaryDto? = null
)

@Serializable
data class ProfileSummaryDto(
    val id: String,
    @SerialName("full_name") val fullName: String = "",
    val handle: String? = null
)

@Serializable
data class WorkoutExerciseDto(
    val id: String,
    @SerialName("workout_id") val workoutId: String,
    @SerialName("exercise_id") val exerciseId: String,
    @SerialName("sort_order") val sortOrder: Int = 0,
    @SerialName("target_sets") val targetSets: Int,
    @SerialName("target_reps") val targetReps: Int,
    @SerialName("target_load_kg") val targetLoadKg: Double? = null,
    @SerialName("target_rpe") val targetRpe: Int? = null,
    @SerialName("rest_seconds") val restSeconds: Int? = null,
    val notes: String? = null,
    val exercise: ExerciseSummaryDto? = null
)

@Serializable
data class ExerciseSummaryDto(
    val id: String,
    val name: String,
    @SerialName("muscle_group") val muscleGroup: String,
    val equipment: String? = null
)

@Serializable
data class RedeemInviteRequest(
    val code: String
)

@Serializable
data class RedeemInviteData(
    val link: CoachStudentLinkDto? = null
)

@Serializable
data class CoachStudentLinkDto(
    val id: String,
    @SerialName("coach_id") val coachId: String,
    @SerialName("student_id") val studentId: String,
    val status: String
)

@Serializable
data class SyncSessionsRequest(
    val sessions: List<SyncSessionPayload>
)

@Serializable
data class SyncSessionPayload(
    val id: String,
    @SerialName("workout_id") val workoutId: String? = null,
    val title: String,
    @SerialName("started_at") val startedAt: String,
    @SerialName("completed_at") val completedAt: String? = null,
    val notes: String? = null,
    @SerialName("pain_flag") val painFlag: Boolean = false,
    @SerialName("pain_note") val painNote: String? = null,
    val sets: List<SyncSetPayload>
)

@Serializable
data class SyncSetPayload(
    val id: String,
    @SerialName("exercise_id") val exerciseId: String,
    @SerialName("set_number") val setNumber: Int,
    @SerialName("load_kg") val loadKg: Double,
    val reps: Int,
    val rpe: Int? = null,
    val notes: String? = null,
    @SerialName("performed_at") val performedAt: String
)

@Serializable
data class SyncSessionsData(
    @SerialName("synced_ids") val syncedIds: List<String> = emptyList()
)
