package com.tecsup.viora.data.repository

import com.tecsup.viora.data.remote.themealdb.TheMealDbApi
import com.tecsup.viora.data.remote.themealdb.TheMealDbMeal
import com.tecsup.viora.data.remote.themealdb.TheMealDbMealPreview
import com.tecsup.viora.domain.model.DietRecommendation
import com.tecsup.viora.domain.model.ExternalRecipe
import com.tecsup.viora.domain.model.MealPlan
import com.tecsup.viora.domain.model.RecommendedMeal
import com.tecsup.viora.domain.model.RecipeSearchFilter
import com.tecsup.viora.domain.repository.SpoonacularRepository
import com.tecsup.viora.util.ApiErrorMapper
import com.tecsup.viora.util.DateUtils
import com.tecsup.viora.util.RecipeNutritionEstimator
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SpoonacularRepositoryImpl @Inject constructor(
    private val api: TheMealDbApi,
    private val recipeEnricher: RecipeEnricher
) : SpoonacularRepository {

    private val mealTypes = listOf("Desayuno", "Almuerzo", "Cena")
    private val preferredAreas = listOf("Spanish", "Mexican")

    override suspend fun getDailyMealPlan(targetCalories: Int, goal: String): Result<DietRecommendation> {
        return try {
            val meals = loadMealPool(goal, limit = 6).take(3)
            Result.success(
                DietRecommendation(
                    meals = meals,
                    totalCalories = targetCalories,
                    source = "TheMealDB"
                )
            )
        } catch (e: Exception) {
            Result.failure(Exception(ApiErrorMapper.from(e)))
        }
    }

    override suspend fun getWeeklyMealPlan(
        userId: String,
        targetCalories: Int,
        goal: String,
        weekStart: Long
    ): Result<List<MealPlan>> {
        return try {
            val pool = loadMealPool(goal, limit = 24).shuffled()
            if (pool.isEmpty()) {
                return Result.failure(Exception("No se encontraron recetas en TheMealDB."))
            }

            val plans = buildList {
                for (offset in 0..6) {
                    val date = DateUtils.addDays(weekStart, offset)
                    mealTypes.forEachIndexed { index, mealType ->
                        val meal = pool[(offset * mealTypes.size + index) % pool.size]
                        val nutrition = estimateForTitle(meal.title)
                        add(
                            MealPlan(
                                id = UUID.randomUUID().toString(),
                                userId = userId,
                                date = DateUtils.normalizeDate(date),
                                mealType = mealType,
                                recipeName = meal.title,
                                spoonacularId = meal.id,
                                imageUrl = meal.imageUrl,
                                calories = nutrition.calories,
                                proteins = nutrition.proteins,
                                fats = nutrition.fats,
                                carbs = nutrition.carbs,
                                source = "themealdb"
                            )
                        )
                    }
                }
            }
            Result.success(plans)
        } catch (e: Exception) {
            Result.failure(Exception(ApiErrorMapper.from(e)))
        }
    }

    override suspend fun searchRecipes(filter: RecipeSearchFilter): Result<List<RecommendedMeal>> {
        return try {
            val meals = fetchByFilter(filter)
                .distinctBy { it.id }
                .take(20)
            if (meals.isEmpty()) {
                Result.failure(Exception("No encontramos recetas para esa búsqueda."))
            } else {
                Result.success(meals)
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiErrorMapper.from(e)))
        }
    }

    override suspend fun getRecipeDetail(id: Int): Result<ExternalRecipe> {
        return try {
            val meal = api.lookup(id.toString()).meals?.firstOrNull()
                ?: return Result.failure(Exception("Receta no encontrada."))
            Result.success(recipeEnricher.buildBaseRecipe(meal))
        } catch (e: Exception) {
            Result.failure(Exception(ApiErrorMapper.from(e)))
        }
    }

    override fun isConfigured(): Boolean = true

    private suspend fun fetchByFilter(filter: RecipeSearchFilter): List<RecommendedMeal> {
        val areas = listOfNotNull(filter.area).ifEmpty { preferredAreas }
        val areaPool = areas.flatMap { area ->
            api.filterByArea(area).meals.orEmpty().mapNotNull { it.toRecommendedMeal() }
        }.distinctBy { it.id }

        val query = filter.query.trim()
        if (query.isBlank()) {
            resolveCategory(filter)?.let { category ->
                val fromCategory = api.filterByCategory(category).meals.orEmpty()
                    .mapNotNull { it.toRecommendedMeal() }
                if (fromCategory.isNotEmpty()) return fromCategory
            }
            return areaPool
        }

        val normalizedQuery = query.lowercase()
        val localMatches = areaPool.filter { meal ->
            meal.title.lowercase().contains(normalizedQuery) ||
                matchesSpanishSearch(meal.title, normalizedQuery)
        }
        if (localMatches.isNotEmpty()) return localMatches

        val englishQuery = translateSearchQuery(normalizedQuery)
        val searchResults = api.search(englishQuery).meals.orEmpty()
            .mapNotNull { it.toRecommendedMeal() }
        val hispanicResults = searchResults.filter { meal ->
            preferredAreas.any { area ->
                meal.title.lowercase().contains(area.lowercase()) ||
                    areaPool.any { it.id == meal.id }
            }
        }
        return (hispanicResults + searchResults).distinctBy { it.id }
    }

    private suspend fun loadMealPool(goal: String, limit: Int): List<RecommendedMeal> {
        val fromAreas = preferredAreas.flatMap { area ->
            api.filterByArea(area).meals.orEmpty().mapNotNull { it.toRecommendedMeal() }
        }.distinctBy { it.id }

        if (fromAreas.size >= limit) return fromAreas.take(limit)

        val category = goalToCategory(goal)
        val fromCategory = api.filterByCategory(category).meals.orEmpty()
            .mapNotNull { it.toRecommendedMeal() }

        val searchTerms = when (goal) {
            "Bajar peso" -> listOf("gazpacho", "salad", "vegetable")
            "Ganar masa muscular" -> listOf("pollo", "chicken", "beef")
            else -> listOf("paella", "tortilla", "rice")
        }

        val combined = buildList {
            addAll(fromAreas)
            addAll(fromCategory)
            for (term in searchTerms) {
                addAll(api.search(term).meals.orEmpty().mapNotNull { it.toRecommendedMeal() })
                if (size >= limit) break
            }
        }
        return combined.distinctBy { it.id }.take(limit)
    }

    private fun resolveCategory(filter: RecipeSearchFilter): String? {
        filter.diet?.let { diet ->
            return when {
                diet.contains("vegetarian", true) -> "Vegetarian"
                diet.contains("vegan", true) -> "Vegan"
                diet.contains("protein", true) -> "Chicken"
                else -> null
            }
        }
        val query = filter.query.lowercase()
        return when {
            query.contains("vegetarian") || query.contains("vegetariano") -> "Vegetarian"
            query.contains("vegan") -> "Vegan"
            query.contains("chicken") || query.contains("pollo") || query.contains("prote") -> "Chicken"
            query.contains("beef") || query.contains("carne") -> "Beef"
            query.contains("seafood") || query.contains("pescado") || query.contains("marisco") -> "Seafood"
            query.contains("pasta") || query.contains("rapido") || query.contains("rápido") -> "Pasta"
            query.contains("desayuno") || query.contains("breakfast") -> "Breakfast"
            query.contains("postre") || query.contains("dessert") -> "Dessert"
            query.contains("ensalada") || query.contains("salad") || query.contains("saludable") -> "Vegetarian"
            else -> null
        }
    }

    private fun goalToCategory(goal: String): String = when (goal) {
        "Bajar peso" -> "Vegetarian"
        "Ganar masa muscular" -> "Chicken"
        else -> "Miscellaneous"
    }

    private fun translateSearchQuery(query: String): String = when {
        query.contains("pollo") -> "chicken"
        query.contains("carne") -> "beef"
        query.contains("pescado") || query.contains("marisco") -> "seafood"
        query.contains("arroz") -> "rice"
        query.contains("pasta") -> "pasta"
        query.contains("ensalada") || query.contains("verdura") -> "salad"
        query.contains("sopa") -> "soup"
        query.contains("huevo") -> "egg"
        query.contains("postre") -> "dessert"
        query.contains("desayuno") -> "breakfast"
        query.contains("tortilla") -> "tortilla"
        query.contains("paella") -> "paella"
        query.contains("chorizo") -> "chorizo"
        else -> query
    }

    private fun matchesSpanishSearch(title: String, query: String): Boolean {
        val titleLower = title.lowercase()
        return when {
            query.contains("pollo") -> titleLower.contains("chicken") || titleLower.contains("pollo")
            query.contains("arroz") -> titleLower.contains("rice") || titleLower.contains("arroz")
            query.contains("pescado") -> titleLower.contains("fish") || titleLower.contains("pescado")
            else -> false
        }
    }

    private fun estimateForTitle(title: String) =
        RecipeNutritionEstimator.estimate(listOf(title), category = null, servings = 1)

    private fun TheMealDbMeal.toRecommendedMeal(): RecommendedMeal? {
        val mealId = idMeal.toIntOrNull()?.takeIf { it > 0 } ?: return null
        return RecommendedMeal(
            id = mealId,
            title = strMeal,
            readyInMinutes = 30,
            imageUrl = strMealThumb
        )
    }

    private fun TheMealDbMealPreview.toRecommendedMeal(): RecommendedMeal? {
        val mealId = idMeal.toIntOrNull()?.takeIf { it > 0 } ?: return null
        return RecommendedMeal(
            id = mealId,
            title = strMeal,
            readyInMinutes = 30,
            imageUrl = strMealThumb
        )
    }
}
