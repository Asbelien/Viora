package com.tecsup.viora.data.repository

import com.google.ai.client.generativeai.GenerativeModel
import com.tecsup.viora.BuildConfig
import com.tecsup.viora.data.remote.themealdb.TheMealDbApi
import com.tecsup.viora.data.remote.themealdb.TheMealDbMeal
import com.tecsup.viora.domain.model.ExternalRecipe
import com.tecsup.viora.util.RecipeNutritionEstimator
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RecipeEnricher @Inject constructor(
    private val generativeModel: GenerativeModel,
    private val api: TheMealDbApi
) {

    private val memoryCache = ConcurrentHashMap<Int, ExternalRecipe>()

    fun getFromMemory(id: Int): ExternalRecipe? = memoryCache[id]

    fun rememberInMemory(recipe: ExternalRecipe) {
        memoryCache[recipe.id] = recipe
    }

    fun buildBaseRecipe(meal: TheMealDbMeal): ExternalRecipe = meal.toBaseRecipe()

    suspend fun enrichById(id: Int): ExternalRecipe? {
        memoryCache[id]?.let { return it }
        val meal = api.lookup(id.toString()).meals?.firstOrNull() ?: return null
        val enriched = enrich(meal)
        memoryCache[id] = enriched
        return enriched
    }

    suspend fun enrich(meal: TheMealDbMeal): ExternalRecipe {
        val base = meal.toBaseRecipe()
        val id = base.id
        memoryCache[id]?.let { return it }
        if (BuildConfig.GEMINI_API_KEY.isBlank()) return base

        return runCatching {
            val ingredients = meal.ingredients().take(12).joinToString(", ")
            val instructions = meal.strInstructions.orEmpty().take(1200)
            val prompt = """
                Traduce al español (Latinoamérica) y estima nutrición por porción (${base.servings}).
                Instrucciones numeradas: "1. ...\n2. ..."
                JSON sin markdown:
                {"title":"","summary":"","instructions":"","ingredients":[""],"calories":0,"proteins":0,"fats":0,"carbs":0}
                Título: ${meal.strMeal}
                Ingredientes: $ingredients
                Pasos: $instructions
            """.trimIndent()

            val response = generativeModel.generateContent(prompt).text.orEmpty()
            val json = JSONObject(extractJson(response))

            base.copy(
                title = json.optString("title", base.title),
                summary = json.optString("summary", base.summary),
                instructions = json.optString("instructions", base.instructions),
                ingredients = json.optJSONArray("ingredients")?.let { array ->
                    buildList {
                        for (i in 0 until array.length()) {
                            array.optString(i).takeIf { it.isNotBlank() }?.let { add(it) }
                        }
                    }
                }?.takeIf { it.isNotEmpty() } ?: base.ingredients,
                calories = json.optInt("calories", base.calories).coerceIn(150, 1200),
                proteins = json.optInt("proteins", base.proteins).coerceIn(5, 80),
                fats = json.optInt("fats", base.fats).coerceIn(3, 60),
                carbs = json.optInt("carbs", base.carbs).coerceIn(5, 120)
            ).also { memoryCache[id] = it }
        }.getOrElse { base }
    }

    private fun extractJson(text: String): String {
        val start = text.indexOf('{')
        val end = text.lastIndexOf('}')
        return if (start >= 0 && end > start) text.substring(start, end + 1) else text
    }

    private fun TheMealDbMeal.toBaseRecipe(): ExternalRecipe {
        val ingredientsList = ingredients()
        val nutrition = RecipeNutritionEstimator.estimate(ingredientsList, strCategory, servings = 2)
        val area = strArea?.takeIf { it.isNotBlank() }
        val category = translateCategory(strCategory)
        val summary = listOfNotNull(category, translateArea(area)).joinToString(" · ")
        return ExternalRecipe(
            id = idMeal.toIntOrNull() ?: 0,
            title = strMeal,
            imageUrl = strMealThumb,
            readyInMinutes = 30,
            servings = 2,
            summary = summary.ifBlank { "Receta internacional" },
            instructions = strInstructions.orEmpty().trim().replace("\r\n", "\n"),
            ingredients = ingredientsList,
            calories = nutrition.calories,
            proteins = nutrition.proteins,
            fats = nutrition.fats,
            carbs = nutrition.carbs
        )
    }

    private fun translateCategory(category: String?): String? = when (category?.lowercase()) {
        "chicken" -> "Pollo"
        "beef" -> "Carne"
        "seafood" -> "Mariscos"
        "vegetarian" -> "Vegetariano"
        "vegan" -> "Vegano"
        "dessert" -> "Postre"
        "breakfast" -> "Desayuno"
        "pasta" -> "Pasta"
        "lamb" -> "Cordero"
        "pork" -> "Cerdo"
        "side" -> "Acompañamiento"
        "starter" -> "Entrada"
        "miscellaneous" -> "Varios"
        else -> category
    }

    private fun translateArea(area: String?): String? = when (area?.lowercase()) {
        "spanish" -> "España"
        "mexican" -> "México"
        "peruvian" -> "Perú"
        "italian" -> "Italia"
        "indian" -> "India"
        "chinese" -> "China"
        "japanese" -> "Japón"
        "thai" -> "Tailandia"
        "french" -> "Francia"
        "american" -> "Estados Unidos"
        "british" -> "Reino Unido"
        else -> area
    }
}
