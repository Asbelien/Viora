package com.tecsup.viora.ui.auth

import android.util.Patterns

object AuthCredentialsValidator {

    fun validateName(name: String): String? {
        val trimmed = name.trim()
        return when {
            trimmed.isBlank() -> "Ingresa tu nombre completo."
            trimmed.length < 2 -> "El nombre debe tener al menos 2 caracteres."
            else -> null
        }
    }

    fun validateEmail(email: String): String? {
        val trimmed = email.trim()
        return when {
            trimmed.isBlank() -> "Ingresa tu correo electrónico."
            !Patterns.EMAIL_ADDRESS.matcher(trimmed).matches() ->
                "Ingresa un correo electrónico válido (ejemplo: usuario@gmail.com)."
            else -> null
        }
    }

    fun validatePassword(password: String, forRegistration: Boolean = false): String? {
        return when {
            password.isBlank() -> "Ingresa tu contraseña."
            password.length < 6 -> "La contraseña debe tener al menos 6 caracteres."
            forRegistration && !password.any { it.isLetter() } ->
                "La contraseña debe incluir al menos una letra."
            forRegistration && !password.any { it.isDigit() } ->
                "La contraseña debe incluir al menos un número."
            else -> null
        }
    }

    fun validatePasswordConfirmation(password: String, confirmation: String): String? {
        return when {
            confirmation.isBlank() -> "Confirma tu contraseña."
            password != confirmation -> "Las contraseñas no coinciden."
            else -> null
        }
    }

    fun normalizeEmail(email: String): String = email.trim().lowercase()
}
