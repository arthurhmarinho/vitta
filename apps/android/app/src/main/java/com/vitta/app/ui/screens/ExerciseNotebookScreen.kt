package com.vitta.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vitta.app.data.local.WeightUnit
import com.vitta.app.data.remote.ProgressSeriesPointDto
import com.vitta.app.data.repository.WorkoutRepository
import com.vitta.app.ui.components.SetList
import com.vitta.app.ui.components.TitleWithAvatar
import com.vitta.app.ui.components.rememberStudentProgress
import com.vitta.app.util.VittaFormatters

@Composable
fun ExerciseNotebookScreen(
    repository: WorkoutRepository,
    weightUnit: WeightUnit,
    onNavigateToProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val data = rememberStudentProgress(repository)

    var workoutKey by rememberSaveable { mutableStateOf<String?>(null) }
    var exerciseId by rememberSaveable { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        TitleWithAvatar("Caderno", repository, onNavigateToProfile)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Histórico de séries por exercício salvo no seu aparelho.",
            style = MaterialTheme.typography.bodyMedium,
            color = colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Enquanto o Room não respondeu, nada de estado vazio.
        if (data == null) return@Column
        val progress = data.progress
        val workout = progress.workouts.firstOrNull { it.key == workoutKey }
        val exercises = workout?.exercises ?: progress.exercises
        val selected = exercises.firstOrNull { it.exerciseId == exerciseId } ?: exercises.firstOrNull()

        if (progress.exercises.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = colorScheme.surface,
                border = BorderStroke(1.dp, colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Seu caderno ainda está vazio",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Conclua seu primeiro treino para ver suas cargas, repetições, PSE e anotações aqui.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            FilterRow(
                options = listOf<Pair<String?, String>>(null to "Todos") + progress.workouts.map { it.key to it.title },
                selected = workout?.key
            ) { key ->
                workoutKey = key
                // Mantém o exercício se ele existir no treino; senão, o primeiro.
                val next = progress.workouts.firstOrNull { it.key == key }?.exercises ?: progress.exercises
                exerciseId = (next.firstOrNull { it.exerciseId == selected?.exerciseId } ?: next.firstOrNull())
                    ?.exerciseId
            }
            Spacer(modifier = Modifier.height(4.dp))
            FilterRow(
                options = exercises.map { it.exerciseId to it.name },
                selected = selected?.exerciseId
            ) { exerciseId = it }

            Spacer(modifier = Modifier.height(10.dp))

            if (selected != null) {
                // Outro filtro começa do topo.
                key(workout?.key, selected.exerciseId) {
                    LazyColumn(
                        state = rememberLazyListState(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(selected.series.asReversed(), key = { it.sessionId }) { point ->
                            NotebookSessionCard(point, weightUnit)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterRow(
    options: List<Pair<String?, String>>,
    selected: String?,
    onSelect: (String?) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (id, label) ->
            val isSelected = id == selected
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .selectable(selected = isSelected, role = Role.RadioButton) { onSelect(id) },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isSelected) colorScheme.onSurface else colorScheme.surface,
                    border = BorderStroke(1.dp, if (isSelected) colorScheme.onSurface else colorScheme.outline)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = if (isSelected) colorScheme.surface else colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun NotebookSessionCard(point: ProgressSeriesPointDto, weightUnit: WeightUnit) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colorScheme.surface,
        border = BorderStroke(1.dp, colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = VittaFormatters.formatDay(point.startedAt),
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = VittaFormatters.formatLoadWithUnit(point.maxLoadKg, weightUnit),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colorScheme.onSurface
                )
                if (point.avgRpe != null) {
                    Text(
                        text = "PSE ${VittaFormatters.formatRpe(point.avgRpe)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.primary
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            SetList(point.sets, weightUnit)
        }
    }
}
