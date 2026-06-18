package com.tecsup.viora.domain.repository

import com.tecsup.viora.domain.model.Recipe
import kotlinx.coroutines.flow.Flow

interface RecipeRepository {
    fun getAllRecipes(userId: String): Flow<List<Recipe>>
    fun getFavoriteRecipes(userId: String): Flow<List<Recipe>>
    suspend fun addRecipe(userId: String, recipe: Recipe)
    suspend fun deleteRecipe(userId: String, recipe: Recipe)
    suspend fun updateRecipe(userId: String, recipe: Recipe)
}
