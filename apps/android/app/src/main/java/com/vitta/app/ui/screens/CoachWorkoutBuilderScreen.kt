package com.vitta.app.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.vitta.app.data.remote.WorkoutExerciseInputDto
import com.vitta.app.data.repository.CoachRepository
import com.vitta.app.ui.theme.VittaColors
import com.vitta.app.util.BuilderExerciseDraft
import com.vitta.app.util.CoachRosterFormatter
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoachWorkoutBuilderScreen(
    coachRepository: CoachRepository,
    initialStudentId: String? = null,
    onBack: () -> Unit,
    onSaved: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val colorScheme = MaterialTheme.colorScheme

    var students by remember { mutableStateOf<List<StudentRosterDto>>(emptyList()) }
    var selectedStudentId by remember { mutableStateOf(initialStudentId) }
    var title by remember { mutableStateOf("") }
    var estimatedMinutesText by remember { mutableStateOf("50") }
    var coachNote by remember { mutableStateOf("") }
    var draftExercises by remember { mutableStateOf<List<BuilderExerciseDraft>>(emptyList()) }

    var showExercisePicker by remember { mutableStateOf(false) }
    var catalogExercises by remember { mutableStateOf<List<ExerciseDto>>(emptyList()) }
    var searchQuery by remember { mutableStateOf("") }
    var isLoadingCatalog by remember { mutableStateOf(false) }

    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        coachRepository.getStudents("active")
            .onSuccess { list -> students = list }
    }

    fun loadExercises(query: String) {
        isLoadingCatalog = true
        scope.launch {
            coachRepository.getExercises(query)
                .onSuccess { catalogExercises = it }
                .onFailure { errorMessage = it.message ?: "Erro ao carregar exercícios." }
            isLoadingCatalog = false
        }
    }

    val selectedStudent = students.find { it.studentId == selectedStudentId }
    val selectedName = selectedStudent?.profile?.fullName?.trim()?.substringBefore(" ")
    val headerTitle = if (selectedName != null) {
        title.ifBlank { "Montar treino" }
    } else {
        "Novo treino"
    }
    val ctaLabel = if (selectedName != null) {
        "Enviar para $selectedName"
    } else {
        "Salvar template"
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
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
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

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RecipientChip(
                            label = "Template",
                            selected = selectedStudentId == null,
                            onClick = { selectedStudentId = null }
                        )
                        students.forEach { student ->
                            RecipientChip(
                                label = student.profile.fullName.trim().substringBefore(" "),
                                selected = selectedStudentId == student.studentId,
                                onClick = { selectedStudentId = student.studentId }
                            )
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
                        value = title,
                        onValueChange = {
                            title = it
                            errorMessage = null
                        },
                        placeholder = { Text("Título (ex.: Inferiores A)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = builderFieldColors()
                    )
                    OutlinedTextField(
                        value = estimatedMinutesText,
                        onValueChange = { input ->
                            estimatedMinutesText = input.filter { it.isDigit() }.take(3)
                        },
                        placeholder = { Text("Min") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.width(84.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = builderFieldColors()
                    )
                }
            }

            item {
                Text(
                    text = "Exercícios (${draftExercises.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colorScheme.onBackground,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            itemsIndexed(draftExercises, key = { _, item -> item.draftId }) { index, item ->
                DraftExerciseCard(
                    index = index,
                    total = draftExercises.size,
                    draft = item,
                    onUpdate = { updated ->
                        draftExercises = draftExercises.toMutableList().apply {
                            this[index] = updated
                        }
                    },
                    onMoveUp = {
                        if (index > 0) {
                            draftExercises = draftExercises.toMutableList().apply {
                                val temp = this[index - 1]
                                this[index - 1] = this[index]
                                this[index] = temp
                            }
                        }
                    },
                    onMoveDown = {
                        if (index < draftExercises.lastIndex) {
                            draftExercises = draftExercises.toMutableList().apply {
                                val temp = this[index + 1]
                                this[index + 1] = this[index]
                                this[index] = temp
                            }
                        }
                    },
                    onRemove = {
                        draftExercises = draftExercises.toMutableList().apply {
                            removeAt(index)
                        }
                    }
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
                            loadExercises(searchQuery)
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
                            value = coachNote,
                            onValueChange = { coachNote = it },
                            placeholder = { Text("Ex.: Foco na cadência excêntrica hoje.") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = builderFieldColors()
                        )
                    }
                }
            }

            if (errorMessage != null) {
                item {
                    Text(
                        text = errorMessage.orEmpty(),
                        color = colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            item {
                Button(
                    onClick = {
                        val validationError = CoachRosterFormatter.validateWorkoutDraft(
                            title = title,
                            exercises = draftExercises
                        )
                        if (validationError != null) {
                            errorMessage = validationError
                            return@Button
                        }
                        isSaving = true
                        errorMessage = null
                        val estimatedMinutes = estimatedMinutesText.toIntOrNull()?.takeIf { it in 5..240 }
                        val request = CreateWorkoutRequest(
                            studentId = selectedStudentId,
                            title = title.trim(),
                            coachNote = coachNote.trim().takeIf { it.isNotEmpty() },
                            estimatedMinutes = estimatedMinutes,
                            exercises = draftExercises.map { ex ->
                                WorkoutExerciseInputDto(
                                    exerciseId = ex.exerciseId,
                                    targetSets = ex.targetSets,
                                    targetReps = ex.targetReps,
                                    targetLoadKg = ex.targetLoadKg,
                                    targetRpe = ex.targetRpe
                                )
                            }
                        )
                        scope.launch {
                            coachRepository.createWorkout(request)
                                .onSuccess { onSaved() }
                                .onFailure { errorMessage = it.message ?: "Erro ao enviar treino." }
                            isSaving = false
                        }
                    },
                    enabled = !isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.secondary,
                        contentColor = VittaColors.OnBrandLight
                    )
                ) {
                    if (isSaving) {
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
                    value = searchQuery,
                    onValueChange = { q ->
                        searchQuery = q
                        loadExercises(q)
                    },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    placeholder = { Text("Buscar exercício...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = builderFieldColors()
                )

                if (isLoadingCatalog) {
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
                        items(catalogExercises, key = { it.id }) { exercise ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(1.dp, colorScheme.outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        draftExercises = draftExercises + BuilderExerciseDraft(
                                            exerciseId = exercise.id,
                                            name = exercise.name,
                                            targetSets = 3,
                                            targetReps = 10,
                                            targetLoadKg = null,
                                            targetRpe = 8
                                        )
                                        errorMessage = null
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
    onUpdate: (BuilderExerciseDraft) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    var setsText by remember(draft.draftId) { mutableStateOf(draft.targetSets.toString()) }
    var repsText by remember(draft.draftId) { mutableStateOf(draft.targetReps.toString()) }
    var loadText by remember(draft.draftId) {
        mutableStateOf(
            draft.targetLoadKg?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: ""
        )
    }
    var rpeText by remember(draft.draftId) { mutableStateOf(draft.targetRpe?.toString() ?: "") }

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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = setsText,
                    onValueChange = { raw ->
                        setsText = raw.filter { it.isDigit() }.take(2)
                        onUpdate(draft.copy(targetSets = setsText.toIntOrNull() ?: 0))
                    },
                    label = { Text("Séries") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = builderFieldColors()
                )
                OutlinedTextField(
                    value = repsText,
                    onValueChange = { raw ->
                        repsText = raw.filter { it.isDigit() }.take(3)
                        onUpdate(draft.copy(targetReps = repsText.toIntOrNull() ?: 0))
                    },
                    label = { Text("Reps") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = builderFieldColors()
                )
                OutlinedTextField(
                    value = loadText,
                    onValueChange = { raw ->
                        val clean = raw.replace(',', '.').filter { it.isDigit() || it == '.' }.take(6)
                        loadText = clean
                        onUpdate(draft.copy(targetLoadKg = clean.toDoubleOrNull()))
                    },
                    label = { Text("kg") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = builderFieldColors()
                )
                OutlinedTextField(
                    value = rpeText,
                    onValueChange = { raw ->
                        rpeText = raw.filter { it.isDigit() }.take(2)
                        onUpdate(draft.copy(targetRpe = rpeText.toIntOrNull()))
                    },
                    label = { Text("PSE") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = builderFieldColors()
                )
            }
        }
    }
}

@Composable
private fun builderFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
    focusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
    focusedLabelColor = MaterialTheme.colorScheme.onSurface,
    cursorColor = MaterialTheme.colorScheme.secondary
)
