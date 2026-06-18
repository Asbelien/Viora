package com.tecsup.viora.domain.model

enum class DeadlineType {
    MONTHS,
    DATE
}

enum class MealFitLevel {
    GOOD,
    CAUTION,
    OVER
}

data class MacroTargets(
    val calories: Int,
    val proteins: Int,
    val fats: Int,
    val carbs: Int
)

data class WeightGoalPlan(
    val currentWeightKg: Float,
    val targetWeightKg: Float,
    val weightDeltaKg: Float,
    val deadlineType: DeadlineType,
    val targetMonths: Int,
    val targetDateMillis: Long,
    val startDateMillis: Long,
    val totalDays: Int,
    val weeklyWeightChangeKg: Float,
    val dailyCalorieAdjustment: Int,
    val tdee: Int,
    val targetCalories: Int,
    val macros: MacroTargets,
    val isAggressivePace: Boolean,
    val paceWarning: String?
)

data class GoalProgress(
    val currentWeightKg: Float,
    val targetWeightKg: Float,
    val weightDeltaTotal: Float,
    val goal: String,
    val daysElapsed: Int,
    val daysRemaining: Int,
    val timeProgressPercent: Float,
    val caloriesAdherencePercent: Float,
    val onTrack: Boolean,
    val statusMessage: String,
    val deadlineLabel: String
)

data class MealScanEvaluation(
    val level: MealFitLevel,
    val title: String,
    val message: String,
    val suggestion: String?,
    val mealName: String,
    val mealCalories: Int,
    val mealFats: Int,
    val caloriesAfter: Int,
    val fatsAfter: Int,
    val caloriesRemaining: Int,
    val fatsRemaining: Int,
    val targetCalories: Int,
    val targetFats: Int
)
