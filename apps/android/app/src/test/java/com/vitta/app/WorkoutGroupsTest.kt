package com.vitta.app

import com.vitta.app.data.remote.ExerciseSummaryDto
import com.vitta.app.data.remote.ProfileSummaryDto
import com.vitta.app.data.remote.StudentProfileDto
import com.vitta.app.data.remote.StudentRosterDto
import com.vitta.app.data.remote.WorkoutDto
import com.vitta.app.data.remote.WorkoutExerciseDto
import com.vitta.app.util.filterWorkouts
import com.vitta.app.util.groupByStudent
import com.vitta.app.util.libraryWorkouts
import org.junit.Assert.assertEquals
import org.junit.Test

class WorkoutGroupsTest {
    private fun workout(
        id: String,
        student: Triple<String, String, String>? = null,
        title: String = id,
        exercise: String? = null,
        sort: Int = 0,
        created: String = "2026-01-01"
    ) = WorkoutDto(
        id = id,
        coachId = "c",
        title = title,
        studentId = student?.first,
        student = student?.let { ProfileSummaryDto(it.first, it.second, it.third) },
        sortOrder = sort,
        createdAt = created,
        exercises = listOfNotNull(
            exercise?.let {
                WorkoutExerciseDto(
                    id = "i", workoutId = id, exerciseId = "e", targetSets = 1, targetReps = 1,
                    exercise = ExerciseSummaryDto("e", it, "Perna")
                )
            }
        )
    )

    private fun student(id: String, name: String) =
        StudentRosterDto(linkId = "l$id", studentId = id, profile = StudentProfileDto(id, name))

    private fun ids(list: List<WorkoutDto>) = list.map { it.id }

    @Test
    fun `ignora acento e caixa em título, aluno, handle e exercício`() {
        val list = listOf(
            workout("a", title = "Inferiores Á"),
            workout("b", student = Triple("s1", "Márcia", "mar_cia")),
            workout("c", exercise = "Elevação pélvica")
        )
        assertEquals(listOf("a"), ids(filterWorkouts(list, "inferiores a")))
        assertEquals(listOf("b"), ids(filterWorkouts(list, "marcia")))
        assertEquals(listOf("b"), ids(filterWorkouts(list, "@MAR_")))
        assertEquals(listOf("c"), ids(filterWorkouts(list, "elevacao")))
        assertEquals(list, filterWorkouts(list, "  "))
    }

    @Test
    fun `ordena grupos e treinos, e separa quem não está na turma`() {
        val bruno = Triple("s2", "Bruno", "")
        val sent = groupByStudent(
            listOf(
                workout("lib"),
                workout("b2", student = bruno, sort = 1),
                workout("b1", student = bruno, created = "2026-02-01"),
                workout("b0", student = bruno, created = "2026-01-01"),
                workout("al", student = Triple("s1", "Álvaro", "")),
                workout("old", student = Triple("s9", "Saiu", ""))
            ),
            listOf(student("s2", "Bruno"), student("s1", "Álvaro"), student("s3", "Sem treino"))
        )
        assertEquals(listOf("s1", "s2"), sent.groups.map { it.student.studentId })
        assertEquals(listOf("b0", "b1", "b2"), ids(sent.groups[1].workouts))
        assertEquals(listOf("old"), ids(sent.archived))
    }

    @Test
    fun `biblioteca em ordem alfabética pt-BR`() {
        val list = listOf(workout("Costas"), workout("Ábdomen"), workout("x", student = Triple("s", "S", "")))
        assertEquals(listOf("Ábdomen", "Costas"), ids(libraryWorkouts(list)))
    }
}
