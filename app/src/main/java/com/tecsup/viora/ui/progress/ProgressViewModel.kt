package com.tecsup.viora.ui.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tecsup.viora.domain.model.DailyNutritionStats
import com.tecsup.viora.domain.model.GoalProgress
import com.tecsup.viora.domain.model.NutritionLog
import com.tecsup.viora.domain.model.NutritionProfile
import com.tecsup.viora.domain.repository.AuthRepository
import com.tecsup.viora.domain.repository.NutritionLogRepository
import com.tecsup.viora.domain.repository.NutritionRepository
import com.tecsup.viora.util.DateUtils
import com.tecsup.viora.util.NutritionGoalCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import javax.inject.Inject

data class WeekDayBar(
    val label: String,
    val dateMillis: Long,
    val calories: Int,
    val targetCalories: Int,
    val onTarget: Boolean,
    val isToday: Boolean
)

data class MacroUi(
    val label: String,
    val consumed: Int,
    val target: Int,
    val unit: String
)

@HiltViewModel
class ProgressViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val nutritionRepository: NutritionRepository,
    private val nutritionLogRepository: NutritionLogRepository
) : ViewModel() {

    private val dayFormatter = SimpleDateFormat("EEE", Locale("es", "ES"))

    private val _profile = MutableStateFlow<NutritionProfile?>(null)
    val profile: StateFlow<NutritionProfile?> = _profile.asStateFlow()

    private val _stats = MutableStateFlow(DailyNutritionStats())
    val stats: StateFlow<DailyNutritionStats> = _stats.asStateFlow()

    private val _goalProgress = MutableStateFlow<GoalProgress?>(null)
    val goalProgress: StateFlow<GoalProgress?> = _goalProgress.asStateFlow()

    private val _weekBars = MutableStateFlow<List<WeekDayBar>>(emptyList())
    val weekBars: StateFlow<List<WeekDayBar>> = _weekBars.asStateFlow()

    private val _macros = MutableStateFlow<List<MacroUi>>(emptyList())
    val macros: StateFlow<List<MacroUi>> = _macros.asStateFlow()

    private val _recentLogs = MutableStateFlow<List<NutritionLog>>(emptyList())
    val recentLogs: StateFlow<List<NutritionLog>> = _recentLogs.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private var userId: String? = null

    init {
        viewModelScope.launch {
            authRepository.currentUser.collect { user ->
                userId = user?.id
                user?.let { loadAll(it.id) }
            }
        }
    }

    fun refresh() {
        userId?.let { id ->
            viewModelScope.launch { loadAll(id) }
        }
    }

    private suspend fun loadAll(userId: String) {
        _isLoading.value = true
        val today = DateUtils.today()

        nutritionRepository.getProfile(userId).firstOrNull()?.let { profile ->
            _profile.value = profile
        }

        val profile = _profile.value
        val target = profile?.targetCalories ?: 0
        val goal = profile?.goal ?: ""

        val logs = nutritionLogRepository.getLogsForDate(userId, today).firstOrNull() ?: emptyList()
        val streak = nutritionLogRepository.calculateStreakDays(userId)

        _stats.value = DailyNutritionStats(
            date = today,
            caloriesConsumed = logs.sumOf { it.calories },
            targetCalories = target,
            proteinsConsumed = logs.sumOf { it.proteins },
            fatsConsumed = logs.sumOf { it.fats },
            carbsConsumed = logs.sumOf { it.carbs },
            targetProteins = profile?.targetProteins ?: 0,
            targetFats = profile?.targetFats ?: 0,
            targetCarbs = profile?.targetCarbs ?: 0,
            mealsCompleted = logs.size,
            mealsTotal = 3,
            streakDays = streak,
            progressPercent = if (target > 0) {
                (logs.sumOf { it.calories }.toFloat() / target).coerceIn(0f, 1f)
            } else 0f
        )

        _macros.value = listOf(
            MacroUi("Proteínas", _stats.value.proteinsConsumed, _stats.value.targetProteins, "g"),
            MacroUi("Grasas", _stats.value.fatsConsumed, _stats.value.targetFats, "g"),
            MacroUi("Carbos", _stats.value.carbsConsumed, _stats.value.targetCarbs, "g")
        )

        profile?.let { current ->
            val start = current.goalStartDateMillis.takeIf { it > 0 } ?: today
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

        val weekStart = DateUtils.weekStart(today)
        val dailyTotals = nutritionLogRepository.getDailyTotalsSince(userId, weekStart)
        _weekBars.value = (0..6).map { offset ->
            val date = DateUtils.addDays(weekStart, offset)
            val calories = dailyTotals[date] ?: 0
            val onTarget = when {
                target <= 0 -> calories > 0
                goal == "Bajar peso" -> calories in 1..(target + 150)
                goal == "Ganar masa muscular" -> calories >= target - 150
                else -> kotlin.math.abs(calories - target) <= 150
            }
            WeekDayBar(
                label = dayFormatter.format(date).replaceFirstChar { it.uppercase() }.take(3),
                dateMillis = date,
                calories = calories,
                targetCalories = target,
                onTarget = onTarget,
                isToday = DateUtils.isSameDay(date, today)
            )
        }

        _recentLogs.value = nutritionLogRepository.getRecentLogs(userId)
        _isLoading.value = false
    }
}
