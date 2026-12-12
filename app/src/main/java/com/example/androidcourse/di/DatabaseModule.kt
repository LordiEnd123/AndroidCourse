package com.example.androidcourse.di

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.example.androidcourse.data.local.ReactorDao
import com.example.androidcourse.data.local.ReactorDatabase
import com.example.androidcourse.data.local.StationStatsDao
import com.example.androidcourse.data.local.WeatherCacheDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): ReactorDatabase =
        Room.databaseBuilder<ReactorDatabase>(context, "reactor.db")
            .setDriver(AndroidSQLiteDriver())
            .build()

    @Provides
    fun provideReactorDao(db: ReactorDatabase): ReactorDao = db.reactorDao()

    @Provides
    fun provideStationStatsDao(db: ReactorDatabase): StationStatsDao = db.stationStatsDao()

    @Provides
    fun provideWeatherCacheDao(db: ReactorDatabase): WeatherCacheDao = db.weatherCacheDao()
}