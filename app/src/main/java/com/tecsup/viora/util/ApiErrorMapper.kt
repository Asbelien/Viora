package com.tecsup.viora.util

import retrofit2.HttpException

object ApiErrorMapper {

    fun from(throwable: Throwable): String {
        if (throwable is HttpException) {
            return when (throwable.code()) {
                401 -> "API key inválida. Revisa tu clave en local.properties."
                402 -> "Servicio externo no disponible. Inténtalo más tarde."
                403 -> "Acceso denegado a la API. Verifica tu API key."
                404 -> "Recurso no encontrado en la API."
                429 -> "Demasiadas solicitudes. Espera un momento e inténtalo de nuevo."
                in 500..599 -> "El servicio externo no está disponible. Inténtalo más tarde."
                else -> "Error del servicio (${throwable.code()}). Inténtalo de nuevo."
            }
        }

        val raw = throwable.message.orEmpty()
        return when {
            raw.contains("NOT_FOUND", ignoreCase = true) &&
                raw.contains("models/", ignoreCase = true) ->
                "Modelo de Gemini no disponible. Verifica GEMINI_API_KEY en local.properties."

            raw.contains("API key", ignoreCase = true) ||
                raw.contains("API_KEY", ignoreCase = true) ->
                "Clave de Gemini inválida. Revisa GEMINI_API_KEY en local.properties."

            raw.contains("MissingFieldException", ignoreCase = true) ->
                "Error de conexión con Gemini. Verifica tu API key y el modelo configurado."

            raw.length > 180 -> raw.take(180) + "…"
            raw.isNotBlank() -> raw
            else -> "Ocurrió un error inesperado. Inténtalo de nuevo."
        }
    }
}
