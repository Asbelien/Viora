package com.tecsup.viora.domain.repository

import com.tecsup.viora.domain.model.NutritionLog
import kotlinx.coroutines.flow.Flow

interface NutritionLogRepository {
    fun getLogsForDate(userId: String, date: Long): Flow<List<NutritionLog>>
    suspend fun logMeal(log: NutritionLog)
    suspend fun calculateStreakDays(userId: String): Int
    suspend fun countAdherenceSince(userId: String, startDate: Long, targetCalories: Int, goal: String): Pair<Int, Int>
    suspend fun getDailyTotalsSince(userId: String, startDate: Long): Map<Long, Int>
    suspend fun getRecentLogs(userId: String, limit: Int = 12): List<NutritionLog>
}
