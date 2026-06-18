package com.tecsup.viora.domain.repository

import com.tecsup.viora.domain.model.MealPlan
import kotlinx.coroutines.flow.Flow

interface MealPlanRepository {
    fun getMealPlanByDate(userId: String, date: Long): Flow<List<MealPlan>>
    suspend fun addMeal(mealPlan: MealPlan)
    suspend fun removeMeal(userId: String, date: Long, mealType: String)
    suspend fun replaceDayPlan(userId: String, date: Long, meals: List<MealPlan>)
    suspend fun replaceWeekPlan(userId: String, weekStart: Long, meals: List<MealPlan>)
    suspend fun markMealCompleted(userId: String, date: Long, mealType: String, completed: Boolean)
}
