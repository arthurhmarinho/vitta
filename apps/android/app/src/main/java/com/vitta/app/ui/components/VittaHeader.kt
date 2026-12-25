package com.vitta.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vitta.app.R
import com.vitta.app.data.repository.UserIdentity
import com.vitta.app.util.VittaFormatters

/** Ícone + nome do app. [height] é a altura do ícone. */
@Composable
fun VittaBrand(height: Dp, modifier: Modifier = Modifier) {
    // O tema é o do app, que pode diferir do sistema: drawable-night não serve.
    val wordmark = if (MaterialTheme.colorScheme.background.luminance() > 0.5f) {
        R.drawable.ic_vitta_wordmark_light
    } else {
        R.drawable.ic_vitta_wordmark_dark
    }
    Row(
        modifier = modifier.clearAndSetSemantics { contentDescription = "Vitta" },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(R.drawable.ic_vitta_logo),
            contentDescription = null,
            modifier = Modifier.size(height)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Image(
            painter = painterResource(wordmark),
            contentDescription = null,
            modifier = Modifier.height(height * 0.85f).width(height * 0.85f * (560f / 220f))
        )
    }
}

/** Nome, @handle e foto num único botão que abre o Perfil. */
@Composable
fun UserIdentityButton(
    identity: UserIdentity,
    roleAccent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val name = identity.name?.takeIf { it.isNotBlank() }
    val title = name ?: identity.email.orEmpty()
    val subtitle = identity.handle?.takeIf { it.isNotBlank() }?.let { "@${it.removePrefix("@")}" }
        ?: identity.email?.takeIf { it != title }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClickLabel = "Abrir perfil", role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(modifier = Modifier.weight(1f, fill = false), horizontalAlignment = Alignment.End) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        UserAvatar(
            name = name ?: identity.email,
            avatarUrl = identity.avatarUrl,
            roleAccent = roleAccent,
            size = 34.dp,
            modifier = Modifier.clearAndSetSemantics {}
        )
    }
}

/** Topo das telas iniciais: marca e data à esquerda, pessoa logada à direita. */
@Composable
fun VittaHeader(
    identity: UserIdentity,
    roleAccent: Color,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier,
    status: (@Composable () -> Unit)? = null,
    actions: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            VittaBrand(height = 28.dp)
            Text(
                text = VittaFormatters.formatShortDate(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            status?.invoke()
        }
        // Sem peso na marca: quem cede espaço é o nome da pessoa.
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End
        ) {
            actions?.invoke()
            UserIdentityButton(identity, roleAccent, onOpenProfile, Modifier.weight(1f, fill = false))
        }
    }
}
