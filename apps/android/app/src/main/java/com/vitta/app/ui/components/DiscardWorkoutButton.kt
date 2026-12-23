package com.vitta.app.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Só apaga depois da confirmação. O fundo do selo é escuro, por isso a cor é configurável. */
@Composable
fun DiscardWorkoutButton(
    onDiscard: () -> Unit,
    modifier: Modifier = Modifier,
    color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.error
) {
    val colorScheme = MaterialTheme.colorScheme
    var confirm by remember { mutableStateOf(false) }

    TextButton(onClick = { confirm = true }, modifier = modifier.fillMaxWidth().height(48.dp)) {
        Text("Descartar treino", color = color)
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            containerColor = colorScheme.surface,
            title = { Text("Descartar treino?", color = colorScheme.onSurface) },
            text = {
                Text("Este treino será apagado deste aparelho.", color = colorScheme.onSurfaceVariant)
            },
            confirmButton = {
                TextButton(onClick = { confirm = false; onDiscard() }) {
                    Text("Descartar", color = colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirm = false }) {
                    Text("Cancelar", color = colorScheme.onSurface)
                }
            }
        )
    }
}
