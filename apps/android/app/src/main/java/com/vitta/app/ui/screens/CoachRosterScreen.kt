package com.vitta.app.ui.screens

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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Refresh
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
import com.vitta.app.ui.theme.VittaColors
import com.vitta.app.util.CoachRosterFormatter
import kotlinx.coroutines.launch
import java.time.Instant

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoachRosterScreen(
    workoutRepository: WorkoutRepository,
    coachRepository: CoachRepository,
    onOpenStudent: (String) -> Unit,
    onOpenBuilder: (String?) -> Unit,
    onLogout: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current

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
            .background(VittaColors.Paper)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.ic_vitta_logo),
                    contentDescription = "Vitta",
                    modifier = Modifier.size(30.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "vitta",
                    style = MaterialTheme.typography.titleLarge,
                    color = VittaColors.Ink
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = VittaColors.Blue
                ) {
                    Text(
                        text = "coach",
                        color = VittaColors.Paper,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        showInviteSheet = true
                        loadInvites()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.PersonAdd,
                        contentDescription = "Convidar aluno",
                        tint = VittaColors.Ink
                    )
                }
                IconButton(onClick = { loadRoster() }) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Atualizar turma",
                        tint = VittaColors.Ink
                    )
                }
                IconButton(
                    onClick = {
                        scope.launch {
                            workoutRepository.logout()
                            onLogout()
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = "Sair",
                        tint = VittaColors.Ink
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(modifier = Modifier.padding(bottom = 6.dp)) {
                    Text(
                        text = "Sua turma",
                        style = MaterialTheme.typography.displaySmall,
                        color = VittaColors.Ink
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${students.size} ${if (students.size == 1) "aluno ativo" else "alunos ativos"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = VittaColors.MutedText
                    )
                }
            }

            if (errorMessage != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = VittaColors.SurfaceCard,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage.orEmpty(),
                            color = VittaColors.Error,
                            style = MaterialTheme.typography.bodyMedium,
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
                        CircularProgressIndicator(color = VittaColors.Ink)
                    }
                }
            } else if (students.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = VittaColors.SurfaceCard,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Nenhum aluno vinculado ainda",
                                style = MaterialTheme.typography.titleMedium,
                                color = VittaColors.Ink
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Gere um código de convite e envie para o seu aluno entrar na turma.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = VittaColors.MutedText
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = {
                                    showInviteSheet = true
                                    loadInvites()
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = VittaColors.Blue,
                                    contentColor = VittaColors.Paper
                                )
                            ) {
                                Icon(Icons.Default.PersonAdd, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Convidar aluno", fontWeight = FontWeight.Bold)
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
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = { onOpenBuilder(null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VittaColors.Ink,
                        contentColor = VittaColors.Paper
                    )
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Novo treino", fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    if (showInviteSheet) {
        ModalBottomSheet(
            onDismissRequest = { showInviteSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = VittaColors.Paper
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
                    color = VittaColors.Ink
                )
                Text(
                    text = "Compartilhe um código para que o aluno vincule a conta dele à sua turma.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = VittaColors.MutedText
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
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VittaColors.Blue,
                        contentColor = VittaColors.Paper
                    )
                ) {
                    if (isCreatingInvite) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = VittaColors.Paper
                        )
                    } else {
                        Text("Gerar código", fontWeight = FontWeight.Bold)
                    }
                }

                if (inviteFeedback != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = VittaColors.Volt
                    ) {
                        Text(
                            text = inviteFeedback.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = VittaColors.Ink,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                val activeInvites = invites.filter { invite ->
                    val notExpired = runCatching {
                        Instant.parse(invite.expiresAt).isAfter(Instant.now())
                    }.getOrDefault(false)
                    notExpired && invite.usesCount < invite.maxUses
                }
                if (isLoadingInvites) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = VittaColors.Ink)
                    }
                } else if (activeInvites.isEmpty()) {
                    Text(
                        text = "Nenhum código ativo no momento.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = VittaColors.MutedText
                    )
                } else {
                    activeInvites.take(5).forEach { invite ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = VittaColors.SurfaceCard,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = invite.code,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = VittaColors.Ink
                                    )
                                    Text(
                                        text = "Usos: ${invite.usesCount}/${invite.maxUses}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = VittaColors.MutedText
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        clipboardManager.setText(AnnotatedString(invite.code))
                                        inviteFeedback = "Código ${invite.code} copiado!"
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = "Copiar código",
                                        tint = VittaColors.Ink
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
    val cardColor = when (student.alertStatus) {
        "idle" -> VittaColors.Orange
        "pain" -> VittaColors.Volt
        else -> VittaColors.SurfaceCard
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
        shape = RoundedCornerShape(20.dp),
        color = cardColor,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = student.profile.fullName,
                    style = MaterialTheme.typography.titleLarge,
                    color = VittaColors.Ink
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (student.alertStatus == "ok") FontWeight.Normal else FontWeight.SemiBold
                    ),
                    color = VittaColors.Ink.copy(alpha = 0.85f)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(horizontalAlignment = Alignment.End) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(goalCount) { index ->
                        val filled = index < doneCount
                        Box(
                            modifier = Modifier
                                .size(width = 14.dp, height = 10.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .then(
                                    if (filled) {
                                        Modifier.background(VittaColors.Ink)
                                    } else {
                                        Modifier.border(
                                            width = 1.5.dp,
                                            color = VittaColors.Ink.copy(alpha = 0.55f),
                                            shape = RoundedCornerShape(4.dp)
                                        )
                                    }
                                )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "$doneCount/$goalCount na semana",
                    style = MaterialTheme.typography.labelMedium,
                    color = VittaColors.Ink.copy(alpha = 0.8f)
                )
            }
        }
    }
}
