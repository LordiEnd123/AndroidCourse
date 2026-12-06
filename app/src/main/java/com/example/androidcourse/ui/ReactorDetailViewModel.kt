package com.example.androidcourse.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.androidcourse.data.ReactorRepository
import com.example.androidcourse.model.Reactor
import com.example.androidcourse.navigation.ReactorDetailRoute
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch

@HiltViewModel(assistedFactory = ReactorDetailViewModel.Factory::class)
class ReactorDetailViewModel @AssistedInject constructor(
    @Assisted private val route: ReactorDetailRoute,
    private val repository: ReactorRepository
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(route: ReactorDetailRoute): ReactorDetailViewModel
    }

    var uiState by mutableStateOf(ReactorDetailUiState())
        private set

    init {
        viewModelScope.launch {
            repository.observeReactor(route.reactorId).collect { reactor ->
                uiState = uiState.copy(isLoading = false, reactor = reactor)
            }
        }
        viewModelScope.launch {
            repository.observeFuelDonors(route.reactorId).collect { donors ->
                uiState = uiState.copy(fuelDonors = donors)
            }
        }
        viewModelScope.launch {
            repository.observeCachedWeather().collect { weather ->
                uiState = uiState.copy(
                    coolingPower = weather?.coolingPower ?: Reactor.DEFAULT_COOLING_POWER
                )
            }
        }
    }

    fun generatePower() {
        viewModelScope.launch { repository.generatePower(route.reactorId) }
    }

    fun coolDown() {
        viewModelScope.launch { repository.coolDown(route.reactorId) }
    }

    fun refuel() {
        viewModelScope.launch { repository.refuel(route.reactorId) }
    }

    fun repair() {
        viewModelScope.launch { repository.repair(route.reactorId) }
    }

    fun reset() {
        viewModelScope.launch { repository.reset(route.reactorId) }
    }

    fun transferFuelFrom(donorId: Int) {
        viewModelScope.launch { repository.transferFuel(targetId = route.reactorId, donorId = donorId) }
    }

    fun togglePriority() {
        viewModelScope.launch { repository.togglePriority(route.reactorId) }
    }
}