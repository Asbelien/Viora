package com.tecsup.viora.ui.navigation

sealed class Screen(val route: String) {
    object Onboarding : Screen("onboarding")
    object Login : Screen("login")
    object Register : Screen("register")
    object ProfileSetup : Screen("profile_setup")
    object Dashboard : Screen("dashboard")
    object Profile : Screen("profile")
    object Settings : Screen("settings")
    object MealDetail : Screen("meal_detail/{spoonacularId}") {
        fun createRoute(spoonacularId: Int) = "meal_detail/$spoonacularId"
    }
    object AiChef : Screen("ai_chef")
}
