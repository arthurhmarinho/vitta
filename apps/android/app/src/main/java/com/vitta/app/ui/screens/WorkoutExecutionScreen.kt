package com.vitta.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vitta.app.data.local.CachedWorkoutExerciseEntity
import com.vitta.app.data.repository.WorkoutRepository
import com.vitta.app.data.sync.SessionSyncWorker
import com.vitta.app.ui.theme.VittaColors
import com.vitta.app.util.RpeScale
import com.vitta.app.util.VittaFormatters
import kotlinx.coroutines.launch

@Composable
fun WorkoutExecutionScreen(
    repository: WorkoutRepository,
    sessionId: String,
    onBack: () -> Unit,
    onCompleted: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var workoutTitle by remember { mutableStateOf("Treino") }
    var exercises by remember { mutableStateOf<List<CachedWorkoutExerciseEntity>>(emptyList()) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var isLoaded by remember { mutableStateOf(false) }

    val savedSets by repository.observeSetsForSession(sessionId).collectAsState(initial = emptyList())

    var loadKg by remember { mutableDoubleStateOf(20.0) }
    var reps by remember { mutableIntStateOf(10) }
    var selectedRpe by remember { mutableIntStateOf(7) }
    var setNote by remember { mutableStateOf("") }
    var showNoteField by remember { mutableStateOf(false) }
    var painFlag by remember { mutableStateOf(false) }
    var painNote by remember { mutableStateOf("") }
    var finishError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(sessionId) {
        val summary = repository.getSessionSummary(sessionId)
        if (summary != null) {
            workoutTitle = summary.session.title
            exercises = summary.workoutExercises
        }
        isLoaded = true
    }

    val currentExercise = exercises.getOrNull(currentIndex)
    val setsForCurrent = remember(savedSets, currentExercise?.exerciseId) {
        if (currentExercise == null) emptyList()
        else savedSets.filter { it.exerciseId == currentExercise.exerciseId }
    }
    val nextSetNumber = setsForCurrent.size + 1

    LaunchedEffect(currentExercise?.id) {
        val ex = currentExercise ?: return@LaunchedEffect
        val lastSet = setsForCurrent.lastOrNull()
        loadKg = lastSet?.loadKg ?: ex.targetLoadKg ?: 20.0
        reps = lastSet?.reps ?: ex.targetReps
        selectedRpe = lastSet?.rpe ?: ex.targetRpe ?: 7
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VittaColors.Paper)
            .systemBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        // Topo
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Voltar",
                    tint = VittaColors.Ink
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = workoutTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = VittaColors.Ink
                )
                if (currentExercise != null) {
                    Text(
                        text = "exercício ${currentIndex + 1} de ${exercises.size} · série $nextSetNumber de ${currentExercise.targetSets}",
                        style = MaterialTheme.typography.labelMedium,
                        color = VittaColors.MutedText
                    )
                }
            }
            Spacer(modifier = Modifier.size(48.dp))
        }

        if (!isLoaded) {
            Spacer(modifier = Modifier.height(32.dp))
            Text("Carregando treino...", color = VittaColors.MutedText)
            return@Column
        }

        if (currentExercise == null) {
            Spacer(modifier = Modifier.height(32.dp))
            Text(
                text = "Nenhum exercício encontrado neste treino.",
                style = MaterialTheme.typography.titleMedium,
                color = VittaColors.Ink
            )
            return@Column
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Nome do exercício + navegação anterior/próximo
        Text(
            text = currentExercise.exerciseName,
            style = MaterialTheme.typography.headlineMedium,
            color = VittaColors.Ink
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Banner Lima Volt com meta do coach
        val loadMeta = currentExercise.targetLoadKg?.let {
            " · ${VittaFormatters.formatLoadWithUnit(it)}"
        }.orEmpty()
        val rpeMeta = currentExercise.targetRpe?.let { " · PSE $it" }.orEmpty()
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = VittaColors.Volt
        ) {
            Text(
                text = "Meta do coach: ${currentExercise.targetSets}×${currentExercise.targetReps}$loadMeta$rpeMeta",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = VittaColors.Ink,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Controles táteis lado a lado: carga (kg) e repetições
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StepperCard(
                label = "carga (kg)",
                value = VittaFormatters.formatLoadKg(loadKg),
                onDecrement = { loadKg = (loadKg - 2.5).coerceAtLeast(0.0) },
                onIncrement = { loadKg += 2.5 },
                modifier = Modifier.weight(1f)
            )
            StepperCard(
                label = "repetições",
                value = reps.toString(),
                onDecrement = { reps = (reps - 1).coerceAtLeast(0) },
                onIncrement = { reps += 1 },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Grade 2x5 de PSE (1-10)
        Text(
            text = "PSE (esforço percebido)",
            style = MaterialTheme.typography.labelMedium,
            color = VittaColors.MutedText
        )
        Spacer(modifier = Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1..5, 6..10).forEach { range ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    range.forEach { value ->
                        val isSelected = selectedRpe == value
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) VittaColors.Orange else VittaColors.SurfaceCard
                                )
                                .clickable { selectedRpe = value }
                        ) {
                            Text(
                                text = value.toString(),
                                color = if (isSelected) VittaColors.Paper else VittaColors.Ink,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = RpeScale.labelFor(selectedRpe),
            style = MaterialTheme.typography.labelMedium,
            color = VittaColors.Ink
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Chips opcionais: nota e dor/incômodo
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = showNoteField,
                onClick = { showNoteField = !showNoteField },
                label = { Text("Observação") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = VittaColors.Ink,
                    selectedLabelColor = VittaColors.Paper
                )
            )
            FilterChip(
                selected = painFlag,
                onClick = { painFlag = !painFlag },
                label = { Text("Reportar dor") },
                leadingIcon = if (painFlag) {
                    {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                } else null,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = VittaColors.Orange,
                    selectedLabelColor = VittaColors.Paper,
                    selectedLeadingIconColor = VittaColors.Paper
                )
            )
        }

        if (showNoteField) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = setNote,
                onValueChange = { setNote = it.take(300) },
                label = { Text("Nota da série (opcional)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = VittaColors.Ink,
                    unfocusedBorderColor = VittaColors.MonoMuted
                )
            )
        }

        if (painFlag) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = painNote,
                onValueChange = { painNote = it.take(300) },
                label = { Text("Onde incomodou? (ex.: joelho direito)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = VittaColors.Orange,
                    unfocusedBorderColor = VittaColors.Orange.copy(alpha = 0.5f)
                )
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Botão principal: Salvar série N
        Button(
            onClick = {
                finishError = null
                scope.launch {
                    repository.saveSet(
                        sessionId = sessionId,
                        exerciseId = currentExercise.exerciseId,
                        setNumber = nextSetNumber,
                        loadKg = loadKg,
                        reps = reps,
                        rpe = selectedRpe,
                        notes = setNote
                    )
                    setNote = ""
                    showNoteField = false
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = VittaColors.Orange,
                contentColor = VittaColors.Paper
            )
        ) {
            Text(
                text = "Salvar série $nextSetNumber",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        }

        // Lista de séries salvas neste exercício
        if (setsForCurrent.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = VittaColors.SurfaceCard,
                border = BorderStroke(1.dp, VittaColors.MonoMuted)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    setsForCurrent.forEach { set ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Salva",
                                    tint = VittaColors.Orange,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "série ${set.setNumber}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = VittaColors.Ink
                                )
                            }
                            val rpeText = set.rpe?.let { " · PSE $it" }.orEmpty()
                            Text(
                                text = "${VittaFormatters.formatLoadWithUnit(set.loadKg)} × ${set.reps}$rpeText",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = VittaColors.Ink
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Navegação entre exercícios
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = { if (currentIndex > 0) currentIndex -= 1 },
                enabled = currentIndex > 0,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, VittaColors.MonoMuted)
            ) {
                Text("Anterior", color = VittaColors.Ink)
            }
            OutlinedButton(
                onClick = { if (currentIndex < exercises.lastIndex) currentIndex += 1 },
                enabled = currentIndex < exercises.lastIndex,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, VittaColors.MonoMuted)
            ) {
                Text("Próximo", color = VittaColors.Ink)
            }
        }

        if (finishError != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = finishError.orEmpty(),
                color = VittaColors.Error,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Concluir treino
        Button(
            onClick = {
                if (savedSets.isEmpty()) {
                    finishError = "Registre pelo menos 1 série antes de concluir o treino."
                    return@Button
                }
                scope.launch {
                    val completed = repository.completeSession(
                        sessionId = sessionId,
                        notes = null,
                        painFlag = painFlag,
                        painNote = painNote
                    )
                    if (completed != null) {
                        SessionSyncWorker.enqueue(context)
                        onCompleted(sessionId)
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = VittaColors.Ink,
                contentColor = VittaColors.Paper
            )
        ) {
            Text(
                text = "Concluir treino (${savedSets.size} série${if (savedSets.size == 1) "" else "s"})",
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun StepperCard(
    label: String,
    value: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = VittaColors.SurfaceCard,
        border = BorderStroke(1.dp, VittaColors.MonoMuted)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = VittaColors.MutedText
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 32.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = VittaColors.Ink
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = CircleShape,
                    color = VittaColors.Paper,
                    modifier = Modifier
                        .size(44.dp)
                        .clickable { onDecrement() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Remove, contentDescription = "Diminuir", tint = VittaColors.Ink)
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = VittaColors.Ink,
                    modifier = Modifier
                        .size(44.dp)
                        .clickable { onIncrement() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Add, contentDescription = "Aumentar", tint = VittaColors.Paper)
                    }
                }
            }
        }
    }
}
