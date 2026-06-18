package com.tecsup.viora.ui.meals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tecsup.viora.BuildConfig
import com.tecsup.viora.data.repository.RecipeEnricher
import com.tecsup.viora.domain.model.ExternalRecipe
import com.tecsup.viora.domain.model.MealPlan
import com.tecsup.viora.domain.repository.AuthRepository
import com.tecsup.viora.domain.repository.MealPlanRepository
import com.tecsup.viora.domain.repository.ShoppingRepository
import com.tecsup.viora.domain.repository.SpoonacularRepository
import com.tecsup.viora.util.DateUtils
import com.tecsup.viora.util.RecipeTextFormatter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject
import kotlin.math.roundToInt

@HiltViewModel
class MealDetailViewModel @Inject constructor(
    private val spoonacularRepository: SpoonacularRepository,
    private val mealPlanRepository: MealPlanRepository,
    private val shoppingRepository: ShoppingRepository,
    private val recipeEnricher: RecipeEnricher,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _recipe = MutableStateFlow<ExternalRecipe?>(null)
    val recipe: StateFlow<ExternalRecipe?> = _recipe.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isEnriching = MutableStateFlow(false)
    val isEnriching: StateFlow<Boolean> = _isEnriching.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private var userId: String? = null
    private var enrichJobId: Int? = null

    init {
        viewModelScope.launch {
            authRepository.currentUser.collect { userId = it?.id }
        }
    }

    fun loadRecipe(spoonacularId: Int) {
        if (spoonacularId <= 0) {
            _error.value = "Receta no válida. Vuelve atrás e intenta con otro plato."
            return
        }
        viewModelScope.launch {
            _isLoading.value = true
            _isEnriching.value = false
            _error.value = null
            enrichJobId = spoonacularId

            recipeEnricher.getFromMemory(spoonacularId)?.let {
                _recipe.value = it
                _isLoading.value = false
                return@launch
            }

            shoppingRepository.getCachedRecipe(spoonacularId)?.let {
                recipeEnricher.rememberInMemory(it)
                _recipe.value = it
                _isLoading.value = false
                return@launch
            }

            spoonacularRepository.getRecipeDetail(spoonacularId)
                .onSuccess { base ->
                    _recipe.value = base
                    _isLoading.value = false
                    enrichInBackground(spoonacularId)
                }
                .onFailure {
                    _error.value = it.message ?: "No se pudo cargar la receta."
                    _isLoading.value = false
                }
        }
    }

    private fun enrichInBackground(recipeId: Int) {
        if (BuildConfig.GEMINI_API_KEY.isBlank()) return
        viewModelScope.launch {
            _isEnriching.value = true
            val enriched = recipeEnricher.enrichById(recipeId)
            if (enrichJobId == recipeId && enriched != null) {
                _recipe.value = enriched
                runCatching { shoppingRepository.cacheRecipe(enriched) }
            }
            if (enrichJobId == recipeId) {
                _isEnriching.value = false
            }
        }
    }

    fun scaledRecipe(servings: Int): ExternalRecipe? {
        val base = _recipe.value ?: return null
        if (base.servings <= 0) return base
        val factor = servings.toFloat() / base.servings.toFloat()
        return base.copy(
            servings = servings,
            calories = (base.calories * factor).roundToInt(),
            proteins = (base.proteins * factor).roundToInt(),
            fats = (base.fats * factor).roundToInt(),
            carbs = (base.carbs * factor).roundToInt(),
            ingredients = base.ingredients.map { scaleIngredient(it, factor) }
        )
    }

    fun cookingSteps(): List<String> {
        return RecipeTextFormatter.parseCookingSteps(_recipe.value?.instructions.orEmpty())
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun addToPlanner(mealType: String, date: Long = DateUtils.today(), servings: Int = _recipe.value?.servings ?: 1) {
        val user = userId ?: return
        val current = scaledRecipe(servings) ?: return
        viewModelScope.launch {
            _isSaving.value = true
            val mealPlan = MealPlan(
                id = UUID.randomUUID().toString(),
                userId = user,
                date = DateUtils.normalizeDate(date),
                mealType = mealType,
                recipeName = current.title,
                spoonacularId = current.id,
                imageUrl = current.imageUrl,
                calories = current.calories,
                proteins = current.proteins,
                fats = current.fats,
                carbs = current.carbs,
                instructions = current.instructions,
                source = "themealdb"
            )
            mealPlanRepository.removeMeal(user, mealPlan.date, mealType)
            mealPlanRepository.addMeal(mealPlan)
            _actionMessage.value = "$mealType planificado para hoy"
            _isSaving.value = false
        }
    }

    private fun scaleIngredient(ingredient: String, factor: Float): String {
        val match = Regex("""^(\d+(?:[.,]\d+)?)\s+(.*)""").find(ingredient) ?: return ingredient
        val amount = match.groupValues[1].replace(',', '.').toFloatOrNull() ?: return ingredient
        val scaled = (amount * factor * 10).roundToInt() / 10f
        val formatted = if (scaled % 1f == 0f) scaled.toInt().toString() else scaled.toString()
        return "$formatted ${match.groupValues[2]}"
    }
}
