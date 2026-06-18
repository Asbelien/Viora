package com.tecsup.viora.ui.planner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tecsup.viora.domain.model.MealPlan
import com.tecsup.viora.domain.model.Recipe
import com.tecsup.viora.domain.repository.AuthRepository
import com.tecsup.viora.domain.repository.MealPlanRepository
import com.tecsup.viora.domain.repository.RecipeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PlannerViewModel @Inject constructor(
    private val mealPlanRepository: MealPlanRepository,
    private val recipeRepository: RecipeRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _selectedDate = MutableStateFlow(System.currentTimeMillis())
    val selectedDate: StateFlow<Long> = _selectedDate.asStateFlow()

    private val _meals = MutableStateFlow<List<MealPlan>>(emptyList())
    val meals: StateFlow<List<MealPlan>> = _meals.asStateFlow()

    private val _availableRecipes = MutableStateFlow<List<Recipe>>(emptyList())
    val availableRecipes: StateFlow<List<Recipe>> = _availableRecipes.asStateFlow()

    private val userId = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch {
            authRepository.currentUser.collect { userId.value = it?.id }
        }
        viewModelScope.launch {
            userId.flatMapLatest { id ->
                if (id == null) kotlinx.coroutines.flow.flowOf(emptyList())
                else recipeRepository.getAllRecipes(id)
            }.collect { _availableRecipes.value = it }
        }
    }

    fun loadMealsForDate(userId: String, date: Long) {
        _selectedDate.value = date
        val normalizedDate = normalizeDate(date)
        viewModelScope.launch {
            mealPlanRepository.getMealPlanByDate(userId, normalizedDate).collect {
                _meals.value = it
            }
        }
    }

    fun addMeal(userId: String, date: Long, mealType: String, recipe: Recipe) {
        viewModelScope.launch {
            val mealPlan = MealPlan(
                id = UUID.randomUUID().toString(),
                userId = userId,
                date = normalizeDate(date),
                mealType = mealType,
                recipeId = recipe.id,
                recipeName = recipe.name
            )
            mealPlanRepository.addMeal(mealPlan)
        }
    }

    fun removeMeal(userId: String, date: Long, mealType: String) {
        viewModelScope.launch {
            mealPlanRepository.removeMeal(userId, normalizeDate(date), mealType)
        }
    }

    fun shiftDate(days: Int) {
        _selectedDate.value = com.tecsup.viora.util.DateUtils.addDays(_selectedDate.value, days)
        userId.value?.let { loadMealsForDate(it, _selectedDate.value) }
    }

    fun addMealFromSuggestion(
        userId: String,
        date: Long,
        mealType: String,
        spoonacularId: Int,
        recipeName: String,
        imageUrl: String?
    ) {
        viewModelScope.launch {
            val normalized = normalizeDate(date)
            mealPlanRepository.removeMeal(userId, normalized, mealType)
            mealPlanRepository.addMeal(
                MealPlan(
                    id = UUID.randomUUID().toString(),
                    userId = userId,
                    date = normalized,
                    mealType = mealType,
                    recipeId = "",
                    recipeName = recipeName,
                    spoonacularId = spoonacularId,
                    imageUrl = imageUrl
                )
            )
        }
    }

    private fun normalizeDate(date: Long): Long {
        return com.tecsup.viora.util.DateUtils.normalizeDate(date)
    }
}
