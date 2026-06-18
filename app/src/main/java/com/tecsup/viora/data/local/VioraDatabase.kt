package com.tecsup.viora.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.tecsup.viora.data.local.dao.MealPlanCacheDao
import com.tecsup.viora.data.local.dao.RecipeCacheDao
import com.tecsup.viora.data.local.entity.MealPlanCacheEntity
import com.tecsup.viora.data.local.entity.RecipeCacheEntity

@Database(
    entities = [MealPlanCacheEntity::class, RecipeCacheEntity::class],
    version = 2,
    exportSchema = false
)
abstract class VioraDatabase : RoomDatabase() {
    abstract fun mealPlanCacheDao(): MealPlanCacheDao
    abstract fun recipeCacheDao(): RecipeCacheDao
}
