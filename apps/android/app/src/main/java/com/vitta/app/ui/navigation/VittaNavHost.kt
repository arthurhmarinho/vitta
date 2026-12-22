package com.vitta.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.vitta.app.data.repository.CoachRepository
import com.vitta.app.data.repository.WorkoutRepository
import com.vitta.app.ui.screens.CoachRosterScreen
import com.vitta.app.ui.screens.CoachStudentDetailScreen
import com.vitta.app.ui.screens.CoachWorkoutBuilderScreen
import com.vitta.app.ui.screens.ExerciseNotebookScreen
import com.vitta.app.ui.screens.LoginScreen
import com.vitta.app.ui.screens.SignupScreen
import com.vitta.app.ui.screens.StudentProgressScreen
import com.vitta.app.ui.screens.TodayWorkoutScreen
import com.vitta.app.ui.screens.WorkoutCompleteScreen
import com.vitta.app.ui.screens.WorkoutExecutionScreen
import com.vitta.app.ui.theme.VittaColors

object VittaRoutes {
    const val LOGIN = "login"
    const val SIGNUP = "signup"

    // Student routes
    const val HOME = "home"
    const val NOTEBOOK = "notebook"
    const val PROGRESS = "progress"
    const val EXECUTE = "execute/{sessionId}"
    const val COMPLETE = "complete/{sessionId}"

    // Coach routes
    const val COACH_ROSTER = "coach_roster"
    const val COACH_BUILDER = "coach_builder?studentId={studentId}"
    const val COACH_BUILDER_BASE = "coach_builder"
    const val COACH_STUDENT_DETAIL = "coach_student_detail/{studentId}"

    fun execute(sessionId: String) = "execute/$sessionId"
    fun complete(sessionId: String) = "complete/$sessionId"
    fun coachStudentDetail(studentId: String) = "coach_student_detail/$studentId"
    fun coachBuilder(studentId: String? = null) =
        if (!studentId.isNullOrBlank()) "coach_builder?studentId=$studentId" else "coach_builder"
}

private data class BottomTab(
    val route: String,
    val baseRoute: String,
    val label: String,
    val icon: ImageVector
)

private val studentTabs = listOf(
    BottomTab(VittaRoutes.HOME, VittaRoutes.HOME, "Hoje", Icons.Default.FitnessCenter),
    BottomTab(VittaRoutes.NOTEBOOK, VittaRoutes.NOTEBOOK, "Caderno", Icons.Default.Book),
    BottomTab(VittaRoutes.PROGRESS, VittaRoutes.PROGRESS, "Progresso", Icons.Default.BarChart)
)

private val coachTabs = listOf(
    BottomTab(VittaRoutes.COACH_ROSTER, VittaRoutes.COACH_ROSTER, "Turma", Icons.Default.Groups),
    BottomTab(VittaRoutes.coachBuilder(), VittaRoutes.COACH_BUILDER, "Novo treino", Icons.Default.AddCircleOutline)
)

@Composable
fun VittaApp(
    repository: WorkoutRepository,
    coachRepository: CoachRepository
) {
    val navController = rememberNavController()
    val startDestination = when {
        !repository.isLoggedIn() -> VittaRoutes.LOGIN
        repository.isCoach() -> VittaRoutes.COACH_ROSTER
        else -> VittaRoutes.HOME
    }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val isStudentTab = currentRoute in setOf(
        VittaRoutes.HOME,
        VittaRoutes.NOTEBOOK,
        VittaRoutes.PROGRESS
    )
    val isCoachTab = currentRoute in setOf(
        VittaRoutes.COACH_ROSTER,
        VittaRoutes.COACH_BUILDER,
        VittaRoutes.COACH_BUILDER_BASE
    )
    val showBottomBar = isStudentTab || isCoachTab
    val activeTabs = if (isCoachTab) coachTabs else studentTabs
    val activePopUpRoot = if (isCoachTab) VittaRoutes.COACH_ROSTER else VittaRoutes.HOME

    val onAuthSuccess: () -> Unit = {
        val target = if (repository.isCoach()) VittaRoutes.COACH_ROSTER else VittaRoutes.HOME
        navController.navigate(target) {
            popUpTo(0) { inclusive = true }
        }
    }

    Scaffold(
        containerColor = VittaColors.Paper,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = VittaColors.SurfaceCard) {
                    activeTabs.forEach { tab ->
                        val selected = currentRoute == tab.baseRoute ||
                            (tab.baseRoute == VittaRoutes.COACH_BUILDER && currentRoute == VittaRoutes.COACH_BUILDER_BASE)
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
                            icon = { Icon(imageVector = tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = if (isCoachTab) VittaColors.Paper else VittaColors.Ink,
                                selectedTextColor = VittaColors.Ink,
                                indicatorColor = if (isCoachTab) VittaColors.Blue else VittaColors.Volt,
                                unselectedIconColor = VittaColors.MutedText,
                                unselectedTextColor = VittaColors.MutedText
                            )
                        )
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
                    onStartSession = { sessionId ->
                        navController.navigate(VittaRoutes.execute(sessionId))
                    },
                    onLogout = {
                        navController.navigate(VittaRoutes.LOGIN) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }
            composable(VittaRoutes.NOTEBOOK) {
                ExerciseNotebookScreen(repository = repository)
            }
            composable(VittaRoutes.PROGRESS) {
                StudentProgressScreen(repository = repository)
            }
            composable(
                route = VittaRoutes.EXECUTE,
                arguments = listOf(navArgument("sessionId") { type = NavType.StringType })
            ) { entry ->
                val sessionId = entry.arguments?.getString("sessionId") ?: return@composable
                WorkoutExecutionScreen(
                    repository = repository,
                    sessionId = sessionId,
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

            // Coach routes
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
                    onLogout = {
                        navController.navigate(VittaRoutes.LOGIN) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }
            composable(
                route = VittaRoutes.COACH_STUDENT_DETAIL,
                arguments = listOf(navArgument("studentId") { type = NavType.StringType })
            ) { entry ->
                val studentId = entry.arguments?.getString("studentId") ?: return@composable
                CoachStudentDetailScreen(
                    coachRepository = coachRepository,
                    studentId = studentId,
                    onBack = { navController.popBackStack() },
                    onBuildWorkout = { id ->
                        navController.navigate(VittaRoutes.coachBuilder(id))
                    }
                )
            }
            composable(
                route = VittaRoutes.COACH_BUILDER,
                arguments = listOf(
                    navArgument("studentId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { entry ->
                val studentId = entry.arguments?.getString("studentId")
                CoachWorkoutBuilderScreen(
                    coachRepository = coachRepository,
                    initialStudentId = studentId,
                    onBack = { navController.popBackStack() },
                    onSaved = {
                        navController.navigate(VittaRoutes.COACH_ROSTER) {
                            popUpTo(VittaRoutes.COACH_ROSTER) { inclusive = true }
                        }
                    }
                )
            }
        }
    }
}
