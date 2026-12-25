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
    val profile: ProfileDto,
    @SerialName("weekly_goal") val weeklyGoal: Int? = null,
    val coach: CoachDto? = null
)

@Serializable
data class CoachDto(
    val id: String,
    @SerialName("full_name") val fullName: String = "",
    val handle: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null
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
data class UpdateProfileRequest(
    @SerialName("full_name") val fullName: String? = null,
    val handle: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null
)

@Serializable
data class UpdateProfileData(
    val profile: ProfileDto
)

@Serializable
data class SessionsData(
    val sessions: List<RemoteSessionDto> = emptyList()
)

@Serializable
data class RemoteSessionDto(
    val id: String,
    @SerialName("workout_id") val workoutId: String? = null,
    val title: String,
    @SerialName("started_at") val startedAt: String,
    @SerialName("completed_at") val completedAt: String? = null,
    val notes: String? = null,
    @SerialName("pain_flag") val painFlag: Boolean = false,
    @SerialName("pain_note") val painNote: String? = null,
    val sets: List<RemoteSessionSetDto> = emptyList()
)

@Serializable
data class RemoteSessionSetDto(
    val id: String,
    @SerialName("session_id") val sessionId: String,
    @SerialName("exercise_id") val exerciseId: String,
    @SerialName("set_number") val setNumber: Int,
    @SerialName("load_kg") val loadKg: Double,
    val reps: Int,
    val rpe: Int? = null,
    val notes: String? = null,
    @SerialName("performed_at") val performedAt: String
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
    val coach: ProfileSummaryDto? = null,
    val student: ProfileSummaryDto? = null,
    @SerialName("created_at") val createdAt: String = ""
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

// --- Coach Mode DTOs ---

@Serializable
data class StudentsData(
    val students: List<StudentRosterDto> = emptyList()
)

@Serializable
data class StudentRosterDto(
    @SerialName("link_id") val linkId: String,
    @SerialName("student_id") val studentId: String,
    val status: String = "active",
    @SerialName("weekly_goal") val weeklyGoal: Int = 4,
    val notes: String? = null,
    @SerialName("created_at") val createdAt: String = "",
    val profile: StudentProfileDto,
    @SerialName("active_workouts_count") val activeWorkoutsCount: Int = 0,
    @SerialName("sessions_this_week") val sessionsThisWeek: Int = 0,
    @SerialName("last_session_at") val lastSessionAt: String? = null,
    @SerialName("latest_pain_note") val latestPainNote: String? = null,
    @SerialName("alert_status") val alertStatus: String = "ok"
)

@Serializable
data class StudentProfileDto(
    val id: String,
    @SerialName("full_name") val fullName: String = "Aluno",
    val handle: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null
)

@Serializable
data class UpdateWeeklyGoalRequest(
    @SerialName("weekly_goal") val weeklyGoal: Int
)

@Serializable
data class InvitesData(
    val invites: List<CoachInviteDto> = emptyList()
)

@Serializable
data class InviteData(
    val invite: CoachInviteDto
)

@Serializable
data class CoachInviteDto(
    val id: String,
    @SerialName("coach_id") val coachId: String,
    val code: String,
    @SerialName("expires_at") val expiresAt: String,
    @SerialName("max_uses") val maxUses: Int = 1,
    @SerialName("uses_count") val usesCount: Int = 0,
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class CreateInviteRequest(
    @SerialName("max_uses") val maxUses: Int = 5,
    @SerialName("expires_in_days") val expiresInDays: Int = 7
)

@Serializable
data class ExercisesData(
    val exercises: List<ExerciseDto> = emptyList()
)

@Serializable
data class ExerciseDto(
    val id: String,
    @SerialName("coach_id") val coachId: String? = null,
    val name: String,
    @SerialName("muscle_group") val muscleGroup: String,
    val equipment: String? = null,
    val notes: String? = null
)

@Serializable
data class CreateWorkoutRequest(
    @SerialName("student_id") val studentId: String? = null,
    val title: String,
    @SerialName("coach_note") val coachNote: String? = null,
    @SerialName("estimated_minutes") val estimatedMinutes: Int? = null,
    @SerialName("sort_order") val sortOrder: Int = 0,
    @SerialName("is_active") val isActive: Boolean = true,
    val exercises: List<WorkoutExerciseInputDto>
)

@Serializable
data class WorkoutExerciseInputDto(
    @SerialName("exercise_id") val exerciseId: String,
    @SerialName("target_sets") val targetSets: Int,
    @SerialName("target_reps") val targetReps: Int,
    @SerialName("target_load_kg") val targetLoadKg: Double? = null,
    @SerialName("target_rpe") val targetRpe: Int? = null,
    @SerialName("rest_seconds") val restSeconds: Int? = null,
    val notes: String? = null
)

/** Corpo do PUT de um exercício: o que vai nulo (omitido) é apagado no servidor. */
@Serializable
data class UpdateExerciseRequest(
    @SerialName("target_sets") val targetSets: Int,
    @SerialName("target_reps") val targetReps: Int,
    @SerialName("target_load_kg") val targetLoadKg: Double? = null,
    @SerialName("target_rpe") val targetRpe: Int? = null,
    @SerialName("rest_seconds") val restSeconds: Int? = null,
    val notes: String? = null
)

@Serializable
data class ExerciseData(
    val exercise: WorkoutExerciseDto
)

@Serializable
data class AssignWorkoutRequest(
    @SerialName("student_id") val studentId: String
)

@Serializable
data class SingleWorkoutData(
    val workout: WorkoutDto
)

@Serializable
data class ProgressData(
    val student: ProgressStudentDto,
    val weeks: Int = 8,
    val consistency: ConsistencySummaryDto,
    val exercises: List<ProgressExerciseDto> = emptyList(),
    @SerialName("recent_alerts") val recentAlerts: List<ProgressAlertDto> = emptyList(),
    val summary: ProgressSummaryDto = ProgressSummaryDto(),
    val workouts: List<ProgressWorkoutDto> = emptyList()
)

@Serializable
data class ProgressSummaryDto(
    @SerialName("sessions_count") val sessionsCount: Int = 0,
    @SerialName("avg_rpe") val avgRpe: Double? = null,
    @SerialName("progress_pct") val progressPct: Double? = null
)

@Serializable
data class ProgressWorkoutDto(
    val key: String = "",
    val title: String = "",
    @SerialName("last_session_at") val lastSessionAt: String = "",
    @SerialName("sessions_count") val sessionsCount: Int = 0,
    @SerialName("avg_rpe") val avgRpe: Double? = null,
    @SerialName("progress_pct") val progressPct: Double? = null,
    val exercises: List<ProgressExerciseDto> = emptyList()
)

@Serializable
data class ProgressStudentDto(
    val id: String,
    @SerialName("full_name") val fullName: String = "Aluno",
    val handle: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("weekly_goal") val weeklyGoal: Int = 4
)

@Serializable
data class ConsistencySummaryDto(
    val days: List<ConsistencyDayDto> = emptyList(),
    @SerialName("completed_sessions") val completedSessions: Int = 0,
    @SerialName("target_sessions") val targetSessions: Int = 16
)

@Serializable
data class ConsistencyDayDto(
    val date: String,
    val done: Boolean
)

@Serializable
data class ProgressExerciseDto(
    @SerialName("exercise_id") val exerciseId: String,
    val name: String,
    @SerialName("muscle_group") val muscleGroup: String = "",
    @SerialName("sessions_count") val sessionsCount: Int = 0,
    @SerialName("first_load_kg") val firstLoadKg: Double = 0.0,
    @SerialName("latest_load_kg") val latestLoadKg: Double = 0.0,
    @SerialName("delta_kg") val deltaKg: Double = 0.0,
    @SerialName("avg_rpe") val avgRpe: Double? = null,
    @SerialName("suggested_next_load_kg") val suggestedNextLoadKg: Double? = null,
    @SerialName("suggestion_reason") val suggestionReason: String? = null,
    val series: List<ProgressSeriesPointDto> = emptyList()
)

@Serializable
data class ProgressSeriesPointDto(
    @SerialName("session_id") val sessionId: String,
    @SerialName("date_label") val dateLabel: String,
    @SerialName("started_at") val startedAt: String,
    @SerialName("max_load_kg") val maxLoadKg: Double = 0.0,
    @SerialName("avg_rpe") val avgRpe: Double? = null,
    @SerialName("pain_flag") val painFlag: Boolean = false,
    val sets: List<ProgressSetDto> = emptyList()
)

@Serializable
data class ProgressSetDto(
    @SerialName("set_number") val setNumber: Int = 0,
    @SerialName("load_kg") val loadKg: Double = 0.0,
    val reps: Int = 0,
    val rpe: Int? = null,
    val notes: String? = null
)

@Serializable
data class ProgressAlertDto(
    @SerialName("session_id") val sessionId: String,
    val title: String,
    @SerialName("started_at") val startedAt: String,
    @SerialName("pain_note") val painNote: String? = null
)

@Serializable
data class PreviewImportRequest(
    val text: String,
    @SerialName("student_id") val studentId: String? = null
)

@Serializable
data class ImportSetDto(
    @SerialName("load_kg") val loadKg: Double,
    val reps: Int,
    val rpe: Int? = null,
    val notes: String? = null
)

@Serializable
data class ImportPreviewExerciseDto(
    val key: String,
    @SerialName("raw_name") val rawName: String,
    val sets: List<ImportSetDto> = emptyList()
)

@Serializable
data class ImportPreviewSessionDto(
    val id: String,
    val date: String,
    val title: String,
    val sender: String? = null,
    @SerialName("workout_id") val workoutId: String? = null,
    val duplicate: Boolean = false,
    val exercises: List<ImportPreviewExerciseDto> = emptyList()
)

@Serializable
data class ImportMatchDto(
    val key: String,
    @SerialName("raw_name") val rawName: String,
    @SerialName("match_id") val matchId: String? = null,
    @SerialName("suggestion_ids") val suggestionIds: List<String> = emptyList()
)

@Serializable
data class ImportIssueDto(val line: Int, val text: String, val reason: String)

@Serializable
data class ImportPreviewDto(
    @SerialName("import_id") val importId: String,
    val sessions: List<ImportPreviewSessionDto> = emptyList(),
    val exercises: List<ImportMatchDto> = emptyList(),
    val catalog: List<ExerciseDto> = emptyList(),
    val issues: List<ImportIssueDto> = emptyList()
)

@Serializable
data class NewExerciseDto(
    val id: String,
    val name: String,
    @SerialName("muscle_group") val muscleGroup: String
)

@Serializable
data class ImportSetPayload(
    @SerialName("exercise_id") val exerciseId: String,
    @SerialName("load_kg") val loadKg: Double,
    val reps: Int,
    val rpe: Int? = null,
    val notes: String? = null
)

@Serializable
data class ImportSessionPayload(
    val id: String,
    val date: String,
    val title: String,
    @SerialName("workout_id") val workoutId: String? = null,
    val sets: List<ImportSetPayload>
)

@Serializable
data class ImportRequestDto(
    @SerialName("import_id") val importId: String,
    @SerialName("student_id") val studentId: String? = null,
    @SerialName("new_exercises") val newExercises: List<NewExerciseDto>,
    val sessions: List<ImportSessionPayload>
)

@Serializable
data class ImportResultDto(
    @SerialName("import_id") val importId: String,
    val imported: Int
)
