package com.example.androidcourse.data.local

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import com.example.androidcourse.model.Reactor
import com.example.androidcourse.model.StationWeather

@Entity(tableName = "reactors")
data class ReactorEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val fuel: Int = 80,
    val maxFuel: Int = 100,
    val temperature: Int = 30,
    val maxTemp: Int = 120,
    val hull: Int = 100,
    val maxHull: Int = 100,
    val totalEnergy: Int = 0,
    @ColumnInfo(defaultValue = "0")
    val isPriority: Boolean = false
)

@Entity(tableName = "station_stats")
data class StationStatsEntity(
    @PrimaryKey val id: Int = 1,
    val totalEnergy: Int = 0,
    val nextReactorNumber: Int = 31
)

@Entity(tableName = "weather_cache")
data class WeatherCacheEntity(
    @PrimaryKey val id: Int = 1,
    val temperatureC: Double,
    val windSpeedKmh: Double,
    val updatedAtMillis: Long
)

fun ReactorEntity.toDomain() = Reactor(
    id = id,
    name = name,
    fuel = fuel,
    maxFuel = maxFuel,
    temperature = temperature,
    maxTemp = maxTemp,
    hull = hull,
    maxHull = maxHull,
    totalEnergy = totalEnergy,
    isPriority = isPriority
)

fun Reactor.toEntity() = ReactorEntity(
    id = id,
    name = name,
    fuel = fuel,
    maxFuel = maxFuel,
    temperature = temperature,
    maxTemp = maxTemp,
    hull = hull,
    maxHull = maxHull,
    totalEnergy = totalEnergy,
    isPriority = isPriority
)

fun WeatherCacheEntity.toDomain() = StationWeather(
    temperatureC = temperatureC,
    windSpeedKmh = windSpeedKmh,
    updatedAtMillis = updatedAtMillis
)