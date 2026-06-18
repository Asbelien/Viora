package com.tecsup.viora.domain.model

data class ExternalRecipe(
    val id: Int,
    val title: String,
    val imageUrl: String?,
    val readyInMinutes: Int,
    val servings: Int,
    val summary: String,
    val instructions: String,
    val ingredients: List<String>,
    val calories: Int,
    val proteins: Int,
    val fats: Int,
    val carbs: Int
)
