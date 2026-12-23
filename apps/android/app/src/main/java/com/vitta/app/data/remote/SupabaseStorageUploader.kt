package com.vitta.app.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import com.vitta.app.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.io.IOException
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

            // IOException daqui é do arquivo local, não pode virar "Sem conexão".
            val jpegBytes = try {
                compressAvatar(imageUri)
            } catch (e: IOException) {
                error("Não foi possível ler a imagem selecionada.")
            }
            val objectPath = "$userId/avatar.jpg"
            val uploadUrl = "$baseUrl/storage/v1/object/avatars/$objectPath"

            val request = Request.Builder()
                .url(uploadUrl)
                .post(jpegBytes.toRequestBody("image/jpeg".toMediaType()))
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
        }.onFailure { if (it is CancellationException) throw it }
    }

    private fun compressAvatar(uri: Uri): ByteArray {
        val resolver = context.contentResolver

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val boundsStream = resolver.openInputStream(uri)
            ?: error("Não foi possível ler a imagem selecionada.")
        // Com inJustDecodeBounds o retorno é sempre null; o resultado fica em bounds.
        boundsStream.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) error("Formato de imagem não suportado.")

        val sampleSize = avatarSampleSize(bounds.outWidth, bounds.outHeight, MAX_DIMENSION)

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

        val matrix = exifMatrix(uri)
        val upright = if (matrix.isIdentity) {
            scaled
        } else {
            Bitmap.createBitmap(scaled, 0, 0, scaled.width, scaled.height, matrix, true).also {
                if (it !== scaled) scaled.recycle()
            }
        }

        // JPEG não tem transparência: sem fundo branco o PNG transparente fica preto.
        val flat = Bitmap.createBitmap(upright.width, upright.height, Bitmap.Config.ARGB_8888)
        Canvas(flat).apply {
            drawColor(Color.WHITE)
            drawBitmap(upright, 0f, 0f, null)
        }
        upright.recycle()

        return try {
            var quality = 80
            val output = ByteArrayOutputStream()
            do {
                output.reset()
                flat.compress(Bitmap.CompressFormat.JPEG, quality, output)
                quality -= 10
            } while (output.size() > MAX_BYTES && quality >= 40)
            output.toByteArray()
        } finally {
            flat.recycle()
        }
    }

    private fun exifMatrix(uri: Uri): Matrix {
        val orientation = runCatching {
            context.contentResolver.openInputStream(uri)?.use {
                ExifInterface(it).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }
        }.getOrNull()

        return Matrix().apply {
            when (orientation) {
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> postScale(-1f, 1f)
                ExifInterface.ORIENTATION_ROTATE_180 -> postRotate(180f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> postScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> {
                    postRotate(90f)
                    postScale(-1f, 1f)
                }
                ExifInterface.ORIENTATION_ROTATE_90 -> postRotate(90f)
                ExifInterface.ORIENTATION_TRANSVERSE -> {
                    postRotate(270f)
                    postScale(-1f, 1f)
                }
                ExifInterface.ORIENTATION_ROTATE_270 -> postRotate(270f)
            }
        }
    }

    private companion object {
        const val MAX_DIMENSION = 512
        const val MAX_BYTES = 150 * 1024
    }
}

internal fun avatarSampleSize(width: Int, height: Int, maxDimension: Int): Int {
    var sampleSize = 1
    while (max(width, height) / sampleSize > maxDimension * 2) {
        sampleSize *= 2
    }
    return sampleSize
}
