package com.vitta.app

import com.vitta.app.data.remote.ExerciseSummaryDto
import com.vitta.app.data.remote.NetworkClientFactory
import com.vitta.app.data.remote.UpdateExerciseRequest
import com.vitta.app.data.remote.VittaApi
import com.vitta.app.data.remote.WorkoutDto
import com.vitta.app.data.remote.WorkoutExerciseDto
import com.vitta.app.data.remote.WorkoutExerciseInputDto
import com.vitta.app.data.repository.CoachRepository
import com.vitta.app.data.repository.VittaApiException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/** O Retrofit e o Json do app de verdade, com o servidor trocado por um interceptor. */
class CoachRepositoryTest {
    private var status = 200
    private var reply = ""
    private var sentBody = ""
    private var sentCall = ""

    private val repository = CoachRepository(
        Retrofit.Builder()
            .baseUrl("http://vitta.test/")
            .client(
                OkHttpClient.Builder().addInterceptor { chain ->
                    val request = chain.request()
                    sentCall = "${request.method} ${request.url.encodedPath}"
                    sentBody = Buffer().also { request.body?.writeTo(it) }.readUtf8()
                    Response.Builder()
                        .request(request)
                        .protocol(Protocol.HTTP_1_1)
                        .code(status)
                        .message("x")
                        .body(reply.toResponseBody("application/json".toMediaType()))
                        .build()
                }.build()
            )
            .addConverterFactory(NetworkClientFactory.json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(VittaApi::class.java)
    )

    private val workoutReply =
        """{"ok":true,"data":{"workout":{"id":"w","coach_id":"c","title":"A"}}}"""

    private fun sent() = NetworkClientFactory.json.parseToJsonElement(sentBody) as JsonObject

    private val item = WorkoutExerciseDto(
        id = "i", workoutId = "w", exerciseId = "e", targetSets = 3, targetReps = 10,
        restSeconds = 90, notes = "Devagar",
        exercise = ExerciseSummaryDto("e", "Agachamento", "Quadríceps")
    )

    @Test
    fun `PATCH manda null explícito e não muda dono, ordem nem situação`() = runTest {
        reply = workoutReply
        repository.updateWorkout("w", "A", null, null, listOf(WorkoutExerciseInputDto("e", 3, 10))).getOrThrow()

        assertEquals("PATCH /api/v1/workouts/w", sentCall)
        assertEquals(setOf("title", "coach_note", "estimated_minutes", "exercises"), sent().keys)
        assertEquals(JsonNull, sent()["coach_note"])
        assertEquals(JsonNull, sent()["estimated_minutes"])
        assertEquals(
            setOf("exercise_id", "target_sets", "target_reps"),
            sent()["exercises"]!!.jsonArray[0].jsonObject.keys
        )
    }

    @Test
    fun `PUT omite os campos vazios e preserva o nome`() = runTest {
        reply = """{"ok":true,"data":{"exercise":{"id":"i","workout_id":"w","exercise_id":"e","target_sets":5,"target_reps":5}}}"""
        val saved = repository.updateExercise(item, UpdateExerciseRequest(5, 5)).getOrThrow()

        assertEquals("PUT /api/v1/workouts/w/exercises/i", sentCall)
        assertEquals(setOf("target_sets", "target_reps"), sent().keys)
        assertEquals("Agachamento", saved.exercise?.name)
        assertEquals(5, saved.targetSets)
    }

    @Test
    fun `404 do PUT é distinguível dos outros erros`() = runTest {
        reply = """{"ok":false,"error":{"code":"X","message":"Mudou."}}"""
        status = 404
        val gone = repository.updateExercise(item, UpdateExerciseRequest(5, 5)).exceptionOrNull()
        assertEquals(404, (gone as VittaApiException).status)
        assertEquals("Mudou.", gone.message)

        status = 500
        val broken = repository.updateExercise(item, UpdateExerciseRequest(5, 5)).exceptionOrNull()
        assertEquals(500, (broken as VittaApiException).status)
    }

    @Test
    fun `cópia para a biblioteca leva descanso e instruções, sem aluno`() = runTest {
        reply = workoutReply
        repository.saveToLibrary(
            WorkoutDto(id = "w", coachId = "c", studentId = "s", title = "A", coachNote = "Oi", exercises = listOf(item))
        ).getOrThrow()

        assertEquals("POST /api/v1/workouts", sentCall)
        assertFalse("student_id" in sent().keys)
        val copy = sent()["exercises"]!!.jsonArray[0].jsonObject
        assertEquals("90", copy["rest_seconds"].toString())
        assertEquals("\"Devagar\"", copy["notes"].toString())
    }
}
