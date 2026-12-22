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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vitta.app.data.repository.WorkoutRepository
import com.vitta.app.ui.theme.VittaColors
import com.vitta.app.util.NotebookEntry
import com.vitta.app.util.ProgressCalculator
import com.vitta.app.util.VittaFormatters

@Composable
fun ExerciseNotebookScreen(
    repository: WorkoutRepository,
    modifier: Modifier = Modifier
) {
    val sessions by repository.observeCompletedSessions().collectAsState(initial = emptyList())
    val sets by repository.observeCompletedSets().collectAsState(initial = emptyList())
    val cachedExercises by repository.observeAllCachedExercises().collectAsState(initial = emptyList())

    val notebooks = remember(sessions, sets, cachedExercises) {
        ProgressCalculator.buildExerciseNotebooks(sessions, sets, cachedExercises)
    }

    var selectedExerciseId by remember { mutableStateOf<String?>(null) }
    val selected = notebooks.firstOrNull { it.exerciseId == selectedExerciseId }
        ?: notebooks.firstOrNull()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(VittaColors.Paper)
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Text(
            text = "Caderno",
            style = MaterialTheme.typography.displaySmall,
            color = VittaColors.Ink
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Histórico de séries por exercício salvo no seu aparelho.",
            style = MaterialTheme.typography.bodyMedium,
            color = VittaColors.MutedText
        )

        Spacer(modifier = Modifier.height(18.dp))

        if (notebooks.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = VittaColors.SurfaceCard,
                border = BorderStroke(1.dp, VittaColors.MonoMuted)
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text(
                        text = "Seu caderno ainda está vazio",
                        style = MaterialTheme.typography.titleMedium,
                        color = VittaColors.Ink
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Conclua seu primeiro treino para ver suas cargas, repetições, PSE e anotações aqui.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = VittaColors.MutedText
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
                        color = if (isSelected) VittaColors.Ink else VittaColors.SurfaceCard,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) VittaColors.Ink else VittaColors.MonoMuted
                        ),
                        modifier = Modifier.clickable {
                            selectedExerciseId = notebook.exerciseId
                        }
                    ) {
                        Text(
                            text = notebook.name,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isSelected) VittaColors.Paper else VittaColors.Ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (selected != null) {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(selected.entries, key = { it.sessionId }) { entry ->
                        NotebookEntryCard(entry = entry)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NotebookEntryCard(entry: NotebookEntry) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = VittaColors.SurfaceCard,
        border = BorderStroke(1.dp, VittaColors.MonoMuted)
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
                    color = VittaColors.MutedText
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = VittaFormatters.formatLoadWithUnit(entry.maxLoadKg),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = VittaColors.Ink
                    )
                    if (entry.avgRpe != null) {
                        Text(
                            text = "PSE ${VittaFormatters.formatLoadKg(entry.avgRpe)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = VittaColors.Orange
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                entry.sets.forEach { set ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = VittaColors.Paper,
                        border = BorderStroke(1.dp, VittaColors.MonoMuted.copy(alpha = 0.8f))
                    ) {
                        val rpePart = set.rpe?.let { " · $it" }.orEmpty()
                        Text(
                            text = "${set.reps}$rpePart",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = VittaColors.Ink,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            val notes = entry.sets.mapNotNull { it.notes }.distinct().joinToString(" · ")
            if (notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = notes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = VittaColors.MutedText
                )
            }
        }
    }
}
