package com.vitta.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.vitta.app.data.local.WeightUnit
import com.vitta.app.ui.theme.VittaColors
import com.vitta.app.util.PrescriptionDraft

@Composable
fun ConfirmDialog(
    title: String,
    message: String? = null,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = message?.let { { Text(it) } },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(confirmLabel, color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar", color = MaterialTheme.colorScheme.onSurface) }
        }
    )
}

/**
 * Edição de um exercício. Voltar, tocar fora ou Cancelar com alterações pede confirmação;
 * salvando, não fecha. Não é folha inferior: arrastar para baixo perderia o que foi digitado.
 */
@Composable
fun ExerciseEditDialog(
    exerciseName: String,
    scopeHint: String,
    draft: PrescriptionDraft,
    weightUnit: WeightUnit,
    dirty: Boolean,
    saving: Boolean,
    error: String?,
    onChange: (PrescriptionDraft) -> Unit,
    onSave: () -> Unit,
    onReload: (() -> Unit)?,
    onClose: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    val attemptClose = {
        if (!saving) {
            if (dirty) confirmDiscard = true else onClose()
        }
    }

    Dialog(
        onDismissRequest = attemptClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            // A janela ocupa a tela toda, então o "tocar fora" é este fundo.
            Box(
                Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClickLabel = "Fechar",
                        onClick = attemptClose
                    )
            )
            Surface(
                modifier = Modifier
                    .safeDrawingPadding()
                    .padding(12.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = colorScheme.surface,
                border = BorderStroke(1.dp, colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Só os campos rolam: os botões ficam acima do teclado.
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(exerciseName, style = MaterialTheme.typography.titleLarge, color = colorScheme.onSurface)
                        Text(scopeHint, style = MaterialTheme.typography.bodySmall, color = colorScheme.onSurfaceVariant)
                        PrescriptionFields(draft, weightUnit, onChange, enabled = !saving)
                    }
                    if (error != null) {
                        Text(
                            text = error,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.error,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    if (onReload != null) {
                        TextButton(onClick = onReload, enabled = !saving, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Recarregar treino", color = colorScheme.secondary)
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = attemptClose, enabled = !saving, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Cancelar", color = colorScheme.onSurface)
                        }
                        Button(
                            onClick = onSave,
                            enabled = !saving,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colorScheme.secondary,
                                contentColor = VittaColors.OnBrandLight
                            ),
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .heightIn(min = 48.dp)
                        ) { Text(if (saving) "Salvando..." else "Salvar") }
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
                onClose()
            },
            onDismiss = { confirmDiscard = false }
        )
    }
}

data class PickOption(val id: String, val title: String, val subtitle: String?)

/** Escolher um item e confirmar: um toque sozinho não envia nada. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickAndSendSheet(
    title: String,
    options: List<PickOption>,
    emptyText: String,
    selectedId: String?,
    warning: String?,
    error: String?,
    sending: Boolean,
    onSelect: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val busy by rememberUpdatedState(sending)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        // Enviando, a folha não sai arrastada.
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = { !busy }),
        containerColor = colorScheme.surface,
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = !sending)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = colorScheme.onSurface)
            if (options.isEmpty()) {
                Text(emptyText, style = MaterialTheme.typography.bodyMedium, color = colorScheme.onSurfaceVariant)
            }
            LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
                items(options, key = { it.id }) { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .selectable(
                                selected = option.id == selectedId,
                                enabled = !sending,
                                role = Role.RadioButton
                            ) { onSelect(option.id) },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        RadioButton(
                            selected = option.id == selectedId,
                            onClick = null,
                            colors = RadioButtonDefaults.colors(selectedColor = colorScheme.secondary)
                        )
                        Column {
                            Text(option.title, style = MaterialTheme.typography.titleMedium, color = colorScheme.onSurface)
                            option.subtitle?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            warning?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = colorScheme.onSurface)
            }
            error?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = colorScheme.error)
            }
            Button(
                onClick = onConfirm,
                enabled = selectedId != null && !sending,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorScheme.secondary,
                    contentColor = VittaColors.OnBrandLight
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
            ) { Text(if (sending) "Enviando..." else "Enviar treino") }
        }
    }
}
