package com.vitta.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vitta.app.data.local.WeightUnit
import com.vitta.app.data.repository.WorkoutRepository
import com.vitta.app.ui.components.TitleWithAvatar
import com.vitta.app.util.NotebookEntry
import com.vitta.app.util.ProgressCalculator
import com.vitta.app.util.VittaFormatters

@Composable
fun ExerciseNotebookScreen(
    repository: WorkoutRepository,
    weightUnit: WeightUnit,
    onNavigateToProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val sessions by repository.observeCompletedSessions().collectAsState(initial = emptyList())
    val sets by repository.observeCompletedSets().collectAsState(initial = emptyList())
    val cachedExercises by repository.observeExerciseNames().collectAsState(initial = emptyList())

    val notebooks = remember(sessions, sets, cachedExercises) {
        ProgressCalculator.buildExerciseNotebooks(sessions, sets, cachedExercises)
    }

    var selectedExerciseId by remember { mutableStateOf<String?>(null) }
    val selected = notebooks.firstOrNull { it.exerciseId == selectedExerciseId }
        ?: notebooks.firstOrNull()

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

        if (notebooks.isEmpty()) {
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                notebooks.forEach { notebook ->
                    val isSelected = notebook.exerciseId == selected?.exerciseId
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isSelected) colorScheme.onSurface else colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) colorScheme.onSurface else colorScheme.outline
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { selectedExerciseId = notebook.exerciseId }
                    ) {
                        Text(
                            text = notebook.name,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (isSelected) colorScheme.surface else colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (selected != null) {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(selected.entries, key = { it.sessionId }) { entry ->
                        NotebookEntryCard(entry = entry, weightUnit = weightUnit)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NotebookEntryCard(entry: NotebookEntry, weightUnit: WeightUnit) {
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = entry.dateLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = VittaFormatters.formatLoadWithUnit(entry.maxLoadKg, weightUnit),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colorScheme.onSurface
                    )
                    if (entry.avgRpe != null) {
                        Text(
                            text = "PSE ${VittaFormatters.formatLoadKg(entry.avgRpe)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                entry.sets.forEach { set ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, colorScheme.outline)
                    ) {
                        val rpePart = set.rpe?.let { " · PSE $it" }.orEmpty()
                        Text(
                            text = if (set.reps > 0) {
                                "${VittaFormatters.formatLoadValue(set.loadKg, weightUnit)}×${set.reps}$rpePart"
                            } else {
                                "${VittaFormatters.formatLoadWithUnit(set.loadKg, weightUnit)}$rpePart"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            val notes = entry.sets.mapNotNull { it.notes }.distinct().joinToString(" · ")
            if (notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
