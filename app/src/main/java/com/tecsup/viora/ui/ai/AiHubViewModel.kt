package com.tecsup.viora.ui.ai

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tecsup.viora.domain.model.DailyNutritionStats
import com.tecsup.viora.domain.model.DetectedMeal
import com.tecsup.viora.domain.model.MealPlan
import com.tecsup.viora.domain.model.MealScanEvaluation
import com.tecsup.viora.domain.model.NutritionLog
import com.tecsup.viora.domain.model.NutritionProfile
import com.tecsup.viora.domain.repository.AiChefRepository
import com.tecsup.viora.domain.repository.MealPlanRepository
import com.tecsup.viora.domain.repository.NutritionLogRepository
import com.tecsup.viora.domain.repository.NutritionRepository
import com.tecsup.viora.domain.repository.PantryRepository
import com.tecsup.viora.domain.repository.PantryScanRepository
import com.tecsup.viora.util.DateUtils
import com.tecsup.viora.util.NutritionGoalCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

sealed class AiHubUiState {
    data object Idle : AiHubUiState()
    data object LoadingPlan : AiHubUiState()
    data object Scanning : AiHubUiState()
    data class PlateScanned(val evaluation: MealScanEvaluation, val mealType: String) : AiHubUiState()
    data class Message(val text: String) : AiHubUiState()
    data class Error(val message: String) : AiHubUiState()
}

@HiltViewModel
class AiHubViewModel @Inject constructor(
    private val aiChefRepository: AiChefRepository,
    private val pantryRepository: PantryRepository,
    private val pantryScanRepository: PantryScanRepository,
    private val nutritionRepository: NutritionRepository,
    private val mealPlanRepository: MealPlanRepository,
    private val nutritionLogRepository: NutritionLogRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<AiHubUiState>(AiHubUiState.Idle)
    val uiState: StateFlow<AiHubUiState> = _uiState.asStateFlow()

    private val _todayPlan = MutableStateFlow<List<MealPlan>>(emptyList())
    val todayPlan: StateFlow<List<MealPlan>> = _todayPlan.asStateFlow()

    private val _stats = MutableStateFlow(DailyNutritionStats())
    val stats: StateFlow<DailyNutritionStats> = _stats.asStateFlow()

    private val _motivation = MutableStateFlow<String?>(null)
    val motivation: StateFlow<String?> = _motivation.asStateFlow()

    private val _isGeneratingPlan = MutableStateFlow(false)
    val isGeneratingPlan: StateFlow<Boolean> = _isGeneratingPlan.asStateFlow()

    private var profile: NutritionProfile? = null
    private var planEnsured = false

    fun load(userId: String) {
        viewModelScope.launch {
            nutritionRepository.getProfile(userId).collect { loaded ->
                profile = loaded
                if (loaded?.isComplete == true && !planEnsured) {
                    ensureWeekPlan(userId, loaded)
                }
            }
        }
        viewModelScope.launch {
            mealPlanRepository.getMealPlanByDate(userId, DateUtils.today()).collect { plan ->
                _todayPlan.value = plan
                refreshStats(userId)
                val currentProfile = profile
                if (plan.isEmpty() && currentProfile?.isComplete == true && !planEnsured) {
                    ensureWeekPlan(userId, currentProfile)
                }
            }
        }
        viewModelScope.launch {
            nutritionLogRepository.getLogsForDate(userId, DateUtils.today()).collect {
                refreshStats(userId)
            }
        }
    }

    private fun ensureWeekPlan(userId: String, currentProfile: NutritionProfile) {
        if (planEnsured || _isGeneratingPlan.value) return
        viewModelScope.launch {
            _isGeneratingPlan.value = true
            _uiState.value = AiHubUiState.LoadingPlan
            val weekStart = DateUtils.weekStart()
            val pantry = pantryRepository.getIngredients(userId).firstOrNull() ?: emptyList()
            aiChefRepository.generateWeeklyMealPlan(currentProfile, pantry, weekStart)
                .onSuccess { meals ->
                    val withUser = meals.map { it.copy(userId = userId) }
                    mealPlanRepository.replaceWeekPlan(userId, weekStart, withUser)
                    planEnsured = true
                    _uiState.value = AiHubUiState.Idle
                    loadMotivation(userId)
                }
                .onFailure {
                    _uiState.value = AiHubUiState.Error(it.message ?: "No se pudo generar el plan")
                }
            _isGeneratingPlan.value = false
        }
    }

    fun scanMealPlate(userId: String, bitmap: Bitmap) {
        viewModelScope.launch {
            _uiState.value = AiHubUiState.Scanning
            pantryScanRepository.detectMealFromPlate(bitmap)
                .onSuccess { detected ->
                    val mealType = resolveMealType(detected.mealType)
                    registerScannedMeal(userId, detected, mealType)
                }
                .onFailure {
                    _uiState.value = AiHubUiState.Error(it.message ?: "Error al escanear el plato")
                }
        }
    }

    private fun resolveMealType(detectedType: String): String {
        val plan = _todayPlan.value
        val preferred = DateUtils.currentMealType()
        val incomplete = plan.filter { !it.completed }
        if (incomplete.any { it.mealType == detectedType }) return detectedType
        if (incomplete.any { it.mealType == preferred }) return preferred
        return incomplete.firstOrNull()?.mealType ?: detectedType
    }

    private suspend fun registerScannedMeal(userId: String, detected: DetectedMeal, mealType: String) {
        val existing = _todayPlan.value.find { it.mealType == mealType }
        val calories = detected.calories.takeIf { it > 0 } ?: existing?.calories ?: 0
        val proteins = detected.proteins.takeIf { it > 0 } ?: existing?.proteins ?: 0
        val fats = detected.fats.takeIf { it > 0 } ?: existing?.fats ?: 0
        val carbs = detected.carbs.takeIf { it > 0 } ?: existing?.carbs ?: 0

        val logsBefore = nutritionLogRepository.getLogsForDate(userId, DateUtils.today()).firstOrNull() ?: emptyList()
        val caloriesBefore = logsBefore.sumOf { it.calories }
        val fatsBefore = logsBefore.sumOf { it.fats }

        val updated = MealPlan(
            id = existing?.id ?: UUID.randomUUID().toString(),
            userId = userId,
            date = DateUtils.today(),
            mealType = mealType,
            recipeName = detected.name,
            calories = calories,
            proteins = proteins,
            fats = fats,
            carbs = carbs,
            instructions = existing?.instructions.orEmpty(),
            completed = true,
            source = "scan"
        )

        mealPlanRepository.removeMeal(userId, DateUtils.today(), mealType)
        mealPlanRepository.addMeal(updated)
        nutritionLogRepository.logMeal(
            NutritionLog(
                id = UUID.randomUUID().toString(),
                userId = userId,
                date = DateUtils.today(),
                mealType = mealType,
                mealName = detected.name,
                calories = calories,
                proteins = proteins,
                fats = fats,
                carbs = carbs,
                source = "scan"
            )
        )

        val currentProfile = profile
        val evaluation = if (currentProfile != null) {
            NutritionGoalCalculator.evaluateMealScan(
                detected = detected.copy(
                    calories = calories,
                    proteins = proteins,
                    fats = fats,
                    carbs = carbs
                ),
                profile = currentProfile,
                caloriesConsumed = caloriesBefore,
                fatsConsumed = fatsBefore
            )
        } else {
            MealScanEvaluation(
                level = com.tecsup.viora.domain.model.MealFitLevel.GOOD,
                title = "Plato registrado",
                message = "¡$mealType registrado! Detectamos: ${detected.name}",
                suggestion = null,
                mealName = detected.name,
                mealCalories = calories,
                mealFats = fats,
                caloriesAfter = caloriesBefore + calories,
                fatsAfter = fatsBefore + fats,
                caloriesRemaining = 0,
                fatsRemaining = 0,
                targetCalories = 0,
                targetFats = 0
            )
        }

        _uiState.value = AiHubUiState.PlateScanned(evaluation, mealType)
        loadMotivation(userId)
    }

    private fun refreshStats(userId: String) {
        viewModelScope.launch {
            val logs = nutritionLogRepository.getLogsForDate(userId, DateUtils.today()).firstOrNull() ?: emptyList()
            val plan = _todayPlan.value
            val target = profile?.targetCalories ?: 0
            val consumed = logs.sumOf { it.calories }
            val streak = nutritionLogRepository.calculateStreakDays(userId)
            _stats.value = DailyNutritionStats(
                date = DateUtils.today(),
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
        }
    }

    private fun loadMotivation(userId: String) {
        viewModelScope.launch {
            val s = _stats.value
            val summary = "${s.mealsCompleted} comidas completadas, ${s.caloriesConsumed}/${s.targetCalories} kcal, racha ${s.streakDays} días"
            aiChefRepository.generateMotivationalMessage(summary, profile)
                .onSuccess { _motivation.value = it }
        }
    }

    fun resetState() {
        if (_uiState.value !is AiHubUiState.LoadingPlan && _uiState.value !is AiHubUiState.Scanning) {
            _uiState.value = AiHubUiState.Idle
        }
    }
}
