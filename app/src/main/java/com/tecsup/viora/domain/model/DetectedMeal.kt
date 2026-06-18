package com.tecsup.viora.domain.model

data class DetectedMeal(
    val name: String,
    val mealType: String,
    val calories: Int,
    val proteins: Int,
    val fats: Int,
    val carbs: Int
)
