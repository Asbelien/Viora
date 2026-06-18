package com.tecsup.viora.domain.model

data class NutritionProfile(
    val id: String = "",
    val userId: String = "",
    val age: Int = 0,
    val gender: String = "",
    val weight: Float = 0f,
    val height: Float = 0f,
    val activityLevel: String = "",
    val goal: String = "",
    val targetCalories: Int = 0,
    val targetProteins: Int = 0,
    val targetFats: Int = 0,
    val targetCarbs: Int = 0,
    val targetWeightKg: Float = 0f,
    val deadlineType: String = "MONTHS",
    val targetMonths: Int = 0,
    val targetDateMillis: Long = 0L,
    val goalStartDateMillis: Long = 0L,
    val weeklyWeightChangeKg: Float = 0f,
    val tdee: Int = 0
) {
    val isComplete: Boolean
        get() = age > 0 && weight > 0f && height > 0f && gender.isNotBlank() && targetCalories > 0
}
