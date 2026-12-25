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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vitta.app.data.local.CachedWorkoutExerciseEntity
import com.vitta.app.data.local.WeightUnit
import com.vitta.app.data.repository.WorkoutRepository
import com.vitta.app.data.sync.SessionSyncWorker
import com.vitta.app.ui.components.CoachInstructions
import com.vitta.app.ui.components.DiscardWorkoutButton
import com.vitta.app.util.RpeScale
import com.vitta.app.util.SetLimits
import com.vitta.app.util.VittaFormatters
import kotlinx.coroutines.launch

@Composable
fun WorkoutExecutionScreen(
    repository: WorkoutRepository,
    sessionId: String,
    weightUnit: WeightUnit,
    onBack: () -> Unit,
    onCompleted: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colorScheme = MaterialTheme.colorScheme

    var workoutTitle by remember { mutableStateOf("Treino") }
    var exercises by remember { mutableStateOf<List<CachedWorkoutExerciseEntity>>(emptyList()) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var isLoaded by remember { mutableStateOf(false) }

    val savedSets by repository.observeSetsForSession(sessionId).collectAsState(initial = emptyList())

    // Os dois: o texto é o que aparece; salva-se sempre loadKg, sem reler o texto
    // (em lb, 20 kg aparece como 44,1 e voltaria 20,003).
    var loadField by remember { mutableStateOf(TextFieldValue("")) }
    var loadKg by remember { mutableStateOf<Double?>(null) }
    var loadFocused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    var reps by remember { mutableIntStateOf(10) }
    var selectedRpe by remember { mutableIntStateOf(7) }
    var setNote by remember { mutableStateOf("") }
    var showNoteField by remember { mutableStateOf(false) }
    var painFlag by remember { mutableStateOf(false) }
    var painNote by remember { mutableStateOf("") }
    var finishError by remember { mutableStateOf<String?>(null) }

    val loadStepKg = if (weightUnit == WeightUnit.LB) VittaFormatters.convertToKg(5.0, WeightUnit.LB) else 2.5

    fun setLoad(kg: Double) {
        val bounded = kg.coerceIn(0.0, SetLimits.MAX_LOAD_KG)
        loadKg = bounded
        loadField = TextFieldValue(VittaFormatters.formatLoadValue(bounded, weightUnit))
    }

    // Depois do toque posicionar o cursor, para a seleção não se perder.
    LaunchedEffect(loadFocused) {
        if (loadFocused) loadField = loadField.copy(selection = TextRange(0, loadField.text.length))
    }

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

    val finish: () -> Unit = {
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
    }

    LaunchedEffect(currentExercise?.id) {
        val ex = currentExercise ?: return@LaunchedEffect
        val lastSet = setsForCurrent.lastOrNull()
        setLoad(lastSet?.loadKg ?: ex.targetLoadKg ?: 20.0)
        reps = lastSet?.reps ?: ex.targetReps
        selectedRpe = lastSet?.rpe ?: ex.targetRpe ?: 7
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .systemBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Voltar",
                    tint = colorScheme.onBackground
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = workoutTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colorScheme.onBackground
                )
                if (currentExercise != null) {
                    Text(
                        text = "exercício ${currentIndex + 1} de ${exercises.size} · série $nextSetNumber de ${currentExercise.targetSets}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.size(48.dp))
        }

        if (!isLoaded) {
            Spacer(modifier = Modifier.height(32.dp))
            Text("Carregando treino...", color = colorScheme.onSurfaceVariant)
            return@Column
        }

        if (currentExercise == null) {
            Spacer(modifier = Modifier.height(32.dp))
            Text(
                text = "Nenhum exercício encontrado neste treino.",
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(16.dp))
            if (savedSets.isNotEmpty()) {
                Button(
                    onClick = finish,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Concluir com as séries registradas")
                }
            }
            DiscardWorkoutButton(onDiscard = {
                scope.launch {
                    repository.discardSession(sessionId)
                    onBack()
                }
            })
            return@Column
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = currentExercise.exerciseName,
            style = MaterialTheme.typography.headlineMedium,
            color = colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(10.dp))

        val loadMeta = currentExercise.targetLoadKg?.let {
            " · ${VittaFormatters.formatLoadWithUnit(it, weightUnit)}"
        }.orEmpty()
        val rpeMeta = currentExercise.targetRpe?.let { " · PSE $it" }.orEmpty()
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = colorScheme.primary.copy(alpha = 0.09f),
            border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.25f))
        ) {
            Text(
                text = "Meta do coach: ${currentExercise.targetSets}×${currentExercise.targetReps}$loadMeta$rpeMeta",
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }

        currentExercise.notes?.takeIf { it.isNotBlank() }?.let { notes ->
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = colorScheme.primary.copy(alpha = 0.09f),
                border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.25f))
            ) {
                CoachInstructions(notes, Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StepperCard(
                label = "carga (${weightUnit.label})",
                decrementDescription = "Diminuir carga",
                incrementDescription = "Aumentar carga",
                onDecrement = { setLoad((loadKg ?: 0.0) - loadStepKg) },
                onIncrement = { setLoad((loadKg ?: 0.0) + loadStepKg) },
                modifier = Modifier.weight(1f)
            ) { valueStyle ->
                BasicTextField(
                    value = loadField,
                    onValueChange = { new ->
                        if (new.text == loadField.text) {
                            loadField = new // só cursor ou seleção: loadKg fica como está
                        } else if (loadTyping.matches(new.text)) {
                            loadField = new
                            loadKg = VittaFormatters.parseLoadInput(new.text, weightUnit)
                        }
                    },
                    textStyle = valueStyle.copy(textAlign = TextAlign.Center),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    cursorBrush = SolidColor(colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { loadFocused = it.isFocused }
                        .drawBehind {
                            drawLine(
                                color = colorScheme.onSurfaceVariant,
                                start = Offset(size.width * 0.2f, size.height),
                                end = Offset(size.width * 0.8f, size.height),
                                strokeWidth = 1.dp.toPx()
                            )
                        }
                        .semantics { contentDescription = "Carga em ${weightUnit.label}" }
                )
            }
            StepperCard(
                label = "repetições",
                decrementDescription = "Diminuir repetições",
                incrementDescription = "Aumentar repetições",
                onDecrement = { reps = (reps - 1).coerceIn(0, SetLimits.MAX_REPS) },
                onIncrement = { reps = (reps + 1).coerceIn(0, SetLimits.MAX_REPS) },
                modifier = Modifier.weight(1f)
            ) { valueStyle ->
                Text(text = reps.toString(), style = valueStyle)
            }
        }

        if (loadKg == null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (loadField.text.none { it.isDigit() }) {
                    "Digite a carga."
                } else {
                    "A carga máxima é ${VittaFormatters.formatLoadWithUnit(SetLimits.MAX_LOAD_KG, weightUnit)}."
                },
                color = colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "PSE (esforço percebido)",
            style = MaterialTheme.typography.labelMedium,
            color = colorScheme.onSurfaceVariant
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
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) colorScheme.primary else colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) colorScheme.primary else colorScheme.outline
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedRpe = value }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = value.toString(),
                                    color = if (isSelected) colorScheme.onPrimary else colorScheme.onSurface,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = RpeScale.labelFor(selectedRpe),
            style = MaterialTheme.typography.labelMedium,
            color = colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = showNoteField,
                onClick = { showNoteField = !showNoteField },
                label = { Text("Observação") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colorScheme.onSurface,
                    selectedLabelColor = colorScheme.surface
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
                    selectedContainerColor = colorScheme.primary,
                    selectedLabelColor = colorScheme.onPrimary,
                    selectedLeadingIconColor = colorScheme.onPrimary
                )
            )
        }

        if (showNoteField) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = setNote,
                onValueChange = { setNote = it.take(300) },
                placeholder = { Text("Nota da série (opcional)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    unfocusedContainerColor = colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    focusedBorderColor = colorScheme.onSurface.copy(alpha = 0.45f),
                    unfocusedBorderColor = colorScheme.outline
                )
            )
        }

        if (painFlag) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = painNote,
                onValueChange = { painNote = it.take(300) },
                placeholder = { Text("Onde incomodou? (ex.: joelho direito)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colorScheme.primary.copy(alpha = 0.06f),
                    unfocusedContainerColor = colorScheme.primary.copy(alpha = 0.04f),
                    focusedBorderColor = colorScheme.primary,
                    unfocusedBorderColor = colorScheme.primary.copy(alpha = 0.4f)
                )
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                val kg = loadKg ?: return@Button
                focusManager.clearFocus() // fecha o teclado
                finishError = null
                scope.launch {
                    repository.saveSet(
                        sessionId = sessionId,
                        exerciseId = currentExercise.exerciseId,
                        setNumber = nextSetNumber,
                        loadKg = kg,
                        reps = reps,
                        rpe = selectedRpe,
                        notes = setNote
                    )
                    setNote = ""
                    showNoteField = false
                }
            },
            enabled = loadKg != null,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colorScheme.primary,
                contentColor = colorScheme.onPrimary
            )
        ) {
            Text(
                text = "Salvar série $nextSetNumber",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
            )
        }

        if (setsForCurrent.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = colorScheme.surface,
                border = BorderStroke(1.dp, colorScheme.outline)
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
                                    tint = colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "série ${set.setNumber}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colorScheme.onSurface
                                )
                            }
                            val rpeText = set.rpe?.let { " · PSE $it" }.orEmpty()
                            Text(
                                text = "${VittaFormatters.formatLoadWithUnit(set.loadKg, weightUnit)} × ${set.reps}$rpeText",
                                style = MaterialTheme.typography.labelMedium,
                                color = colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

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
                border = BorderStroke(1.dp, colorScheme.outline)
            ) {
                Text("Anterior", color = colorScheme.onSurface)
            }
            OutlinedButton(
                onClick = { if (currentIndex < exercises.lastIndex) currentIndex += 1 },
                enabled = currentIndex < exercises.lastIndex,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, colorScheme.outline)
            ) {
                Text("Próximo", color = colorScheme.onSurface)
            }
        }

        if (finishError != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = finishError.orEmpty(),
                color = colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = {
                if (savedSets.isEmpty()) {
                    finishError = "Registre pelo menos 1 série antes de concluir o treino."
                    return@Button
                }
                finish()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colorScheme.onSurface,
                contentColor = colorScheme.surface
            )
        ) {
            Text(
                text = "Concluir treino (${savedSets.size} série${if (savedSets.size == 1) "" else "s"})",
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

/** O que o campo de carga aceita enquanto se digita. */
private val loadTyping = Regex("""^[0-9]{0,4}([.,][0-9]{0,2})?$""")

@Composable
private fun StepperCard(
    label: String,
    decrementDescription: String,
    incrementDescription: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier,
    value: @Composable (TextStyle) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = colorScheme.surface,
        border = BorderStroke(1.dp, colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            value(
                MaterialTheme.typography.displaySmall.copy(
                    fontSize = 30.sp,
                    fontFeatureSettings = "tnum",
                    color = colorScheme.onSurface
                )
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = CircleShape,
                    color = colorScheme.surfaceVariant,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onDecrement() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Remove, contentDescription = decrementDescription, tint = colorScheme.onSurface)
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = colorScheme.onSurface,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onIncrement() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Add, contentDescription = incrementDescription, tint = colorScheme.surface)
                    }
                }
            }
        }
    }
}
