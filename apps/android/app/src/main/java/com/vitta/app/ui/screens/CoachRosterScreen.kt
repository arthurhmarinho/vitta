package com.vitta.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vitta.app.R
import com.vitta.app.data.remote.CoachInviteDto
import com.vitta.app.data.remote.StudentRosterDto
import com.vitta.app.data.repository.CoachRepository
import com.vitta.app.data.repository.WorkoutRepository
import com.vitta.app.ui.components.UserAvatar
import com.vitta.app.ui.theme.VittaColors
import com.vitta.app.util.CoachRosterFormatter
import kotlinx.coroutines.launch
import com.vitta.app.util.VittaFormatters
import java.time.Instant

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoachRosterScreen(
    workoutRepository: WorkoutRepository,
    coachRepository: CoachRepository,
    onOpenStudent: (String) -> Unit,
    onOpenBuilder: (String?) -> Unit,
    onOpenProfile: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current
    val colorScheme = MaterialTheme.colorScheme

    var students by remember { mutableStateOf<List<StudentRosterDto>>(emptyList()) }
    var invites by remember { mutableStateOf<List<CoachInviteDto>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var showInviteSheet by remember { mutableStateOf(false) }
    var isLoadingInvites by remember { mutableStateOf(false) }
    var isCreatingInvite by remember { mutableStateOf(false) }
    var inviteFeedback by remember { mutableStateOf<String?>(null) }

    fun loadRoster() {
        isLoading = true
        errorMessage = null
        scope.launch {
            coachRepository.getStudents("active")
                .onSuccess { students = it }
                .onFailure { errorMessage = it.message ?: "Erro ao carregar turma." }
            isLoading = false
        }
    }

    fun loadInvites() {
        isLoadingInvites = true
        inviteFeedback = null
        scope.launch {
            coachRepository.getInvites()
                .onSuccess { invites = it }
                .onFailure { inviteFeedback = it.message ?: "Erro ao carregar convites." }
            isLoadingInvites = false
        }
    }

    LaunchedEffect(Unit) {
        loadRoster()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.ic_vitta_logo),
                    contentDescription = "Vitta",
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "vitta",
                    style = MaterialTheme.typography.titleLarge,
                    color = colorScheme.onBackground
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = colorScheme.secondary.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "coach",
                        color = colorScheme.secondary,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        showInviteSheet = true
                        loadInvites()
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PersonAdd,
                        contentDescription = "Convidar aluno",
                        tint = colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { loadRoster() },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "Atualizar turma",
                        tint = colorScheme.onSurfaceVariant
                    )
                }
                UserAvatar(
                    name = workoutRepository.currentUserName() ?: workoutRepository.currentUserEmail(),
                    avatarUrl = workoutRepository.currentUserAvatarUrl(),
                    roleAccent = colorScheme.secondary,
                    size = 34.dp,
                    onClick = onOpenProfile
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(modifier = Modifier.padding(bottom = 4.dp)) {
                    Text(
                        text = "Sua turma",
                        style = MaterialTheme.typography.displaySmall,
                        color = colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${students.size} ${if (students.size == 1) "aluno ativo" else "alunos ativos"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }

            if (errorMessage != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colorScheme.error.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, colorScheme.error.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage.orEmpty(),
                            color = colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            if (isLoading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = colorScheme.secondary)
                    }
                }
            } else if (students.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colorScheme.surface,
                        border = BorderStroke(1.dp, colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Nenhum aluno vinculado ainda",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Gere um código de convite e envie para o seu aluno entrar na turma.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = {
                                    showInviteSheet = true
                                    loadInvites()
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colorScheme.secondary,
                                    contentColor = VittaColors.OnBrandLight
                                ),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Outlined.PersonAdd, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Convidar aluno", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            } else {
                items(students, key = { it.linkId }) { student ->
                    StudentStatusCard(
                        student = student,
                        onClick = { onOpenStudent(student.studentId) }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = { onOpenBuilder(null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.onSurface,
                        contentColor = colorScheme.surface
                    )
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Novo treino", fontWeight = FontWeight.SemiBold)
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    if (showInviteSheet) {
        ModalBottomSheet(
            onDismissRequest = { showInviteSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Convidar alunos",
                    style = MaterialTheme.typography.titleLarge,
                    color = colorScheme.onSurface
                )
                Text(
                    text = "Compartilhe um código para que o aluno vincule a conta dele à sua turma.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant
                )

                Button(
                    onClick = {
                        isCreatingInvite = true
                        inviteFeedback = null
                        scope.launch {
                            coachRepository.createInvite()
                                .onSuccess { invite ->
                                    invites = listOf(invite) + invites
                                    clipboardManager.setText(AnnotatedString(invite.code))
                                    inviteFeedback = "Código ${invite.code} gerado e copiado!"
                                }
                                .onFailure {
                                    inviteFeedback = it.message ?: "Erro ao gerar convite."
                                }
                            isCreatingInvite = false
                        }
                    },
                    enabled = !isCreatingInvite,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.secondary,
                        contentColor = VittaColors.OnBrandLight
                    )
                ) {
                    if (isCreatingInvite) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = VittaColors.OnBrandLight
                        )
                    } else {
                        Text("Gerar código", fontWeight = FontWeight.SemiBold)
                    }
                }

                if (inviteFeedback != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, colorScheme.outline)
                    ) {
                        Text(
                            text = inviteFeedback.orEmpty(),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                val activeInvites = invites.filter { invite ->
                    val notExpired =
                        VittaFormatters.parseInstant(invite.expiresAt)?.isAfter(Instant.now()) == true
                    notExpired && invite.usesCount < invite.maxUses
                }
                if (isLoadingInvites) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = colorScheme.secondary)
                    }
                } else if (activeInvites.isEmpty()) {
                    Text(
                        text = "Nenhum código ativo no momento.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                } else {
                    activeInvites.take(5).forEach { invite ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = invite.code,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Usos: ${invite.usesCount}/${invite.maxUses}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        clipboardManager.setText(AnnotatedString(invite.code))
                                        inviteFeedback = "Código ${invite.code} copiado!"
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ContentCopy,
                                        contentDescription = "Copiar código",
                                        tint = colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudentStatusCard(
    student: StudentRosterDto,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val accentBorder = when (student.alertStatus) {
        "idle" -> colorScheme.primary.copy(alpha = 0.55f)
        "pain" -> colorScheme.error.copy(alpha = 0.55f)
        else -> colorScheme.outline
    }
    val statusBadge = when (student.alertStatus) {
        "idle" -> "parado" to colorScheme.primary
        "pain" -> "dor" to colorScheme.error
        else -> null
    }
    val subtitleText = CoachRosterFormatter.formatRelativeSession(
        lastSessionIso = student.lastSessionAt,
        alertStatus = student.alertStatus,
        latestPainNote = student.latestPainNote
    )
    val (doneCount, goalCount) = CoachRosterFormatter.clampedWeeklyProgress(
        sessionsThisWeek = student.sessionsThisWeek,
        weeklyGoal = student.weeklyGoal
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colorScheme.surface,
        border = BorderStroke(1.dp, accentBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = student.profile.fullName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colorScheme.onSurface
                    )
                    if (statusBadge != null) {
                        val (label, badgeColor) = statusBadge
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = badgeColor.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = badgeColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(horizontalAlignment = Alignment.End) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(goalCount) { index ->
                        val filled = index < doneCount
                        Box(
                            modifier = Modifier
                                .size(width = 12.dp, height = 8.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .then(
                                    if (filled) {
                                        Modifier.background(colorScheme.secondary)
                                    } else {
                                        Modifier.border(
                                            width = 1.dp,
                                            color = colorScheme.outline,
                                            shape = RoundedCornerShape(3.dp)
                                        )
                                    }
                                )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = "$doneCount/$goalCount sem",
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
