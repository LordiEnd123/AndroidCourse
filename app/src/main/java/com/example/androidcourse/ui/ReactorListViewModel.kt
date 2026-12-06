package com.example.androidcourse.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.androidcourse.data.DemoWeatherMode
import com.example.androidcourse.data.ReactorRepository
import com.example.androidcourse.data.TestModeController
import com.example.androidcourse.model.Reactor
import com.example.androidcourse.model.ReactorFilter
import com.example.androidcourse.model.ReactorSort
import com.example.androidcourse.model.StationWeather
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject

@HiltViewModel
class ReactorListViewModel @Inject constructor(
    private val repository: ReactorRepository,
    private val testModeController: TestModeController
) : ViewModel() {

    private var listJob: Job? = null
    private var weatherJob: Job? = null
    private var latestCachedWeather: StationWeather? = null

    var uiState by mutableStateOf(
        ReactorListUiState(
            isTestMode = testModeController.isTestMode,
            demoWeatherMode = testModeController.mode.value
        )
    )
        private set

    init {
        viewModelScope.launch { repository.ensureSeeded() }
        observeReactors(uiState.selectedFilter, uiState.selectedSort)
        observeStationMeta()
        loadWeather()
    }

    private fun observeReactors(filter: ReactorFilter, sort: ReactorSort) {
        listJob?.cancel()
        listJob = viewModelScope.launch {
            repository.observeReactors(filter, sort).collect { reactors ->
                uiState = uiState.copy(reactors = reactors)
            }
        }
    }

    private fun observeStationMeta() {
        viewModelScope.launch {
            repository.observeTotalCount().collect { count ->
                uiState = uiState.copy(totalCount = count)
            }
        }
        viewModelScope.launch {
            repository.observeActiveCount().collect { active ->
                uiState = uiState.copy(activeCount = active)
            }
        }
        viewModelScope.launch {
            repository.observeTotalEnergy().collect { energy ->
                uiState = uiState.copy(totalEnergy = energy)
            }
        }
        viewModelScope.launch {
            repository.observeCachedWeather().collect { cached ->
                latestCachedWeather = cached
                val current = uiState.weatherState
                if (cached != null) {
                    uiState = uiState.copy(
                        weatherState = when (current) {
                            is WeatherUiState.Loading -> current.copy(cached = cached)
                            is WeatherUiState.Error -> current.copy(cached = cached)
                            is WeatherUiState.Content -> current
                        }
                    )
                }
            }
        }
        viewModelScope.launch {
            testModeController.mode.collect { mode ->
                uiState = uiState.copy(demoWeatherMode = mode)
            }
        }
    }

    fun selectFilter(filter: ReactorFilter) {
        if (uiState.selectedFilter == filter) return
        uiState = uiState.copy(selectedFilter = filter)
        observeReactors(filter, uiState.selectedSort)
    }

    fun selectSort(sort: ReactorSort) {
        if (uiState.selectedSort == sort) return
        uiState = uiState.copy(selectedSort = sort)
        observeReactors(uiState.selectedFilter, sort)
    }

    fun selectDemoMode(mode: DemoWeatherMode) {
        testModeController.setMode(mode)
        loadWeather(forceRestart = true)
    }

    fun loadWeather(forceRestart: Boolean = false) {
        if (!forceRestart && weatherJob?.isActive == true) return
        if (forceRestart) weatherJob?.cancel()
        weatherJob = viewModelScope.launch {
            uiState = uiState.copy(weatherState = WeatherUiState.Loading(cached = latestCachedWeather))
            val fallbackCooling = Reactor.DEFAULT_COOLING_POWER
            val result = try {
                WeatherUiState.Content(repository.refreshWeather())
            } catch (e: IOException) {
                WeatherUiState.Error(
                    message = if (latestCachedWeather != null) {
                        "Нет связи с метеостанцией"
                    } else {
                        "Нет связи с метеостанцией. Охлаждение: штатное (-${fallbackCooling}°C)"
                    },
                    canRetry = true,
                    cached = latestCachedWeather
                )
            } catch (e: HttpException) {
                val canRetry = e.code() >= 500
                WeatherUiState.Error(
                    message = if (latestCachedWeather != null) {
                        "Ошибка сервера (${e.code()})"
                    } else {
                        "Ошибка сервера (${e.code()}). Охлаждение: штатное (-${fallbackCooling}°C)"
                    },
                    canRetry = canRetry,
                    cached = latestCachedWeather
                )
            } catch (e: SerializationException) {
                WeatherUiState.Error(
                    message = "Некорректный формат данных метеостанции",
                    canRetry = false,
                    cached = latestCachedWeather
                )
            }
            uiState = uiState.copy(weatherState = result)
        }
    }

    fun addReactor() {
        viewModelScope.launch { repository.addReactor() }
    }

    fun removeReactor(id: Int) {
        viewModelScope.launch { repository.removeReactor(id) }
    }

    fun togglePriority(id: Int) {
        viewModelScope.launch { repository.togglePriority(id) }
    }
}