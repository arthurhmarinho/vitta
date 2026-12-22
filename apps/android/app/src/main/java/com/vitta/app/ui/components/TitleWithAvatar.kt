package com.vitta.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.vitta.app.data.repository.WorkoutRepository

/** Título de aba do aluno com a bolinha que abre o Perfil. */
@Composable
fun TitleWithAvatar(
    title: String,
    repository: WorkoutRepository,
    onOpenProfile: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        UserAvatar(
            name = repository.currentUserName() ?: repository.currentUserEmail(),
            avatarUrl = repository.currentUserAvatarUrl(),
            roleAccent = MaterialTheme.colorScheme.primary,
            size = 34.dp,
            onClick = onOpenProfile
        )
    }
}
