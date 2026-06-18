package com.tecsup.viora.data.repository

import android.graphics.Bitmap
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.content
import com.tecsup.viora.domain.model.DetectedIngredient
import com.tecsup.viora.domain.model.DetectedMeal
import com.tecsup.viora.domain.repository.PantryScanRepository
import com.tecsup.viora.util.ApiErrorMapper
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PantryScanRepositoryImpl @Inject constructor(
    private val generativeModel: GenerativeModel
) : PantryScanRepository {

    override suspend fun detectIngredientsFromImage(bitmap: Bitmap): Result<List<DetectedIngredient>> {
        return try {
            val prompt = """
                Analiza esta imagen de una despensa, refrigerador o productos de cocina.
                Identifica todos los alimentos e ingredientes visibles.
                Responde ÚNICAMENTE en JSON válido con esta estructura:
                {
                  "ingredients": [
                    {"name": "nombre en español", "quantity": 1, "unit": "kg|g|litros|unidades|paquete"}
                  ]
                }
                Reglas:
                - Nombres en español, claros y simples (ej: "Huevos", "Arroz", "Leche").
                - Si no puedes estimar cantidad, usa quantity: 1 y unit: "unidades".
                - Si no hay alimentos visibles, devuelve "ingredients": [].
            """.trimIndent()

            val response = generativeModel.generateContent(
                content {
                    image(bitmap)
                    text(prompt)
                }
            )

            val raw = response.text?.trim()
                ?: return Result.failure(Exception("Gemini no devolvió respuesta. Revisa tu GEMINI_API_KEY."))

            val cleanJson = raw
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()

            val json = JSONObject(cleanJson)
            val array = json.optJSONArray("ingredients") ?: JSONArray()

            val ingredients = buildList {
                for (i in 0 until array.length()) {
                    val item = array.getJSONObject(i)
                    val name = item.optString("name").trim()
                    if (name.isBlank()) continue
                    add(
                        DetectedIngredient(
                            name = name.replaceFirstChar { c -> c.uppercase() },
                            quantity = item.optDouble("quantity", 1.0).coerceAtLeast(0.0).let {
                                if (it == 0.0) 1.0 else it
                            },
                            unit = item.optString("unit", "unidades").ifBlank { "unidades" }
                        )
                    )
                }
            }

            if (ingredients.isEmpty()) {
                Result.failure(Exception("No se detectaron alimentos en la foto. Intenta con mejor luz y más cerca."))
            } else {
                Result.success(ingredients)
            }
        } catch (e: Exception) {
            Result.failure(Exception(ApiErrorMapper.from(e)))
        }
    }

    override suspend fun detectMealFromPlate(bitmap: Bitmap): Result<DetectedMeal> {
        return try {
            val prompt = """
                Analiza esta foto de un plato de comida ya servido.
                Identifica el platillo y estima su información nutricional.
                Responde ÚNICAMENTE en JSON válido:
                {
                  "name": "nombre del platillo en español",
                  "mealType": "Desayuno|Almuerzo|Cena",
                  "calories": 0,
                  "proteins": 0,
                  "fats": 0,
                  "carbs": 0
                }
                Reglas:
                - mealType según hora típica del platillo (Desayuno antes de 11h, Almuerzo 11-16h, Cena después).
                - Valores nutricionales estimados para la porción visible en el plato.
                - Si no hay comida visible, devuelve name vacío.
            """.trimIndent()

            val response = generativeModel.generateContent(
                content {
                    image(bitmap)
                    text(prompt)
                }
            )

            val raw = response.text?.trim()
                ?: return Result.failure(Exception("Gemini no devolvió respuesta."))

            val cleanJson = raw
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()

            val json = JSONObject(cleanJson)
            val name = json.optString("name").trim()
            if (name.isBlank()) {
                return Result.failure(Exception("No se detectó comida en el plato. Intenta con mejor luz."))
            }

            Result.success(
                DetectedMeal(
                    name = name.replaceFirstChar { c -> c.uppercase() },
                    mealType = json.optString("mealType", "Almuerzo").let {
                        when {
                            it.contains("Desayuno", true) -> "Desayuno"
                            it.contains("Cena", true) -> "Cena"
                            else -> "Almuerzo"
                        }
                    },
                    calories = json.optInt("calories", 0),
                    proteins = json.optInt("proteins", 0),
                    fats = json.optInt("fats", 0),
                    carbs = json.optInt("carbs", 0)
                )
            )
        } catch (e: Exception) {
            Result.failure(Exception(ApiErrorMapper.from(e)))
        }
    }
}
