package com.tecsup.viora.data.repository

import com.google.ai.client.generativeai.GenerativeModel
import com.tecsup.viora.domain.model.Ingredient
import com.tecsup.viora.domain.model.MealPlan
import com.tecsup.viora.domain.model.NutritionProfile
import com.tecsup.viora.domain.model.Recipe
import com.tecsup.viora.domain.repository.AiChefRepository
import com.tecsup.viora.domain.repository.SpoonacularRepository
import com.tecsup.viora.util.ApiErrorMapper
import com.tecsup.viora.util.DateUtils
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AiChefRepositoryImpl @Inject constructor(
    private val generativeModel: GenerativeModel,
    private val spoonacularRepository: SpoonacularRepository
) : AiChefRepository {

    override suspend fun generateRecipe(
        ingredients: List<Ingredient>,
        profile: NutritionProfile?
    ): Result<Recipe> {
        val pantryList = ingredients.joinToString { "${it.quantity} ${it.unit} de ${it.name}" }
        val goals = profileGoals(profile)
        val prompt = """
            Eres un chef experto y nutricionista. Ingredientes disponibles: $pantryList.
            Perfil: $goals.
            Genera UNA receta saludable. Responde SOLO JSON:
            {"name":"","description":"","category":"","calories":0,"proteins":0,"fats":0,"carbs":0,"instructions":""}
        """.trimIndent()
        return parseRecipeResponse(generativeModel.generateContent(prompt).text)
    }

    override suspend fun generateRecipeFromIngredient(
        ingredientName: String,
        profile: NutritionProfile?
    ): Result<Recipe> {
        val goals = profileGoals(profile)
        val prompt = """
            El usuario escaneó este ingrediente: "$ingredientName".
            Perfil nutricional: $goals.
            Crea una receta personalizada, fácil y nutritiva usando principalmente ese ingrediente.
            Responde SOLO JSON:
            {"name":"","description":"","category":"","calories":0,"proteins":0,"fats":0,"carbs":0,"instructions":"Paso 1. ... Paso 2. ..."}
        """.trimIndent()
        return parseRecipeResponse(generativeModel.generateContent(prompt).text)
    }

    override suspend fun generateDailyMealPlan(
        profile: NutritionProfile,
        pantry: List<Ingredient>,
        date: Long
    ): Result<List<MealPlan>> {
        return try {
            val pantryList = if (pantry.isEmpty()) "sin ingredientes registrados" else
                pantry.joinToString { it.name }
            val prompt = """
                Eres nutricionista. Crea un plan alimenticio para UN día en español.
                Perfil: edad ${profile.age}, ${profile.gender}, ${profile.weight}kg, ${profile.height}cm,
                actividad ${profile.activityLevel}, objetivo ${profile.goal}.
                Meta diaria: ${profile.targetCalories} kcal, ${profile.targetProteins}g proteína,
                ${profile.targetFats}g grasa, ${profile.targetCarbs}g carbohidratos.
                Ingredientes en despensa (priorízalos si hay): $pantryList.
                Responde SOLO JSON:
                {
                  "meals": [
                    {
                      "mealType": "Desayuno|Almuerzo|Cena",
                      "recipeName": "nombre del platillo",
                      "calories": 0,
                      "proteins": 0,
                      "fats": 0,
                      "carbs": 0,
                      "instructions": "pasos claros para preparar"
                    }
                  ]
                }
                Incluye exactamente Desayuno, Almuerzo y Cena.
            """.trimIndent()

            val raw = generativeModel.generateContent(prompt).text
                ?: return Result.failure(Exception("Gemini no respondió"))
            val json = JSONObject(cleanJson(raw))
            val array = json.getJSONArray("meals")
            val normalizedDate = DateUtils.normalizeDate(date)
            val meals = buildList {
                for (i in 0 until array.length()) {
                    val item = array.getJSONObject(i)
                    add(
                        MealPlan(
                            id = UUID.randomUUID().toString(),
                            userId = profile.userId,
                            date = normalizedDate,
                            mealType = item.getString("mealType"),
                            recipeName = item.getString("recipeName"),
                            calories = item.optInt("calories", 0),
                            proteins = item.optInt("proteins", 0),
                            fats = item.optInt("fats", 0),
                            carbs = item.optInt("carbs", 0),
                            instructions = item.optString("instructions", ""),
                            source = "ai_plan"
                        )
                    )
                }
            }
            Result.success(meals)
        } catch (e: Exception) {
            Result.failure(Exception(ApiErrorMapper.from(e)))
        }
    }

    override suspend fun generateWeeklyMealPlan(
        profile: NutritionProfile,
        pantry: List<Ingredient>,
        weekStart: Long
    ): Result<List<MealPlan>> {
        if (spoonacularRepository.isConfigured()) {
            spoonacularRepository.getWeeklyMealPlan(
                userId = profile.userId,
                targetCalories = profile.targetCalories,
                goal = profile.goal,
                weekStart = weekStart
            ).onSuccess { return Result.success(it) }
        }
        return try {
            val allMeals = buildList {
                for (offset in 0..6) {
                    val date = DateUtils.addDays(weekStart, offset)
                    val dayMeals = generateDailyMealPlan(profile, pantry, date).getOrElse { emptyList() }
                    addAll(dayMeals.map { it.copy(date = DateUtils.normalizeDate(date)) })
                }
            }
            Result.success(allMeals)
        } catch (e: Exception) {
            Result.failure(Exception(ApiErrorMapper.from(e)))
        }
    }

    override suspend fun generateMotivationalMessage(
        stats: String,
        profile: NutritionProfile?
    ): Result<String> {
        return try {
            val prompt = """
                Eres un coach nutricional motivador en español. Datos del usuario hoy: $stats.
                Objetivo: ${profile?.goal ?: "salud"}.
                Escribe UN mensaje corto (máx 2 frases) para animar al usuario. Sin emojis excesivos.
            """.trimIndent()
            val text = generativeModel.generateContent(prompt).text?.trim()
                ?: return Result.failure(Exception("Sin respuesta"))
            Result.success(text)
        } catch (e: Exception) {
            Result.failure(Exception(ApiErrorMapper.from(e)))
        }
    }

    private fun profileGoals(profile: NutritionProfile?) = profile?.let {
        "Objetivo: ${it.goal}, ${it.targetCalories} kcal/día, ${it.targetProteins}g proteína"
    } ?: "Alimentación saludable general"

    private fun parseRecipeResponse(raw: String?): Result<Recipe> {
        return try {
            val json = JSONObject(cleanJson(raw ?: throw Exception("Sin respuesta de Gemini")))
            Result.success(
                Recipe(
                    id = UUID.randomUUID().toString(),
                    name = json.getString("name"),
                    description = json.getString("description"),
                    category = json.getString("category"),
                    calories = json.getInt("calories"),
                    proteins = json.getInt("proteins"),
                    fats = json.getInt("fats"),
                    carbs = json.getInt("carbs"),
                    instructions = json.getString("instructions")
                )
            )
        } catch (e: Exception) {
            Result.failure(Exception(ApiErrorMapper.from(e)))
        }
    }

    private fun cleanJson(raw: String): String =
        raw.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
}
