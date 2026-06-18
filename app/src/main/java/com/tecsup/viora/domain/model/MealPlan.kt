package com.tecsup.viora.domain.model

data class MealPlan(
    val id: String = "",
    val userId: String = "",
    val date: Long = 0,
    val mealType: String = "",
    val recipeId: String = "",
    val recipeName: String = "",
    val spoonacularId: Int? = null,
    val imageUrl: String? = null,
    val calories: Int = 0,
    val proteins: Int = 0,
    val fats: Int = 0,
    val carbs: Int = 0,
    val instructions: String = "",
    val completed: Boolean = false,
    val source: String = "ai_plan"
)
