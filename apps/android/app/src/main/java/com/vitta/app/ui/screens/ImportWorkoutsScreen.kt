package com.vitta.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vitta.app.data.remote.ImportMatchDto
import com.vitta.app.data.remote.ImportPreviewDto
import com.vitta.app.data.remote.ImportPreviewSessionDto
import com.vitta.app.data.remote.ImportResultDto
import com.vitta.app.data.repository.ImportRepository
import com.vitta.app.util.ExerciseDecision
import com.vitta.app.util.MUSCLE_GROUPS
import com.vitta.app.util.VittaFormatters
import com.vitta.app.util.buildImportRequest
import kotlinx.coroutines.launch
import java.util.UUID

private const val MAX_TEXT = 100_000

@Composable
fun ImportWorkoutsScreen(
    importRepository: ImportRepository,
    studentId: String?,
    studentName: String?,
    onBack: () -> Unit,
    onDone: suspend () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var text by rememberSaveable { mutableStateOf("") }
    var preview by remember { mutableStateOf<ImportPreviewDto?>(null) }
    var selected by remember { mutableStateOf(emptySet<String>()) }
    // Por chave do exercício: sobrevive a "Analisar de novo".
    var decisions by remember { mutableStateOf(emptyMap<String, ExerciseDecision>()) }
    var result by remember { mutableStateOf<ImportResultDto?>(null) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var picking by remember { mutableStateOf<ImportMatchDto?>(null) }
    var showKnown by rememberSaveable { mutableStateOf(false) }
    var confirmUndo by remember { mutableStateOf(false) }

    fun run(action: suspend () -> Unit) {
        busy = true
        message = null
        scope.launch {
            action()
            busy = false
        }
    }

    fun analyze() = run {
        importRepository.preview(text, studentId)
            .onSuccess { data ->
                preview = data
                selected = data.sessions.filterNot { it.duplicate }.map { it.id }.toSet()
            }
            .onFailure { message = it.message }
    }

    val current = preview
    val built = current?.let { buildImportRequest(it, selected, decisions, studentId) }

    fun chosenName(item: ImportMatchDto): String {
        val decision = decisions[item.key]
        val id = when (decision) {
            ExerciseDecision.Ignore -> return "Ignorar"
            is ExerciseDecision.New -> return "Criar novo"
            is ExerciseDecision.Existing -> decision.exerciseId
            null -> item.matchId ?: return "Escolher exercício"
        }
        return current?.catalog?.firstOrNull { it.id == id }?.name ?: "Escolher exercício"
    }

    @Composable
    fun ExerciseChoice(item: ImportMatchDto) {
        ImportCard {
            Text(item.rawName, style = MaterialTheme.typography.titleSmall, color = colorScheme.onSurface)
            OutlinedButton(
                onClick = { picking = item },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) { Text("→ ${chosenName(item)}") }
            val decision = decisions[item.key]
            if (decision is ExerciseDecision.New) {
                OutlinedTextField(
                    value = decision.name,
                    onValueChange = { decisions = decisions + (item.key to decision.copy(name = it.take(120))) },
                    label = { Text("Nome do novo exercício") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Grupo muscular", style = MaterialTheme.typography.labelMedium, color = colorScheme.onSurfaceVariant)
                MUSCLE_GROUPS.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { group ->
                            val isSelected = group == decision.muscleGroup
                            OutlinedButton(
                                onClick = { decisions = decisions + (item.key to decision.copy(muscleGroup = group)) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                contentPadding = PaddingValues(horizontal = 4.dp),
                                border = BorderStroke(
                                    if (isSelected) 2.dp else 1.dp,
                                    if (isSelected) colorScheme.primary else colorScheme.outline
                                )
                            ) { Text(if (isSelected) "✓ $group" else group) }
                        }
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .systemBarsPadding()
            .imePadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar", tint = colorScheme.onBackground)
            }
            Text("Importar treinos", style = MaterialTheme.typography.titleLarge, color = colorScheme.onBackground)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (studentId != null) {
                item {
                    Text(
                        "Para ${studentName ?: "o aluno"}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colorScheme.secondary
                    )
                }
            }

            val done = result
            if (done != null) {
                item {
                    Text(
                        if (done.imported == 1) "1 treino importado" else "${done.imported} treinos importados",
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onBackground
                    )
                }
                item {
                    Button(
                        onClick = { run { onDone() } },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                    ) { Text(if (busy) "Aguarde..." else "Concluir") }
                }
                item {
                    TextButton(
                        onClick = { confirmUndo = true },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("Desfazer importação", color = colorScheme.error) }
                }
                message?.let { item { Text(it, color = colorScheme.error) } }
                return@LazyColumn
            }

            item {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(MAX_TEXT) },
                    label = { Text("Cole as mensagens do WhatsApp") },
                    placeholder = { Text("12/11 - Treino A\nSupino reto 3x10 40kg PSE 8\nLeg press 180kg PSE 9") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = if (current == null) 10 else 4,
                    maxLines = if (current == null) 16 else 6
                )
            }
            item {
                OutlinedButton(
                    onClick = { analyze() },
                    enabled = !busy && text.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text(if (busy) "Aguarde..." else if (current == null) "Analisar" else "Analisar de novo")
                }
            }
            if (current == null || built == null) {
                message?.let { item { Text(it, color = colorScheme.error) } }
                return@LazyColumn
            }

            val (known, unknown) = current.exercises.partition { it.matchId != null }
            if (unknown.isNotEmpty()) {
                item { SectionTitle("Exercícios para conferir") }
                items(unknown, key = { "u-${it.key}" }) { ExerciseChoice(it) }
            }
            if (known.isNotEmpty()) {
                item {
                    TextButton(onClick = { showKnown = !showKnown }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("${if (showKnown) "Ocultar" else "Ver"} reconhecidos (${known.size})")
                    }
                }
                if (showKnown) items(known, key = { "k-${it.key}" }) { ExerciseChoice(it) }
            }
            if (current.issues.isNotEmpty()) {
                item { SectionTitle("Avisos") }
                items(current.issues) { issue ->
                    Text(
                        "Linha ${issue.line}: ${issue.text}\n${issue.reason}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onBackground
                    )
                }
            }
            item { SectionTitle("Treinos") }
            if (current.sessions.isEmpty()) {
                item {
                    Text(
                        "Nenhum treino encontrado. Confira se o texto tem a data antes de cada treino.",
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }
            items(current.sessions, key = { it.id }) { session ->
                SessionCard(session, session.id in selected) { checked ->
                    selected = if (checked) selected + session.id else selected - session.id
                }
            }
            if (built.missing.isNotEmpty()) {
                item { Text("Falta decidir: ${built.missing.joinToString()}.", color = colorScheme.onBackground) }
            }
            message?.let { item { Text(it, color = colorScheme.error) } }
            item {
                val count = built.body.sessions.size
                Button(
                    onClick = {
                        run {
                            importRepository.import(built.body)
                                .onSuccess { result = it }
                                .onFailure { message = it.message }
                        }
                    },
                    enabled = !busy && built.missing.isEmpty() && count > 0,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                ) { Text(if (count == 1) "Importar 1 treino" else "Importar $count treinos") }
            }
        }
    }

    val item = picking
    if (item != null && current != null) {
        ExercisePickerSheet(
            item = item,
            preview = current,
            onDismiss = { picking = null },
            onPick = {
                decisions = decisions + (item.key to it)
                picking = null
            }
        )
    }

    if (confirmUndo) {
        AlertDialog(
            onDismissRequest = { confirmUndo = false },
            title = { Text("Desfazer importação?") },
            text = { Text("Os treinos importados serão apagados.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmUndo = false
                    val importId = result?.importId ?: return@TextButton
                    run {
                        importRepository.undo(importId)
                            .onSuccess {
                                result = null
                                preview = null
                                message = "Importação desfeita. O texto continua aqui."
                            }
                            .onFailure { message = it.message }
                    }
                }) { Text("Desfazer", color = colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmUndo = false }) { Text("Cancelar") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExercisePickerSheet(
    item: ImportMatchDto,
    preview: ImportPreviewDto,
    onDismiss: () -> Unit,
    onPick: (ExerciseDecision) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val suggestions = item.suggestionIds.mapNotNull { id -> preview.catalog.firstOrNull { it.id == id } }
    val rest = preview.catalog
        .filter { it.id !in item.suggestionIds }
        .sortedWith(compareBy({ it.muscleGroup }, { it.name }))
    val options = (suggestions + rest).filter { it.name.contains(query.trim(), ignoreCase = true) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().imePadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp)
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Buscar exercício") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                PickerOption("Criar novo") { onPick(ExerciseDecision.New(UUID.randomUUID().toString(), item.rawName, "")) }
            }
            item { PickerOption("Ignorar") { onPick(ExerciseDecision.Ignore) } }
            items(options, key = { it.id }) { exercise ->
                val hint = if (exercise.id in item.suggestionIds) "Sugestão" else exercise.muscleGroup
                PickerOption("${exercise.name} · $hint") { onPick(ExerciseDecision.Existing(exercise.id)) }
            }
        }
    }
}

@Composable
private fun PickerOption(label: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Text(label, modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onBackground
    )
}

@Composable
private fun ImportCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            content()
        }
    }
}

@Composable
private fun SessionCard(session: ImportPreviewSessionDto, checked: Boolean, onToggle: (Boolean) -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    ImportCard(Modifier.toggleable(value = checked, role = Role.Checkbox, onValueChange = onToggle)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = checked, onCheckedChange = null)
            val date = session.date.split("-").reversed().joinToString("/")
            val sender = session.sender?.let { " · $it" }.orEmpty()
            Text(
                "$date · ${session.title}$sender",
                style = MaterialTheme.typography.titleSmall,
                color = colorScheme.onSurface,
                modifier = Modifier.padding(start = 10.dp)
            )
        }
        if (session.duplicate) {
            Text("Já existe treino neste dia", style = MaterialTheme.typography.labelMedium, color = colorScheme.onSurface)
        }
        session.exercises.forEach { exercise ->
            val sets = exercise.sets.joinToString(" · ") { set ->
                val reps = if (set.reps > 0) "×${set.reps}" else ""
                val rpe = set.rpe?.let { " PSE $it" }.orEmpty()
                "${VittaFormatters.formatLoadKg(set.loadKg)}kg$reps$rpe"
            }
            Text(
                "${exercise.rawName}: $sets",
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant
            )
        }
    }
}
