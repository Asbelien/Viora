package com.tecsup.viora.util

import com.tecsup.viora.domain.model.DeadlineType
import com.tecsup.viora.domain.model.DetectedMeal
import com.tecsup.viora.domain.model.GoalProgress
import com.tecsup.viora.domain.model.MacroTargets
import com.tecsup.viora.domain.model.MealFitLevel
import com.tecsup.viora.domain.model.MealScanEvaluation
import com.tecsup.viora.domain.model.NutritionProfile
import com.tecsup.viora.domain.model.WeightGoalPlan
import kotlin.math.abs
import kotlin.math.roundToInt

object NutritionGoalCalculator {

    private const val KCAL_PER_KG = 7700f
    private const val MIN_WEEKLY_CHANGE = 0.25f
    private const val MAX_WEEKLY_CHANGE = 0.75f

    fun calculateTdee(
        age: Int,
        gender: String,
        weight: Float,
        height: Float,
        activityLevel: String
    ): Int {
        val bmr = if (gender == "Masculino") {
            (10 * weight) + (6.25f * height) - (5 * age) + 5
        } else {
            (10 * weight) + (6.25f * height) - (5 * age) - 161
        }
        val factor = when (activityLevel) {
            "Sedentario" -> 1.2f
            "Ligero" -> 1.375f
            "Moderado" -> 1.55f
            "Intenso" -> 1.725f
            else -> 1.2f
        }
        return (bmr * factor).roundToInt()
    }

    fun calculateMacros(calories: Int, goal: String): MacroTargets {
        val (proteinRatio, fatRatio, carbRatio) = when (goal) {
            "Bajar peso" -> Triple(0.35f, 0.25f, 0.40f)
            "Ganar masa muscular" -> Triple(0.35f, 0.25f, 0.40f)
            else -> Triple(0.30f, 0.30f, 0.40f)
        }
        return MacroTargets(
            calories = calories,
            proteins = (calories * proteinRatio / 4).roundToInt(),
            fats = (calories * fatRatio / 9).roundToInt(),
            carbs = (calories * carbRatio / 4).roundToInt()
        )
    }

    fun buildWeightGoalPlan(
        age: Int,
        gender: String,
        currentWeightKg: Float,
        height: Float,
        activityLevel: String,
        goal: String,
        targetWeightKg: Float,
        deadlineType: DeadlineType,
        targetMonths: Int,
        targetDateMillis: Long,
        startDateMillis: Long = DateUtils.today()
    ): WeightGoalPlan {
        val tdee = calculateTdee(age, gender, currentWeightKg, height, activityLevel)
        val resolvedTarget = when (goal) {
            "Mantenimiento" -> currentWeightKg
            else -> targetWeightKg
        }
        val weightDelta = resolvedTarget - currentWeightKg

        val totalDays = when (deadlineType) {
            DeadlineType.MONTHS -> (targetMonths.coerceAtLeast(1) * 30.44f).roundToInt()
            DeadlineType.DATE -> DateUtils.daysBetween(startDateMillis, targetDateMillis).coerceAtLeast(7)
        }

        val weeks = totalDays / 7f
        val weeklyChange = if (goal == "Mantenimiento") 0f else weightDelta / weeks
        val dailyAdjustment = (weeklyChange * KCAL_PER_KG / 7f).roundToInt()
        val minCalories = if (gender == "Masculino") 1500 else 1200
        val targetCalories = when (goal) {
            "Mantenimiento" -> tdee
            else -> (tdee + dailyAdjustment).coerceIn(minCalories, tdee + 750)
        }
        val macros = calculateMacros(targetCalories, goal)

        val absWeekly = abs(weeklyChange)
        val isAggressive = goal != "Mantenimiento" && absWeekly > MAX_WEEKLY_CHANGE
        val paceWarning = when {
            goal == "Mantenimiento" -> null
            isAggressive -> "Ese ritmo es muy agresivo. Recomendamos al menos ${suggestedMonths(weightDelta)} meses."
            absWeekly < MIN_WEEKLY_CHANGE && abs(weightDelta) > 0.5f ->
                "Un plazo más largo te dará resultados más sostenibles."
            else -> null
        }

        val endDate = when (deadlineType) {
            DeadlineType.MONTHS -> DateUtils.addMonths(startDateMillis, targetMonths.coerceAtLeast(1))
            DeadlineType.DATE -> DateUtils.normalizeDate(targetDateMillis)
        }

        return WeightGoalPlan(
            currentWeightKg = currentWeightKg,
            targetWeightKg = resolvedTarget,
            weightDeltaKg = weightDelta,
            deadlineType = deadlineType,
            targetMonths = targetMonths,
            targetDateMillis = endDate,
            startDateMillis = startDateMillis,
            totalDays = totalDays,
            weeklyWeightChangeKg = weeklyChange,
            dailyCalorieAdjustment = dailyAdjustment,
            tdee = tdee,
            targetCalories = targetCalories,
            macros = macros,
            isAggressivePace = isAggressive,
            paceWarning = paceWarning
        )
    }

    fun applyPlanToProfile(
        userId: String,
        profileId: String,
        age: Int,
        gender: String,
        height: Float,
        activityLevel: String,
        goal: String,
        plan: WeightGoalPlan
    ): NutritionProfile = NutritionProfile(
        id = profileId,
        userId = userId,
        age = age,
        gender = gender,
        weight = plan.currentWeightKg,
        height = height,
        activityLevel = activityLevel,
        goal = goal,
        targetCalories = plan.targetCalories,
        targetProteins = plan.macros.proteins,
        targetFats = plan.macros.fats,
        targetCarbs = plan.macros.carbs,
        targetWeightKg = plan.targetWeightKg,
        deadlineType = plan.deadlineType.name,
        targetMonths = plan.targetMonths,
        targetDateMillis = plan.targetDateMillis,
        goalStartDateMillis = plan.startDateMillis,
        weeklyWeightChangeKg = plan.weeklyWeightChangeKg,
        tdee = plan.tdee
    )

    fun evaluateMealScan(
        detected: DetectedMeal,
        profile: NutritionProfile,
        caloriesConsumed: Int,
        fatsConsumed: Int
    ): MealScanEvaluation {
        val targetCal = profile.targetCalories
        val targetFat = profile.targetFats
        val afterCal = caloriesConsumed + detected.calories
        val afterFat = fatsConsumed + detected.fats
        val calRemaining = targetCal - afterCal
        val fatRemaining = targetFat - afterFat

        val level = when (profile.goal) {
            "Ganar masa muscular" -> when {
                afterCal > targetCal + 350 -> MealFitLevel.CAUTION
                afterCal >= targetCal - 150 -> MealFitLevel.GOOD
                else -> MealFitLevel.CAUTION
            }
            "Bajar peso" -> when {
                afterCal > targetCal + 150 || afterFat > targetFat + 10 -> MealFitLevel.OVER
                afterCal > targetCal - 100 || afterFat > targetFat - 5 -> MealFitLevel.CAUTION
                else -> MealFitLevel.GOOD
            }
            else -> when {
                kotlin.math.abs(afterCal - targetCal) > 200 -> MealFitLevel.CAUTION
                else -> MealFitLevel.GOOD
            }
        }

        val (title, message, suggestion) = buildScanMessages(
            level = level,
            goal = profile.goal,
            detected = detected,
            calRemaining = calRemaining,
            fatRemaining = fatRemaining,
            afterCal = afterCal,
            targetCal = targetCal,
            afterFat = afterFat,
            targetFat = targetFat
        )

        return MealScanEvaluation(
            level = level,
            title = title,
            message = message,
            suggestion = suggestion,
            mealName = detected.name,
            mealCalories = detected.calories,
            mealFats = detected.fats,
            caloriesAfter = afterCal,
            fatsAfter = afterFat,
            caloriesRemaining = calRemaining,
            fatsRemaining = fatRemaining,
            targetCalories = targetCal,
            targetFats = targetFat
        )
    }

    fun calculateGoalProgress(
        profile: NutritionProfile,
        daysOnTarget: Int,
        daysLogged: Int
    ): GoalProgress? {
        if (profile.targetCalories <= 0) return null

        val today = DateUtils.today()
        val start = profile.goalStartDateMillis.takeIf { it > 0 } ?: today
        val end = profile.targetDateMillis.takeIf { it > 0 }
            ?: DateUtils.addMonths(start, profile.targetMonths.coerceAtLeast(1))

        val daysElapsed = DateUtils.daysBetween(start, today).coerceAtLeast(0)
        val daysRemaining = DateUtils.daysBetween(today, end).coerceAtLeast(0)
        val totalDays = DateUtils.daysBetween(start, end).coerceAtLeast(1)
        val timeProgress = (daysElapsed.toFloat() / totalDays).coerceIn(0f, 1f)

        val adherence = if (daysLogged > 0) {
            (daysOnTarget.toFloat() / daysLogged).coerceIn(0f, 1f)
        } else {
            0f
        }

        val delta = profile.targetWeightKg - profile.weight
        val onTrack = adherence >= 0.7f || profile.goal == "Mantenimiento"

        val deadlineLabel = when (DeadlineType.valueOf(profile.deadlineType.ifBlank { DeadlineType.MONTHS.name })) {
            DeadlineType.MONTHS -> "${profile.targetMonths} meses"
            DeadlineType.DATE -> DateUtils.formatFullDate(end)
        }

        val statusMessage = when (profile.goal) {
            "Bajar peso" -> when {
                onTrack && daysRemaining > 0 ->
                    "Vas bien hacia ${profile.targetWeightKg} kg · Quedan $daysRemaining días"
                daysRemaining <= 0 ->
                    "Plazo cumplido · Revisa tu peso y ajusta la meta"
                else ->
                    "Ajusta las próximas comidas para volver al déficit diario"
            }
            "Ganar masa muscular" -> when {
                onTrack && daysRemaining > 0 ->
                    "Buen ritmo para llegar a ${profile.targetWeightKg} kg · $daysRemaining días restantes"
                daysRemaining <= 0 ->
                    "Plazo cumplido · Evalúa tu progreso y renueva la meta"
                else ->
                    "Intenta alcanzar tu superávit calórico en las próximas comidas"
            }
            else -> when {
                onTrack ->
                    "Mantienes tu peso objetivo · ${profile.targetCalories} kcal/día"
                else ->
                    "Prioriza estabilidad: ${profile.targetCalories} kcal diarias"
            }
        }

        return GoalProgress(
            currentWeightKg = profile.weight,
            targetWeightKg = profile.targetWeightKg,
            weightDeltaTotal = delta,
            goal = profile.goal,
            daysElapsed = daysElapsed,
            daysRemaining = daysRemaining,
            timeProgressPercent = timeProgress,
            caloriesAdherencePercent = adherence,
            onTrack = onTrack,
            statusMessage = statusMessage,
            deadlineLabel = deadlineLabel
        )
    }

    fun validateTargetWeight(goal: String, current: Float, target: Float): String? = when (goal) {
        "Bajar peso" -> when {
            target >= current -> "El peso objetivo debe ser menor que tu peso actual ($current kg)"
            current - target > 40f -> "Meta muy ambiciosa. Consulta a un profesional de salud."
            else -> null
        }
        "Ganar masa muscular" -> when {
            target <= current -> "El peso objetivo debe ser mayor que tu peso actual ($current kg)"
            target - current > 20f -> "Meta muy ambiciosa. Un ritmo gradual es más saludable."
            else -> null
        }
        else -> null
    }

    private fun suggestedMonths(weightDeltaKg: Float): Int {
        val weeks = abs(weightDeltaKg) / MIN_WEEKLY_CHANGE
        return (weeks / 4.33f).roundToInt().coerceAtLeast(2)
    }

    private fun buildScanMessages(
        level: MealFitLevel,
        goal: String,
        detected: DetectedMeal,
        calRemaining: Int,
        fatRemaining: Int,
        afterCal: Int,
        targetCal: Int,
        afterFat: Int,
        targetFat: Int
    ): Triple<String, String, String?> {
        val highFat = detected.fats > targetFat / 3

        return when (level) {
            MealFitLevel.GOOD -> Triple(
                "¡Buena elección!",
                "Plato registrado. Llevas $afterCal / $targetCal kcal hoy.",
                if (goal == "Bajar peso" && highFat) {
                    "Alto en grasas (${detected.fats} g), pero aún tienes margen hoy."
                } else {
                    null
                }
            )
            MealFitLevel.CAUTION -> Triple(
                "Registrado con aviso",
                when (goal) {
                    "Bajar peso" -> "Llevas $afterCal / $targetCal kcal y $afterFat / $targetFat g grasa. Quedan $calRemaining kcal."
                    "Ganar masa muscular" -> "Llevas $afterCal / $targetCal kcal. Te faltan ${abs(calRemaining)} kcal para el superávit."
                    else -> "Llevas $afterCal / $targetCal kcal. Ajusta la próxima comida para equilibrar."
                },
                when (goal) {
                    "Bajar peso" -> "Para la próxima comida elige algo ligero (~${(targetCal * 0.25).roundToInt()} kcal, bajo en grasa)."
                    "Ganar masa muscular" -> "Añade una comida rica en proteína para alcanzar tu meta diaria."
                    else -> "Compensa con una comida más ligera en la siguiente toma."
                }
            )
            MealFitLevel.OVER -> Triple(
                "Meta diaria superada",
                when {
                    afterCal > targetCal -> "Superaste tu meta por ${afterCal - targetCal} kcal ($afterCal / $targetCal)."
                    else -> "Superaste el límite de grasas ($afterFat / $targetFat g)."
                },
                when (goal) {
                    "Bajar peso" -> "No pasa nada: mañana vuelve al plan. Mantén 5 de 7 días en rango."
                    "Ganar masa muscular" -> "Si no alcanzaste las kcal hoy, distribúyelas mañana sin excederte."
                    else -> "Un día fuera de rango no arruina tu meta. Retoma mañana."
                }
            )
        }
    }
}
