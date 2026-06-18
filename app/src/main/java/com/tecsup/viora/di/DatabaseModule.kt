package com.tecsup.viora.di

import android.content.Context
import androidx.room.Room
import com.tecsup.viora.data.local.VioraDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): VioraDatabase =
        Room.databaseBuilder(context, VioraDatabase::class.java, "viora.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideMealPlanCacheDao(db: VioraDatabase) = db.mealPlanCacheDao()

    @Provides
    fun provideRecipeCacheDao(db: VioraDatabase) = db.recipeCacheDao()
}
