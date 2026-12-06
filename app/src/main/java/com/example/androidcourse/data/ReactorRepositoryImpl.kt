package com.example.androidcourse.data

import androidx.room3.withWriteTransaction
import com.example.androidcourse.data.local.ReactorDao
import com.example.androidcourse.data.local.ReactorDatabase
import com.example.androidcourse.data.local.ReactorEntity
import com.example.androidcourse.data.local.StationStatsDao
import com.example.androidcourse.data.local.StationStatsEntity
import com.example.androidcourse.data.local.WeatherCacheDao
import com.example.androidcourse.data.local.WeatherCacheEntity
import com.example.androidcourse.data.local.toDomain
import com.example.androidcourse.data.local.toEntity
import com.example.androidcourse.model.Reactor
import com.example.androidcourse.model.ReactorFilter
import com.example.androidcourse.model.ReactorSort
import com.example.androidcourse.model.StationWeather
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReactorRepositoryImpl @Inject constructor(
    private val db: ReactorDatabase,
    private val reactorDao: ReactorDao,
    private val stationStatsDao: StationStatsDao,
    private val weatherCacheDao: WeatherCacheDao,
    private val weatherApi: WeatherApi
) : ReactorRepository {

    override fun observeReactors(filter: ReactorFilter, sort: ReactorSort): Flow<List<Reactor>> =
        reactorDao.observeFiltered(filter.name, sort.name).map { list -> list.map { it.toDomain() } }

    override fun observeReactor(id: Int): Flow<Reactor?> =
        reactorDao.observeById(id).map { it?.toDomain() }

    override fun observeFuelDonors(targetId: Int): Flow<List<Reactor>> =
        reactorDao.observeFuelDonors(targetId).map { list -> list.map { it.toDomain() } }

    override fun observeTotalCount(): Flow<Int> = reactorDao.observeTotalCount()

    override fun observeActiveCount(): Flow<Int> = reactorDao.observeActiveCount()

    override fun observeTotalEnergy(): Flow<Int> =
        stationStatsDao.observeStats().map { it?.totalEnergy ?: 0 }

    override fun observeCachedWeather(): Flow<StationWeather?> =
        weatherCacheDao.observeCache().map { it?.toDomain() }

    override suspend fun ensureSeeded() {
        db.withWriteTransaction {
            if (stationStatsDao.getStats() != null) return@withWriteTransaction
            val initialReactors = (1..INITIAL_REACTOR_COUNT).map { i ->
                val priority = (i % 5 == 1)
                when (i % 6) {
                    1 -> ReactorEntity(name = "Генератор $i", fuel = 80, temperature = 30, hull = 100, totalEnergy = i * 50, isPriority = priority)
                    2 -> ReactorEntity(name = "Генератор $i", fuel = 15, temperature = 45, hull = 90, totalEnergy = i * 50, isPriority = priority)
                    3 -> ReactorEntity(name = "Генератор $i", fuel = 60, temperature = 95, hull = 65, totalEnergy = i * 100, isPriority = priority)
                    4 -> ReactorEntity(name = "Генератор $i", fuel = 10, temperature = 100, hull = 40, totalEnergy = i * 100, isPriority = priority)
                    5 -> ReactorEntity(name = "Генератор $i", fuel = 100, temperature = 25, hull = 100, totalEnergy = 0, isPriority = priority)
                    else -> ReactorEntity(name = "Генератор $i", fuel = 0, temperature = 120, hull = 0, totalEnergy = 200, isPriority = priority)
                }
            }
            reactorDao.upsertAll(initialReactors)
            stationStatsDao.upsert(
                StationStatsEntity(
                    id = 1,
                    totalEnergy = initialReactors.sumOf { it.totalEnergy },
                    nextReactorNumber = INITIAL_REACTOR_COUNT + 1
                )
            )
        }
    }

    override suspend fun addReactor() {
        db.withWriteTransaction {
            val stats = stationStatsDao.getStats() ?: StationStatsEntity()
            val number = stats.nextReactorNumber
            reactorDao.upsert(ReactorEntity(name = "Генератор $number"))
            stationStatsDao.upsert(stats.copy(nextReactorNumber = number + 1))
        }
    }

    override suspend fun removeReactor(id: Int) {
        reactorDao.delete(id)
    }

    override suspend fun generatePower(id: Int) {
        db.withWriteTransaction {
            val current = reactorDao.byId(id)?.toDomain() ?: return@withWriteTransaction
            val updated = current.generatePower()
            if (updated == current) return@withWriteTransaction

            val produced = updated.totalEnergy - current.totalEnergy
            val stats = stationStatsDao.getStats() ?: StationStatsEntity()
            reactorDao.upsert(updated.toEntity())
            stationStatsDao.upsert(stats.copy(totalEnergy = stats.totalEnergy + produced))
        }
    }

    override suspend fun coolDown(id: Int) {
        db.withWriteTransaction {
            val current = reactorDao.byId(id)?.toDomain() ?: return@withWriteTransaction
            val coolingPower = weatherCacheDao.getCache()?.toDomain()?.coolingPower
                ?: Reactor.DEFAULT_COOLING_POWER
            val updated = current.coolDown(coolingPower)
            if (updated != current) {
                reactorDao.upsert(updated.toEntity())
            }
        }
    }

    override suspend fun refuel(id: Int) = updateSingle(id, Reactor::refuel)
    override suspend fun togglePriority(id: Int) = updateSingle(id, Reactor::togglePriority)
    override suspend fun repair(id: Int) = updateSingle(id, Reactor::repair)

    override suspend fun reset(id: Int) = updateSingle(id, Reactor::reset)

    override suspend fun transferFuel(targetId: Int, donorId: Int) {
        if (targetId == donorId) return
        db.withWriteTransaction {
            val target = reactorDao.byId(targetId)?.toDomain() ?: return@withWriteTransaction
            val donor = reactorDao.byId(donorId)?.toDomain() ?: return@withWriteTransaction
            val amount = donor.transferAmountTo(target)
            if (amount <= 0) return@withWriteTransaction

            val updatedDonor = donor.donateFuel(amount)
            val updatedTarget = target.receiveFuel(amount)
            reactorDao.upsert(updatedDonor.toEntity())
            reactorDao.upsert(updatedTarget.toEntity())
        }
    }

    override suspend fun refreshWeather(): StationWeather {
        val dto = retryTemporaryErrors { weatherApi.getCurrentWeather() }
        val now = System.currentTimeMillis()
        val cacheEntity = WeatherCacheEntity(
            id = 1,
            temperatureC = dto.current.temperatureC,
            windSpeedKmh = dto.current.windSpeedKmh,
            updatedAtMillis = now
        )
        weatherCacheDao.upsert(cacheEntity)
        return cacheEntity.toDomain()
    }

    private suspend fun updateSingle(id: Int, transform: (Reactor) -> Reactor) {
        db.withWriteTransaction {
            val current = reactorDao.byId(id)?.toDomain() ?: return@withWriteTransaction
            val updated = transform(current)
            if (updated != current) {
                reactorDao.upsert(updated.toEntity())
            }
        }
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
        const val INITIAL_REACTOR_COUNT = 30
    }
}