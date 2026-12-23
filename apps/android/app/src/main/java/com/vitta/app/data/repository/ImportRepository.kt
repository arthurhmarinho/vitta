package com.vitta.app.data.repository

import com.vitta.app.data.remote.ApiResponse
import com.vitta.app.data.remote.ImportPreviewDto
import com.vitta.app.data.remote.ImportRequestDto
import com.vitta.app.data.remote.ImportResultDto
import com.vitta.app.data.remote.NetworkClientFactory
import com.vitta.app.data.remote.PreviewImportRequest
import com.vitta.app.data.remote.VittaApi
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import retrofit2.Response
import java.io.IOException

class ImportRepository(
    private val vittaApi: VittaApi,
    private val json: Json = NetworkClientFactory.json
) {
    suspend fun preview(text: String, studentId: String?): Result<ImportPreviewDto> =
        call("Não foi possível analisar o texto.") {
            vittaApi.previewImport(PreviewImportRequest(text, studentId))
        }

    suspend fun import(request: ImportRequestDto): Result<ImportResultDto> =
        call("Não foi possível importar os treinos.") { vittaApi.importWorkouts(request) }

    suspend fun undo(importId: String): Result<Unit> =
        call("Não foi possível desfazer a importação.") { vittaApi.undoImport(importId) }.map { }

    private suspend fun <T> call(
        fallback: String,
        request: suspend () -> Response<ApiResponse<T>>
    ): Result<T> = try {
        val response = request()
        val body = response.body()
        val data = body?.data
        if (response.isSuccessful && body?.ok == true && data != null) {
            Result.success(data)
        } else {
            val error = body?.error ?: runCatching {
                json.decodeFromString<ApiResponse<JsonElement>>(response.errorBody()!!.string()).error
            }.getOrNull()
            Result.failure(IllegalStateException(error?.message ?: fallback))
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: IOException) {
        Result.failure(IllegalStateException("Sem conexão. A importação precisa de internet."))
    } catch (e: Exception) {
        Result.failure(IllegalStateException(fallback))
    }
}
