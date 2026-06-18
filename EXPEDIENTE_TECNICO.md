# EXPEDIENTE TÉCNICO

## Aplicación móvil **Viora** — Asistente nutricional inteligente

| Campo | Detalle |
|-------|---------|
| **Institución** | TECSUP |
| **Curso** | Desarrollo de Aplicaciones Móviles |
| **Proyecto** | Parte 1 — Aplicación Android con Jetpack Compose |
| **Plataforma** | Android 8.0 (API 26) en adelante |
| **Lenguaje** | Kotlin |
| **Versión del documento** | 1.0 |
| **Fecha** | Junio 2026 |
| **Estado** | Documento de planificación previa al desarrollo |

---

## 1. Resumen ejecutivo

**Viora** será una aplicación móvil Android orientada a personas que desean mejorar sus hábitos alimenticios y alcanzar metas de peso de forma personalizada. La app combinará planificación de comidas, seguimiento nutricional diario, exploración de recetas saludables y asistencia por inteligencia artificial mediante el escaneo fotográfico de platos.

El presente expediente técnico define el alcance, la arquitectura, los requisitos y el plan de implementación del proyecto **antes** de iniciar la codificación. Sirve como guía de trabajo para el equipo de desarrollo y como base de sustentación ante el docente.

La solución cumplirá los criterios de evaluación del curso (interfaz con Compose, arquitectura MVVM, CRUD con Room, consumo de API REST y calidad de código), e incorporará funcionalidades adicionales como autenticación en la nube, notificaciones push y locales, y cálculo automático de metas nutricionales.

---

## 2. Planteamiento del problema

Muchas personas intentan llevar una alimentación equilibrada pero enfrentan dificultades para:

- Conocer cuántas calorías y macronutrientes consumen realmente.
- Planificar comidas semanales acordes a su objetivo (bajar, mantener o ganar peso).
- Encontrar recetas variadas sin depender de dietas genéricas.
- Mantener constancia en el registro de lo que comen.

Las aplicaciones existentes suelen ser complejas, costosas o no están adaptadas al contexto del usuario hispanohablante. **Viora** buscará cerrar esa brecha ofreciendo una experiencia simple, visual y personalizada desde el teléfono.

---

## 3. Objetivos

### 3.1 Objetivo general

Desarrollar una aplicación Android nativa que permita a los usuarios gestionar su alimentación diaria, visualizar su progreso nutricional y recibir recomendaciones personalizadas mediante integración con servicios en la nube e inteligencia artificial.

### 3.2 Objetivos específicos

1. Diseñar e implementar una interfaz moderna con **Jetpack Compose** y navegación fluida entre pantallas.
2. Aplicar la arquitectura **MVVM** con separación clara entre UI, lógica de presentación y acceso a datos.
3. Persistir información localmente con **Room** (operaciones CRUD completas).
4. Consumir una **API REST pública** para mostrar recetas con manejo de estados de carga y error.
5. Integrar **Firebase** para autenticación, almacenamiento de perfil y registros nutricionales.
6. Incorporar **Google Gemini** para análisis de imágenes de comida y generación de planes semanales.
7. Implementar **notificaciones push (FCM)** y **notificaciones locales** para recordatorios y motivación.

---

## 4. Alcance del proyecto

### 4.1 Dentro del alcance

| Módulo | Descripción |
|--------|-------------|
| Autenticación | Registro, inicio de sesión (correo/contraseña y Google) |
| Onboarding | Presentación inicial de la app |
| Perfil nutricional | Captura de datos corporales, actividad, meta de peso y plazo |
| Inicio (Dashboard) | Resumen del día, calendario semanal, comidas planificadas |
| Explorar recetas | Búsqueda y filtrado vía API TheMealDB |
| Detalle de receta | Ingredientes, instrucciones, modo cocina, agregar al plan |
| Progreso | Estadísticas, macros, meta de peso, historial de registros |
| Chef IA | Escaneo de plato con cámara/galería y evaluación nutricional |
| Configuración | Perfil, notificaciones, información de la app, cerrar sesión |

### 4.2 Fuera del alcance (versión 1.0)

- Versión iOS o web.
- Pagos o suscripciones.
- Integración con wearables o balanzas inteligentes.
- Chat en tiempo real con nutricionista humano.
- Soporte multiidioma (solo español en v1).

---

## 5. Público objetivo

- Personas de 18 a 45 años interesadas en mejorar su alimentación.
- Usuarios con smartphone Android y conexión a internet intermitente (se contemplará caché offline).
- Estudiantes y público general que busca una herramienta gratuita y fácil de usar.

---

## 6. Requisitos funcionales

| ID | Requisito | Prioridad |
|----|-----------|-----------|
| RF-01 | El usuario podrá registrarse e iniciar sesión con correo o Google | Alta |
| RF-02 | El usuario completará un perfil nutricional en 4 pasos (datos, actividad, meta, plazo) | Alta |
| RF-03 | El sistema calculará calorías y macros objetivo según la meta elegida | Alta |
| RF-04 | El usuario verá un resumen diario con calorías consumidas, racha y comidas del día | Alta |
| RF-05 | El usuario podrá asignar, cambiar o quitar comidas del plan diario | Alta |
| RF-06 | El usuario explorará recetas desde TheMealDB con búsqueda y filtros | Alta |
| RF-07 | El usuario verá el detalle de una receta con imagen, pasos e información nutricional | Alta |
| RF-08 | El usuario podrá escanear un plato y recibir evaluación (semáforo: bien / precaución / exceso) | Media |
| RF-09 | El usuario verá su progreso semanal, macros e historial de comidas registradas | Alta |
| RF-10 | El usuario configurará notificaciones push y recordatorios locales | Media |
| RF-11 | El sistema generará un plan semanal automático con IA si el perfil está completo | Media |
| RF-12 | Las recetas consultadas se almacenarán en caché local (Room) para acceso offline | Alta |

---

## 7. Requisitos no funcionales

| ID | Requisito |
|----|-----------|
| RNF-01 | Tiempo de arranque inferior a 3 segundos en dispositivos medios |
| RNF-02 | Interfaz coherente con paleta verde/blanco y tipografía legible |
| RNF-03 | Manejo de errores de red con mensajes claros al usuario |
| RNF-04 | API keys sensibles almacenadas en `local.properties`, no en el repositorio |
| RNF-05 | Código organizado en paquetes por capa (`ui`, `domain`, `data`, `di`) |
| RNF-06 | Sin lógica de negocio en los Composables; uso de `StateFlow` / `UiState` |
| RNF-07 | Compatibilidad con Android 8.0+ (API 26) |

---

## 8. Casos de uso principales

### CU-01 — Registrarse e iniciar sesión

**Actor:** Usuario nuevo o recurrente  
**Flujo:** Onboarding → Login/Registro → Firebase Auth → Redirección a perfil o inicio  
**Resultado:** Sesión activa y datos de usuario en Firestore

### CU-02 — Configurar perfil nutricional

**Actor:** Usuario autenticado sin perfil completo  
**Flujo:** 4 pantallas de setup → Cálculo TDEE y macros → Guardado en Firestore  
**Resultado:** Perfil con meta de peso, calorías objetivo y plazo

### CU-03 — Explorar y agregar receta al plan

**Actor:** Usuario autenticado  
**Flujo:** Tab Explorar → Búsqueda API → Detalle → "Agregar al plan" (tipo de comida)  
**Resultado:** Comida asignada al día seleccionado en Firestore

### CU-04 — Escanear plato con IA

**Actor:** Usuario autenticado  
**Flujo:** FAB cámara → Captura/selección imagen → Gemini analiza → Semáforo + registro en log  
**Resultado:** Comida registrada con calorías estimadas; progreso actualizado

### CU-05 — Consultar progreso

**Actor:** Usuario autenticado  
**Flujo:** Tab Progreso → Visualización de gráfico semanal, macros e historial  
**Resultado:** Usuario informado sobre su adherencia a la meta

### CU-06 — Gestionar notificaciones

**Actor:** Usuario autenticado  
**Flujo:** Configuración → Activar/desactivar toggles → FCM topic / WorkManager  
**Resultado:** Preferencias guardadas en SharedPreferences

---

## 9. Arquitectura de software

Se adoptará el patrón **MVVM (Model-View-ViewModel)** con inyección de dependencias mediante **Hilt**.

```
┌─────────────────────────────────────────────────────────┐
│                      UI Layer                            │
│  Composables (Screens) — solo presentación y eventos    │
└────────────────────────┬────────────────────────────────┘
                         │ collect StateFlow / emit events
┌────────────────────────▼────────────────────────────────┐
│                   ViewModel Layer                        │
│  Estado de UI, orquestación, sin acceso directo a red   │
└────────────────────────┬────────────────────────────────┘
                         │
┌────────────────────────▼────────────────────────────────┐
│                   Domain Layer                           │
│  Modelos de dominio, interfaces Repository (contratos)  │
└────────────────────────┬────────────────────────────────┘
                         │
┌────────────────────────▼────────────────────────────────┐
│                    Data Layer                            │
│  Repository Impl, Room DAO, Retrofit, Firebase, Gemini  │
└─────────────────────────────────────────────────────────┘
```

### Principios de diseño

- **Unidireccionalidad de datos:** el estado fluye desde ViewModel hacia la UI.
- **Repositorio como única fuente de verdad** para cada dominio (recetas, perfil, plan, logs).
- **Offline-first parcial:** caché Room para recetas; Firestore para datos de usuario en tiempo real.

---

## 10. Stack tecnológico

| Categoría | Tecnología | Uso |
|-----------|------------|-----|
| Lenguaje | Kotlin 2.x | Desarrollo nativo Android |
| UI | Jetpack Compose + Material 3 | Pantallas declarativas |
| Navegación | Navigation Compose | Rutas y argumentos (`meal_detail/{id}`) |
| DI | Hilt + KSP | Inyección de ViewModels y repositorios |
| Red local | Room 2.x | Caché de recetas y plan (CRUD) |
| Red remota | Retrofit + OkHttp + Gson | API TheMealDB |
| Backend | Firebase Auth, Firestore, Storage, FCM | Usuarios, perfiles, logs, fotos, push |
| IA | Google Generative AI (Gemini) | Análisis de imágenes y planes semanales |
| Imágenes | Coil | Carga asíncrona de URLs |
| Background | WorkManager | Recordatorios locales de comidas y motivación |
| Async | Coroutines + Flow | Operaciones asíncronas y reactividad |

---

## 11. Diseño de pantallas

### 11.1 Flujo de navegación global

```
Onboarding → Login / Register
                ↓
         ProfileSetup (si perfil incompleto)
                ↓
            MainScreen
         ┌──────┼──────┐
      Inicio  Explorar  Progreso
         │        │         │
    Settings  MealDetail   AiChef
         │
      Profile
```

### 11.2 Descripción de pantallas

| Pantalla | Propósito | Elementos clave |
|----------|-----------|-----------------|
| **Onboarding** | Introducción a Viora | Carrusel o pasos, botón "Comenzar" |
| **Login / Register** | Autenticación | Campos email/password, Google Sign-In |
| **ProfileSetup** | Onboarding nutricional (4 pasos) | Formularios, selectores de meta y plazo |
| **Inicio** | Hub principal | Saludo, tarjeta de progreso, calendario, comidas del día |
| **Explorar** | Catálogo de recetas | Barra de búsqueda, chips de filtro, grid de tarjetas |
| **Detalle de receta** | Receta completa | Imagen hero, ingredientes, pasos, modo cocina, agregar al plan |
| **Progreso** | Seguimiento | Calorías hoy, macros, meta de peso, gráfico semanal, historial |
| **Chef IA** | Escaneo inteligente | Cámara/galería, resultado semáforo, stats del día |
| **Configuración** | Preferencias | Cuenta, perfil, notificaciones, versión, cerrar sesión |

### 11.3 Navegación con argumentos

La ruta `meal_detail/{spoonacularId}` recibirá el identificador numérico de la receta (ID de TheMealDB) como argumento de navegación, permitiendo abrir el detalle desde Inicio, Explorar o el plan.

---

## 12. Modelo de datos

### 12.1 Room (persistencia local)

**Tabla `recipe_cache`**

| Campo | Tipo | Descripción |
|-------|------|-------------|
| spoonacularId | Int (PK) | ID de la receta en TheMealDB |
| title | String | Nombre del plato |
| imageUrl | String? | URL de imagen |
| readyInMinutes | Int | Tiempo de preparación |
| servings | Int | Porciones |
| summary | String | Descripción |
| instructions | String | Pasos de preparación |
| ingredientsJson | String | Ingredientes serializados |
| calories, proteins, fats, carbs | Int | Valores nutricionales estimados |

**Tabla `meal_plan_cache`**

| Campo | Tipo | Descripción |
|-------|------|-------------|
| id | String (PK) | UUID del registro |
| userId | String | ID de usuario |
| date | Long | Fecha normalizada (ms) |
| mealType | String | Desayuno / Almuerzo / Cena |
| recipeName | String | Nombre asignado |
| spoonacularId | Int? | Referencia a receta |
| calories… | Int | Macros del plato |
| completed | Boolean | Si fue registrado al comer |

**Operaciones CRUD planificadas**

| Operación | Implementación |
|-----------|----------------|
| Create | `INSERT` al consultar receta o asignar al plan |
| Read | `SELECT` al listar caché o recuperar detalle offline |
| Update | `OnConflictStrategy.REPLACE` al actualizar caché |
| Delete | `DELETE` masivo o por ID (limpieza de caché) |

### 12.2 Firestore (nube)

```
users/{userId}
  ├── profile (NutritionProfile)
  ├── nutrition_logs/{logId}
  ├── meal_plans/{planId}
  └── pantry/{itemId}
```

### 12.3 Modelos de dominio principales

- `NutritionProfile` — datos corporales, meta, TDEE, macros objetivo
- `MealPlan` — comida asignada a un día y tipo
- `NutritionLog` — registro de lo consumido (post-escaneo o manual)
- `Recipe` — receta unificada para UI
- `GoalProgress` — avance hacia meta de peso
- `DailyNutritionStats` — resumen calórico del día

---

## 13. Integraciones externas

### 13.1 TheMealDB API (REST)

- **Base URL:** `https://www.themealdb.com/api/json/v1/1/`
- **Endpoints:** `search.php`, `filter.php`, `lookup.php`, `random.php`
- **Autenticación:** ninguna (API pública)
- **Estados UI:** Loading (spinner), Success (lista/detalle), Error (banner con reintento)

### 13.2 Firebase

| Servicio | Uso |
|----------|-----|
| Authentication | Email/password y Google |
| Firestore | Perfil, plan de comidas, logs nutricionales |
| Storage | Fotos de perfil |
| Cloud Messaging | Notificaciones push al topic `viora_general` |

### 13.3 Google Gemini

- Análisis multimodal de fotos de comida
- Estimación de calorías, proteínas y grasas
- Generación de plan semanal JSON según perfil y despensa
- API Key en `local.properties` → `BuildConfig.GEMINI_API_KEY`

---

## 14. Sistema de notificaciones

| Tipo | Mecanismo | Propósito |
|------|-----------|-----------|
| Push (remota) | Firebase Cloud Messaging | Novedades y alertas generales |
| Local (sistema) | WorkManager + NotificationCompat | Recordatorios de comidas |
| Motivación | WorkManager periódico | Mensajes según hora del día |

**Canales Android:** `viora_push` y `viora_local`  
**Preferencias:** SharedPreferences (`viora_settings`) con toggles independientes  
**Permiso:** `POST_NOTIFICATIONS` (Android 13+)

---

## 15. Lógica de negocio destacada

### 15.1 Cálculo de metas (`NutritionGoalCalculator`)

1. Calcular **TDEE** (Mifflin-St Jeor × factor de actividad).
2. Ajustar calorías según meta: bajar (−500 kcal/día aprox.), mantener, ganar (+300 kcal/día aprox.).
3. Distribuir macros: proteína 1.8 g/kg, grasa 25% kcal, resto carbohidratos.
4. Validar ritmo de cambio de peso (advertencia si es agresivo).
5. Calcular progreso: días transcurridos, adherencia calórica, mensaje de estado.

### 15.2 Evaluación de escaneo (semáforo)

| Nivel | Criterio |
|-------|----------|
| Verde (GOOD) | Dentro del presupuesto calórico y graso del día |
| Amarillo (CAUTION) | Cercano al límite |
| Rojo (OVER) | Supera objetivo diario |

---

## 16. Estructura de paquetes propuesta

```
com.tecsup.viora
├── di/                    # Módulos Hilt (App, Database)
├── data/
│   ├── local/             # Room: entities, dao, database
│   ├── remote/            # Retrofit APIs (themealdb)
│   ├── repository/        # Implementaciones
│   └── firestore/         # Rutas y mappers
├── domain/
│   ├── model/             # Entidades de dominio
│   └── repository/        # Interfaces
├── notifications/         # FCM, Workers, helpers
├── ui/
│   ├── auth/
│   ├── dashboard/
│   ├── meals/
│   ├── progress/
│   ├── ai/
│   ├── profile/
│   ├── settings/
│   ├── main/
│   ├── navigation/
│   ├── components/
│   └── theme/
└── util/                  # DateUtils, calculadoras, formatters
```

---

## 17. Identidad visual

| Elemento | Valor |
|----------|-------|
| Color primario | Verde `#6BCB77` (salud, frescura) |
| Fondo | Gris claro `#F5F5F5` |
| Tipografía | Sans-serif del sistema (Roboto / default Material) |
| Componentes | Tarjetas redondeadas (20dp), bottom nav tipo píldora, FAB cámara flotante |
| Tono | Cercano, motivador, en español |

---

## 18. Plan de desarrollo por fases

| Fase | Duración estimada | Entregables |
|------|-------------------|-------------|
| **Fase 1 — Base** | 1 semana | Proyecto Android, tema Compose, navegación, Login/Register Firebase |
| **Fase 2 — Perfil y cálculos** | 1 semana | ProfileSetup 4 pasos, NutritionGoalCalculator, Firestore perfil |
| **Fase 3 — API y Room** | 1 semana | TheMealDB + Retrofit, Room CRUD, Discover + MealDetail |
| **Fase 4 — Plan y Dashboard** | 1 semana | MealPlan en Firestore, Dashboard con calendario y comidas |
| **Fase 5 — IA y Progreso** | 1 semana | Gemini escaneo, ProgressScreen, logs nutricionales |
| **Fase 6 — Pulido** | 3–5 días | Notificaciones, Settings, diseño final, pruebas en dispositivo |

**Duración total estimada:** 5–6 semanas

---

## 19. Matriz de cumplimiento — Rúbrica de evaluación (20 pts)

| Criterio | Puntos | Cómo lo cumplirá Viora |
|----------|--------|------------------------|
| Interfaz y navegación | 4 | Mínimo 4 pantallas Compose (Inicio, Explorar, Progreso, Detalle, Login, Settings…); navegación con argumentos (`meal_detail/{id}`); diseño coherente |
| Arquitectura MVVM | 4 | ViewModels por pantalla; `StateFlow`; Repositories; sin lógica de negocio en Composables |
| CRUD con Room | 3 | Entity + DAO + Database; Create/Read/Update/Delete sobre `recipe_cache` |
| Consumo de API | 3 | TheMealDB en Explorar y Detalle; estados Loading / Error / Success |
| Sustentación individual | 5 | El estudiante explicará flujo MVVM, pantallas, Room y API con base en este expediente |
| Calidad del código | 1 | Paquetes organizados, nombres claros, sin código muerto |

---

## 20. Riesgos y mitigación

| Riesgo | Probabilidad | Impacto | Mitigación |
|--------|--------------|---------|------------|
| Límites de cuota Gemini | Media | Alto | Cachear respuestas; mensajes de error amigables |
| TheMealDB sin nutrición exacta | Alta | Medio | Estimador local de macros por ingredientes |
| Pérdida de conexión | Alta | Medio | Room como caché; Firestore offline persistence |
| Permisos de cámara/notificaciones denegados | Media | Medio | Flujos alternativos (galería); guía en Settings |
| Complejidad del alcance | Media | Alto | Priorizar rúbrica primero; extras en fases finales |

---

## 21. Criterios de aceptación (versión 1.0)

La aplicación se considerará terminada cuando:

1. Un usuario pueda registrarse, completar su perfil y ver su plan del día.
2. Las recetas se listen desde la API con manejo de carga y error.
3. El detalle de receta se abra pasando el ID por navegación.
4. Room persista y recupere recetas en caché (CRUD verificable).
5. El escaneo con IA registre una comida y actualice el progreso.
6. Las notificaciones puedan activarse/desactivarse desde Configuración.
7. El proyecto compile sin errores y se ejecute en un dispositivo físico o emulador API 26+.

---

## 22. Recursos necesarios

| Recurso | Detalle |
|---------|---------|
| Android Studio | Ladybug o superior |
| Dispositivo / emulador | API 26+, cámara recomendada |
| Cuenta Firebase | Proyecto con Auth, Firestore, Storage, FCM |
| API Key Gemini | Google AI Studio |
| Conexión a internet | Para API, Firebase e IA |

---

## 23. Glosario

| Término | Definición |
|---------|------------|
| **TDEE** | Gasto energético diario total (calorías de mantenimiento) |
| **Macro** | Macronutriente: proteínas, grasas o carbohidratos |
| **MVVM** | Model-View-ViewModel, patrón de arquitectura UI |
| **Room** | Librería de persistencia SQLite para Android |
| **FCM** | Firebase Cloud Messaging, servicio de notificaciones push |
| **Compose** | Toolkit declarativo de UI de Jetpack |

---

## 24. Conclusiones

El expediente técnico de **Viora** establece una propuesta viable, alineada con los requisitos académicos del curso y con valor para el usuario final. La combinación de Compose, MVVM, Room, API REST, Firebase e inteligencia artificial permitirá entregar una aplicación completa que supere el mínimo de la rúbrica sin sacrificar usabilidad.

Este documento servirá como **línea base** para el desarrollo: cada fase del plan (Sección 18) se implementará en el orden indicado, validando los criterios de aceptación antes de considerar el proyecto cerrado.

---

## 25. Referencias

- [Documentación Jetpack Compose](https://developer.android.com/jetpack/compose)
- [Guía de arquitectura Android](https://developer.android.com/topic/architecture)
- [Room Persistence Library](https://developer.android.com/training/data-storage/room)
- [TheMealDB API](https://www.themealdb.com/api.php)
- [Firebase para Android](https://firebase.google.com/docs/android/setup)
- [Google Generative AI SDK](https://ai.google.dev/)

---

*Documento elaborado como plan de trabajo previo a la implementación del proyecto Viora — TECSUP, 2026.*
