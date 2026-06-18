package com.tecsup.viora.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tecsup.viora.domain.model.DailyNutritionStats
import com.tecsup.viora.domain.model.GoalProgress
import com.tecsup.viora.domain.model.MealPlan
import com.tecsup.viora.domain.model.NutritionProfile
import com.tecsup.viora.domain.model.Recipe
import com.tecsup.viora.domain.repository.AiChefRepository
import com.tecsup.viora.domain.repository.AuthRepository
import com.tecsup.viora.domain.repository.MealPlanRepository
import com.tecsup.viora.domain.repository.NutritionLogRepository
import com.tecsup.viora.domain.repository.NutritionRepository
import com.tecsup.viora.domain.repository.PantryRepository
import com.tecsup.viora.domain.repository.RecipeRepository
import com.tecsup.viora.util.CalendarDay
import com.tecsup.viora.util.DateUtils
import com.tecsup.viora.util.NutritionGoalCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class TodayMealUi(
    val mealType: String,
    val title: String,
    val subtitle: String,
    val imageUrl: String?,
    val spoonacularId: Int?,
    val recipeId: String?,
    val isPlanned: Boolean,
    val completed: Boolean = false,
    val calories: Int = 0
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val nutritionRepository: NutritionRepository,
    private val mealPlanRepository: MealPlanRepository,
    private val nutritionLogRepository: NutritionLogRepository,
    private val aiChefRepository: AiChefRepository,
    private val pantryRepository: PantryRepository,
    private val recipeRepository: RecipeRepository
) : ViewModel() {

    private val mealTypes = listOf("Desayuno", "Almuerzo", "Cena")

    private val _selectedDate = MutableStateFlow(DateUtils.today())
    val selectedDate: StateFlow<Long> = _selectedDate.asStateFlow()

    private val _weekDays = MutableStateFlow(DateUtils.getWeekDays(DateUtils.today()))
    val weekDays: StateFlow<List<CalendarDay>> = _weekDays.asStateFlow()

    private val _profile = MutableStateFlow<NutritionProfile?>(null)
    val profile: StateFlow<NutritionProfile?> = _profile.asStateFlow()

    private val _plannedMeals = MutableStateFlow<List<MealPlan>>(emptyList())
    val plannedMeals: StateFlow<List<MealPlan>> = _plannedMeals.asStateFlow()

    private val _todayMeals = MutableStateFlow<List<TodayMealUi>>(emptyList())
    val todayMeals: StateFlow<List<TodayMealUi>> = _todayMeals.asStateFlow()

    private val _stats = MutableStateFlow(DailyNutritionStats())
    val stats: StateFlow<DailyNutritionStats> = _stats.asStateFlow()

    private val _goalProgress = MutableStateFlow<GoalProgress?>(null)
    val goalProgress: StateFlow<GoalProgress?> = _goalProgress.asStateFlow()

    private val _isLoadingMeals = MutableStateFlow(false)
    val isLoadingMeals: StateFlow<Boolean> = _isLoadingMeals.asStateFlow()

    private val _availableRecipes = MutableStateFlow<List<Recipe>>(emptyList())
    val availableRecipes: StateFlow<List<Recipe>> = _availableRecipes.asStateFlow()

    private var mealsJob: Job? = null
    private var userId: String? = null
    private var planEnsured = false

    init {
        viewModelScope.launch {
            authRepository.currentUser.collect { user ->
                userId = user?.id
                user?.let { loadProfile(it.id) }
            }
        }
        viewModelScope.launch {
            authRepository.currentUser.flatMapLatest { user ->
                if (user == null) flowOf(emptyList())
                else recipeRepository.getAllRecipes(user.id)
            }.collect { recipes ->
                _availableRecipes.value = recipes
            }
        }
    }

    fun selectDate(date: Long) {
        _selectedDate.value = DateUtils.normalizeDate(date)
        _weekDays.value = DateUtils.getWeekDays(_selectedDate.value)
        userId?.let { loadMealsForDate(it, _selectedDate.value) }
    }

    fun shiftWeek(days: Int) {
        selectDate(DateUtils.addDays(_selectedDate.value, days))
    }

    fun goToToday() {
        selectDate(DateUtils.today())
    }

    private fun loadProfile(userId: String) {
        viewModelScope.launch {
            nutritionRepository.getProfile(userId).collect { profile ->
                _profile.value = profile
                loadMealsForDate(userId, _selectedDate.value)
                if (profile?.isComplete == true && !planEnsured) {
                    ensureWeeklyPlan(userId, profile)
                }
            }
        }
    }

    private fun ensureWeeklyPlan(userId: String, profile: NutritionProfile) {
        if (planEnsured || _isLoadingMeals.value) return
        viewModelScope.launch {
            val weekStart = DateUtils.weekStart()
            var totalMeals = 0
            for (offset in 0..6) {
                val date = DateUtils.addDays(weekStart, offset)
                val day = mealPlanRepository.getMealPlanByDate(userId, date).firstOrNull() ?: emptyList()
                totalMeals += day.size
            }
            if (totalMeals >= 15) {
                planEnsured = true
                return@launch
            }
            _isLoadingMeals.value = true
            val pantry = pantryRepository.getIngredients(userId).firstOrNull() ?: emptyList()
            aiChefRepository.generateWeeklyMealPlan(profile, pantry, weekStart)
                .onSuccess { meals ->
                    val withUser = meals.map { it.copy(userId = userId) }
                    mealPlanRepository.replaceWeekPlan(userId, weekStart, withUser)
                    planEnsured = true
                }
            _isLoadingMeals.value = false
        }
    }

    private fun loadMealsForDate(userId: String, date: Long) {
        mealsJob?.cancel()
        mealsJob = viewModelScope.launch {
            mealPlanRepository.getMealPlanByDate(userId, DateUtils.normalizeDate(date)).collect { meals ->
                _plannedMeals.value = meals
                rebuildTodayMeals(meals)
                refreshStats(userId, meals)
            }
        }
        viewModelScope.launch {
            nutritionLogRepository.getLogsForDate(userId, date).collect {
                refreshStats(userId, _plannedMeals.value)
            }
        }
    }

    private fun refreshStats(userId: String, plan: List<MealPlan>) {
        viewModelScope.launch {
            val logs = nutritionLogRepository.getLogsForDate(userId, _selectedDate.value).firstOrNull() ?: emptyList()
            val profile = _profile.value
            val target = profile?.targetCalories ?: 0
            val consumed = logs.sumOf { it.calories }
            val streak = nutritionLogRepository.calculateStreakDays(userId)
            _stats.value = DailyNutritionStats(
                date = _selectedDate.value,
                caloriesConsumed = consumed,
                targetCalories = target,
                proteinsConsumed = logs.sumOf { it.proteins },
                fatsConsumed = logs.sumOf { it.fats },
                carbsConsumed = logs.sumOf { it.carbs },
                targetProteins = profile?.targetProteins ?: 0,
                targetFats = profile?.targetFats ?: 0,
                targetCarbs = profile?.targetCarbs ?: 0,
                mealsCompleted = plan.count { it.completed },
                mealsTotal = plan.size.coerceAtLeast(3),
                streakDays = streak,
                progressPercent = if (target > 0) (consumed.toFloat() / target).coerceIn(0f, 1f) else 0f
            )

            profile?.let { current ->
                val start = current.goalStartDateMillis.takeIf { it > 0 } ?: DateUtils.today()
                val (daysOnTarget, daysLogged) = nutritionLogRepository.countAdherenceSince(
                    userId = userId,
                    startDate = start,
                    targetCalories = current.targetCalories,
                    goal = current.goal
                )
                _goalProgress.value = NutritionGoalCalculator.calculateGoalProgress(
                    profile = current,
                    daysOnTarget = daysOnTarget,
                    daysLogged = daysLogged
                )
            }
        }
    }

    fun removeMeal(mealType: String) {
        val uid = userId ?: return
        viewModelScope.launch {
            mealPlanRepository.removeMeal(uid, _selectedDate.value, mealType)
        }
    }

    fun addMealFromRecipe(mealType: String, recipe: Recipe) {
        val uid = userId ?: return
        viewModelScope.launch {
            mealPlanRepository.addMeal(
                MealPlan(
                    id = UUID.randomUUID().toString(),
                    userId = uid,
                    date = DateUtils.normalizeDate(_selectedDate.value),
                    mealType = mealType,
                    recipeId = recipe.id,
                    recipeName = recipe.name,
                    spoonacularId = recipe.spoonacularId,
                    imageUrl = recipe.imageUrl,
                    calories = recipe.calories,
                    source = "themealdb"
                )
            )
        }
    }

    private fun rebuildTodayMeals(planned: List<MealPlan>) {
        _todayMeals.value = mealTypes.map { type ->
            val plannedMeal = planned.find { it.mealType == type }
            if (plannedMeal != null) {
                TodayMealUi(
                    mealType = type,
                    title = plannedMeal.recipeName,
                    subtitle = when {
                        plannedMeal.completed -> "Registrado ✓ · ${plannedMeal.calories} kcal"
                        plannedMeal.source == "spoonacular" || plannedMeal.source == "themealdb" ->
                            "Plan semanal · Toca para ver receta"
                        else -> "Plan IA · Escanea tu plato al comer"
                    },
                    imageUrl = plannedMeal.imageUrl,
                    spoonacularId = plannedMeal.spoonacularId,
                    recipeId = plannedMeal.recipeId.takeIf { it.isNotBlank() },
                    isPlanned = true,
                    completed = plannedMeal.completed,
                    calories = plannedMeal.calories
                )
            } else {
                TodayMealUi(
                    mealType = type,
                    title = "Preparando tu plan...",
                    subtitle = "La IA está organizando tu menú",
                    imageUrl = null,
                    spoonacularId = null,
                    recipeId = null,
                    isPlanned = false
                )
            }
        }
    }
}
