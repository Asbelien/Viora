package com.tecsup.viora.domain.model

data class Recipe(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val category: String = "",
    val calories: Int = 0,
    val proteins: Int = 0,
    val fats: Int = 0,
    val carbs: Int = 0,
    val instructions: String = "",
    val isFavorite: Boolean = false,
    val imageUrl: String? = null,
    val spoonacularId: Int? = null,
    val readyInMinutes: Int? = null
)
