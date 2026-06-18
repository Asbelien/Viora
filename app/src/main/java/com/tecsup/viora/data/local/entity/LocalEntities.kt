package com.tecsup.viora.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "meal_plan_cache")
data class MealPlanCacheEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val date: Long,
    val mealType: String,
    val recipeName: String,
    val spoonacularId: Int?,
    val imageUrl: String?,
    val calories: Int,
    val proteins: Int,
    val fats: Int,
    val carbs: Int,
    val instructions: String,
    val completed: Boolean,
    val source: String
)

@Entity(tableName = "recipe_cache")
data class RecipeCacheEntity(
    @PrimaryKey val spoonacularId: Int,
    val title: String,
    val imageUrl: String?,
    val readyInMinutes: Int,
    val servings: Int,
    val summary: String,
    val instructions: String,
    val ingredientsJson: String,
    val calories: Int,
    val proteins: Int,
    val fats: Int,
    val carbs: Int
)
