package com.tecsup.viora.domain.repository

import com.tecsup.viora.domain.model.NutritionProfile
import kotlinx.coroutines.flow.Flow

interface NutritionRepository {
    fun getProfile(userId: String): Flow<NutritionProfile?>
    suspend fun saveProfile(profile: NutritionProfile)
}
