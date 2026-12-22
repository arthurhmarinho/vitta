package com.vitta.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage

@Composable
fun UserAvatar(
    name: String?,
    avatarUrl: String?,
    roleAccent: Color,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    onClick: (() -> Unit)? = null
) {
    val initials = computeInitials(name)
    val touchModifier = if (onClick != null) {
        modifier
            .size(maxOf(size, 48.dp))
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Abrir perfil" }
    } else {
        modifier.size(size)
    }

    Box(
        modifier = touchModifier,
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(roleAccent.copy(alpha = 0.14f))
                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (!avatarUrl.isNullOrBlank()) {
                SubcomposeAsyncImage(
                    model = avatarUrl,
                    // Clicável: quem descreve é o botão.
                    contentDescription = if (onClick != null) null else name ?: "Perfil",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    error = {
                        InitialsText(initials = initials, color = roleAccent, size = size)
                    },
                    loading = {
                        InitialsText(initials = initials, color = roleAccent, size = size)
                    }
                )
            } else {
                InitialsText(initials = initials, color = roleAccent, size = size)
            }
        }
    }
}

@Composable
private fun InitialsText(initials: String, color: Color, size: Dp) {
    val fontSize = when {
        size >= 64.dp -> 22.sp
        size >= 40.dp -> 14.sp
        else -> 12.sp
    }
    Text(
        text = initials,
        color = color,
        fontSize = fontSize,
        fontWeight = FontWeight.SemiBold,
        style = MaterialTheme.typography.titleMedium
    )
}

private fun computeInitials(name: String?): String {
    val parts = name.orEmpty().trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        parts.isEmpty() -> "V"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "${parts.first().first()}${parts.last().first()}".uppercase()
    }
}
