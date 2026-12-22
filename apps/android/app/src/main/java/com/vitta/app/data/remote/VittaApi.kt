package com.vitta.app.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface VittaApi {
    @GET("api/v1/me")
    suspend fun getMe(): Response<ApiResponse<MeData>>

    @GET("api/v1/workouts")
    suspend fun getWorkouts(): Response<ApiResponse<WorkoutsData>>

    @POST("api/v1/invites/redeem")
    suspend fun redeemInvite(
        @Body request: RedeemInviteRequest
    ): Response<ApiResponse<RedeemInviteData>>

    @POST("api/v1/sessions/sync")
    suspend fun syncSessions(
        @Body request: SyncSessionsRequest
    ): Response<ApiResponse<SyncSessionsData>>
}
