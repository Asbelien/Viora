package com.tecsup.viora.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.tecsup.viora.data.local.entity.MealPlanCacheEntity
import com.tecsup.viora.data.local.entity.RecipeCacheEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MealPlanCacheDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<MealPlanCacheEntity>)

    @Query("SELECT * FROM meal_plan_cache WHERE userId = :userId AND date = :date")
    fun observeByDate(userId: String, date: Long): Flow<List<MealPlanCacheEntity>>

    @Query("DELETE FROM meal_plan_cache")
    suspend fun deleteAll()
}

@Dao
interface RecipeCacheDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(recipe: RecipeCacheEntity)

    @Query("SELECT * FROM recipe_cache WHERE spoonacularId = :id LIMIT 1")
    suspend fun getById(id: Int): RecipeCacheEntity?

    @Query("SELECT COUNT(*) FROM recipe_cache")
    suspend fun count(): Int

    @Query("DELETE FROM recipe_cache")
    suspend fun deleteAll()
}
