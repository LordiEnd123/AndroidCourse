package com.example.androidcourse.ui

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.androidcourse.data.DemoWeatherMode
import com.example.androidcourse.data.ReactorRepository
import com.example.androidcourse.data.TestModeController
import com.example.androidcourse.model.Reactor
import com.example.androidcourse.model.ReactorFilter
import com.example.androidcourse.model.ReactorSort
import com.example.androidcourse.model.StationSummary
import com.example.androidcourse.model.StationWeather
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class ReactorListViewModel @Inject constructor(
    private val repository: ReactorRepository,
    private val testModeController: TestModeController
) : ViewModel() {

    var searchQuery by mutableStateOf("")
        private set

    private val selectedFilter = MutableStateFlow(ReactorFilter.ALL)
    private val selectedSort = MutableStateFlow(ReactorSort.ID_ASC)
    private val refreshStatus = MutableStateFlow<WeatherRefreshStatus>(WeatherRefreshStatus.Idle)
    private val messageQueue = MutableStateFlow<List<UiMessage>>(emptyList())

    private var weatherJob: Job? = null
    private var nextAutoSyncAtMillis: Long = 0L

    private val reactorsFlow: Flow<List<Reactor>> = combine(
        snapshotFlow { searchQuery }
            .debounce { q -> if (q.isEmpty()) 0L else SEARCH_DEBOUNCE_MS }
            .map { it.trim() }
            .distinctUntilChanged(),
        selectedFilter,
        selectedSort
    ) { query, filter, sort ->
        Triple(query, filter, sort)
    }.flatMapLatest { (query, filter, sort) ->
        repository.observeReactors(query, filter, sort)
    }

    private val clockFlow: Flow<Long> = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(CLOCK_TICK_MS)
        }
    }

    private val dataFlow = combine(
        reactorsFlow,
        repository.observeSummary(),
        repository.observeCachedWeather(),
        clockFlow
    ) { reactors, summary, weather, nowMillis ->
        ListDataSnapshot(
            reactors = reactors,
            summary = summary,
            weather = weather,
            lastUpdatedLabel = weather?.let { formatRelativeTime(it.updatedAtMillis, nowMillis) }
        )
    }

    private val controlsFlow = combine(
        selectedFilter,
        selectedSort,
        refreshStatus,
        testModeController.mode,
        messageQueue.map { it.firstOrNull() }
    ) { filter, sort, status, demoMode, message ->
        ListControlsSnapshot(
            filter = filter,
            sort = sort,
            refreshStatus = status,
            demoMode = demoMode,
            message = message
        )
    }

    val uiState: StateFlow<ReactorListUiState> = combine(dataFlow, controlsFlow) { data, controls ->
        ReactorListUiState(
            reactors = data.reactors,
            summary = data.summary,
            selectedFilter = controls.filter,
            selectedSort = controls.sort,
            cachedWeather = data.weather,
            lastUpdatedLabel = data.lastUpdatedLabel,
            refreshStatus = controls.refreshStatus,
            isTestMode = testModeController.isTestMode,
            demoWeatherMode = controls.demoMode,
            message = controls.message
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ReactorListUiState(
            isTestMode = testModeController.isTestMode,
            demoWeatherMode = testModeController.mode.value
        )
    )

    init {
        viewModelScope.launch { repository.ensureSeeded() }
    }

    suspend fun runAutoSyncWhileVisible() {
        Log.d(LOG_TAG, "Автообновление активно (список на экране)")
        try {
            while (true) {
                val activeJob = weatherJob
                if (activeJob != null && activeJob.isActive) {
                    activeJob.join()
                    continue
                }
                val remaining = nextAutoSyncAtMillis - System.currentTimeMillis()
                if (remaining > 0L) {
                    delay(remaining)
                    continue
                }
                val job = launchWeatherRefresh(
                    trigger = "auto",
                    showSuccessMessage = false,
                    forceRestart = false
                )
                job?.join()
            }
        } finally {
            Log.d(LOG_TAG, "Автообновление остановлено (экран скрыт или приложение свёрнуто)")
        }
    }

    fun onSearchQueryChange(newQuery: String) {
        searchQuery = newQuery
    }

    fun selectFilter(filter: ReactorFilter) {
        selectedFilter.value = filter
    }

    fun selectSort(sort: ReactorSort) {
        selectedSort.value = sort
    }

    fun selectDemoMode(mode: DemoWeatherMode) {
        testModeController.setMode(mode)
        loadWeather(forceRestart = true)
    }

    fun loadWeather(forceRestart: Boolean = false) {
        launchWeatherRefresh(
            trigger = "manual",
            showSuccessMessage = true,
            forceRestart = forceRestart
        )
    }

    private fun launchWeatherRefresh(
        trigger: String,
        showSuccessMessage: Boolean,
        forceRestart: Boolean
    ): Job? {
        if (!forceRestart && weatherJob?.isActive == true) {
            return weatherJob
        }
        if (forceRestart) {
            weatherJob?.cancel()
        }
        val job = viewModelScope.launch {
            performWeatherRefresh(trigger = trigger, showSuccessMessage = showSuccessMessage)
        }
        weatherJob = job
        return job
    }

    private suspend fun performWeatherRefresh(trigger: String, showSuccessMessage: Boolean) {
        refreshStatus.value = WeatherRefreshStatus.Loading
        try {
            val fresh = repository.refreshWeather(trigger = trigger)
            refreshStatus.value = WeatherRefreshStatus.Idle
            nextAutoSyncAtMillis = System.currentTimeMillis() + AUTO_REFRESH_INTERVAL_MS
            if (showSuccessMessage) {
                emitMessage("Погода обновлена: ${fresh.temperatureC}°C")
            }
        } catch (e: CancellationException) {
            if (weatherJob == null || weatherJob?.isActive != true) {
                if (refreshStatus.value is WeatherRefreshStatus.Loading) {
                    refreshStatus.value = WeatherRefreshStatus.Idle
                }
            }
            throw e
        } catch (e: IOException) {
            refreshStatus.value = WeatherRefreshStatus.Failed(
                message = "Нет связи с метеостанцией",
                canRetry = true
            )
            nextAutoSyncAtMillis = System.currentTimeMillis() + AUTO_REFRESH_INTERVAL_MS
        } catch (e: HttpException) {
            refreshStatus.value = WeatherRefreshStatus.Failed(
                message = "Ошибка сервера (${e.code()})",
                canRetry = e.code() >= 500
            )
            nextAutoSyncAtMillis = System.currentTimeMillis() + AUTO_REFRESH_INTERVAL_MS
        } catch (e: SerializationException) {
            refreshStatus.value = WeatherRefreshStatus.Failed(
                message = "Некорректный формат данных метеостанции",
                canRetry = false
            )
            nextAutoSyncAtMillis = System.currentTimeMillis() + AUTO_REFRESH_INTERVAL_MS
        }
    }

    fun addReactor() {
        viewModelScope.launch {
            val name = repository.addReactor()
            emitMessage("Добавлен $name")
        }
    }

    fun removeReactor(id: Int) {
        viewModelScope.launch {
            val deletedName = repository.removeReactor(id)
            if (deletedName != null) {
                emitMessage("Удалён $deletedName")
            }
        }
    }

    fun togglePriority(id: Int) {
        viewModelScope.launch {
            val isNowPriority = repository.togglePriority(id) ?: return@launch
            emitMessage(if (isNowPriority) "Отмечен приоритетным" else "Снят приоритет")
        }
    }

    fun onMessageShown(id: Long) {
        messageQueue.update { queue -> queue.filterNot { it.id == id } }
    }

    private fun emitMessage(text: String) {
        messageQueue.update { queue -> queue + UiMessage(text = text) }
    }

    private data class ListDataSnapshot(
        val reactors: List<Reactor>,
        val summary: StationSummary,
        val weather: StationWeather?,
        val lastUpdatedLabel: String?
    )

    private data class ListControlsSnapshot(
        val filter: ReactorFilter,
        val sort: ReactorSort,
        val refreshStatus: WeatherRefreshStatus,
        val demoMode: DemoWeatherMode,
        val message: UiMessage?
    )

    private companion object {
        const val SEARCH_DEBOUNCE_MS = 350L
        const val CLOCK_TICK_MS = 15_000L
        const val AUTO_REFRESH_INTERVAL_MS = 60_000L
        const val LOG_TAG = "WeatherSync"
    }

    fun cancelActiveWeatherRequest() {
        val job = weatherJob ?: return
        if (job.isActive) {
            Log.d(LOG_TAG, "Отмена активного запроса погоды (приложение свёрнуто)")
            job.cancel()
        }
        weatherJob = null
        if (refreshStatus.value is WeatherRefreshStatus.Loading) {
            refreshStatus.value = WeatherRefreshStatus.Idle
        }
    }
}