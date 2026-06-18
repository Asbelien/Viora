package com.tecsup.viora.domain.repository

import com.tecsup.viora.domain.model.Ingredient
import kotlinx.coroutines.flow.Flow

interface PantryRepository {
    fun getIngredients(userId: String): Flow<List<Ingredient>>
    suspend fun addIngredient(ingredient: Ingredient)
    suspend fun deleteIngredient(ingredient: Ingredient)
    suspend fun clearPantry(userId: String)
}
