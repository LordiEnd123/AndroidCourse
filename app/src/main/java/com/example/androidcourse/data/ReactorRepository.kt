package com.example.androidcourse.data

import com.example.androidcourse.model.Reactor
import com.example.androidcourse.model.ReactorFilter
import com.example.androidcourse.model.ReactorSort
import com.example.androidcourse.model.StationWeather
import kotlinx.coroutines.flow.Flow

interface ReactorRepository {
    fun observeReactors(filter: ReactorFilter, sort: ReactorSort): Flow<List<Reactor>>
    fun observeReactor(id: Int): Flow<Reactor?>
    fun observeFuelDonors(targetId: Int): Flow<List<Reactor>>
    fun observeTotalCount(): Flow<Int>
    fun observeActiveCount(): Flow<Int>
    fun observeTotalEnergy(): Flow<Int>
    fun observeCachedWeather(): Flow<StationWeather?>

    suspend fun ensureSeeded()
    suspend fun addReactor()
    suspend fun removeReactor(id: Int)
    suspend fun generatePower(id: Int)
    suspend fun coolDown(id: Int)
    suspend fun refuel(id: Int)
    suspend fun repair(id: Int)
    suspend fun togglePriority(id: Int)
    suspend fun reset(id: Int)
    suspend fun transferFuel(targetId: Int, donorId: Int)
    suspend fun refreshWeather(): StationWeather
}