package com.example.androidcourse.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.androidcourse.data.ReactorRepository
import com.example.androidcourse.model.Reactor
import com.example.androidcourse.navigation.ReactorDetailRoute
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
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

    private val messageQueue = MutableStateFlow<List<UiMessage>>(emptyList())

    val uiState: StateFlow<ReactorDetailUiState> = combine(
        repository.observeReactor(route.reactorId),
        repository.observeSummary(),
        repository.observeFuelDonors(route.reactorId),
        repository.observeCachedWeather(),
        messageQueue.map { it.firstOrNull() }
    ) { reactor, summary, donors, weather, message ->
        ReactorDetailUiState(
            content = if (reactor != null) {
                ReactorDetailContent.Found(reactor)
            } else {
                ReactorDetailContent.Deleted
            },
            summary = summary,
            fuelDonors = donors,
            coolingPower = weather?.coolingPower ?: Reactor.DEFAULT_COOLING_POWER,
            message = message
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ReactorDetailUiState()
    )

    fun generatePower() {
        viewModelScope.launch {
            if (repository.generatePower(route.reactorId)) {
                emitMessage("Форсаж выполнен (+${Reactor.ENERGY_PER_GENERATION} МВт·ч)")
            }
        }
    }

    fun coolDown() {
        viewModelScope.launch {
            val delta = repository.coolDown(route.reactorId)
            if (delta != null && delta > 0) {
                emitMessage("Охлаждено на ${delta}°C")
            }
        }
    }

    fun refuel() {
        viewModelScope.launch {
            if (repository.refuel(route.reactorId)) {
                emitMessage("Генератор заправлен")
            }
        }
    }

    fun repair() {
        viewModelScope.launch {
            if (repository.repair(route.reactorId)) {
                emitMessage("Корпус отремонтирован")
            }
        }
    }

    fun togglePriority() {
        viewModelScope.launch {
            val isNowPriority = repository.togglePriority(route.reactorId) ?: return@launch
            emitMessage(if (isNowPriority) "Отмечен приоритетным" else "Снят приоритет")
        }
    }

    fun reset() {
        viewModelScope.launch {
            if (repository.reset(route.reactorId)) {
                emitMessage("Генератор сброшен")
            }
        }
    }

    fun transferFuelFrom(donorId: Int) {
        viewModelScope.launch {
            val amount = repository.transferFuel(targetId = route.reactorId, donorId = donorId)
            if (amount > 0) {
                emitMessage("Перекачано $amount ед. топлива")
            }
        }
    }

    fun onMessageShown(id: Long) {
        messageQueue.update { queue -> queue.filterNot { it.id == id } }
    }

    private fun emitMessage(text: String) {
        messageQueue.update { queue -> queue + UiMessage(text = text) }
    }
}