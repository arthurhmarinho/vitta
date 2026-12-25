package com.vitta.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.imePadding
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vitta.app.data.local.WeightUnit
import com.vitta.app.data.remote.WorkoutDto
import com.vitta.app.ui.components.ConfirmDialog
import com.vitta.app.ui.components.PrescriptionFields
import com.vitta.app.ui.components.coachFieldColors
import com.vitta.app.util.prescriptionDraft
import kotlinx.coroutines.Job
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.vitta.app.data.remote.CreateWorkoutRequest
import com.vitta.app.data.remote.ExerciseDto
import com.vitta.app.data.remote.StudentRosterDto
import com.vitta.app.data.repository.CoachRepository
import com.vitta.app.ui.theme.VittaColors
import com.vitta.app.util.BuilderExerciseDraft
import com.vitta.app.util.CoachRosterFormatter
import kotlinx.coroutines.launch

data class BuilderForm(
    val studentId: String?,
    val title: String = "",
    val minutes: String = "50",
    val note: String = "",
    val exercises: List<BuilderExerciseDraft> = emptyList()
)

/** Estado do montador: novo treino, ou edição quando há [workoutId]. Sobrevive à rotação. */
class CoachBuilderViewModel(
    private val repository: CoachRepository,
    initialStudentId: String?,
    val workoutId: String?,
    val weightUnit: WeightUnit
) : ViewModel() {
    private var initial = BuilderForm(initialStudentId)
    var form by mutableStateOf(initial)
    val dirty: Boolean get() = form != initial

    var students by mutableStateOf<List<StudentRosterDto>>(emptyList())
        private set
    var recipientName by mutableStateOf<String?>(null)
        private set
    var loaded by mutableStateOf(workoutId == null)
        private set
    var loadError by mutableStateOf<String?>(null)
        private set
    var saving by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
    var saved by mutableStateOf<WorkoutDto?>(null)
        private set

    var catalog by mutableStateOf<List<ExerciseDto>>(emptyList())
        private set
    var query by mutableStateOf("")
        private set
    var loadingCatalog by mutableStateOf(false)
        private set
    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            repository.getStudents("active").onSuccess { students = it }
        }
        load()
    }

    fun load() {
        val id = workoutId ?: return
        loadError = null
        viewModelScope.launch {
            repository.getWorkout(id)
                .onSuccess { workout ->
                    initial = BuilderForm(
                        studentId = workout.studentId,
                        title = workout.title,
                        minutes = workout.estimatedMinutes?.toString().orEmpty(),
                        note = workout.coachNote.orEmpty(),
                        exercises = workout.exercises.map {
                            BuilderExerciseDraft(
                                exerciseId = it.exerciseId,
                                name = it.exercise?.name ?: "Exercício",
                                prescription = prescriptionDraft(it, weightUnit),
                                originalLoadKg = it.targetLoadKg
                            )
                        }
                    )
                    form = initial
                    recipientName = workout.student?.fullName
                    loaded = true
                }
                .onFailure { loadError = it.message ?: "Não foi possível carregar o treino." }
        }
    }

    fun search(text: String) {
        query = text
        loadingCatalog = true
        searchJob?.cancel() // resposta atrasada não substitui a mais nova
        searchJob = viewModelScope.launch {
            repository.getExercises(text)
                .onSuccess { catalog = it }
                .onFailure { error = it.message ?: "Erro ao carregar exercícios." }
            loadingCatalog = false
        }
    }

    fun save() {
        if (saving) return
        val current = form
        val valid = CoachRosterFormatter.validateWorkoutDraft(
            title = current.title,
            exercises = current.exercises,
            coachNote = current.note,
            minutes = current.minutes,
            unit = weightUnit
        ).getOrElse {
            error = it.message
            return
        }
        saving = true
        error = null
        viewModelScope.launch {
            val result = if (workoutId != null) {
                repository.updateWorkout(
                    workoutId, valid.title, valid.coachNote, valid.estimatedMinutes, valid.exercises
                )
            } else {
                repository.createWorkout(
                    CreateWorkoutRequest(
                        studentId = current.studentId,
                        title = valid.title,
                        coachNote = valid.coachNote,
                        estimatedMinutes = valid.estimatedMinutes,
                        exercises = valid.exercises
                    )
                )
            }
            result
                .onSuccess { saved = it }
                .onFailure { error = it.message ?: "Erro ao salvar o treino." }
            saving = false
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoachWorkoutBuilderScreen(
    model: CoachBuilderViewModel,
    onBack: () -> Unit,
    onSaved: (WorkoutDto) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val form = model.form
    val students = model.students
    val editing = model.workoutId != null

    var showExercisePicker by remember { mutableStateOf(false) }
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    val attemptBack = {
        when {
            model.saving -> Unit
            model.dirty -> confirmDiscard = true
            else -> onBack()
        }
    }
    BackHandler(enabled = model.dirty || model.saving) { attemptBack() }
    LaunchedEffect(model.saved) { model.saved?.let(onSaved) }

    val selectedName = (students.find { it.studentId == form.studentId }?.profile?.fullName ?: model.recipientName)
        ?.trim()?.substringBefore(" ")
    // Pelo destinatário, não pelo nome: sem a turma carregada o botão não pode dizer "biblioteca".
    val forStudent = form.studentId != null
    val headerTitle = when {
        editing -> "Editar treino"
        forStudent -> form.title.ifBlank { "Montar treino" }
        else -> "Novo treino"
    }
    val ctaLabel = when {
        editing -> "Salvar alterações"
        forStudent -> "Enviar para ${selectedName ?: "o aluno"}"
        else -> "Salvar na biblioteca"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = attemptBack, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Voltar",
                    tint = colorScheme.onBackground
                )
            }
            Column {
                Text(
                    text = headerTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = colorScheme.onBackground
                )
                if (selectedName != null) {
                    Text(
                        text = "para $selectedName",
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.secondary
                    )
                }
            }
        }

        if (!model.loaded) {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                val error = model.loadError
                if (error != null) {
                    LoadFailure(error, model::load)
                } else {
                    CircularProgressIndicator(color = colorScheme.secondary)
                }
            }
            return@Column
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Destinatário",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = colorScheme.onSurfaceVariant
                    )
                    if (editing) {
                        // Editar não muda o dono do treino.
                        Text(
                            text = if (form.studentId == null) "Biblioteca" else selectedName ?: "Aluno",
                            style = MaterialTheme.typography.titleMedium,
                            color = colorScheme.onSurface
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RecipientChip(
                                label = "Biblioteca",
                                selected = form.studentId == null,
                                onClick = { model.form = form.copy(studentId = null) }
                            )
                            students.forEach { student ->
                                RecipientChip(
                                    label = student.profile.fullName.trim().substringBefore(" "),
                                    selected = form.studentId == student.studentId,
                                    onClick = { model.form = form.copy(studentId = student.studentId) }
                                )
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = form.title,
                        onValueChange = {
                            model.form = form.copy(title = it)
                            model.error = null
                        },
                        placeholder = { Text("Título (ex.: Inferiores A)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = coachFieldColors()
                    )
                    OutlinedTextField(
                        value = form.minutes,
                        onValueChange = { input ->
                            model.form = form.copy(minutes = input.filter { it.isDigit() }.take(3))
                            model.error = null
                        },
                        placeholder = { Text("Min") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.width(84.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = coachFieldColors()
                    )
                }
            }

            item {
                Text(
                    text = "Exercícios (${form.exercises.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colorScheme.onBackground,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            itemsIndexed(form.exercises, key = { _, item -> item.draftId }) { index, item ->
                fun change(transform: MutableList<BuilderExerciseDraft>.() -> Unit) {
                    model.form = form.copy(exercises = form.exercises.toMutableList().apply(transform))
                    model.error = null
                }
                DraftExerciseCard(
                    index = index,
                    total = form.exercises.size,
                    draft = item,
                    weightUnit = model.weightUnit,
                    onUpdate = { updated -> change { this[index] = updated } },
                    onMoveUp = { if (index > 0) change { add(index - 1, removeAt(index)) } },
                    onMoveDown = { if (index < form.exercises.lastIndex) change { add(index + 1, removeAt(index)) } },
                    onRemove = { change { removeAt(index) } }
                )
            }

            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colorScheme.surface,
                    border = BorderStroke(1.dp, colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            showExercisePicker = true
                            model.search(model.query)
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Adicionar exercício",
                            style = MaterialTheme.typography.titleMedium,
                            color = colorScheme.onSurface
                        )
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colorScheme.secondary.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, colorScheme.secondary.copy(alpha = 0.22f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Recado do coach",
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = form.note,
                            onValueChange = {
                                model.form = form.copy(note = it)
                                model.error = null
                            },
                            placeholder = { Text("Ex.: Foco na cadência excêntrica hoje.") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = coachFieldColors()
                        )
                    }
                }
            }

            model.error?.let { message ->
                item {
                    Text(
                        text = message,
                        color = colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            item {
                Button(
                    onClick = model::save,
                    enabled = !model.saving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.secondary,
                        contentColor = VittaColors.OnBrandLight
                    )
                ) {
                    if (model.saving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = VittaColors.OnBrandLight
                        )
                    } else {
                        Text(ctaLabel, fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showExercisePicker) {
        ModalBottomSheet(
            onDismissRequest = { showExercisePicker = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Biblioteca de exercícios",
                    style = MaterialTheme.typography.titleLarge,
                    color = colorScheme.onSurface
                )
                OutlinedTextField(
                    value = model.query,
                    onValueChange = model::search,
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    placeholder = { Text("Buscar exercício...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = coachFieldColors()
                )

                if (model.loadingCatalog) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = colorScheme.secondary)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(model.catalog, key = { it.id }) { exercise ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(1.dp, colorScheme.outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        model.form = form.copy(
                                            exercises = form.exercises + BuilderExerciseDraft(exercise.id, exercise.name)
                                        )
                                        model.error = null
                                        showExercisePicker = false
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = exercise.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colorScheme.onSurface
                                        )
                                        Text(
                                            text = exercise.muscleGroup +
                                                (exercise.equipment?.let { " · $it" } ?: ""),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Adicionar",
                                        tint = colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmDiscard) {
        ConfirmDialog(
            title = "Descartar as alterações?",
            confirmLabel = "Descartar",
            onConfirm = {
                confirmDiscard = false
                onBack()
            },
            onDismiss = { confirmDiscard = false }
        )
    }
}

@Composable
private fun RecipientChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) colorScheme.secondary else colorScheme.surface,
        border = BorderStroke(1.dp, if (selected) colorScheme.secondary else colorScheme.outline),
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = if (selected) VittaColors.OnBrandLight else colorScheme.onSurface,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            ),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun DraftExerciseCard(
    index: Int,
    total: Int,
    draft: BuilderExerciseDraft,
    weightUnit: WeightUnit,
    onUpdate: (BuilderExerciseDraft) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colorScheme.surface,
        border = BorderStroke(1.dp, colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = draft.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                    color = colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Row {
                    IconButton(onClick = onMoveUp, enabled = index > 0, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Default.ArrowUpward,
                            contentDescription = "Subir",
                            tint = colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onMoveDown, enabled = index < total - 1, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Default.ArrowDownward,
                            contentDescription = "Descer",
                            tint = colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onRemove, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Remover",
                            tint = colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            PrescriptionFields(
                draft = draft.prescription,
                weightUnit = weightUnit,
                onChange = { onUpdate(draft.copy(prescription = it)) }
            )
        }
    }
}
