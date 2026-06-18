package com.tecsup.viora.data.repository

import com.tecsup.viora.data.local.dao.MealPlanCacheDao
import com.tecsup.viora.data.local.dao.RecipeCacheDao
import com.tecsup.viora.data.local.entity.MealPlanCacheEntity
import com.tecsup.viora.data.local.entity.RecipeCacheEntity
import com.tecsup.viora.domain.model.ExternalRecipe
import com.tecsup.viora.domain.repository.ShoppingRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ShoppingRepositoryImpl @Inject constructor(
    private val mealPlanCacheDao: MealPlanCacheDao,
    private val recipeCacheDao: RecipeCacheDao
) : ShoppingRepository {

    private companion object {
        const val INGREDIENT_DELIMITER = "|||"
    }

    override suspend fun cacheMealPlans(userId: String, meals: List<com.tecsup.viora.domain.model.MealPlan>) {
        mealPlanCacheDao.insertAll(
            meals.map {
                MealPlanCacheEntity(
                    id = it.id,
                    userId = userId,
                    date = it.date,
                    mealType = it.mealType,
                    recipeName = it.recipeName,
                    spoonacularId = it.spoonacularId,
                    imageUrl = it.imageUrl,
                    calories = it.calories,
                    proteins = it.proteins,
                    fats = it.fats,
                    carbs = it.carbs,
                    instructions = it.instructions,
                    completed = it.completed,
                    source = it.source
                )
            }
        )
    }

    override suspend fun cacheRecipe(recipe: ExternalRecipe) {
        recipeCacheDao.insert(
            RecipeCacheEntity(
                spoonacularId = recipe.id,
                title = recipe.title,
                imageUrl = recipe.imageUrl,
                readyInMinutes = recipe.readyInMinutes,
                servings = recipe.servings,
                summary = recipe.summary,
                instructions = recipe.instructions,
                ingredientsJson = recipe.ingredients.joinToString(INGREDIENT_DELIMITER),
                calories = recipe.calories,
                proteins = recipe.proteins,
                fats = recipe.fats,
                carbs = recipe.carbs
            )
        )
    }

    override suspend fun getCachedRecipe(id: Int): ExternalRecipe? {
        return recipeCacheDao.getById(id)?.toExternalRecipe()
    }

    override suspend fun getCachedRecipeCount(): Int = recipeCacheDao.count()

    override suspend fun clearLocalCache() {
        recipeCacheDao.deleteAll()
        mealPlanCacheDao.deleteAll()
    }

    private fun RecipeCacheEntity.toExternalRecipe() = ExternalRecipe(
        id = spoonacularId,
        title = title,
        imageUrl = imageUrl,
        readyInMinutes = readyInMinutes,
        servings = servings,
        summary = summary,
        instructions = instructions,
        ingredients = ingredientsJson.split(INGREDIENT_DELIMITER).filter { it.isNotBlank() },
        calories = calories,
        proteins = proteins,
        fats = fats,
        carbs = carbs
    )
}
