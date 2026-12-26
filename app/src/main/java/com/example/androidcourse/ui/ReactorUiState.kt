package com.example.androidcourse.ui

import com.example.androidcourse.data.DemoWeatherMode
import com.example.androidcourse.model.Reactor
import com.example.androidcourse.model.ReactorFilter
import com.example.androidcourse.model.ReactorSort
import com.example.androidcourse.model.StationSummary
import com.example.androidcourse.model.StationWeather

data class UiMessage(
    val id: Long = System.nanoTime(),
    val text: String
)

sealed interface WeatherRefreshStatus {
    data object Idle : WeatherRefreshStatus
    data object Loading : WeatherRefreshStatus
    data class Failed(
        val message: String,
        val canRetry: Boolean
    ) : WeatherRefreshStatus
}

data class ReactorListUiState(
    val reactors: List<Reactor> = emptyList(),
    val summary: StationSummary = StationSummary(),
    val selectedFilter: ReactorFilter = ReactorFilter.ALL,
    val selectedSort: ReactorSort = ReactorSort.ID_ASC,
    val cachedWeather: StationWeather? = null,
    val lastUpdatedLabel: String? = null,
    val refreshStatus: WeatherRefreshStatus = WeatherRefreshStatus.Idle,
    val isTestMode: Boolean = false,
    val demoWeatherMode: DemoWeatherMode = DemoWeatherMode.SUCCESS,
    val message: UiMessage? = null
)

sealed interface ReactorDetailContent {
    data object Loading : ReactorDetailContent
    data class Found(val reactor: Reactor) : ReactorDetailContent
    data object Deleted : ReactorDetailContent
}

data class ReactorDetailUiState(
    val content: ReactorDetailContent = ReactorDetailContent.Loading,
    val summary: StationSummary = StationSummary(),
    val fuelDonors: List<Reactor> = emptyList(),
    val coolingPower: Int = Reactor.DEFAULT_COOLING_POWER,
    val message: UiMessage? = null
)