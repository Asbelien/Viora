package com.tecsup.viora.domain.model

data class DietRecommendation(
    val meals: List<RecommendedMeal> = emptyList(),
    val totalCalories: Int = 0,
    val source: String = "TheMealDB"
)

data class RecommendedMeal(
    val id: Int? = null,
    val title: String,
    val readyInMinutes: Int? = null,
    val imageUrl: String? = null
)
