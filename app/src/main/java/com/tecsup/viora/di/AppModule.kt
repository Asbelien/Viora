package com.tecsup.viora.di

import android.content.Context
import com.google.ai.client.generativeai.GenerativeModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.tecsup.viora.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import com.tecsup.viora.data.remote.themealdb.TheMealDbApi
import com.tecsup.viora.data.repository.AiChefRepositoryImpl
import com.tecsup.viora.data.repository.AuthRepositoryImpl
import com.tecsup.viora.data.repository.MealPlanRepositoryImpl
import com.tecsup.viora.data.repository.NutritionRepositoryImpl
import com.tecsup.viora.data.repository.PantryRepositoryImpl
import com.tecsup.viora.data.repository.RecipeRepositoryImpl
import com.tecsup.viora.data.repository.RecipeEnricher
import com.tecsup.viora.data.repository.SpoonacularRepositoryImpl
import com.tecsup.viora.domain.repository.AiChefRepository
import com.tecsup.viora.domain.repository.AuthRepository
import com.tecsup.viora.domain.repository.MealPlanRepository
import com.tecsup.viora.domain.repository.NutritionRepository
import com.tecsup.viora.domain.repository.PantryRepository
import com.tecsup.viora.domain.repository.RecipeRepository
import com.tecsup.viora.domain.repository.SpoonacularRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideFirebaseAuth(): FirebaseAuth = FirebaseAuth.getInstance()

    @Provides
    @Singleton
    fun provideFirebaseFirestore(): FirebaseFirestore = FirebaseFirestore.getInstance()

    @Provides
    @Singleton
    fun provideFirebaseStorage(): FirebaseStorage = FirebaseStorage.getInstance()

    @Provides
    @Singleton
    fun provideAuthRepository(
        @ApplicationContext context: Context,
        firebaseAuth: FirebaseAuth,
        firestore: FirebaseFirestore,
        storage: FirebaseStorage
    ): AuthRepository = AuthRepositoryImpl(context, firebaseAuth, firestore, storage)

    @Provides
    @Singleton
    fun provideNutritionRepository(firestore: FirebaseFirestore): NutritionRepository =
        NutritionRepositoryImpl(firestore)

    @Provides
    @Singleton
    fun providePantryRepository(firestore: FirebaseFirestore): PantryRepository =
        PantryRepositoryImpl(firestore)

    @Provides
    @Singleton
    fun provideRecipeRepository(firestore: FirebaseFirestore): RecipeRepository =
        RecipeRepositoryImpl(firestore)

    @Provides
    @Singleton
    fun provideMealPlanRepository(firestore: FirebaseFirestore): MealPlanRepository =
        MealPlanRepositoryImpl(firestore)

    @Provides
    @Singleton
    fun provideTheMealDbApi(): TheMealDbApi =
        Retrofit.Builder()
            .baseUrl("https://www.themealdb.com/api/json/v1/1/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(TheMealDbApi::class.java)

    @Provides
    @Singleton
    fun provideSpoonacularRepository(
        api: TheMealDbApi,
        recipeEnricher: RecipeEnricher
    ): SpoonacularRepository =
        SpoonacularRepositoryImpl(api, recipeEnricher)

    @Provides
    @Singleton
    fun provideNutritionLogRepository(firestore: FirebaseFirestore): com.tecsup.viora.domain.repository.NutritionLogRepository =
        com.tecsup.viora.data.repository.NutritionLogRepositoryImpl(firestore)

    @Provides
    @Singleton
    fun provideGenerativeModel(): GenerativeModel =
        GenerativeModel(
            modelName = "gemini-2.5-flash",
            apiKey = BuildConfig.GEMINI_API_KEY
        )

    @Provides
    @Singleton
    fun provideAiChefRepository(
        model: GenerativeModel,
        spoonacularRepository: SpoonacularRepository
    ): AiChefRepository = AiChefRepositoryImpl(model, spoonacularRepository)

    @Provides
    @Singleton
    fun providePantryScanRepository(model: GenerativeModel): com.tecsup.viora.domain.repository.PantryScanRepository =
        com.tecsup.viora.data.repository.PantryScanRepositoryImpl(model)
}
