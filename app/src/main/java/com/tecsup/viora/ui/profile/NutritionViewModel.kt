package com.tecsup.viora.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tecsup.viora.domain.model.DeadlineType
import com.tecsup.viora.domain.model.NutritionProfile
import com.tecsup.viora.domain.repository.NutritionRepository
import com.tecsup.viora.util.DateUtils
import com.tecsup.viora.util.NutritionGoalCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class NutritionViewModel @Inject constructor(
    private val repository: NutritionRepository
) : ViewModel() {

    private val _profile = MutableStateFlow<NutritionProfile?>(null)
    val profile: StateFlow<NutritionProfile?> = _profile.asStateFlow()

    fun loadProfile(userId: String) {
        viewModelScope.launch {
            repository.getProfile(userId).collect {
                _profile.value = it
            }
        }
    }

    fun saveProfile(
        userId: String,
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
        viewModelScope.launch {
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
                targetDateMillis = targetDateMillis,
                startDateMillis = _profile.value?.goalStartDateMillis?.takeIf { it > 0 } ?: DateUtils.today()
            )
            val newProfile = NutritionGoalCalculator.applyPlanToProfile(
                userId = userId,
                profileId = _profile.value?.id ?: UUID.randomUUID().toString(),
                age = age,
                gender = gender,
                height = height,
                activityLevel = activityLevel,
                goal = goal,
                plan = plan
            )
            repository.saveProfile(newProfile)
        }
    }
}
