package com.tecsup.viora.domain.repository

import com.tecsup.viora.domain.model.DietRecommendation
import com.tecsup.viora.domain.model.ExternalRecipe
import com.tecsup.viora.domain.model.MealPlan
import com.tecsup.viora.domain.model.RecommendedMeal
import com.tecsup.viora.domain.model.RecipeSearchFilter

interface SpoonacularRepository {
    suspend fun getDailyMealPlan(targetCalories: Int, goal: String): Result<DietRecommendation>
    suspend fun getWeeklyMealPlan(
        userId: String,
        targetCalories: Int,
        goal: String,
        weekStart: Long
    ): Result<List<MealPlan>>
    suspend fun searchRecipes(filter: RecipeSearchFilter): Result<List<RecommendedMeal>>
    suspend fun getRecipeDetail(id: Int): Result<ExternalRecipe>
    fun isConfigured(): Boolean
}
