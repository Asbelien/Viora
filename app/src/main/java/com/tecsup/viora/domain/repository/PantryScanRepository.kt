package com.tecsup.viora.domain.repository

import android.graphics.Bitmap
import com.tecsup.viora.domain.model.DetectedIngredient
import com.tecsup.viora.domain.model.DetectedMeal

interface PantryScanRepository {
    suspend fun detectIngredientsFromImage(bitmap: Bitmap): Result<List<DetectedIngredient>>
    suspend fun detectMealFromPlate(bitmap: Bitmap): Result<DetectedMeal>
}
