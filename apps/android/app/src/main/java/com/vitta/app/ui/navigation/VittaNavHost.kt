package com.vitta.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.FitnessCenter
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
import com.vitta.app.data.repository.WorkoutRepository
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
    const val HOME = "home"
    const val NOTEBOOK = "notebook"
    const val PROGRESS = "progress"
    const val EXECUTE = "execute/{sessionId}"
    const val COMPLETE = "complete/{sessionId}"

    fun execute(sessionId: String) = "execute/$sessionId"
    fun complete(sessionId: String) = "complete/$sessionId"
}

private data class BottomTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val studentTabs = listOf(
    BottomTab(VittaRoutes.HOME, "Hoje", Icons.Default.FitnessCenter),
    BottomTab(VittaRoutes.NOTEBOOK, "Caderno", Icons.Default.Book),
    BottomTab(VittaRoutes.PROGRESS, "Progresso", Icons.Default.BarChart)
)

@Composable
fun VittaApp(repository: WorkoutRepository) {
    val navController = rememberNavController()
    val startDestination = if (repository.isLoggedIn()) VittaRoutes.HOME else VittaRoutes.LOGIN
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in setOf(
        VittaRoutes.HOME,
        VittaRoutes.NOTEBOOK,
        VittaRoutes.PROGRESS
    )

    Scaffold(
        containerColor = VittaColors.Paper,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = VittaColors.SurfaceCard) {
                    studentTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (!selected) {
                                    navController.navigate(tab.route) {
                                        popUpTo(VittaRoutes.HOME) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = { Icon(imageVector = tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = VittaColors.Ink,
                                selectedTextColor = VittaColors.Ink,
                                indicatorColor = VittaColors.Volt,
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
                    onAuthenticated = {
                        navController.navigate(VittaRoutes.HOME) {
                            popUpTo(VittaRoutes.LOGIN) { inclusive = true }
                        }
                    },
                    onNavigateToSignup = {
                        navController.navigate(VittaRoutes.SIGNUP)
                    }
                )
            }
            composable(VittaRoutes.SIGNUP) {
                SignupScreen(
                    repository = repository,
                    onAuthenticated = {
                        navController.navigate(VittaRoutes.HOME) {
                            popUpTo(VittaRoutes.LOGIN) { inclusive = true }
                        }
                    },
                    onNavigateToLogin = {
                        navController.popBackStack()
                    }
                )
            }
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
        }
    }
}
