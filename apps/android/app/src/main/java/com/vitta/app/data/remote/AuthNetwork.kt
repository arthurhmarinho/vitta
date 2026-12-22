package com.vitta.app.data.remote

import com.vitta.app.BuildConfig
import kotlinx.serialization.json.Json
import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

class AuthInterceptor(
    private val tokenStorage: TokenStorage
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val token = tokenStorage.getAccessToken()
        if (token.isNullOrBlank() || original.header("Authorization") != null) {
            return chain.proceed(original)
        }
        val authorized = original.newBuilder()
            .header("Authorization", "Bearer $token")
            .build()
        return chain.proceed(authorized)
    }
}

class TokenAuthenticator(
    private val tokenStorage: TokenStorage,
    private val authApi: SupabaseAuthApi
) : Authenticator {
    private val lock = Any()

    override fun authenticate(route: Route?, response: Response): Request? {
        if (responseCount(response) >= 2) return null

        val failedToken = response.request.header("Authorization")
            ?.removePrefix("Bearer ")
            ?.trim()

        synchronized(lock) {
            val currentToken = tokenStorage.getAccessToken()
            if (!currentToken.isNullOrBlank() && currentToken != failedToken) {
                return response.request.newBuilder()
                    .header("Authorization", "Bearer $currentToken")
                    .build()
            }

            val refreshToken = tokenStorage.getRefreshToken() ?: return null
            val refreshResponse = runCatching {
                authApi.refreshTokenCall(RefreshTokenRequest(refreshToken)).execute()
            }.getOrNull()

            val body = refreshResponse?.body()
            if (refreshResponse?.isSuccessful != true ||
                body?.accessToken.isNullOrBlank() ||
                body?.refreshToken.isNullOrBlank()
            ) {
                if (refreshResponse?.code() == 400 || refreshResponse?.code() == 401) {
                    tokenStorage.clear()
                }
                return null
            }

            tokenStorage.saveSession(
                accessToken = body.accessToken,
                refreshToken = body.refreshToken,
                userId = body.user?.id ?: tokenStorage.getUserId(),
                email = body.user?.email ?: tokenStorage.getUserEmail()
            )

            return response.request.newBuilder()
                .header("Authorization", "Bearer ${body.accessToken}")
                .build()
        }
    }

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }
}

object NetworkClientFactory {
    val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
    }

    private fun normalizeBaseUrl(raw: String, fallback: String): String {
        val candidate = raw.trim().ifBlank { fallback }
        return if (candidate.endsWith("/")) candidate else "$candidate/"
    }

    fun createSupabaseAuthApi(
        supabaseUrl: String = BuildConfig.SUPABASE_URL,
        anonKey: String = BuildConfig.SUPABASE_ANON_KEY
    ): SupabaseAuthApi {
        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("apikey", anonKey)
                    .header("Content-Type", "application/json")
                    .build()
                chain.proceed(request)
            }
            .build()

        return Retrofit.Builder()
            .baseUrl(normalizeBaseUrl(supabaseUrl, "https://invalid.supabase.co"))
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(SupabaseAuthApi::class.java)
    }

    fun createVittaApi(
        tokenStorage: TokenStorage,
        authApi: SupabaseAuthApi,
        apiBaseUrl: String = BuildConfig.API_BASE_URL
    ): VittaApi {
        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .addInterceptor(AuthInterceptor(tokenStorage))
            .authenticator(TokenAuthenticator(tokenStorage, authApi))
            .build()

        return Retrofit.Builder()
            .baseUrl(normalizeBaseUrl(apiBaseUrl, "http://10.0.2.2:3000"))
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(VittaApi::class.java)
    }
}
