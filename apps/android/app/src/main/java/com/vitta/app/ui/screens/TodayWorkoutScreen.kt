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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.vitta.app.data.local.CachedWorkoutExerciseEntity
import com.vitta.app.data.local.WeightUnit
import com.vitta.app.data.repository.WorkoutRepository
import com.vitta.app.data.sync.SessionSyncWorker
import com.vitta.app.ui.components.UserAvatar
import com.vitta.app.ui.theme.VittaColors
import com.vitta.app.util.VittaFormatters
import com.vitta.app.util.WorkoutSchedule
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

@Composable
fun TodayWorkoutScreen(
    repository: WorkoutRepository,
    weightUnit: WeightUnit,
    weeklyGoal: Int?,
    onStartSession: (String) -> Unit,
    onOpenProfile: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colorScheme = MaterialTheme.colorScheme

    val workouts by repository.observeWorkouts().collectAsState(initial = emptyList())
    val activeSession by repository.observeActiveSession().collectAsState(initial = null)
    val pendingCount by repository.observePendingCount().collectAsState(initial = 0)
    val completedSessions by repository.observeCompletedSessions().collectAsState(initial = emptyList())
    val sinceIso = remember { VittaFormatters.startOfCurrentWeekIso() }
    val weeklyCompleted by repository.observeCompletedCountSince(sinceIso).collectAsState(initial = 0)

    var selectedWorkoutId by rememberSaveable { mutableStateOf<String?>(null) }
    var isRefreshing by remember { mutableStateOf(false) }
    var isOffline by remember { mutableStateOf(false) }
    var syncNotice by remember { mutableStateOf<String?>(null) }

    var inviteCode by remember { mutableStateOf("") }
    var inviteError by remember { mutableStateOf<String?>(null) }
    var isRedeeming by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        isRefreshing = true
        val res = repository.refreshWorkouts()
        isOffline = res.isFailure
        isRefreshing = false
        SessionSyncWorker.enqueue(context)
    }

    val schedule = remember(workouts, completedSessions) {
        WorkoutSchedule.build(workouts, completedSessions)
    }
    // Sessão em andamento > escolha manual > próximo sugerido.
    val selectedWorkout: CachedWorkoutEntity? =
        workouts.find { it.id == activeSession?.workoutId }
            ?: workouts.find { it.id == selectedWorkoutId }
            ?: workouts.find { it.id == schedule.nextId }
    val exercises by remember(selectedWorkout?.id) {
        if (selectedWorkout != null) repository.observeExercises(selectedWorkout.id)
        else flowOf(emptyList())
    }.collectAsState(initial = emptyList())

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        // Header limpo: logo 28dp + data + ponto sync + refresh + avatar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_vitta_logo),
                    contentDescription = "Vitta",
                    modifier = Modifier.size(28.dp)
                )
                Column {
                    Text(
                        text = VittaFormatters.formatShortDate(),
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.onSurface
                    )
                    SyncDotStatus(isOffline = isOffline, pendingCount = pendingCount)
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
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
                    enabled = !isRefreshing,
                    modifier = Modifier.size(48.dp)
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = colorScheme.onSurface
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Atualizar",
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                UserAvatar(
                    name = repository.currentUserName() ?: repository.currentUserEmail(),
                    avatarUrl = repository.currentUserAvatarUrl(),
                    roleAccent = colorScheme.primary,
                    size = 34.dp,
                    onClick = onOpenProfile
                )
            }
        }

        if (syncNotice != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = syncNotice.orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        if (selectedWorkout == null) {
            Text(
                text = "Bem-vindo ao Vitta.",
                style = MaterialTheme.typography.displaySmall,
                color = colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Ainda não há treinos atribuídos para você.",
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(22.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = colorScheme.surface,
                border = BorderStroke(1.dp, colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Conectar com seu coach",
                        style = MaterialTheme.typography.titleLarge,
                        color = colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Digite o código de convite de 8 caracteres que seu coach enviou.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    OutlinedTextField(
                        value = inviteCode,
                        onValueChange = {
                            inviteCode = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(12)
                            inviteError = null
                        },
                        placeholder = { Text("EX: ABCD1234") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            unfocusedContainerColor = colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            focusedBorderColor = colorScheme.onSurface.copy(alpha = 0.45f),
                            unfocusedBorderColor = colorScheme.outline,
                            cursorColor = colorScheme.primary
                        )
                    )
                    if (inviteError != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = inviteError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.error
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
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
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colorScheme.primary,
                            contentColor = colorScheme.onPrimary
                        )
                    ) {
                        if (isRedeeming) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = colorScheme.onPrimary
                            )
                        } else {
                            Text("Conectar", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        } else {
            Text(
                text = if (schedule.trainedToday && activeSession == null) {
                    "Treino de hoje feito.\nPróximo: ${selectedWorkout.title}"
                } else {
                    "Hoje é dia de\n${activeSession?.title ?: selectedWorkout.title}"
                },
                style = MaterialTheme.typography.displaySmall,
                color = colorScheme.onBackground
            )

            if (workouts.size > 1) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    schedule.workouts.forEach { status ->
                        val workout = status.workout
                        val isSelected = workout.id == selectedWorkout.id
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isSelected) colorScheme.onSurface else colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) colorScheme.onSurface else colorScheme.outline
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                // Com sessão em andamento o botão só retoma aquela.
                                .clickable(enabled = activeSession == null) {
                                    selectedWorkoutId = workout.id
                                }
                        ) {
                            Text(
                                text = if (status.doneThisWeek) "✓ ${workout.title}" else workout.title,
                                color = if (isSelected) colorScheme.surface else colorScheme.onSurface,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.heightIn(min = 48.dp)
                                    .wrapContentHeight()
                                    .padding(horizontal = 14.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Card minimalista hairline de meta semanal
            val goal = weeklyGoal?.coerceIn(1, 7)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = colorScheme.surface,
                border = BorderStroke(1.dp, colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when {
                                goal != null -> "Semana · $weeklyCompleted de $goal"
                                weeklyCompleted == 1 -> "Semana · 1 treino"
                                else -> "Semana · $weeklyCompleted treinos"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colorScheme.onSurface
                        )
                        if (selectedWorkout.estimatedMinutes != null) {
                            Text(
                                text = "${selectedWorkout.estimatedMinutes} min",
                                style = MaterialTheme.typography.labelMedium,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (goal != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        LinearProgressIndicator(
                            progress = { (weeklyCompleted.toFloat() / goal).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = colorScheme.primary,
                            trackColor = colorScheme.surfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Definido pelo seu coach",
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (!selectedWorkout.coachNote.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = colorScheme.primary.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.22f))
                ) {
                    Text(
                        text = "${selectedWorkout.coachName}: \"${selectedWorkout.coachNote}\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurface,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            ExerciseListCard(exercises, weightUnit)

            Spacer(modifier = Modifier.height(20.dp))

            val buttonLabel = if (activeSession != null) "Retomar treino" else "Começar treino"
            Button(
                onClick = {
                    scope.launch {
                        val session = repository.startOrResumeSession(selectedWorkout)
                        // A escolha manual vale até começar; depois volta à sugestão.
                        selectedWorkoutId = null
                        onStartSession(session.id)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorScheme.primary,
                    contentColor = colorScheme.onPrimary
                )
            ) {
                Text(
                    text = buttonLabel,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/** Lista de exercícios com índice mono 01, 02. Usada em Hoje e em Treinos. */
@Composable
internal fun ExerciseListCard(
    exercises: List<CachedWorkoutExerciseEntity>,
    weightUnit: WeightUnit
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colorScheme.surface,
        border = BorderStroke(1.dp, colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(vertical = 4.dp)) {
            exercises.forEachIndexed { idx, ex ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = (idx + 1).toString().padStart(2, '0'),
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(26.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = ex.exerciseName,
                            style = MaterialTheme.typography.titleMedium,
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (ex.muscleGroup.isNotBlank()) {
                            Text(
                                text = ex.muscleGroup,
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.size(12.dp))
                    val loadPart = ex.targetLoadKg?.let {
                        " · ${VittaFormatters.formatLoadWithUnit(it, weightUnit)}"
                    }.orEmpty()
                    Text(
                        text = "${ex.targetSets}×${ex.targetReps}$loadPart",
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.onSurface
                    )
                }
                if (idx < exercises.lastIndex) {
                    HorizontalDivider(
                        color = colorScheme.outline,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SyncDotStatus(
    isOffline: Boolean,
    pendingCount: Int
) {
    val colorScheme = MaterialTheme.colorScheme
    val (dotColor, label) = when {
        pendingCount > 0 -> colorScheme.primary to "$pendingCount pendente${if (pendingCount == 1) "" else "s"}"
        isOffline -> colorScheme.onSurfaceVariant to "Offline"
        else -> VittaColors.Positive to "Sincronizado"
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colorScheme.onSurfaceVariant
        )
    }
}
