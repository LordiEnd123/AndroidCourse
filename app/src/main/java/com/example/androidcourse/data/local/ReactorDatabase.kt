package com.example.androidcourse.data.local

import androidx.room3.Database
import androidx.room3.RoomDatabase

@Database(
    entities = [
        ReactorEntity::class,
        StationStatsEntity::class,
        WeatherCacheEntity::class
    ],
    version = 1
)
abstract class ReactorDatabase : RoomDatabase() {
    abstract fun reactorDao(): ReactorDao
    abstract fun stationStatsDao(): StationStatsDao
    abstract fun weatherCacheDao(): WeatherCacheDao
}