package com.vitta.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vitta.app.R
import com.vitta.app.data.repository.WorkoutRepository
import com.vitta.app.ui.theme.VittaColors
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun LoginScreen(
    repository: WorkoutRepository,
    onAuthenticated: () -> Unit,
    onNavigateToSignup: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    fun submit() {
        if (isLoading) return
        if (email.isBlank() || password.isBlank()) {
            errorMessage = "Preencha email e senha."
            return
        }
        focusManager.clearFocus()
        isLoading = true
        errorMessage = null
        scope.launch {
            val result = repository.login(email, password)
            isLoading = false
            result.onSuccess { onAuthenticated() }
                .onFailure { errorMessage = it.message ?: "Erro ao entrar." }
        }
    }

    AuthContainer(
        title = "Entrar no Vitta",
        subtitle = "Acompanhe cada série, mesmo sem sinal",
        activeMode = AuthMode.LOGIN,
        onSelectMode = { mode ->
            if (mode == AuthMode.SIGNUP) onNavigateToSignup()
        }
    ) {
        LabeledAuthField(
            label = "Email",
            value = email,
            onValueChange = {
                email = it
                errorMessage = null
            },
            placeholder = "voce@email.com",
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next
            ),
            keyboardActions = KeyboardActions(
                onNext = { focusManager.moveFocus(FocusDirection.Down) }
            )
        )

        Spacer(modifier = Modifier.height(14.dp))

        LabeledAuthField(
            label = "Senha",
            value = password,
            onValueChange = {
                password = it
                errorMessage = null
            },
            placeholder = "Sua senha",
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = { submit() }
            ),
            trailingIcon = {
                IconButton(
                    onClick = { passwordVisible = !passwordVisible },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = if (passwordVisible) "Ocultar senha" else "Mostrar senha",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        )

        if (errorMessage != null) {
            Spacer(modifier = Modifier.height(14.dp))
            AuthBanner(message = errorMessage.orEmpty(), isError = true)
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = { submit() },
            enabled = !isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            } else {
                Text(
                    text = "Entrar",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }
}

@Composable
fun SignupScreen(
    repository: WorkoutRepository,
    onAuthenticated: () -> Unit,
    onNavigateToLogin: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var selectedRole by remember { mutableStateOf("student") }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    val roleAccent = if (selectedRole == "coach") {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.primary
    }

    fun submit() {
        if (isLoading) return
        if (fullName.trim().length < 2) {
            errorMessage = "Informe seu nome completo."
            return
        }
        if (email.isBlank() || password.length < 6) {
            errorMessage = "Informe um email válido e senha com 6+ caracteres."
            return
        }
        focusManager.clearFocus()
        isLoading = true
        errorMessage = null
        infoMessage = null
        scope.launch {
            val result = repository.signUp(fullName, email, password, role = selectedRole)
            isLoading = false
            result.onSuccess { message ->
                if (message == null) {
                    onAuthenticated()
                } else {
                    infoMessage = message
                }
            }.onFailure {
                errorMessage = it.message ?: "Erro ao criar conta."
            }
        }
    }

    AuthContainer(
        title = "Criar conta",
        subtitle = "Acompanhe cada série, mesmo sem sinal",
        activeMode = AuthMode.SIGNUP,
        onSelectMode = { mode ->
            if (mode == AuthMode.LOGIN) onNavigateToLogin()
        }
    ) {
        Text(
            text = "Como você vai usar o app?",
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RoleOptionCard(
                title = "Sou Aluno",
                subtitle = "Caderno de treino",
                icon = Icons.Outlined.FitnessCenter,
                accentColor = VittaColors.Orange,
                selected = selectedRole == "student",
                modifier = Modifier.weight(1f),
                onClick = {
                    selectedRole = "student"
                    errorMessage = null
                }
            )
            RoleOptionCard(
                title = "Sou Coach",
                subtitle = "Gerir turma",
                icon = Icons.Outlined.Groups,
                accentColor = MaterialTheme.colorScheme.secondary,
                selected = selectedRole == "coach",
                modifier = Modifier.weight(1f),
                onClick = {
                    selectedRole = "coach"
                    errorMessage = null
                }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        LabeledAuthField(
            label = "Nome completo",
            value = fullName,
            onValueChange = {
                fullName = it
                errorMessage = null
            },
            placeholder = "Seu nome",
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next
            ),
            keyboardActions = KeyboardActions(
                onNext = { focusManager.moveFocus(FocusDirection.Down) }
            )
        )

        Spacer(modifier = Modifier.height(14.dp))

        LabeledAuthField(
            label = "Email",
            value = email,
            onValueChange = {
                email = it
                errorMessage = null
            },
            placeholder = "voce@email.com",
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next
            ),
            keyboardActions = KeyboardActions(
                onNext = { focusManager.moveFocus(FocusDirection.Down) }
            )
        )

        Spacer(modifier = Modifier.height(14.dp))

        LabeledAuthField(
            label = "Senha",
            value = password,
            onValueChange = {
                password = it
                errorMessage = null
            },
            placeholder = "Mínimo de 6 caracteres",
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = { submit() }
            ),
            trailingIcon = {
                IconButton(
                    onClick = { passwordVisible = !passwordVisible },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = if (passwordVisible) "Ocultar senha" else "Mostrar senha",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        )

        if (errorMessage != null) {
            Spacer(modifier = Modifier.height(14.dp))
            AuthBanner(message = errorMessage.orEmpty(), isError = true)
        }
        if (infoMessage != null) {
            Spacer(modifier = Modifier.height(14.dp))
            AuthBanner(message = infoMessage.orEmpty(), isError = false)
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = { submit() },
            enabled = !isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = roleAccent,
                contentColor = VittaColors.OnBrandLight
            )
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = VittaColors.OnBrandLight
                )
            } else {
                Text(
                    text = if (selectedRole == "coach") "Criar conta de coach" else "Criar conta",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }
}

private enum class AuthMode { LOGIN, SIGNUP }

@Composable
private fun AuthContainer(
    title: String,
    subtitle: String,
    activeMode: AuthMode,
    onSelectMode: (AuthMode) -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .systemBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.ic_vitta_logo),
                    contentDescription = "Vitta",
                    modifier = Modifier.size(36.dp)
                )
                Spacer(modifier = Modifier.size(10.dp))
                Text(
                    text = "vitta",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colorScheme.onBackground
                )
            }
            MicroRadialSeal(
                color = colorScheme.onBackground.copy(alpha = 0.12f),
                accentColor = colorScheme.primary.copy(alpha = 0.20f),
                modifier = Modifier.size(36.dp)
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        Text(
            text = title,
            fontSize = 28.sp,
            lineHeight = 34.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.6).sp,
            color = colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(24.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = colorScheme.surface,
            border = BorderStroke(1.dp, colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                AuthSegmentedToggle(
                    activeMode = activeMode,
                    onSelectMode = onSelectMode
                )
                Spacer(modifier = Modifier.height(20.dp))
                content()
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "vitta · código aberto",
            style = MaterialTheme.typography.labelSmall,
            color = colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}

@Composable
private fun AuthSegmentedToggle(
    activeMode: AuthMode,
    onSelectMode: (AuthMode) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                AuthMode.LOGIN to "Entrar",
                AuthMode.SIGNUP to "Criar conta"
            ).forEach { (mode, label) ->
                val selected = mode == activeMode
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (selected) colorScheme.surface else Color.Transparent,
                    border = if (selected) BorderStroke(1.dp, colorScheme.outline) else null,
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelectMode(mode) }
                        )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (selected) colorScheme.onSurface else colorScheme.onSurfaceVariant,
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
private fun LabeledAuthField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: @Composable (() -> Unit)? = null
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(
                    text = placeholder,
                    color = colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            singleLine = true,
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            trailingIcon = trailingIcon,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colorScheme.onSurface),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colorScheme.surfaceVariant.copy(alpha = 0.65f),
                unfocusedContainerColor = colorScheme.surfaceVariant.copy(alpha = 0.45f),
                focusedBorderColor = colorScheme.onSurface.copy(alpha = 0.5f),
                unfocusedBorderColor = colorScheme.outline,
                cursorColor = colorScheme.primary
            )
        )
    }
}

@Composable
private fun RoleOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accentColor.copy(alpha = 0.10f) else colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) accentColor else colorScheme.outline
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accentColor else colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AuthBanner(
    message: String,
    isError: Boolean
) {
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
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun MicroRadialSeal(
    color: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxRadius = size.minDimension / 2f - 2f
        val lengths = listOf(0.85f, 0.65f, 0.95f, 0.72f, 0.88f, 0.60f, 0.92f, 0.75f, 0.82f, 0.68f, 0.90f, 0.70f)
        lengths.forEachIndexed { idx, ratio ->
            val angle = (idx * (2.0 * Math.PI / lengths.size))
            val start = Offset(
                x = center.x + (maxRadius * 0.32f * cos(angle)).toFloat(),
                y = center.y + (maxRadius * 0.32f * sin(angle)).toFloat()
            )
            val end = Offset(
                x = center.x + (maxRadius * ratio * cos(angle)).toFloat(),
                y = center.y + (maxRadius * ratio * sin(angle)).toFloat()
            )
            drawLine(
                color = if (idx % 4 == 0) accentColor else color,
                start = start,
                end = end,
                strokeWidth = 2.2f,
                cap = StrokeCap.Round
            )
        }
    }
}
