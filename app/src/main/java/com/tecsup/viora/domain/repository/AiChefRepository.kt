package com.tecsup.viora.domain.repository

import com.tecsup.viora.domain.model.Ingredient
import com.tecsup.viora.domain.model.MealPlan
import com.tecsup.viora.domain.model.NutritionProfile
import com.tecsup.viora.domain.model.Recipe

interface AiChefRepository {
    suspend fun generateRecipe(
        ingredients: List<Ingredient>,
        profile: NutritionProfile?
    ): Result<Recipe>

    suspend fun generateRecipeFromIngredient(
        ingredientName: String,
        profile: NutritionProfile?
    ): Result<Recipe>

    suspend fun generateDailyMealPlan(
        profile: NutritionProfile,
        pantry: List<Ingredient>,
        date: Long
    ): Result<List<MealPlan>>

    suspend fun generateWeeklyMealPlan(
        profile: NutritionProfile,
        pantry: List<Ingredient>,
        weekStart: Long
    ): Result<List<MealPlan>>

    suspend fun generateMotivationalMessage(
        stats: String,
        profile: NutritionProfile?
    ): Result<String>
}
