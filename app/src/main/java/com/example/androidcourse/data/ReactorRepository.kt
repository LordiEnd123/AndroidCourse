package com.example.androidcourse.data

import com.example.androidcourse.model.Reactor
import com.example.androidcourse.model.ReactorFilter
import com.example.androidcourse.model.ReactorSort
import com.example.androidcourse.model.StationSummary
import com.example.androidcourse.model.StationWeather
import kotlinx.coroutines.flow.Flow

interface ReactorRepository {
    fun observeReactors(query: String, filter: ReactorFilter, sort: ReactorSort): Flow<List<Reactor>>
    fun observeReactor(id: Int): Flow<Reactor?>
    fun observeFuelDonors(targetId: Int): Flow<List<Reactor>>
    fun observeSummary(): Flow<StationSummary>
    fun observeCachedWeather(): Flow<StationWeather?>

    suspend fun ensureSeeded()
    suspend fun addReactor(): String
    suspend fun removeReactor(id: Int): String?
    suspend fun generatePower(id: Int): Boolean
    suspend fun coolDown(id: Int): Int?
    suspend fun refuel(id: Int): Boolean
    suspend fun repair(id: Int): Boolean
    suspend fun togglePriority(id: Int): Boolean?
    suspend fun reset(id: Int): Boolean
    suspend fun transferFuel(targetId: Int, donorId: Int): Int
    suspend fun refreshWeather(trigger: String = "manual"): StationWeather
}