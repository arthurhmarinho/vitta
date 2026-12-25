package com.vitta.app.data.remote

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface VittaApi {
    @GET("api/v1/me")
    suspend fun getMe(): Response<ApiResponse<MeData>>

    @PATCH("api/v1/me")
    suspend fun updateMe(
        @Body request: UpdateProfileRequest
    ): Response<ApiResponse<UpdateProfileData>>

    @GET("api/v1/workouts")
    suspend fun getWorkouts(
        @Query("student_id") studentId: String? = null,
        @Query("templates") templates: Boolean? = null
    ): Response<ApiResponse<WorkoutsData>>

    @GET("api/v1/workouts/{id}")
    suspend fun getWorkout(@Path("id") workoutId: String): Response<ApiResponse<SingleWorkoutData>>

    @PATCH("api/v1/workouts/{id}")
    suspend fun updateWorkout(
        @Path("id") workoutId: String,
        @Body request: JsonObject
    ): Response<ApiResponse<SingleWorkoutData>>

    @PUT("api/v1/workouts/{id}/exercises/{itemId}")
    suspend fun updateWorkoutExercise(
        @Path("id") workoutId: String,
        @Path("itemId") itemId: String,
        @Body request: UpdateExerciseRequest
    ): Response<ApiResponse<ExerciseData>>

    @POST("api/v1/workouts/{id}/assign")
    suspend fun assignWorkout(
        @Path("id") workoutId: String,
        @Body request: AssignWorkoutRequest
    ): Response<ApiResponse<SingleWorkoutData>>

    @DELETE("api/v1/workouts/{id}")
    suspend fun deleteWorkout(@Path("id") workoutId: String): Response<ApiResponse<JsonElement>>

    @POST("api/v1/workouts")
    suspend fun createWorkout(
        @Body request: CreateWorkoutRequest
    ): Response<ApiResponse<SingleWorkoutData>>

    @GET("api/v1/students")
    suspend fun getStudents(
        @Query("status") status: String = "active"
    ): Response<ApiResponse<StudentsData>>

    @PATCH("api/v1/students/{studentId}")
    suspend fun updateStudent(
        @Path("studentId") studentId: String,
        @Body request: UpdateWeeklyGoalRequest
    ): Response<ApiResponse<JsonElement>>

    @GET("api/v1/invites")
    suspend fun getInvites(): Response<ApiResponse<InvitesData>>

    @POST("api/v1/invites")
    suspend fun createInvite(
        @Body request: CreateInviteRequest = CreateInviteRequest()
    ): Response<ApiResponse<InviteData>>

    @POST("api/v1/invites/redeem")
    suspend fun redeemInvite(
        @Body request: RedeemInviteRequest
    ): Response<ApiResponse<RedeemInviteData>>

    @GET("api/v1/exercises")
    suspend fun getExercises(
        @Query("q") query: String? = null
    ): Response<ApiResponse<ExercisesData>>

    @GET("api/v1/progress")
    suspend fun getProgress(
        @Query("student_id") studentId: String,
        @Query("weeks") weeks: Int = 8
    ): Response<ApiResponse<ProgressData>>

    @GET("api/v1/sessions")
    suspend fun getSessions(
        @Query("limit") limit: Int = 50,
        @Query("include_sets") includeSets: Boolean = true,
        @Query("offset") offset: Int = 0
    ): Response<ApiResponse<SessionsData>>

    @POST("api/v1/import/preview")
    suspend fun previewImport(
        @Body request: PreviewImportRequest
    ): Response<ApiResponse<ImportPreviewDto>>

    @POST("api/v1/import")
    suspend fun importWorkouts(
        @Body request: ImportRequestDto
    ): Response<ApiResponse<ImportResultDto>>

    @DELETE("api/v1/import/{id}")
    suspend fun undoImport(@Path("id") importId: String): Response<ApiResponse<JsonElement>>

    @POST("api/v1/sessions/sync")
    suspend fun syncSessions(
        @Body request: SyncSessionsRequest
    ): Response<ApiResponse<SyncSessionsData>>
}
