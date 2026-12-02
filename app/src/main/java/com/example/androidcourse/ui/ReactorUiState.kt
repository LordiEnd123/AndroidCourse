package com.example.androidcourse.ui

import com.example.androidcourse.model.Reactor
import com.example.androidcourse.model.StationWeather

sealed interface WeatherUiState {
    data object Loading : WeatherUiState
    data class Content(val weather: StationWeather) : WeatherUiState
    data class Error(val message: String, val canRetry: Boolean) : WeatherUiState
}

data class ReactorNetworkUiState(
    val reactors: List<Reactor> = emptyList(),
    val totalEnergy: Int = 0,
    val weatherState: WeatherUiState = WeatherUiState.Loading
) {
    val activeCount: Int get() = reactors.count { it.canGenerate }
    val currentCoolingPower: Int
        get() = (weatherState as? WeatherUiState.Content)?.weather?.coolingPower
            ?: Reactor.DEFAULT_COOLING_POWER
}