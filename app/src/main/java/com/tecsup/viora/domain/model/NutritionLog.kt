package com.tecsup.viora.domain.model

data class NutritionLog(
    val id: String = "",
    val userId: String = "",
    val date: Long = 0,
    val mealType: String = "",
    val mealName: String = "",
    val calories: Int = 0,
    val proteins: Int = 0,
    val fats: Int = 0,
    val carbs: Int = 0,
    val source: String = "ai_plan",
    val completedAt: Long = System.currentTimeMillis()
)

data class DailyNutritionStats(
    val date: Long = 0,
    val caloriesConsumed: Int = 0,
    val targetCalories: Int = 0,
    val proteinsConsumed: Int = 0,
    val fatsConsumed: Int = 0,
    val carbsConsumed: Int = 0,
    val targetProteins: Int = 0,
    val targetFats: Int = 0,
    val targetCarbs: Int = 0,
    val mealsCompleted: Int = 0,
    val mealsTotal: Int = 3,
    val streakDays: Int = 0,
    val progressPercent: Float = 0f
)
