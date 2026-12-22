package com.vitta.app.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.vitta.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.roundToInt

class SupabaseStorageUploader(
    private val context: Context,
    private val tokenStorage: TokenStorage,
    private val supabaseUrl: String = BuildConfig.SUPABASE_URL,
    private val anonKey: String = BuildConfig.SUPABASE_ANON_KEY
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun uploadAvatar(imageUri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = supabaseUrl.trim().trimEnd('/')
            require(baseUrl.startsWith("http")) { "URL do Supabase inválida." }

            val userId = tokenStorage.getUserId()?.takeIf { it.isNotBlank() }
                ?: error("Usuário não autenticado.")
            val accessToken = tokenStorage.getAccessToken()?.takeIf { it.isNotBlank() }
                ?: error("Sessão expirada. Entre novamente.")

            val jpegBytes = compressAvatar(imageUri)
            val objectPath = "$userId/avatar.jpg"
            val uploadUrl = "$baseUrl/storage/v1/object/avatars/$objectPath"

            val request = Request.Builder()
                .url(uploadUrl)
                .put(jpegBytes.toRequestBody("image/jpeg".toMediaType()))
                .header("Authorization", "Bearer $accessToken")
                .header("apikey", anonKey)
                .header("x-upsert", "true")
                .header("Content-Type", "image/jpeg")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("Falha ao enviar foto (${response.code}).")
                }
            }

            "$baseUrl/storage/v1/object/public/avatars/$objectPath?v=${System.currentTimeMillis()}"
        }
    }

    private fun compressAvatar(uri: Uri): ByteArray {
        val resolver = context.contentResolver

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        } ?: error("Não foi possível ler a imagem selecionada.")

        var sampleSize = 1
        while (max(bounds.outWidth, bounds.outHeight) / sampleSize > MAX_DIMENSION * 2) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: error("Não foi possível decodificar a imagem selecionada.")

        val maxSide = max(decoded.width, decoded.height)
        val scaled = if (maxSide > MAX_DIMENSION) {
            val ratio = MAX_DIMENSION.toFloat() / maxSide.toFloat()
            val targetW = (decoded.width * ratio).roundToInt().coerceAtLeast(1)
            val targetH = (decoded.height * ratio).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                if (it !== decoded) decoded.recycle()
            }
        } else {
            decoded
        }

        return try {
            var quality = 88
            val output = ByteArrayOutputStream()
            do {
                output.reset()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, output)
                quality -= 10
            } while (output.size() > MAX_BYTES && quality >= 40)
            output.toByteArray()
        } finally {
            scaled.recycle()
        }
    }

    private companion object {
        const val MAX_DIMENSION = 512
        const val MAX_BYTES = 500 * 1024
    }
}
