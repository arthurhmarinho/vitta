package com.vitta.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.vitta.app.data.repository.WorkoutRepository
import com.vitta.app.ui.screens.LoginScreen
import com.vitta.app.ui.screens.SignupScreen
import com.vitta.app.ui.screens.TodayWorkoutScreen
import com.vitta.app.ui.screens.WorkoutCompleteScreen
import com.vitta.app.ui.screens.WorkoutExecutionScreen

object VittaRoutes {
    const val LOGIN = "login"
    const val SIGNUP = "signup"
    const val HOME = "home"
    const val EXECUTE = "execute/{sessionId}"
    const val COMPLETE = "complete/{sessionId}"

    fun execute(sessionId: String) = "execute/$sessionId"
    fun complete(sessionId: String) = "complete/$sessionId"
}

@Composable
fun VittaApp(repository: WorkoutRepository) {
    val navController = rememberNavController()
    val startDestination = if (repository.isLoggedIn()) VittaRoutes.HOME else VittaRoutes.LOGIN

    NavHost(navController = navController, startDestination = startDestination) {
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
        composable(
            route = VittaRoutes.EXECUTE,
            arguments = listOf(navArgument("sessionId") { type = NavType.StringType })
        ) { backStackEntry ->
            val sessionId = backStackEntry.arguments?.getString("sessionId") ?: return@composable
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
        ) { backStackEntry ->
            val sessionId = backStackEntry.arguments?.getString("sessionId") ?: return@composable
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
