package com.example.lockedin.ui.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.lockedin.ui.screens.auth.LoginScreen
import com.example.lockedin.ui.screens.auth.RegisterScreen
import com.example.lockedin.ui.screens.exercises.ExerciseCreateScreen
import com.example.lockedin.ui.screens.exercises.ExerciseSelectScreen
import com.example.lockedin.ui.screens.home.HomeScreen
import com.example.lockedin.viewmodel.AuthViewModel
import com.example.lockedin.viewmodel.WorkoutViewModel

object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val HOME = "home"
    const val EXERCISE_SELECT = "exercise_select"
    const val EXERCISE_CREATE = "exercise_create"
}

@Composable
fun AppNav() {
    val navController = rememberNavController()

    val authVm: AuthViewModel = viewModel()
    val workoutVm: WorkoutViewModel = viewModel()

    NavHost(
        navController = navController,
        startDestination = if (authVm.isLoggedIn) Routes.HOME else Routes.LOGIN
    ) {

        composable(Routes.LOGIN) {
            LoginScreen(
                onLogin = { email, password ->
                    authVm.login(email, password) {
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.LOGIN) { inclusive = true }
                        }
                    }
                },
                onGoToRegister = { navController.navigate(Routes.REGISTER) },
                errorMessage = authVm.errorMessage,
                onClearError = { authVm.clearError() }
            )
        }

        composable(Routes.REGISTER) {
            RegisterScreen(
                onRegister = { name, email, password, confirmPassword ->
                    authVm.register(name, email, password, confirmPassword) {
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.LOGIN) { inclusive = true }
                        }
                    }
                },
                onGoToLogin = { navController.popBackStack() },
                errorMessage = authVm.errorMessage,
                onClearError = { authVm.clearError() }
            )
        }

        composable(Routes.HOME) {
            HomeScreen(
                workoutVm = workoutVm,
                onLogout = {
                    authVm.logout()
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(Routes.HOME) { inclusive = true }
                    }
                },
                onAddExercise = { navController.navigate(Routes.EXERCISE_SELECT) }
            )
        }

        composable(Routes.EXERCISE_SELECT) {
            ExerciseSelectScreen(
                onBack = { navController.popBackStack() },
                onCreateNew = { navController.navigate(Routes.EXERCISE_CREATE) },
                onSelectExercise = { exercise ->

                    workoutVm.addExerciseToDay(
                        exerciseId = exercise.id,
                        name = exercise.name,
                        part = exercise.part,
                        equipment = exercise.instrument,
                        countType = exercise.countType
                    )
                    navController.popBackStack()
                }
            )
        }

        composable(Routes.EXERCISE_CREATE) {
            ExerciseCreateScreen(
                onBack = { navController.popBackStack() }
            )
        }
    }
}
