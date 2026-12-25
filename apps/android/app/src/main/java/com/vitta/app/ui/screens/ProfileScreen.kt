package com.vitta.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vitta.app.data.local.ThemeMode
import com.vitta.app.data.local.UserPreferencesStorage
import com.vitta.app.data.local.WeightUnit
import com.vitta.app.data.remote.SupabaseStorageUploader
import com.vitta.app.data.repository.SyncResult
import com.vitta.app.data.repository.WorkoutRepository
import com.vitta.app.data.sync.SessionSyncWorker
import com.vitta.app.ui.components.UserAvatar
import com.vitta.app.ui.theme.VittaColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.io.IOException

@Composable
fun ProfileScreen(
    repository: WorkoutRepository,
    preferencesStorage: UserPreferencesStorage,
    avatarUploader: SupabaseStorageUploader,
    onBack: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colorScheme = MaterialTheme.colorScheme

    val preferences by preferencesStorage.preferences.collectAsState()
    val pendingCount by repository.observePendingCount().collectAsState(initial = 0)
    val activeSession by repository.observeActiveSession().collectAsState(initial = null)
    val isCoach = repository.isCoach()
    val coach by repository.coach.collectAsState()
    val roleAccent = if (isCoach) colorScheme.secondary else colorScheme.primary

    var fullName by remember { mutableStateOf(repository.currentUserName().orEmpty()) }
    var handle by remember { mutableStateOf(repository.currentUserHandle().orEmpty()) }
    var avatarUrl by remember { mutableStateOf(repository.currentUserAvatarUrl()) }
    val email = repository.currentUserEmail().orEmpty()

    var isSavingProfile by remember { mutableStateOf(false) }
    var isUploadingAvatar by remember { mutableStateOf(false) }
    var profileFeedback by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    var inviteCode by remember { mutableStateOf("") }
    var isRedeeming by remember { mutableStateOf(false) }
    var inviteFeedback by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    var isSyncing by remember { mutableStateOf(false) }
    var syncFeedback by remember { mutableStateOf<String?>(null) }
    var showLogoutConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        repository.fetchAndStoreProfile()
        fullName = repository.currentUserName().orEmpty()
        handle = repository.currentUserHandle().orEmpty()
        avatarUrl = repository.currentUserAvatarUrl()
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isUploadingAvatar = true
        profileFeedback = null
        scope.launch {
            // O uploader não renova o JWT; esta chamada passa pelo cliente que renova em 401.
            repository.fetchAndStoreProfile()
            avatarUploader.uploadAvatar(uri)
                .onSuccess { uploadedUrl ->
                    repository.updateProfile(avatarUrl = uploadedUrl)
                        .onSuccess { updated ->
                            avatarUrl = updated.avatarUrl ?: uploadedUrl
                            profileFeedback = "Foto atualizada." to false
                        }
                        .onFailure {
                            profileFeedback = avatarErrorMessage(it, "Erro ao salvar URL da foto.") to true
                        }
                }
                .onFailure {
                    profileFeedback = avatarErrorMessage(it, "Erro ao enviar foto.") to true
                }
            isUploadingAvatar = false
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Voltar",
                    tint = colorScheme.onBackground
                )
            }
            Text(
                text = "Perfil",
                style = MaterialTheme.typography.displaySmall,
                color = colorScheme.onBackground
            )
        }

        // Header card: avatar + name + handle + role badge
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = colorScheme.surface,
            border = BorderStroke(1.dp, colorScheme.outline)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                UserAvatar(
                    name = fullName.ifBlank { email },
                    avatarUrl = avatarUrl,
                    roleAccent = roleAccent,
                    size = 72.dp
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = fullName.ifBlank { "Usuário" },
                            style = MaterialTheme.typography.titleLarge,
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = roleAccent.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = if (isCoach) "Coach" else "Aluno",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = roleAccent,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (handle.isNotBlank()) {
                        Text(
                            text = "@${handle.removePrefix("@")}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (email.isNotBlank()) {
                        Text(
                            text = email,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isUploadingAvatar,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, colorScheme.outline),
                        modifier = Modifier.height(40.dp)
                    ) {
                        if (isUploadingAvatar) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = colorScheme.onSurface
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.CameraAlt,
                                contentDescription = null,
                                tint = colorScheme.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = if (isUploadingAvatar) "Enviando..." else "Alterar foto",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Dados do perfil
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = colorScheme.surface,
            border = BorderStroke(1.dp, colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Dados do perfil",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colorScheme.onSurface
                )

                ProfileTextField(
                    label = "Nome completo",
                    value = fullName,
                    onValueChange = {
                        fullName = it
                        profileFeedback = null
                    },
                    placeholder = "Seu nome"
                )

                ProfileTextField(
                    label = "@handle",
                    value = handle,
                    onValueChange = { raw ->
                        handle = raw.lowercase().filter { it.isLetterOrDigit() || it == '_' }.take(24)
                        profileFeedback = null
                    },
                    placeholder = "seuhandle"
                )

                profileFeedback?.let { (message, isError) ->
                    InlineBanner(message = message, isError = isError)
                }

                Button(
                    onClick = {
                        if (fullName.trim().length < 2) {
                            profileFeedback = "Informe seu nome completo." to true
                            return@Button
                        }
                        isSavingProfile = true
                        profileFeedback = null
                        scope.launch {
                            repository.updateProfile(fullName = fullName, handle = handle)
                                .onSuccess { updated ->
                                    fullName = updated.fullName
                                    handle = updated.handle.orEmpty()
                                    profileFeedback = "Perfil atualizado." to false
                                }
                                .onFailure {
                                    profileFeedback = (it.message ?: "Erro ao salvar perfil.") to true
                                }
                            isSavingProfile = false
                        }
                    },
                    enabled = !isSavingProfile,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = roleAccent,
                        contentColor = VittaColors.OnBrandLight
                    )
                ) {
                    if (isSavingProfile) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = VittaColors.OnBrandLight
                        )
                    } else {
                        Text("Salvar alterações", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Aparência e preferências
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = colorScheme.surface,
            border = BorderStroke(1.dp, colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "Aparência e preferências",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colorScheme.onSurface
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Tema",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = colorScheme.onSurfaceVariant
                    )
                    SegmentedSelector(
                        options = ThemeMode.entries.map { it to it.label },
                        selected = preferences.themeMode,
                        onSelect = { preferencesStorage.setThemeMode(it) }
                    )
                }

                HorizontalDivider(color = colorScheme.outline)

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Unidade de carga",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = colorScheme.onSurfaceVariant
                    )
                    SegmentedSelector(
                        options = WeightUnit.entries.map { it to it.label },
                        selected = preferences.weightUnit,
                        onSelect = { preferencesStorage.setWeightUnit(it) }
                    )
                }
            }
        }

        // Vínculo com coach (visível para aluno)
        if (!isCoach) {
            coach?.let { linked ->
                val coachName = linked.fullName.ifBlank { "Coach" }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = colorScheme.surface,
                    border = BorderStroke(1.dp, colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Seu coach",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colorScheme.onSurface
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            UserAvatar(
                                name = coachName,
                                avatarUrl = linked.avatarUrl,
                                roleAccent = colorScheme.secondary,
                                size = 48.dp,
                                // O nome ao lado já é lido.
                                modifier = Modifier.clearAndSetSemantics {}
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = coachName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                linked.handle?.takeIf { it.isNotBlank() }?.let {
                                    Text(
                                        text = "@${it.removePrefix("@")}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = colorScheme.surface,
                border = BorderStroke(1.dp, colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (coach != null) "Conectar com outro coach" else "Conectar com coach",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colorScheme.onSurface
                    )
                    Text(
                        text = "Digite o código de convite de 8 caracteres para vincular ou atualizar seu coach.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                    ProfileTextField(
                        label = "Código de convite",
                        value = inviteCode,
                        onValueChange = {
                            inviteCode = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(12)
                            inviteFeedback = null
                        },
                        placeholder = "EX: ABCD1234"
                    )
                    inviteFeedback?.let { (message, isError) ->
                        InlineBanner(message = message, isError = isError)
                    }
                    OutlinedButton(
                        onClick = {
                            if (inviteCode.length < 6) {
                                inviteFeedback = "Informe um código válido." to true
                                return@OutlinedButton
                            }
                            isRedeeming = true
                            inviteFeedback = null
                            scope.launch {
                                repository.redeemInvite(inviteCode)
                                    .onSuccess {
                                        inviteCode = ""
                                        inviteFeedback = "Coach conectado e treinos atualizados." to false
                                    }
                                    .onFailure {
                                        inviteFeedback = (it.message ?: "Não foi possível resgatar o convite.") to true
                                    }
                                isRedeeming = false
                            }
                        },
                        enabled = !isRedeeming,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colorScheme.outline)
                    ) {
                        if (isRedeeming) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = colorScheme.onSurface
                            )
                        } else {
                            Text("Conectar", color = colorScheme.onSurface, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }

        // Sincronização & Conta
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = colorScheme.surface,
            border = BorderStroke(1.dp, colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Sincronização e conta",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colorScheme.onSurface
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (pendingCount > 0) {
                            "$pendingCount sessão(ões) pendente(s)"
                        } else {
                            "Tudo sincronizado"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (pendingCount > 0) colorScheme.primary else colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = {
                            isSyncing = true
                            syncFeedback = null
                            scope.launch {
                                val syncRes = repository.syncPendingSessions()
                                if (!isCoach) {
                                    repository.refreshWorkouts()
                                }
                                syncFeedback = when (syncRes) {
                                    is SyncResult.Success -> "${syncRes.syncedCount} sessão(ões) enviada(s)."
                                    SyncResult.NothingToSync -> "Histórico atualizado."
                                    is SyncResult.Failure -> syncRes.message
                                }
                                SessionSyncWorker.enqueue(context)
                                isSyncing = false
                            }
                        },
                        enabled = !isSyncing,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, colorScheme.outline),
                        modifier = Modifier.height(48.dp)
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = colorScheme.onSurface
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Sync,
                                contentDescription = null,
                                tint = colorScheme.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Sincronizar agora", color = colorScheme.onSurface)
                    }
                }

                if (syncFeedback != null) {
                    Text(
                        text = syncFeedback.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                }

                HorizontalDivider(color = colorScheme.outline)

                TextButton(
                    onClick = {
                        if (pendingCount > 0 || activeSession != null) {
                            showLogoutConfirm = true
                        } else {
                            scope.launch {
                                repository.logout()
                                onLogout()
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Logout,
                        contentDescription = null,
                        tint = colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = "Sair da conta",
                        color = colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            containerColor = colorScheme.surface,
            title = { Text("Sair da conta?", color = colorScheme.onSurface) },
            text = {
                val warnings = listOfNotNull(
                    "Há um treino em andamento, que será apagado.".takeIf { activeSession != null },
                    ("Você tem $pendingCount treino(s) salvo(s) offline ainda não sincronizado(s). " +
                        "Se sair agora, esses dados locais serão apagados.").takeIf { pendingCount > 0 }
                )
                Text(
                    warnings.joinToString("\n\n"),
                    color = colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutConfirm = false
                        scope.launch {
                            repository.logout()
                            onLogout()
                        }
                    }
                ) {
                    Text("Sair mesmo assim", color = colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirm = false }) {
                    Text("Cancelar", color = colorScheme.onSurface)
                }
            }
        )
    }
}

private fun avatarErrorMessage(error: Throwable, fallback: String): String {
    if (error is CancellationException) throw error
    if (error is IOException) return "Sem conexão. Tente enviar a foto novamente."
    return error.message ?: fallback
}

@Composable
private fun ProfileTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(
                    text = placeholder,
                    color = colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colorScheme.onSurface),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colorScheme.surfaceVariant.copy(alpha = 0.65f),
                unfocusedContainerColor = colorScheme.surfaceVariant.copy(alpha = 0.4f),
                focusedBorderColor = colorScheme.onSurface.copy(alpha = 0.45f),
                unfocusedBorderColor = colorScheme.outline,
                cursorColor = colorScheme.primary
            )
        )
    }
}

@Composable
internal fun <T> SegmentedSelector(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = colorScheme.surfaceVariant.copy(alpha = 0.7f)
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEach { (value, label) ->
                val isSelected = value == selected
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSelected) colorScheme.surface else Color.Transparent,
                    border = if (isSelected) BorderStroke(1.dp, colorScheme.outline) else null,
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSelect(value) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (isSelected) colorScheme.onSurface else colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InlineBanner(message: String, isError: Boolean) {
    val colorScheme = MaterialTheme.colorScheme
    val fg = if (isError) colorScheme.error else VittaColors.Positive
    val bg = if (isError) colorScheme.error.copy(alpha = 0.08f) else fg.copy(alpha = 0.10f)
    val icon = if (isError) Icons.Outlined.ErrorOutline else Icons.Outlined.CheckCircle
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurface
            )
        }
    }
}
