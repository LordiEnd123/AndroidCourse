package com.example.androidcourse.data

import android.content.Context
import android.os.Build
import android.os.FileObserver
import android.util.Log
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
import com.example.androidcourse.model.StationSummary
import com.example.androidcourse.model.StationWeather
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.File
import java.io.IOException
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@Singleton
class ReactorRepositoryImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val db: ReactorDatabase,
    private val reactorDao: ReactorDao,
    private val stationStatsDao: StationStatsDao,
    private val weatherCacheDao: WeatherCacheDao,
    private val weatherApi: WeatherApi
) : ReactorRepository {

    private val fileWatcherScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val externalSyncVersion: StateFlow<Long> = callbackFlow {
        val dbDir = context.getDatabasePath(DB_NAME).parentFile
        val rawEvents = MutableSharedFlow<Unit>(
            extraBufferCapacity = 1,
            onBufferOverflow = BufferOverflow.DROP_OLDEST
        )
        val observer = dbDir?.let { dir ->
            createDbFileObserver(dir) { rawEvents.tryEmit(Unit) }
        }
        observer?.startWatching()

        var version = 0L
        send(version)

        val collectorJob = launch {
            rawEvents.debounce(DB_EVENT_DEBOUNCE_MS).collect {
                db.invalidationTracker.refreshAsync()
                version++
                send(version)
            }
        }

        awaitClose {
            collectorJob.cancel()
            observer?.stopWatching()
        }
    }.stateIn(
        scope = fileWatcherScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = 0L
    )

    override fun observeReactors(
        query: String,
        filter: ReactorFilter,
        sort: ReactorSort
    ): Flow<List<Reactor>> {
        val trimmed = query.trim()
        val lower = trimmed.lowercase(Locale.getDefault())
        val cap = lower.replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
        }
        return externalSyncVersion.flatMapLatest {
            reactorDao.observeFiltered(trimmed, cap, lower, filter.name, sort.name)
        }
            .map { list -> list.map { it.toDomain() } }
            .distinctUntilChanged()
    }

    override fun observeReactor(id: Int): Flow<Reactor?> =
        externalSyncVersion.flatMapLatest {
            reactorDao.observeById(id)
        }
            .map { it?.toDomain() }
            .distinctUntilChanged()

    override fun observeFuelDonors(targetId: Int): Flow<List<Reactor>> =
        externalSyncVersion.flatMapLatest {
            reactorDao.observeFuelDonors(targetId)
        }
            .map { list -> list.map { it.toDomain() } }
            .distinctUntilChanged()

    override fun observeSummary(): Flow<StationSummary> =
        externalSyncVersion.flatMapLatest {
            reactorDao.observeSummary()
        }
            .map { row ->
                StationSummary(
                    totalCount = row.totalCount,
                    activeCount = row.activeCount,
                    totalEnergy = row.totalEnergy
                )
            }
            .distinctUntilChanged()

    override fun observeCachedWeather(): Flow<StationWeather?> =
        externalSyncVersion.flatMapLatest {
            weatherCacheDao.observeCache()
        }
            .map { it?.toDomain() }
            .distinctUntilChanged()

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

    override suspend fun addReactor(): String {
        var createdName = ""
        db.withWriteTransaction {
            val stats = stationStatsDao.getStats() ?: StationStatsEntity()
            val number = stats.nextReactorNumber
            createdName = "Генератор $number"
            reactorDao.upsert(ReactorEntity(name = createdName))
            stationStatsDao.upsert(stats.copy(nextReactorNumber = number + 1))
        }
        return createdName
    }

    override suspend fun removeReactor(id: Int): String? {
        var deletedName: String? = null
        db.withWriteTransaction {
            deletedName = reactorDao.byId(id)?.name
            if (deletedName != null) {
                reactorDao.delete(id)
            }
        }
        return deletedName
    }

    override suspend fun generatePower(id: Int): Boolean {
        var changed = false
        db.withWriteTransaction {
            val current = reactorDao.byId(id)?.toDomain() ?: return@withWriteTransaction
            val updated = current.generatePower()
            if (updated == current) return@withWriteTransaction

            val produced = updated.totalEnergy - current.totalEnergy
            val stats = stationStatsDao.getStats() ?: StationStatsEntity()
            reactorDao.upsert(updated.toEntity())
            stationStatsDao.upsert(stats.copy(totalEnergy = stats.totalEnergy + produced))
            changed = true
        }
        return changed
    }

    override suspend fun coolDown(id: Int): Int? {
        var delta: Int? = null
        db.withWriteTransaction {
            val current = reactorDao.byId(id)?.toDomain() ?: return@withWriteTransaction
            val coolingPower = weatherCacheDao.getCache()?.toDomain()?.coolingPower
                ?: Reactor.DEFAULT_COOLING_POWER
            val updated = current.coolDown(coolingPower)
            if (updated != current) {
                reactorDao.upsert(updated.toEntity())
                delta = current.temperature - updated.temperature
            }
        }
        return delta
    }

    override suspend fun refuel(id: Int): Boolean = updateSingle(id, Reactor::refuel)

    override suspend fun repair(id: Int): Boolean = updateSingle(id, Reactor::repair)

    override suspend fun togglePriority(id: Int): Boolean? {
        var newValue: Boolean? = null
        db.withWriteTransaction {
            val current = reactorDao.byId(id)?.toDomain() ?: return@withWriteTransaction
            val updated = current.togglePriority()
            reactorDao.upsert(updated.toEntity())
            newValue = updated.isPriority
        }
        return newValue
    }

    override suspend fun reset(id: Int): Boolean = updateSingle(id, Reactor::reset)

    override suspend fun transferFuel(targetId: Int, donorId: Int): Int {
        if (targetId == donorId) return 0
        var transferred = 0
        db.withWriteTransaction {
            val target = reactorDao.byId(targetId)?.toDomain() ?: return@withWriteTransaction
            val donor = reactorDao.byId(donorId)?.toDomain() ?: return@withWriteTransaction
            val amount = donor.transferAmountTo(target)
            if (amount <= 0) return@withWriteTransaction

            val updatedDonor = donor.donateFuel(amount)
            val updatedTarget = target.receiveFuel(amount)
            reactorDao.upsert(updatedDonor.toEntity())
            reactorDao.upsert(updatedTarget.toEntity())
            transferred = amount
        }
        return transferred
    }

    override suspend fun refreshWeather(trigger: String): StationWeather {
        Log.d(LOG_TAG, "Запрос погоды к серверу [trigger=$trigger]")
        return try {
            val dto = retryTemporaryErrors { weatherApi.getCurrentWeather() }
            val now = System.currentTimeMillis()
            val cacheEntity = WeatherCacheEntity(
                id = 1,
                temperatureC = dto.current.temperatureC,
                windSpeedKmh = dto.current.windSpeedKmh,
                updatedAtMillis = now
            )
            weatherCacheDao.upsert(cacheEntity)
            Log.d(
                LOG_TAG,
                "Ответ получен и сохранён в БД [trigger=$trigger]: ${cacheEntity.temperatureC}°C, ветер ${cacheEntity.windSpeedKmh} км/ч"
            )
            cacheEntity.toDomain()
        } catch (e: Exception) {
            Log.w(LOG_TAG, "Ошибка запроса погоды [trigger=$trigger]: ${e.javaClass.simpleName} ${e.message}")
            throw e
        }
    }

    private suspend fun updateSingle(id: Int, transform: (Reactor) -> Reactor): Boolean {
        var changed = false
        db.withWriteTransaction {
            val current = reactorDao.byId(id)?.toDomain() ?: return@withWriteTransaction
            val updated = transform(current)
            if (updated != current) {
                reactorDao.upsert(updated.toEntity())
                changed = true
            }
        }
        return changed
    }



    private fun createDbFileObserver(dir: File, onDbFileModified: () -> Unit): FileObserver {
        val mask = FileObserver.MODIFY or FileObserver.CLOSE_WRITE or FileObserver.MOVED_TO
        val isTargetFile: (String?) -> Boolean = { path ->
            path == DB_NAME || path == "$DB_NAME-wal"
        }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            object : FileObserver(dir, mask) {
                override fun onEvent(event: Int, path: String?) {
                    if (isTargetFile(path)) onDbFileModified()
                }
            }
        } else {
            @Suppress("DEPRECATION")
            object : FileObserver(dir.absolutePath, mask) {
                override fun onEvent(event: Int, path: String?) {
                    if (isTargetFile(path)) onDbFileModified()
                }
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
        const val DB_NAME = "reactor.db"
        const val DB_EVENT_DEBOUNCE_MS = 100L
        const val LOG_TAG = "WeatherSync"
    }
}