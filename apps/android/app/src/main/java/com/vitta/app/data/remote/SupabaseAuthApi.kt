package com.vitta.app.data.remote

import retrofit2.Call
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

interface SupabaseAuthApi {
    @POST("auth/v1/token?grant_type=password")
    suspend fun signInWithPassword(
        @Body request: SignInRequest
    ): Response<AuthSessionResponse>

    @POST("auth/v1/signup")
    suspend fun signUp(
        @Body request: SignUpRequest
    ): Response<AuthSessionResponse>

    @POST("auth/v1/token?grant_type=refresh_token")
    fun refreshTokenCall(
        @Body request: RefreshTokenRequest
    ): Call<AuthSessionResponse>

    @POST("auth/v1/logout")
    suspend fun logout(
        @Header("Authorization") authorization: String
    ): Response<Unit>
}
