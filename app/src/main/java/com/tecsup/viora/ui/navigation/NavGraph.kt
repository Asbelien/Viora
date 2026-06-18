package com.tecsup.viora.ui.navigation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.tecsup.viora.ui.ai.AiChefScreen
import com.tecsup.viora.ui.auth.LoginScreen
import com.tecsup.viora.ui.auth.RegisterScreen
import com.tecsup.viora.ui.main.MainScreen
import com.tecsup.viora.ui.onboarding.OnboardingScreen
import com.tecsup.viora.ui.profile.ProfileScreen
import com.tecsup.viora.ui.profile.ProfileSetupScreen
import com.tecsup.viora.ui.meals.MealDetailScreen
import com.tecsup.viora.ui.settings.SettingsScreen

private const val AUTH_TRANSITION_MS = 500

@Composable
fun NavGraph(
    navController: NavHostController,
    appStateViewModel: AppStateViewModel = hiltViewModel()
) {
    val appRoute by appStateViewModel.appRoute.collectAsState()

    LaunchedEffect(appRoute) {
        when (appRoute) {
            AppRoute.Loading -> Unit
            AppRoute.Unauthenticated -> {
                val current = navController.currentDestination?.route
                val publicRoutes = setOf(
                    Screen.Login.route,
                    Screen.Register.route,
                    Screen.Onboarding.route
                )
                if (current !in publicRoutes) {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }
            AppRoute.ProfileSetup -> {
                if (navController.currentDestination?.route != Screen.ProfileSetup.route) {
                    navController.navigate(Screen.ProfileSetup.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }
            AppRoute.Main -> {
                val current = navController.currentDestination?.route
                if (current != Screen.Dashboard.route) {
                    navController.navigate(Screen.Dashboard.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = Screen.Onboarding.route
    ) {
        composable(
            route = Screen.Onboarding.route,
            exitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { -it / 4 },
                    animationSpec = tween(AUTH_TRANSITION_MS, easing = FastOutSlowInEasing)
                ) + fadeOut(tween(AUTH_TRANSITION_MS))
            }
        ) {
            OnboardingScreen(
                onGetStarted = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Onboarding.route) { inclusive = true }
                    }
                }
            )
        }
        composable(
            route = Screen.Login.route,
            enterTransition = {
                slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = tween(AUTH_TRANSITION_MS, easing = FastOutSlowInEasing)
                ) + fadeIn(tween(AUTH_TRANSITION_MS))
            }
        ) {
            LoginScreen(
                onNavigateToRegister = { navController.navigate(Screen.Register.route) },
                onLoginSuccess = { /* AppStateViewModel navega automáticamente */ }
            )
        }
        composable(route = Screen.Register.route) {
            RegisterScreen(
                onNavigateToLogin = { navController.popBackStack() },
                onRegisterSuccess = { /* AppStateViewModel navega automáticamente */ }
            )
        }
        composable(route = Screen.ProfileSetup.route) {
            ProfileSetupScreen(onComplete = {
                navController.navigate(Screen.Dashboard.route) {
                    popUpTo(0) { inclusive = true }
                }
            })
        }
        composable(Screen.Dashboard.route) {
            MainScreen(
                onNavigateToAiChef = { navController.navigate(Screen.AiChef.route) },
                onNavigateToMealDetail = { id ->
                    navController.navigate(Screen.MealDetail.createRoute(id))
                },
                onNavigateToSettings = { navController.navigate(Screen.Settings.route) }
            )
        }
        composable(Screen.Settings.route) {
            SettingsScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToProfile = { navController.navigate(Screen.Profile.route) }
            )
        }
        composable(Screen.Profile.route) {
            ProfileScreen(onNavigateBack = { navController.popBackStack() })
        }
        composable(Screen.MealDetail.route) { backStackEntry ->
            val id = backStackEntry.arguments?.getString("spoonacularId")?.toIntOrNull() ?: -1
            MealDetailScreen(
                spoonacularId = id,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable(Screen.AiChef.route) {
            AiChefScreen(onNavigateBack = { navController.popBackStack() })
        }
    }
}
