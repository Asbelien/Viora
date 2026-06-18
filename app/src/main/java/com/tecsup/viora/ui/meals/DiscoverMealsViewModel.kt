package com.tecsup.viora.ui.meals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tecsup.viora.domain.model.NutritionProfile
import com.tecsup.viora.domain.model.RecommendedMeal
import com.tecsup.viora.domain.model.RecipeSearchFilter
import com.tecsup.viora.domain.repository.AuthRepository
import com.tecsup.viora.domain.repository.NutritionRepository
import com.tecsup.viora.domain.repository.SpoonacularRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DiscoverFilter(
    val label: String,
    val filter: RecipeSearchFilter
)

@HiltViewModel
class DiscoverMealsViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val nutritionRepository: NutritionRepository,
    private val mealRepository: SpoonacularRepository
) : ViewModel() {

    private val _meals = MutableStateFlow<List<RecommendedMeal>>(emptyList())
    val meals: StateFlow<List<RecommendedMeal>> = _meals.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private var profile: NutritionProfile? = null

    val quickFilters = listOf(
        DiscoverFilter("Para ti", RecipeSearchFilter(area = "Spanish")),
        DiscoverFilter("Española", RecipeSearchFilter(area = "Spanish")),
        DiscoverFilter("Mexicana", RecipeSearchFilter(area = "Mexican")),
        DiscoverFilter("Pollo", RecipeSearchFilter(query = "pollo", area = "Spanish")),
        DiscoverFilter("Mariscos", RecipeSearchFilter(query = "marisco", area = "Spanish")),
        DiscoverFilter("Vegetariano", RecipeSearchFilter(query = "vegetariano", diet = "vegetarian"))
    )

    init {
        viewModelScope.launch {
            authRepository.currentUser.collect { user ->
                user?.let { id ->
                    nutritionRepository.getProfile(id.id).collect { loaded ->
                        profile = loaded
                        if (_meals.value.isEmpty()) loadForYou()
                    }
                }
            }
        }
    }

    fun loadForYou() {
        loadRecipes(personalizedFilter(profile))
    }

    fun applyFilter(filter: RecipeSearchFilter) {
        loadRecipes(filter)
    }

    fun search(query: String) {
        applyFilter(RecipeSearchFilter(query = query))
    }

    fun clearError() {
        _error.value = null
    }

    private fun personalizedFilter(profile: NutritionProfile?): RecipeSearchFilter {
        val area = when (profile?.goal) {
            "Bajar peso" -> "Spanish"
            "Ganar masa muscular" -> "Spanish"
            else -> "Spanish"
        }
        val query = when (profile?.goal) {
            "Bajar peso" -> "ensalada"
            "Ganar masa muscular" -> "pollo"
            else -> "paella"
        }
        return RecipeSearchFilter(query = query, area = area)
    }

    private fun loadRecipes(filter: RecipeSearchFilter) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            mealRepository.searchRecipes(filter)
                .onSuccess { results ->
                    if (results.isEmpty()) {
                        _error.value = "No encontramos platillos. Prueba otra búsqueda."
                    } else {
                        _meals.value = results
                    }
                }
                .onFailure { error ->
                    _error.value = error.message
                }
            _isLoading.value = false
        }
    }
}
