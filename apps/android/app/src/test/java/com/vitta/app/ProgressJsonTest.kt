package com.vitta.app

import com.vitta.app.data.remote.NetworkClientFactory
import com.vitta.app.data.remote.ProgressData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressJsonTest {
    private fun decode(json: String) = NetworkClientFactory.json.decodeFromString<ProgressData>(json)

    private val student = """"student":{"id":"u","full_name":"Marina"},"consistency":{}"""

    @Test
    fun leRespostaCompleta() {
        val point = """{"session_id":"s","date_label":"07.12","started_at":"2026-12-07T10:00:00+00:00",
            "max_load_kg":81.25,"avg_rpe":8,"pain_flag":true,
            "sets":[{"set_number":1,"load_kg":81.25,"reps":8,"rpe":null,"notes":"ok"}]}"""
        val exercise = """{"exercise_id":"e","name":"Supino","series":[$point]}"""
        val data = decode(
            """{$student,"exercises":[$exercise],
            "summary":{"sessions_count":1,"avg_rpe":6.9,"progress_pct":null},
            "workouts":[{"key":"a","title":"A","last_session_at":"2026-12-07T10:00:00+00:00",
            "sessions_count":1,"avg_rpe":6.9,"progress_pct":-3,"exercises":[$exercise]}]}"""
        )
        assertEquals(6.9, data.summary.avgRpe!!, 0.0)
        assertNull(data.summary.progressPct)
        val read = data.workouts.single().exercises.single().series.single()
        assertTrue(read.painFlag)
        assertEquals(81.25, read.sets.single().loadKg, 0.0)
        assertEquals("ok", read.sets.single().notes)
    }

    @Test
    fun leRespostaSemSummaryWorkoutsESets() {
        val data = decode(
            """{$student,"exercises":[{"exercise_id":"e","name":"Supino","series":[
            {"session_id":"s","date_label":"07.12","started_at":"2026-12-07T10:00:00Z"}]}]}"""
        )
        assertEquals(0, data.summary.sessionsCount)
        assertTrue(data.workouts.isEmpty())
        assertTrue(data.exercises.single().series.single().sets.isEmpty())
    }
}
