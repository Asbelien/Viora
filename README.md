# Viora

Aplicación Android de asistente nutricional inteligente (TECSUP).

## Requisitos

- Android Studio (Ladybug o superior)
- JDK 17
- Dispositivo o emulador API 26+
- Proyecto Firebase configurado (`google-services.json`)
- API Key de Google Gemini

## Configuración

1. Clona el repositorio.
2. Copia `local.properties.example` a `local.properties` y completa:
   - `sdk.dir` — ruta de tu Android SDK
   - `GEMINI_API_KEY` — clave de [Google AI Studio](https://aistudio.google.com/)
3. Abre el proyecto en Android Studio y sincroniza Gradle.
4. Ejecuta en dispositivo o emulador.

## Documentación

- `EXPEDIENTE_TECNICO.md` / `EXPEDIENTE_TECNICO.docx` — expediente técnico del proyecto

## Stack

Kotlin · Jetpack Compose · MVVM · Hilt · Room · Retrofit · Firebase · Gemini
