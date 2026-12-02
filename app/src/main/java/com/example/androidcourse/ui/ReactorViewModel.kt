package com.example.androidcourse.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.androidcourse.data.ReactorNetworkSnapshot
import com.example.androidcourse.data.ReactorRepository
import com.example.androidcourse.model.Reactor
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException

class ReactorViewModel(
    private val repository: ReactorRepository
) : ViewModel() {

    private var weatherJob: Job? = null

    var uiState by mutableStateOf(
        repository.snapshot().toInitialUiState()
    )
        private set

    init {
        loadWeather()
    }

    fun loadWeather() {
        if (weatherJob?.isActive == true) return
        weatherJob = viewModelScope.launch {
            uiState = uiState.copy(weatherState = WeatherUiState.Loading)
            val fallbackCooling = Reactor.DEFAULT_COOLING_POWER
            val result = try {
                WeatherUiState.Content(repository.fetchStationWeather())
            } catch (e: IOException) {
                WeatherUiState.Error(
                    message = "Нет связи с метеостанцией. Охлаждение: штатное (-${fallbackCooling}°C)",
                    canRetry = true
                )
            } catch (e: HttpException) {
                val canRetry = e.code() >= 500
                WeatherUiState.Error(
                    message = "Ошибка сервера (${e.code()}). Охлаждение: штатное (-${fallbackCooling}°C)",
                    canRetry = canRetry
                )
            } catch (e: SerializationException) {
                WeatherUiState.Error(
                    message = "Некорректный формат данных метеостанции",
                    canRetry = false
                )
            }
            uiState = uiState.copy(weatherState = result)
        }
    }

    fun addReactor() = applySnapshot(repository.addReactor())
    fun removeReactor(id: Int) = applySnapshot(repository.removeReactor(id))
    fun generatePower(id: Int) = applySnapshot(repository.generatePower(id))
    fun coolDown(id: Int) = applySnapshot(repository.coolDown(id, uiState.currentCoolingPower))
    fun refuel(id: Int) = applySnapshot(repository.refuel(id))
    fun repair(id: Int) = applySnapshot(repository.repair(id))
    fun reset(id: Int) = applySnapshot(repository.reset(id))

    private fun applySnapshot(snapshot: ReactorNetworkSnapshot) {
        uiState = uiState.copy(
            reactors = snapshot.reactors,
            totalEnergy = snapshot.totalEnergy
        )
    }

    private fun ReactorNetworkSnapshot.toInitialUiState() = ReactorNetworkUiState(
        reactors = reactors,
        totalEnergy = totalEnergy
    )
}