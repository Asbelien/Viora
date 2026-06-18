package com.tecsup.viora.domain.repository

import com.tecsup.viora.domain.model.ExternalRecipe
import com.tecsup.viora.domain.model.MealPlan

interface ShoppingRepository {
    suspend fun cacheMealPlans(userId: String, meals: List<MealPlan>)
    suspend fun cacheRecipe(recipe: ExternalRecipe)
    suspend fun getCachedRecipe(id: Int): ExternalRecipe?
    suspend fun getCachedRecipeCount(): Int
    suspend fun clearLocalCache()
}
