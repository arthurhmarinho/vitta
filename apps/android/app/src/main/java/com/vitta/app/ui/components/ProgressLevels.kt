package com.vitta.app.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vitta.app.data.local.WeightUnit
import com.vitta.app.data.remote.ProgressExerciseDto
import com.vitta.app.data.remote.ProgressSetDto
import com.vitta.app.data.remote.ProgressSummaryDto
import com.vitta.app.data.remote.ProgressWorkoutDto
import com.vitta.app.ui.theme.VittaColors
import com.vitta.app.util.LoadRpePoint
import com.vitta.app.util.ProgressView
import com.vitta.app.util.VittaFormatters
import com.vitta.app.util.buildWorkoutSessions
import com.vitta.app.util.firstSetChange

/** Onde a pessoa está no progresso. Sobrevive a troca de aba, Perfil e rotação. */
class ProgressNav(
    private val workoutKeyState: MutableState<String?>,
    private val exerciseIdState: MutableState<String?>,
    private val showAllState: MutableState<Boolean>,
    private val toggledState: MutableState<List<String>>,
    val scroll: SaveableStateHolder
) {
    val workoutKey: String? get() = workoutKeyState.value
    val exerciseId: String? get() = exerciseIdState.value
    val showAll: Boolean get() = showAllState.value

    /** Sessões que a pessoa abriu ou fechou, em relação ao padrão. */
    val toggled: List<String> get() = toggledState.value

    fun toggleAll() {
        showAllState.value = !showAll
    }

    fun toggleSession(id: String) {
        toggledState.value = if (id in toggled) toggled - id else toggled + id
    }

    /** Descer de nível começa no topo da lista. */
    fun open(workoutKey: String?, exerciseId: String?) {
        scroll.removeState(scrollKey(workoutKey, exerciseId))
        go(workoutKey, exerciseId)
    }

    /** Voltar pela trilha ou pelo botão mantém a posição salva do nível de destino. */
    fun go(workoutKey: String?, exerciseId: String?) {
        workoutKeyState.value = workoutKey
        exerciseIdState.value = exerciseId
    }

    fun up(view: ProgressView) {
        go((view as? ProgressView.Exercise)?.workout?.key, null)
    }

    fun scrollKey(view: ProgressView): String = when (view) {
        ProgressView.Overview -> scrollKey(null, null)
        is ProgressView.Workout -> scrollKey(view.workout.key, null)
        is ProgressView.Exercise -> scrollKey(view.workout?.key, view.exercise.exerciseId)
    }

    private fun scrollKey(workoutKey: String?, exerciseId: String?) = "$workoutKey|$exerciseId"
}

@Composable
fun rememberProgressNav(): ProgressNav {
    val workoutKey = rememberSaveable { mutableStateOf<String?>(null) }
    val exerciseId = rememberSaveable { mutableStateOf<String?>(null) }
    val showAll = rememberSaveable { mutableStateOf(false) }
    val toggled = rememberSaveable { mutableStateOf(emptyList<String>()) }
    val scroll = rememberSaveableStateHolder()
    return ProgressNav(workoutKey, exerciseId, showAll, toggled, scroll)
}

/** Lista com uma posição de rolagem por nível. Só chame com os dados já carregados. */
@Composable
fun ProgressList(
    nav: ProgressNav,
    view: ProgressView,
    modifier: Modifier = Modifier,
    content: LazyListScope.() -> Unit
) {
    BackHandler(enabled = view != ProgressView.Overview) { nav.up(view) }
    nav.scroll.SaveableStateProvider(nav.scrollKey(view)) {
        LazyColumn(
            state = rememberLazyListState(),
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

/** Resumo e um cartão por treino. */
fun LazyListScope.progressOverview(
    summary: ProgressSummaryDto,
    workouts: List<ProgressWorkoutDto>,
    nav: ProgressNav
) {
    item(key = "resumo") { SummaryCard(summary) }
    if (workouts.isNotEmpty()) {
        item(key = "titulo-treinos") { SectionTitle("Treinos") }
        items(workouts, key = { "treino-${it.key}" }) { workout ->
            WorkoutProgressCard(workout) { nav.open(workout.key, null) }
        }
    }
}

fun LazyListScope.allExercisesSection(
    exercises: List<ProgressExerciseDto>,
    nav: ProgressNav,
    weightUnit: WeightUnit
) {
    if (exercises.isEmpty()) return
    item(key = "titulo-todos") {
        val state = if (nav.showAll) "Aberto" else "Recolhido"
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(onClick = nav::toggleAll)
                .semantics { stateDescription = state },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.weight(1f)) { SectionTitle("Todos os exercícios (${exercises.size})") }
            Text(
                text = if (nav.showAll) "▴" else "▾",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.clearAndSetSemantics {}
            )
        }
    }
    if (nav.showAll) {
        items(exercises, key = { "todos-${it.exerciseId}" }) { exercise ->
            ExerciseRow(exercise, weightUnit, showRpe = false) { nav.open(null, exercise.exerciseId) }
        }
    }
}

/** Trilha e conteúdo dos níveis Treino e Exercício. */
fun LazyListScope.progressDetail(
    view: ProgressView,
    workouts: List<ProgressWorkoutDto>,
    nav: ProgressNav,
    weightUnit: WeightUnit,
    accentColor: Color,
    isDarkTheme: Boolean
) {
    when (view) {
        ProgressView.Overview -> Unit
        is ProgressView.Workout -> workoutLevel(view.workout, nav, weightUnit, accentColor)
        is ProgressView.Exercise -> exerciseLevel(view, workouts, nav, weightUnit, accentColor, isDarkTheme)
    }
}

private fun LazyListScope.workoutLevel(
    workout: ProgressWorkoutDto,
    nav: ProgressNav,
    weightUnit: WeightUnit,
    accentColor: Color
) {
    item(key = "trilha") {
        Trail(listOf("Geral" to { nav.go(null, null) }, workout.title to null), accentColor)
    }
    item(key = "titulo") { LevelTitle(workout.title) }
    item(key = "resumo") {
        SummaryCard(ProgressSummaryDto(workout.sessionsCount, workout.avgRpe, workout.progressPct))
    }
    item(key = "titulo-exercicios") { SectionTitle("Exercícios") }
    items(workout.exercises, key = { "exercicio-${it.exerciseId}" }) { exercise ->
        ExerciseRow(exercise, weightUnit, showRpe = true) { nav.open(workout.key, exercise.exerciseId) }
    }
    item(key = "titulo-sessoes") { SectionTitle("Sessões") }
    val sessions = buildWorkoutSessions(workout)
    items(sessions, key = { "sessao-${it.sessionId}" }) { session ->
        // A mais recente vem aberta.
        val expanded = (session.sessionId == sessions.first().sessionId) != (session.sessionId in nav.toggled)
        val setsCount = session.exercises.sumOf { it.sets.size }
        ProgressCard {
            val state = if (expanded) "Aberta" else "Recolhida"
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { nav.toggleSession(session.sessionId) }
                    .semantics(mergeDescendants = true) { stateDescription = state }
                    .padding(16.dp)
            ) {
                Row(Modifier.fillMaxWidth()) {
                    Text(
                        text = VittaFormatters.formatDay(session.startedAt),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = if (setsCount == 1) "1 série" else "$setsCount séries",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (session.painFlag) PainLabel()
            }
            if (expanded) {
                session.exercises.forEach { exercise ->
                    Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)) {
                        Text(
                            text = exercise.name,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        SetList(exercise.sets, weightUnit)
                    }
                }
            }
        }
    }
}

private fun LazyListScope.exerciseLevel(
    view: ProgressView.Exercise,
    workouts: List<ProgressWorkoutDto>,
    nav: ProgressNav,
    weightUnit: WeightUnit,
    accentColor: Color,
    isDarkTheme: Boolean
) {
    val workout = view.workout
    val exercise = view.exercise
    item(key = "trilha") {
        val middle: Pair<String, (() -> Unit)?> =
            if (workout == null) "Todos os treinos" to null else workout.title to { nav.go(workout.key, null) }
        Trail(listOf("Geral" to { nav.go(null, null) }, middle, exercise.name to null), accentColor)
    }
    item(key = "titulo") {
        val colorScheme = MaterialTheme.colorScheme
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            LevelTitle(exercise.name)
            Text(
                text = listOf(exercise.muscleGroup, workout?.title ?: "Todos os treinos")
                    .filter { it.isNotBlank() }
                    .joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant
            )
            Text(
                text = "Carga máxima: ${loadRange(exercise.firstLoadKg, exercise.latestLoadKg, weightUnit)} " +
                    "(${VittaFormatters.formatDeltaWithUnit(exercise.deltaKg, weightUnit)})",
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.onSurface
            )
            firstSetChange(exercise)?.let { (first, latest) ->
                Text(
                    text = "1ª série: ${loadRange(first, latest, weightUnit)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurface
                )
            }
        }
    }
    // A chave por treino e exercício devolve o ponto selecionado ao mais recente.
    item(key = "grafico-${workout?.key}-${exercise.exerciseId}") {
        LoadRpeLineChart(
            exerciseName = "Carga × PSE",
            points = exercise.series.map {
                LoadRpePoint(it.sessionId, VittaFormatters.formatDay(it.startedAt), it.maxLoadKg, it.avgRpe)
            },
            weightUnit = weightUnit,
            accentColor = accentColor,
            isDarkTheme = isDarkTheme
        )
    }
    exercise.suggestedNextLoadKg?.let { suggested ->
        item(key = "sugestao") {
            Text(
                text = "Sugestão: ${VittaFormatters.formatLoadWithUnit(suggested, weightUnit)}" +
                    (exercise.suggestionReason?.let { " · $it" } ?: ""),
                style = MaterialTheme.typography.bodySmall,
                color = accentColor
            )
        }
    }
    if (workout != null && workouts.count { w -> w.exercises.any { it.exerciseId == exercise.exerciseId } } > 1) {
        item(key = "em-todos") {
            TextButton(
                onClick = { nav.open(null, exercise.exerciseId) },
                modifier = Modifier.heightIn(min = 48.dp),
                contentPadding = PaddingValues(0.dp),
                // A pílula padrão cortava o texto em duas linhas.
                shape = RoundedCornerShape(4.dp)
            ) {
                Text("Ver este exercício em todos os treinos", color = accentColor)
            }
        }
    }
    item(key = "titulo-series") { SectionTitle("Série a série") }
    items(exercise.series.asReversed(), key = { "serie-${it.sessionId}" }) { point ->
        ProgressCard {
            Column(Modifier.padding(16.dp)) {
                Text(
                    text = VittaFormatters.formatDay(point.startedAt),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                SetList(point.sets, weightUnit)
            }
        }
    }
}

/** Uma linha por série, com a nota embaixo. Usada também no Caderno. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetList(sets: List<ProgressSetDto>, weightUnit: WeightUnit, modifier: Modifier = Modifier) {
    val colorScheme = MaterialTheme.colorScheme
    Column(modifier = modifier) {
        sets.forEach { set ->
            val load = VittaFormatters.formatLoadWithUnit(set.loadKg, weightUnit)
            val note = set.notes?.takeIf { it.isNotBlank() }
            // Reps zero: importação sem o dado.
            val spokenReps = when {
                set.reps <= 0 -> "repetições não informadas"
                set.reps == 1 -> "1 repetição"
                else -> "${set.reps} repetições"
            }
            val spoken = "Série ${set.setNumber}, $load, $spokenReps, " +
                (set.rpe?.let { "PSE $it" } ?: "PSE não informado") +
                (note?.let { ", nota: $it" } ?: "")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clearAndSetSemantics { contentDescription = spoken }
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    listOf(
                        "${set.setNumber}ª",
                        load,
                        "× ${if (set.reps > 0) set.reps else "—"}",
                        "PSE ${set.rpe ?: "—"}"
                    ).forEachIndexed { index, text ->
                        Text(
                            text = text,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (index == 0) colorScheme.onSurfaceVariant else colorScheme.onSurface,
                            modifier = if (index == 1) Modifier.widthIn(min = 64.dp) else Modifier
                        )
                    }
                }
                if (note != null) {
                    Text(note, style = MaterialTheme.typography.bodySmall, color = colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun ProgressCard(onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    val color = MaterialTheme.colorScheme.surface
    val border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    if (onClick == null) {
        Surface(Modifier.fillMaxWidth(), shape = shape, color = color, border = border) {
            Column(content = content)
        }
    } else {
        Surface(onClick, Modifier.fillMaxWidth(), shape = shape, color = color, border = border) {
            Column(content = content)
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier
            .padding(top = 4.dp)
            .semantics { heading() }
    )
}

@Composable
private fun LevelTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.semantics { heading() }
    )
}

@Composable
private fun PainLabel() {
    Text("Dor relatada", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
}

/** O último passo é o nível atual; passo sem ação não é tocável. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Trail(steps: List<Pair<String, (() -> Unit)?>>, accentColor: Color) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        steps.forEachIndexed { index, (label, onClick) ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (index > 0) {
                    Text("/", color = muted, modifier = Modifier.clearAndSetSemantics {})
                }
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .widthIn(min = 48.dp)
                        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (onClick != null) accentColor else muted
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(summary: ProgressSummaryDto) {
    val colorScheme = MaterialTheme.colorScheme
    ProgressCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(
                    "Progresso médio" to VittaFormatters.formatPct(summary.progressPct),
                    "PSE médio" to VittaFormatters.formatRpe(summary.avgRpe),
                    "Sessões" to summary.sessionsCount.toString()
                ).forEach { (label, value) ->
                    Column(
                        Modifier
                            .weight(1f)
                            .semantics(mergeDescendants = true) {}
                    ) {
                        Text(label, style = MaterialTheme.typography.bodySmall, color = colorScheme.onSurfaceVariant)
                        Text(value, style = MaterialTheme.typography.titleLarge, color = colorScheme.onSurface)
                    }
                }
            }
            Text(
                text = if (summary.progressPct == null) {
                    "Precisa de duas sessões do mesmo exercício com carga."
                } else {
                    "Quanto a carga máxima de cada exercício mudou, em média, da primeira à última sessão."
                },
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Verde só no ganho: queda de carga pode ser semana leve. */
@Composable
private fun gainColor(value: Double?): Color {
    val colorScheme = MaterialTheme.colorScheme
    val dark = colorScheme.background.luminance() < 0.5f
    return when {
        value == null || value <= 0.001 -> colorScheme.onSurfaceVariant
        dark -> VittaColors.PositiveDark
        else -> VittaColors.Positive
    }
}

@Composable
private fun WorkoutProgressCard(workout: ProgressWorkoutDto, onClick: () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    ProgressCard(onClick) {
        Column(Modifier.padding(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = workout.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = VittaFormatters.formatPct(workout.progressPct),
                    style = MaterialTheme.typography.labelMedium,
                    color = gainColor(workout.progressPct)
                )
            }
            val count = workout.sessionsCount
            Text(
                text = "PSE ${VittaFormatters.formatRpe(workout.avgRpe)} · " +
                    "${if (count == 1) "1 sessão" else "$count sessões"} · " +
                    "última ${VittaFormatters.formatDay(workout.lastSessionAt)}",
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ExerciseRow(
    exercise: ProgressExerciseDto,
    weightUnit: WeightUnit,
    showRpe: Boolean,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    ProgressCard(onClick) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(exercise.name, style = MaterialTheme.typography.titleMedium, color = colorScheme.onSurface)
                Text(
                    text = loadRange(exercise.firstLoadKg, exercise.latestLoadKg, weightUnit) +
                        if (showRpe) " · PSE ${VittaFormatters.formatRpe(exercise.avgRpe)}" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = VittaFormatters.formatDeltaWithUnit(exercise.deltaKg, weightUnit),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = gainColor(exercise.deltaKg)
            )
        }
    }
}

private fun loadRange(first: Double, latest: Double, unit: WeightUnit): String =
    "${VittaFormatters.formatLoadValue(first, unit)} → ${VittaFormatters.formatLoadWithUnit(latest, unit)}"
