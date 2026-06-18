package com.tecsup.viora.ui.navigation

sealed class AppRoute {
    data object Loading : AppRoute()
    data object Unauthenticated : AppRoute()
    data object ProfileSetup : AppRoute()
    data object Main : AppRoute()
}
