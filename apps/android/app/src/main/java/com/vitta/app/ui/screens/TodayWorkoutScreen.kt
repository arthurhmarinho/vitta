package com.vitta.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vitta.app.R
import com.vitta.app.data.local.CachedWorkoutEntity
import com.vitta.app.data.repository.WorkoutRepository
import com.vitta.app.data.sync.SessionSyncWorker
import com.vitta.app.ui.theme.VittaColors
import com.vitta.app.util.VittaFormatters
import kotlinx.coroutines.launch

@Composable
fun TodayWorkoutScreen(
    repository: WorkoutRepository,
    onStartSession: (String) -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val workouts by repository.observeWorkouts().collectAsState(initial = emptyList())
    val activeSession by repository.observeActiveSession().collectAsState(initial = null)
    val pendingCount by repository.observePendingCount().collectAsState(initial = 0)
    val sinceIso = remember { VittaFormatters.startOfCurrentWeekIso() }
    val weeklyCompleted by repository.observeCompletedCountSince(sinceIso).collectAsState(initial = 0)

    var selectedWorkoutIndex by remember { mutableIntStateOf(0) }
    var isRefreshing by remember { mutableStateOf(false) }
    var isOffline by remember { mutableStateOf(false) }
    var syncNotice by remember { mutableStateOf<String?>(null) }

    var inviteCode by remember { mutableStateOf("") }
    var inviteError by remember { mutableStateOf<String?>(null) }
    var isRedeeming by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        isRefreshing = true
        val res = repository.refreshWorkouts()
        isOffline = res.isFailure
        isRefreshing = false
        SessionSyncWorker.enqueue(context)
    }

    val safeIndex = selectedWorkoutIndex.coerceIn(0, (workouts.size - 1).coerceAtLeast(0))
    val selectedWorkout: CachedWorkoutEntity? = workouts.getOrNull(safeIndex)
    val exercises by remember(selectedWorkout?.id) {
        if (selectedWorkout != null) {
            repository.observeExercises(selectedWorkout.id)
        } else {
            kotlinx.coroutines.flow.flowOf(emptyList())
        }
    }.collectAsState(initial = emptyList())

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VittaColors.Paper)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        // Topo: marca + data + badge sync + refresh + sair
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.ic_vitta_logo),
                    contentDescription = "Vitta",
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.size(10.dp))
                Text(
                    text = VittaFormatters.formatShortDate(),
                    style = MaterialTheme.typography.labelMedium,
                    color = VittaColors.MutedText
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                SyncBadge(
                    isOffline = isOffline,
                    pendingCount = pendingCount
                )
                IconButton(
                    onClick = {
                        scope.launch {
                            isRefreshing = true
                            syncNotice = null
                            val res = repository.refreshWorkouts()
                            isOffline = res.isFailure
                            if (res.isFailure) {
                                syncNotice = "Sem conexão — mostrando cache local."
                            }
                            SessionSyncWorker.enqueue(context)
                            isRefreshing = false
                        }
                    },
                    enabled = !isRefreshing
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = VittaColors.Ink
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Atualizar",
                            tint = VittaColors.Ink
                        )
                    }
                }
                IconButton(
                    onClick = {
                        if (pendingCount > 0) {
                            showLogoutConfirm = true
                        } else {
                            scope.launch {
                                repository.logout()
                                onLogout()
                            }
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                        contentDescription = "Sair",
                        tint = VittaColors.Ink
                    )
                }
            }
        }

        if (syncNotice != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = syncNotice.orEmpty(),
                style = MaterialTheme.typography.labelMedium,
                color = VittaColors.MutedText
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        if (selectedWorkout == null) {
            // Sem treinos ainda — card "Conectar com seu coach"
            Text(
                text = "Bem-vindo ao Vitta.",
                style = MaterialTheme.typography.displaySmall,
                color = VittaColors.Ink
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Ainda não há treinos atribuídos para você.",
                style = MaterialTheme.typography.bodyMedium,
                color = VittaColors.MutedText
            )
            Spacer(modifier = Modifier.height(24.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = VittaColors.SurfaceCard,
                border = BorderStroke(1.dp, VittaColors.MonoMuted)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Conectar com seu coach",
                        style = MaterialTheme.typography.titleLarge,
                        color = VittaColors.Ink
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Digite o código de convite de 8 caracteres que seu coach enviou.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = VittaColors.MutedText
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedTextField(
                        value = inviteCode,
                        onValueChange = {
                            inviteCode = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(12)
                            inviteError = null
                        },
                        label = { Text("Código de convite") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = VittaColors.Ink,
                            unfocusedBorderColor = VittaColors.MonoMuted,
                            focusedLabelColor = VittaColors.Ink,
                            cursorColor = VittaColors.Orange
                        )
                    )
                    if (inviteError != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = inviteError.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = VittaColors.Error
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            if (inviteCode.length < 6) {
                                inviteError = "Informe um código válido."
                                return@Button
                            }
                            isRedeeming = true
                            inviteError = null
                            scope.launch {
                                val res = repository.redeemInvite(inviteCode)
                                isRedeeming = false
                                res.onSuccess {
                                    inviteCode = ""
                                    isOffline = false
                                }.onFailure {
                                    inviteError = it.message ?: "Não foi possível resgatar o convite."
                                }
                            }
                        },
                        enabled = !isRedeeming,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VittaColors.Orange,
                            contentColor = VittaColors.Paper
                        )
                    ) {
                        if (isRedeeming) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = VittaColors.Paper
                            )
                        } else {
                            Text("Conectar", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            // Aluno com treinos em cache
            Text(
                text = "Hoje é dia de\n${selectedWorkout.title}",
                style = MaterialTheme.typography.displaySmall,
                color = VittaColors.Ink
            )

            if (workouts.size > 1) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    workouts.forEachIndexed { index, workout ->
                        val isSelected = index == safeIndex
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isSelected) VittaColors.Ink else VittaColors.SurfaceCard,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) VittaColors.Ink else VittaColors.MonoMuted
                            ),
                            modifier = Modifier.clickable { selectedWorkoutIndex = index }
                        ) {
                            Text(
                                text = workout.title,
                                color = if (isSelected) VittaColors.Paper else VittaColors.Ink,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Card escuro de progresso semanal
            val weeklyGoal = 4
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = VittaColors.Ink
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Semana: $weeklyCompleted de $weeklyGoal treinos feitos",
                            style = MaterialTheme.typography.titleMedium,
                            color = VittaColors.Paper
                        )
                        if (selectedWorkout.estimatedMinutes != null) {
                            Text(
                                text = "${selectedWorkout.estimatedMinutes} min",
                                style = MaterialTheme.typography.labelMedium,
                                color = VittaColors.Volt
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        repeat(weeklyGoal) { idx ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        if (idx < weeklyCompleted) VittaColors.Volt
                                        else VittaColors.Paper.copy(alpha = 0.2f)
                                    )
                            )
                        }
                    }
                }
            }

            if (!selectedWorkout.coachNote.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = VittaColors.Volt
                ) {
                    Text(
                        text = "${selectedWorkout.coachName}: \"${selectedWorkout.coachNote}\"",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = VittaColors.Ink,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Lista de exercícios
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = VittaColors.SurfaceCard,
                border = BorderStroke(1.dp, VittaColors.MonoMuted)
            ) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    exercises.forEachIndexed { idx, ex ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ex.exerciseName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = VittaColors.Ink
                                )
                                if (ex.muscleGroup.isNotBlank()) {
                                    Text(
                                        text = ex.muscleGroup,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = VittaColors.MutedText
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.size(12.dp))
                            val loadPart = ex.targetLoadKg?.let {
                                " · ${VittaFormatters.formatLoadWithUnit(it)}"
                            }.orEmpty()
                            Text(
                                text = "${ex.targetSets}×${ex.targetReps}$loadPart",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = VittaColors.Ink
                            )
                        }
                        if (idx < exercises.lastIndex) {
                            HorizontalDivider(
                                color = VittaColors.MonoMuted.copy(alpha = 0.6f),
                                modifier = Modifier.padding(horizontal = 18.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            val buttonLabel = if (activeSession != null) "Retomar treino →" else "Começar →"
            Button(
                onClick = {
                    scope.launch {
                        val session = repository.startOrResumeSession(selectedWorkout)
                        onStartSession(session.id)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = VittaColors.Orange,
                    contentColor = VittaColors.Paper
                )
            ) {
                Text(
                    text = buttonLabel,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }

    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            title = { Text("Treinos pendentes") },
            text = {
                Text(
                    "Você tem $pendingCount treino(s) salvo(s) offline ainda não sincronizado(s). " +
                        "Se sair agora, esses dados locais serão apagados."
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
                    Text("Sair mesmo assim", color = VittaColors.Error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirm = false }) {
                    Text("Cancelar", color = VittaColors.Ink)
                }
            }
        )
    }
}

@Composable
private fun SyncBadge(
    isOffline: Boolean,
    pendingCount: Int
) {
    val (label, bg, fg, icon) = when {
        pendingCount > 0 -> Quadruple(
            "$pendingCount pendente(s)",
            VittaColors.Volt,
            VittaColors.Ink,
            Icons.Default.Sync
        )
        isOffline -> Quadruple(
            "Offline",
            VittaColors.MonoMuted,
            VittaColors.Ink,
            Icons.Default.CloudOff
        )
        else -> Quadruple(
            "Sincronizado",
            VittaColors.SurfaceCard,
            VittaColors.MutedText,
            Icons.Default.CloudDone
        )
    }

    Surface(
        shape = CircleShape,
        color = bg,
        border = BorderStroke(1.dp, VittaColors.MonoMuted.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = fg
            )
        }
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
