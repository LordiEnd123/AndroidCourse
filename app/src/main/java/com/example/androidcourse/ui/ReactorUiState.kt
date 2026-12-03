package com.example.androidcourse.ui

import com.example.androidcourse.data.DemoWeatherMode
import com.example.androidcourse.model.Reactor
import com.example.androidcourse.model.ReactorFilter
import com.example.androidcourse.model.ReactorSort
import com.example.androidcourse.model.StationWeather

sealed interface WeatherUiState {
    data class Loading(val cached: StationWeather? = null) : WeatherUiState
    data class Content(val weather: StationWeather) : WeatherUiState
    data class Error(
        val message: String,
        val canRetry: Boolean,
        val cached: StationWeather? = null
    ) : WeatherUiState
}

data class ReactorListUiState(
    val reactors: List<Reactor> = emptyList(),
    val totalCount: Int = 0,
    val activeCount: Int = 0,
    val totalEnergy: Int = 0,
    val selectedFilter: ReactorFilter = ReactorFilter.ALL,
    val selectedSort: ReactorSort = ReactorSort.ID_ASC,
    val weatherState: WeatherUiState = WeatherUiState.Loading(),
    val isTestMode: Boolean = false,
    val demoWeatherMode: DemoWeatherMode = DemoWeatherMode.SUCCESS
)

data class ReactorDetailUiState(
    val isLoading: Boolean = true,
    val reactor: Reactor? = null,
    val fuelDonors: List<Reactor> = emptyList(),
    val coolingPower: Int = Reactor.DEFAULT_COOLING_POWER
)