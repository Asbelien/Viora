package com.tecsup.viora.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tecsup.viora.domain.model.NutritionProfile
import com.tecsup.viora.domain.repository.AuthRepository
import com.tecsup.viora.domain.repository.NutritionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AppStateViewModel @Inject constructor(
    authRepository: AuthRepository,
    nutritionRepository: NutritionRepository
) : ViewModel() {

    val appRoute: StateFlow<AppRoute> = authRepository.currentUser.flatMapLatest { user ->
        if (user == null) {
            flowOf(AppRoute.Unauthenticated)
        } else {
            nutritionRepository.getProfile(user.id).map { profile ->
                if (profile?.isComplete == true) AppRoute.Main else AppRoute.ProfileSetup
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppRoute.Loading)
}
