package com.vitta.app.ui.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vitta.app.data.local.WeightUnit
import com.vitta.app.data.remote.StudentRosterDto
import com.vitta.app.data.remote.WorkoutDto
import com.vitta.app.data.remote.WorkoutExerciseDto
import com.vitta.app.data.repository.CoachRepository
import com.vitta.app.data.repository.VittaApiException
import com.vitta.app.util.PrescriptionDraft
import com.vitta.app.util.parsePrescription
import com.vitta.app.util.prescriptionDraft
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

data class BlockNotice(val workoutId: String, val text: String, val isError: Boolean)

data class ExerciseEdit(
    val item: WorkoutExerciseDto,
    val unit: WeightUnit,
    val initial: PrescriptionDraft,
    val draft: PrescriptionDraft = initial,
    val saving: Boolean = false,
    val error: String? = null,
    /** O servidor respondeu 404: o treino mudou desde que foi carregado. */
    val stale: Boolean = false
)

/** Envio em andamento: da biblioteca escolhe-se o aluno; na página do aluno, o treino. */
data class SendState(
    val workoutId: String? = null,
    val studentId: String? = null,
    val pickStudent: Boolean,
    val sending: Boolean = false,
    val error: String? = null
)

/**
 * Treinos do coach: todos na aba Treinos; na página de um aluno ([studentId]), os dele e a biblioteca.
 * ViewModel para os dados ficarem na tela ao voltar do montador e um envio sobreviver à rotação.
 */
class CoachWorkoutsViewModel(
    private val repository: CoachRepository,
    val studentId: String? = null
) : ViewModel() {
    var workouts by mutableStateOf<List<WorkoutDto>?>(null)
        private set
    var students by mutableStateOf<List<StudentRosterDto>>(emptyList())
        private set
    var loadError by mutableStateOf<String?>(null)
        private set
    var busy by mutableStateOf(emptySet<String>())
        private set
    var notice by mutableStateOf<BlockNotice?>(null)
        private set

    /** Treino que a lista deve abrir e mostrar. */
    var focusId by mutableStateOf<String?>(null)
    var deleting by mutableStateOf<WorkoutDto?>(null)
    var edit by mutableStateOf<ExerciseEdit?>(null)
    var send by mutableStateOf<SendState?>(null)

    private var loadJob: Job? = null

    fun load() {
        loadJob?.cancel()
        loadError = null
        loadJob = viewModelScope.launch {
            // Os dois juntos: sem a turma, todo aluno pareceria arquivado.
            runCatching {
                coroutineScope {
                    val roster = async { repository.getStudents("active").getOrThrow() }
                    val own = async { repository.getWorkouts(studentId = studentId).getOrThrow() }
                    val library = studentId?.let { async { repository.getWorkouts(templates = true).getOrThrow() } }
                    roster.await() to own.await() + library?.await().orEmpty()
                }
            }.onSuccess { (roster, all) ->
                students = roster
                workouts = all
            }.onFailure {
                if (it is kotlinx.coroutines.CancellationException) throw it
                loadError = it.message ?: "Não foi possível carregar os treinos."
            }
        }
    }

    private fun change(transform: (List<WorkoutDto>) -> List<WorkoutDto>) {
        workouts = workouts?.let(transform)
        // Uma carga em voo traria o estado anterior à mudança.
        if (loadJob?.isActive == true) load()
    }

    private fun replace(workout: WorkoutDto) = change { list ->
        list.map { if (it.id == workout.id) workout.copy(student = workout.student ?: it.student) else it }
    }

    private fun blockAction(workoutId: String, action: suspend () -> Unit) {
        if (workoutId in busy) return // toque duplo não cria duas cópias
        busy = busy + workoutId
        notice = null
        viewModelScope.launch {
            action()
            busy = busy - workoutId
        }
    }

    fun delete(workout: WorkoutDto) = blockAction(workout.id) {
        repository.deleteWorkout(workout.id)
            .onSuccess { change { list -> list.filterNot { it.id == workout.id } } }
            .onFailure {
                // 404: já não existe no servidor; a lista se atualiza.
                if ((it as? VittaApiException)?.status == 404) load()
                else notice = BlockNotice(workout.id, it.message ?: "Não foi possível excluir o treino.", true)
            }
    }

    fun saveToLibrary(workout: WorkoutDto) = blockAction(workout.id) {
        repository.saveToLibrary(workout)
            .onSuccess { copy ->
                change { listOf(copy) + it }
                notice = BlockNotice(workout.id, "\"${workout.title}\" foi salvo na biblioteca.", false)
            }
            .onFailure { notice = BlockNotice(workout.id, it.message ?: "Não foi possível salvar na biblioteca.", true) }
    }

    fun startEdit(item: WorkoutExerciseDto, unit: WeightUnit) {
        edit = ExerciseEdit(item, unit, prescriptionDraft(item, unit))
    }

    fun saveExercise() {
        val current = edit?.takeIf { !it.saving } ?: return
        val request = parsePrescription(current.draft, current.unit, current.item.targetLoadKg).getOrElse {
            edit = current.copy(error = it.message)
            return
        }
        edit = current.copy(saving = true, error = null)
        viewModelScope.launch {
            repository.updateExercise(current.item, request)
                .onSuccess { saved ->
                    change { list ->
                        list.map { workout ->
                            workout.copy(exercises = workout.exercises.map { if (it.id == saved.id) saved else it })
                        }
                    }
                    edit = null
                }
                .onFailure {
                    edit = current.copy(
                        saving = false,
                        error = it.message ?: "Não foi possível salvar o exercício.",
                        stale = (it as? VittaApiException)?.status == 404
                    )
                }
        }
    }

    fun reloadStale() {
        val current = edit?.takeIf { !it.saving } ?: return
        edit = current.copy(saving = true)
        viewModelScope.launch {
            repository.getWorkout(current.item.workoutId)
                .onSuccess {
                    replace(it)
                    edit = null
                }
                .onFailure { edit = current.copy(saving = false, error = it.message) }
        }
    }

    fun confirmSend() {
        val current = send?.takeIf { !it.sending } ?: return
        val workoutId = current.workoutId ?: return
        val target = current.studentId ?: return
        send = current.copy(sending = true, error = null)
        viewModelScope.launch {
            repository.sendWorkout(workoutId, target)
                .onSuccess { copy ->
                    val name = students.find { it.studentId == target }?.profile?.fullName ?: "o aluno"
                    change { listOf(copy) + it }
                    notice = BlockNotice(copy.id, "Enviado para $name. O aluno já vê o treino; ajuste os detalhes abaixo.", false)
                    focusId = copy.id
                    send = null
                }
                .onFailure { send = current.copy(error = it.message ?: "Não foi possível enviar o treino.") }
        }
    }
}
