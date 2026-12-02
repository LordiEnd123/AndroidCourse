package com.example.androidcourse.data

import com.example.androidcourse.model.Reactor
import com.example.androidcourse.model.StationWeather
import kotlinx.coroutines.delay
import retrofit2.HttpException
import java.io.IOException

data class ReactorNetworkSnapshot(
    val reactors: List<Reactor>,
    val totalEnergy: Int
)

class ReactorRepository(private val weatherApi: WeatherApi) {

    private var reactors: List<Reactor> = (1..INITIAL_REACTOR_COUNT).map { id ->
        Reactor(id = id, name = "Генератор $id")
    }
    private var nextId: Int = INITIAL_REACTOR_COUNT + 1
    private var totalEnergy: Int = 0

    fun snapshot(): ReactorNetworkSnapshot =
        ReactorNetworkSnapshot(reactors = reactors, totalEnergy = totalEnergy)

    fun addReactor(): ReactorNetworkSnapshot {
        val id = nextId++
        reactors = reactors + Reactor(id = id, name = "Генератор $id")
        return snapshot()
    }

    fun removeReactor(id: Int): ReactorNetworkSnapshot {
        reactors = reactors.filterNot { it.id == id }
        return snapshot()
    }

    fun generatePower(id: Int): ReactorNetworkSnapshot {
        val target = reactors.find { it.id == id } ?: return snapshot()
        val updated = target.generatePower()
        if (updated == target) return snapshot()

        val producedEnergy = updated.totalEnergy - target.totalEnergy
        reactors = reactors.map { if (it.id == id) updated else it }
        totalEnergy += producedEnergy
        return snapshot()
    }

    fun coolDown(id: Int, coolingPower: Int): ReactorNetworkSnapshot =
        updateReactor(id) { it.coolDown(coolingPower) }

    fun refuel(id: Int): ReactorNetworkSnapshot =
        updateReactor(id, Reactor::refuel)

    fun repair(id: Int): ReactorNetworkSnapshot =
        updateReactor(id, Reactor::repair)

    fun reset(id: Int): ReactorNetworkSnapshot =
        updateReactor(id, Reactor::reset)

    private fun updateReactor(id: Int, transform: (Reactor) -> Reactor): ReactorNetworkSnapshot {
        reactors = reactors.map { if (it.id == id) transform(it) else it }
        return snapshot()
    }

    suspend fun fetchStationWeather(): StationWeather {
        val dto = retryTemporaryErrors { weatherApi.getCurrentWeather() }
        return StationWeather(
            temperatureC = dto.current.temperatureC,
            windSpeedKmh = dto.current.windSpeedKmh
        )
    }

    private suspend fun <T> retryTemporaryErrors(
        times: Int = 3,
        initialDelayMs: Long = 500L,
        block: suspend () -> T
    ): T {
        var pause = initialDelayMs
        repeat(times - 1) {
            try {
                return block()
            } catch (e: IOException) {
            } catch (e: HttpException) {
                if (e.code() < 500) throw e
            }
            delay(pause)
            pause *= 2
        }
        return block()
    }

    private companion object {
        const val INITIAL_REACTOR_COUNT = 10
    }
}