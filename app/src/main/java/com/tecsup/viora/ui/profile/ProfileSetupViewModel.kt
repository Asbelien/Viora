package com.tecsup.viora.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tecsup.viora.domain.model.DeadlineType
import com.tecsup.viora.domain.model.NutritionProfile
import com.tecsup.viora.domain.model.WeightGoalPlan
import com.tecsup.viora.domain.repository.AuthRepository
import com.tecsup.viora.domain.repository.AiChefRepository
import com.tecsup.viora.domain.repository.MealPlanRepository
import com.tecsup.viora.domain.repository.NutritionRepository
import com.tecsup.viora.domain.repository.PantryRepository
import com.tecsup.viora.domain.repository.ShoppingRepository
import com.tecsup.viora.util.DateUtils
import com.tecsup.viora.util.NutritionGoalCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class ProfileSetupViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val nutritionRepository: NutritionRepository,
    private val aiChefRepository: AiChefRepository,
    private val mealPlanRepository: MealPlanRepository,
    private val pantryRepository: PantryRepository,
    private val shoppingRepository: ShoppingRepository
) : ViewModel() {

    private val _step = MutableStateFlow(0)
    val step: StateFlow<Int> = _step.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _setupComplete = MutableStateFlow(false)
    val setupComplete: StateFlow<Boolean> = _setupComplete.asStateFlow()

    private val _goalPreview = MutableStateFlow<WeightGoalPlan?>(null)
    val goalPreview: StateFlow<WeightGoalPlan?> = _goalPreview.asStateFlow()

    fun nextStep() {
        if (_step.value < 3) _step.value += 1
    }

    fun previousStep() {
        if (_step.value > 0) _step.value -= 1
    }

    fun previewGoal(
        age: Int,
        gender: String,
        currentWeight: Float,
        height: Float,
        activityLevel: String,
        goal: String,
        targetWeight: Float,
        deadlineType: DeadlineType,
        targetMonths: Int,
        targetDateMillis: Long
    ) {
        if (currentWeight <= 0f || height <= 0f || age <= 0) {
            _goalPreview.value = null
            return
        }
        _goalPreview.value = NutritionGoalCalculator.buildWeightGoalPlan(
            age = age,
            gender = gender,
            currentWeightKg = currentWeight,
            height = height,
            activityLevel = activityLevel,
            goal = goal,
            targetWeightKg = targetWeight,
            deadlineType = deadlineType,
            targetMonths = targetMonths,
            targetDateMillis = targetDateMillis
        )
    }

    fun saveProfileAndRecommend(
        age: Int,
        gender: String,
        weight: Float,
        height: Float,
        activityLevel: String,
        goal: String,
        targetWeight: Float,
        deadlineType: DeadlineType,
        targetMonths: Int,
        targetDateMillis: Long
    ) {
        when {
            age <= 0 -> {
                _error.value = "Ingresa una edad válida."
                return
            }
            weight <= 0f -> {
                _error.value = "Ingresa un peso válido."
                return
            }
            height <= 0f -> {
                _error.value = "Ingresa una altura válida."
                return
            }
            deadlineType == DeadlineType.DATE && targetDateMillis <= DateUtils.today() -> {
                _error.value = "La fecha objetivo debe ser posterior a hoy."
                return
            }
        }

        NutritionGoalCalculator.validateTargetWeight(goal, weight, targetWeight)?.let {
            _error.value = it
            return
        }

        viewModelScope.launch {
            _isSaving.value = true
            _error.value = null
            try {
                val userId = authRepository.currentUser.filterNotNull().first().id
                val plan = NutritionGoalCalculator.buildWeightGoalPlan(
                    age = age,
                    gender = gender,
                    currentWeightKg = weight,
                    height = height,
                    activityLevel = activityLevel,
                    goal = goal,
                    targetWeightKg = targetWeight,
                    deadlineType = deadlineType,
                    targetMonths = targetMonths,
                    targetDateMillis = targetDateMillis
                )

                val profile = NutritionGoalCalculator.applyPlanToProfile(
                    userId = userId,
                    profileId = UUID.randomUUID().toString(),
                    age = age,
                    gender = gender,
                    height = height,
                    activityLevel = activityLevel,
                    goal = goal,
                    plan = plan
                )
                nutritionRepository.saveProfile(profile)
                _setupComplete.value = true

                launch {
                    generateWeeklyPlan(userId, profile)
                }
            } catch (e: Exception) {
                _error.value = e.message ?: "Error al guardar perfil"
            } finally {
                _isSaving.value = false
            }
        }
    }

    private suspend fun generateWeeklyPlan(userId: String, profile: NutritionProfile) {
        val pantry = pantryRepository.getIngredients(userId).firstOrNull() ?: emptyList()
        val weekStart = DateUtils.weekStart()
        aiChefRepository.generateWeeklyMealPlan(profile, pantry, weekStart)
            .onSuccess { meals ->
                val withUser = meals.map { it.copy(userId = userId) }
                mealPlanRepository.replaceWeekPlan(userId, weekStart, withUser)
                shoppingRepository.cacheMealPlans(userId, withUser)
            }
    }
}
