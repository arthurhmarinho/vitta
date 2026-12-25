package com.vitta.app.ui.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.lifecycle.viewmodel.compose.viewModel
import com.vitta.app.ui.screens.CoachBuilderViewModel
import com.vitta.app.ui.screens.CoachWorkoutsScreen
import com.vitta.app.ui.screens.CoachWorkoutsViewModel
import com.vitta.app.data.local.UserPreferencesStorage
import com.vitta.app.data.remote.SupabaseStorageUploader
import com.vitta.app.data.repository.CoachRepository
import com.vitta.app.data.repository.ImportRepository
import com.vitta.app.ui.screens.ImportWorkoutsScreen
import com.vitta.app.data.repository.WorkoutRepository
import com.vitta.app.ui.screens.CoachRosterScreen
import com.vitta.app.ui.screens.CoachStudentDetailScreen
import com.vitta.app.ui.screens.CoachWorkoutBuilderScreen
import com.vitta.app.ui.screens.ExerciseNotebookScreen
import com.vitta.app.ui.screens.LoginScreen
import com.vitta.app.ui.screens.ProfileScreen
import com.vitta.app.ui.screens.SignupScreen
import com.vitta.app.ui.screens.StudentProgressScreen
import com.vitta.app.ui.screens.StudentWorkoutsScreen
import com.vitta.app.ui.screens.TodayWorkoutScreen
import com.vitta.app.ui.screens.WorkoutCompleteScreen
import com.vitta.app.ui.screens.WorkoutExecutionScreen

object VittaRoutes {
    const val LOGIN = "login"
    const val SIGNUP = "signup"

    // Student routes
    const val HOME = "home"
    const val WORKOUTS = "workouts"
    const val NOTEBOOK = "notebook"
    const val PROGRESS = "progress"
    const val PROFILE = "profile"
    const val EXECUTE = "execute/{sessionId}"
    const val COMPLETE = "complete/{sessionId}"
    const val HISTORY = "history/{sessionId}"

    // Coach routes
    const val COACH_ROSTER = "coach_roster"
    const val COACH_WORKOUTS = "coach_workouts"
    const val COACH_BUILDER = "coach_builder?studentId={studentId}&workoutId={workoutId}"
    const val COACH_STUDENT_DETAIL = "coach_student_detail/{studentId}?workoutsTab={workoutsTab}"

    const val IMPORT = "import"
    const val COACH_IMPORT = "coach_import/{studentId}"

    fun coachImport(studentId: String) = "coach_import/$studentId"
    fun execute(sessionId: String) = "execute/$sessionId"
    fun complete(sessionId: String) = "complete/$sessionId"
    fun history(sessionId: String) = "history/$sessionId"
    fun coachStudentDetail(studentId: String, workoutsTab: Boolean = false) =
        "coach_student_detail/$studentId?workoutsTab=$workoutsTab"
    fun coachBuilder(studentId: String? = null, workoutId: String? = null): String {
        val args = listOfNotNull(
            studentId?.takeIf { it.isNotBlank() }?.let { "studentId=$it" },
            workoutId?.let { "workoutId=$it" }
        )
        return if (args.isEmpty()) "coach_builder" else "coach_builder?" + args.joinToString("&")
    }
}

/** Treino recém-criado, devolvido pelo montador à tela de onde veio. */
private const val SAVED_WORKOUT = "savedWorkoutId"

private data class BottomTab(
    val route: String,
    val baseRoute: String,
    val label: String,
    val icon: ImageVector
)

private val studentTabs = listOf(
    BottomTab(VittaRoutes.HOME, VittaRoutes.HOME, "Hoje", Icons.Outlined.FitnessCenter),
    BottomTab(VittaRoutes.WORKOUTS, VittaRoutes.WORKOUTS, "Treinos", Icons.Outlined.Checklist),
    BottomTab(VittaRoutes.NOTEBOOK, VittaRoutes.NOTEBOOK, "Caderno", Icons.Outlined.Book),
    BottomTab(VittaRoutes.PROGRESS, VittaRoutes.PROGRESS, "Progresso", Icons.Outlined.BarChart)
)

private val coachTabs = listOf(
    BottomTab(VittaRoutes.COACH_ROSTER, VittaRoutes.COACH_ROSTER, "Turma", Icons.Outlined.Groups),
    BottomTab(VittaRoutes.COACH_WORKOUTS, VittaRoutes.COACH_WORKOUTS, "Treinos", Icons.Outlined.Checklist)
)

@Composable
fun VittaApp(
    repository: WorkoutRepository,
    coachRepository: CoachRepository,
    importRepository: ImportRepository,
    preferencesStorage: UserPreferencesStorage,
    avatarUploader: SupabaseStorageUploader,
    isDarkTheme: Boolean
) {
    val navController = rememberNavController()
    val preferences by preferencesStorage.preferences.collectAsState()
    val weeklyGoal by repository.weeklyGoal.collectAsState()
    val colorScheme = MaterialTheme.colorScheme

    val startDestination = when {
        !repository.isLoggedIn() -> VittaRoutes.LOGIN
        repository.isCoach() -> VittaRoutes.COACH_ROSTER
        else -> VittaRoutes.HOME
    }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val isCoachUser = repository.isCoach()
    val isStudentTab = !isCoachUser && currentRoute in setOf(
        VittaRoutes.HOME,
        VittaRoutes.WORKOUTS,
        VittaRoutes.NOTEBOOK,
        VittaRoutes.PROGRESS
    )
    val isCoachTab = isCoachUser && currentRoute in setOf(
        VittaRoutes.COACH_ROSTER,
        VittaRoutes.COACH_WORKOUTS
    )
    val showBottomBar = isStudentTab || isCoachTab
    val activeTabs = if (isCoachUser) coachTabs else studentTabs
    val activePopUpRoot = if (isCoachUser) VittaRoutes.COACH_ROSTER else VittaRoutes.HOME
    val activeAccent = if (isCoachUser) colorScheme.secondary else colorScheme.primary

    val onAuthSuccess: () -> Unit = {
        val target = if (repository.isCoach()) VittaRoutes.COACH_ROSTER else VittaRoutes.HOME
        navController.navigate(target) {
            popUpTo(0) { inclusive = true }
        }
    }

    val onNavigateToProfile: () -> Unit = {
        navController.navigate(VittaRoutes.PROFILE) { launchSingleTop = true }
    }

    Scaffold(
        containerColor = colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                Column {
                    HorizontalDivider(color = colorScheme.outline, thickness = 1.dp)
                    NavigationBar(
                        containerColor = colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        activeTabs.forEach { tab ->
                            val selected = currentRoute == tab.baseRoute
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (!selected) {
                                        navController.navigate(tab.route) {
                                            popUpTo(activePopUpRoot) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                        )
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = activeAccent,
                                    selectedTextColor = colorScheme.onSurface,
                                    indicatorColor = colorScheme.surfaceVariant,
                                    unselectedIconColor = colorScheme.onSurfaceVariant,
                                    unselectedTextColor = colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = if (showBottomBar) Modifier.padding(bottom = innerPadding.calculateBottomPadding()) else Modifier
        ) {
            composable(VittaRoutes.LOGIN) {
                LoginScreen(
                    repository = repository,
                    onAuthenticated = onAuthSuccess,
                    onNavigateToSignup = {
                        navController.navigate(VittaRoutes.SIGNUP)
                    }
                )
            }
            composable(VittaRoutes.SIGNUP) {
                SignupScreen(
                    repository = repository,
                    onAuthenticated = onAuthSuccess,
                    onNavigateToLogin = {
                        navController.popBackStack()
                    }
                )
            }

            // Student routes
            composable(VittaRoutes.HOME) {
                TodayWorkoutScreen(
                    repository = repository,
                    weightUnit = preferences.weightUnit,
                    weeklyGoal = weeklyGoal,
                    onStartSession = { sessionId ->
                        navController.navigate(VittaRoutes.execute(sessionId))
                    },
                    onOpenProfile = onNavigateToProfile
                )
            }
            composable(VittaRoutes.WORKOUTS) {
                StudentWorkoutsScreen(
                    repository = repository,
                    weightUnit = preferences.weightUnit,
                    weeklyGoal = weeklyGoal,
                    onStartSession = { sessionId ->
                        navController.navigate(VittaRoutes.execute(sessionId))
                    },
                    onOpenSession = { sessionId ->
                        navController.navigate(VittaRoutes.history(sessionId))
                    },
                    onImport = { navController.navigate(VittaRoutes.IMPORT) },
                    onOpenProfile = onNavigateToProfile
                )
            }
            composable(VittaRoutes.NOTEBOOK) {
                ExerciseNotebookScreen(
                    repository = repository,
                    weightUnit = preferences.weightUnit,
                    onNavigateToProfile = onNavigateToProfile
                )
            }
            composable(VittaRoutes.PROGRESS) {
                StudentProgressScreen(
                    repository = repository,
                    weightUnit = preferences.weightUnit,
                    weeklyGoal = weeklyGoal,
                    isDarkTheme = isDarkTheme,
                    onNavigateToProfile = onNavigateToProfile,
                    onGoToToday = {
                        navController.navigate(VittaRoutes.HOME) {
                            popUpTo(VittaRoutes.HOME) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
            composable(VittaRoutes.PROFILE) {
                ProfileScreen(
                    repository = repository,
                    preferencesStorage = preferencesStorage,
                    avatarUploader = avatarUploader,
                    // Com a rota explícita, um toque duplo na seta não esvazia a pilha.
                    onBack = { navController.popBackStack(VittaRoutes.PROFILE, inclusive = true) },
                    onLogout = {
                        navController.navigate(VittaRoutes.LOGIN) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }
            composable(
                route = VittaRoutes.EXECUTE,
                arguments = listOf(navArgument("sessionId") { type = NavType.StringType })
            ) { entry ->
                val sessionId = entry.arguments?.getString("sessionId") ?: return@composable
                WorkoutExecutionScreen(
                    repository = repository,
                    sessionId = sessionId,
                    weightUnit = preferences.weightUnit,
                    onBack = { navController.popBackStack() },
                    onCompleted = { completedSessionId ->
                        navController.navigate(VittaRoutes.complete(completedSessionId)) {
                            popUpTo(VittaRoutes.HOME)
                        }
                    }
                )
            }
            composable(
                route = VittaRoutes.COMPLETE,
                arguments = listOf(navArgument("sessionId") { type = NavType.StringType })
            ) { entry ->
                val sessionId = entry.arguments?.getString("sessionId") ?: return@composable
                WorkoutCompleteScreen(
                    repository = repository,
                    sessionId = sessionId,
                    onDone = {
                        navController.navigate(VittaRoutes.HOME) {
                            popUpTo(VittaRoutes.HOME) { inclusive = true }
                        }
                    }
                )
            }

            composable(
                route = VittaRoutes.HISTORY,
                arguments = listOf(navArgument("sessionId") { type = NavType.StringType })
            ) { entry ->
                val sessionId = entry.arguments?.getString("sessionId") ?: return@composable
                WorkoutCompleteScreen(
                    repository = repository,
                    sessionId = sessionId,
                    onDone = { navController.popBackStack(VittaRoutes.HISTORY, inclusive = true) },
                    doneLabel = "Voltar",
                    fromHistory = true
                )
            }

            composable(VittaRoutes.IMPORT) {
                ImportWorkoutsScreen(
                    importRepository = importRepository,
                    studentId = null,
                    studentName = null,
                    onBack = { navController.popBackStack() },
                    onDone = {
                        repository.refreshWorkouts()
                        navController.popBackStack(VittaRoutes.IMPORT, inclusive = true)
                    }
                )
            }

            // Coach routes
            composable(
                route = VittaRoutes.COACH_IMPORT,
                arguments = listOf(navArgument("studentId") { type = NavType.StringType })
            ) { entry ->
                val studentId = entry.arguments?.getString("studentId") ?: return@composable
                val studentName by produceState<String?>(initialValue = null, studentId) {
                    value = coachRepository.getStudents().getOrNull()
                        ?.firstOrNull { it.studentId == studentId }?.profile?.fullName
                }
                ImportWorkoutsScreen(
                    importRepository = importRepository,
                    studentId = studentId,
                    studentName = studentName,
                    onBack = { navController.popBackStack() },
                    onDone = { navController.popBackStack(VittaRoutes.COACH_IMPORT, inclusive = true) }
                )
            }
            composable(VittaRoutes.COACH_ROSTER) {
                CoachRosterScreen(
                    workoutRepository = repository,
                    coachRepository = coachRepository,
                    onOpenStudent = { studentId ->
                        navController.navigate(VittaRoutes.coachStudentDetail(studentId))
                    },
                    onOpenBuilder = { studentId ->
                        navController.navigate(VittaRoutes.coachBuilder(studentId))
                    },
                    onOpenProfile = onNavigateToProfile
                )
            }
            composable(VittaRoutes.COACH_WORKOUTS) { entry ->
                val saved by entry.savedStateHandle.getStateFlow<String?>(SAVED_WORKOUT, null).collectAsState()
                CoachWorkoutsScreen(
                    model = viewModel { CoachWorkoutsViewModel(coachRepository) },
                    repository = repository,
                    weightUnit = preferences.weightUnit,
                    savedWorkoutId = saved,
                    onSavedShown = { entry.savedStateHandle[SAVED_WORKOUT] = null },
                    onNewWorkout = { navController.navigate(VittaRoutes.coachBuilder()) },
                    onEditWorkout = { navController.navigate(VittaRoutes.coachBuilder(workoutId = it)) },
                    onOpenStudent = {
                        navController.navigate(VittaRoutes.coachStudentDetail(it, workoutsTab = true))
                    },
                    onOpenProfile = onNavigateToProfile
                )
            }
            composable(
                route = VittaRoutes.COACH_STUDENT_DETAIL,
                arguments = listOf(
                    navArgument("studentId") { type = NavType.StringType },
                    navArgument("workoutsTab") {
                        type = NavType.BoolType
                        defaultValue = false
                    }
                )
            ) { entry ->
                val studentId = entry.arguments?.getString("studentId") ?: return@composable
                val saved by entry.savedStateHandle.getStateFlow<String?>(SAVED_WORKOUT, null).collectAsState()
                CoachStudentDetailScreen(
                    coachRepository = coachRepository,
                    studentId = studentId,
                    weightUnit = preferences.weightUnit,
                    isDarkTheme = isDarkTheme,
                    model = viewModel { CoachWorkoutsViewModel(coachRepository, studentId) },
                    openOnWorkouts = entry.arguments?.getBoolean("workoutsTab") == true,
                    savedWorkoutId = saved,
                    onSavedShown = { entry.savedStateHandle[SAVED_WORKOUT] = null },
                    onBack = { navController.popBackStack() },
                    onBuildWorkout = { id ->
                        navController.navigate(VittaRoutes.coachBuilder(id))
                    },
                    onEditWorkout = { navController.navigate(VittaRoutes.coachBuilder(workoutId = it)) },
                    onImport = { id -> navController.navigate(VittaRoutes.coachImport(id)) }
                )
            }
            composable(
                route = VittaRoutes.COACH_BUILDER,
                arguments = listOf("studentId", "workoutId").map { name ->
                    navArgument(name) {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                }
            ) { entry ->
                val studentId = entry.arguments?.getString("studentId")
                val workoutId = entry.arguments?.getString("workoutId")
                // Com a rota explícita, um toque duplo na seta não esvazia a pilha.
                val close: () -> Unit = {
                    navController.popBackStack(VittaRoutes.COACH_BUILDER, inclusive = true)
                }
                CoachWorkoutBuilderScreen(
                    model = viewModel {
                        CoachBuilderViewModel(coachRepository, studentId, workoutId, preferences.weightUnit)
                    },
                    onBack = close,
                    onSaved = { workout ->
                        if (workoutId == null) {
                            navController.previousBackStackEntry?.savedStateHandle?.set(SAVED_WORKOUT, workout.id)
                        }
                        close()
                    }
                )
            }
        }
    }
}
