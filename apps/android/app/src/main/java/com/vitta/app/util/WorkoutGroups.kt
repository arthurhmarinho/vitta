package com.vitta.app.util

import com.vitta.app.data.remote.StudentRosterDto
import com.vitta.app.data.remote.WorkoutDto
import java.text.Collator
import java.util.Locale

/** As regras daqui são as de `apps/web/src/lib/workout-groups.ts`: mude nos dois. */
data class StudentGroup(val student: StudentRosterDto, val workouts: List<WorkoutDto>)

data class SentWorkouts(val groups: List<StudentGroup>, val archived: List<WorkoutDto>)

private fun ptBr(): Collator = Collator.getInstance(Locale("pt", "BR"))

/** A ordem que o aluno vê. */
private val studentOrder = compareBy<WorkoutDto>({ it.sortOrder }, { it.createdAt })

fun filterWorkouts(workouts: List<WorkoutDto>, query: String): List<WorkoutDto> {
    val needle = ProgressCalculator.titleKey(query)
    if (needle.isEmpty()) return workouts
    return workouts.filter { workout ->
        val texts = listOf(
            workout.title,
            workout.student?.fullName,
            workout.student?.handle?.takeIf { it.isNotBlank() }?.let { "@$it" }
        ) + workout.exercises.map { it.exercise?.name }
        texts.any { it != null && needle in ProgressCalculator.titleKey(it) }
    }
}

fun libraryWorkouts(workouts: List<WorkoutDto>): List<WorkoutDto> {
    val collator = ptBr()
    return workouts.filter { it.studentId == null }.sortedWith { a, b -> collator.compare(a.title, b.title) }
}

fun studentWorkouts(workouts: List<WorkoutDto>, studentId: String): List<WorkoutDto> =
    workouts.filter { it.studentId == studentId }.sortedWith(studentOrder)

fun groupByStudent(workouts: List<WorkoutDto>, students: List<StudentRosterDto>): SentWorkouts {
    val collator = ptBr()
    val sorted = workouts.filter { it.studentId != null }.sortedWith(studentOrder)
    val byStudent = sorted.groupBy { it.studentId }
    val listed = students.map { it.studentId }.toSet()
    val groups = students
        .sortedWith { a, b -> collator.compare(a.profile.fullName, b.profile.fullName) }
        .mapNotNull { student -> byStudent[student.studentId]?.let { StudentGroup(student, it) } }
    return SentWorkouts(groups, sorted.filter { it.studentId !in listed })
}
