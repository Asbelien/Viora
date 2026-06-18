package com.tecsup.viora.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = VioraGreen,
    onPrimary = VioraBlack, // Siempre oscuro sobre verde
    primaryContainer = VioraGreenMuted,
    onPrimaryContainer = VioraBlack,
    
    secondary = VioraBlack,
    onSecondary = VioraWhite,
    
    background = VioraGrayBg,
    onBackground = VioraTextPrimary,
    
    surface = VioraWhite, // Corregido: Usamos VioraWhite definido en Color.kt
    onSurface = VioraTextPrimary,
    
    surfaceVariant = Color(0xFFF0F2F5),
    onSurfaceVariant = VioraTextSecondary,
    
    error = VioraError,
    onError = VioraWhite,
    errorContainer = VioraErrorBg,
    onErrorContainer = VioraErrorText
)

@Composable
fun VioraTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    // Forzamos modo claro para mantener el diseño limpio y moderno solicitado
    val colorScheme = LightColorScheme
    
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = Color.Transparent.toArgb()
            window.navigationBarColor = Color.Transparent.toArgb()
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = true
            insetsController.isAppearanceLightNavigationBars = true
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
