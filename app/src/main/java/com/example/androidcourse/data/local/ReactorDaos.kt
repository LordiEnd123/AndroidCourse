package com.example.androidcourse.data.local

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

data class StationSummaryRow(
    val totalCount: Int,
    val activeCount: Int,
    val totalEnergy: Int
)

@Dao
interface ReactorDao {

    @Query(
        """
        SELECT * FROM reactors
        WHERE (
            :query = ''
            OR name LIKE '%' || :query || '%' ESCAPE '\'
            OR name LIKE '%' || :queryCap || '%' ESCAPE '\'
            OR name LIKE '%' || :queryLower || '%' ESCAPE '\'
        )
        AND (
            :filter = 'ALL'
            OR (:filter = 'PRIORITY' AND isPriority = 1)
            OR (:filter = 'READY' AND hull > 0 AND fuel >= 20 AND temperature <= 105)
            OR (:filter = 'PROBLEMS' AND (hull <= 0 OR temperature >= 85 OR fuel < 20))
            OR (:filter = 'OVERHEATED' AND hull > 0 AND temperature >= 85)
        )
        ORDER BY
            CASE WHEN :sort = 'ID_ASC' THEN id END ASC,
            CASE WHEN :sort = 'TEMP_DESC' THEN temperature END DESC,
            CASE WHEN :sort = 'FUEL_ASC' THEN fuel END ASC,
            CASE WHEN :sort = 'HULL_ASC' THEN hull END ASC,
            CASE WHEN :sort = 'ENERGY_DESC' THEN totalEnergy END DESC,
            id ASC
        """
    )
    fun observeFiltered(
        query: String,
        queryCap: String,
        queryLower: String,
        filter: String,
        sort: String
    ): Flow<List<ReactorEntity>>

    @Query("SELECT * FROM reactors WHERE id = :id")
    fun observeById(id: Int): Flow<ReactorEntity?>

    @Query(
        """
        SELECT * FROM reactors
        WHERE id != :excludeId AND hull > 0 AND fuel >= 20
        ORDER BY fuel DESC, id ASC
        """
    )
    fun observeFuelDonors(excludeId: Int): Flow<List<ReactorEntity>>

    @Query(
        """
        SELECT
            (SELECT COUNT(*) FROM reactors) AS totalCount,
            (SELECT COUNT(*) FROM reactors WHERE hull > 0 AND fuel >= 20 AND temperature <= 105) AS activeCount,
            COALESCE((SELECT totalEnergy FROM station_stats WHERE id = 1), 0) AS totalEnergy
        """
    )
    fun observeSummary(): Flow<StationSummaryRow>

    @Query("SELECT * FROM reactors WHERE id = :id")
    suspend fun byId(id: Int): ReactorEntity?

    @Upsert
    suspend fun upsert(reactor: ReactorEntity)

    @Upsert
    suspend fun upsertAll(reactors: List<ReactorEntity>)

    @Query("DELETE FROM reactors WHERE id = :id")
    suspend fun delete(id: Int)
}

@Dao
interface StationStatsDao {

    @Query("SELECT * FROM station_stats WHERE id = 1")
    fun observeStats(): Flow<StationStatsEntity?>

    @Query("SELECT * FROM station_stats WHERE id = 1")
    suspend fun getStats(): StationStatsEntity?

    @Upsert
    suspend fun upsert(stats: StationStatsEntity)
}

@Dao
interface WeatherCacheDao {

    @Query("SELECT * FROM weather_cache WHERE id = 1")
    fun observeCache(): Flow<WeatherCacheEntity?>

    @Query("SELECT * FROM weather_cache WHERE id = 1")
    suspend fun getCache(): WeatherCacheEntity?

    @Upsert
    suspend fun upsert(cache: WeatherCacheEntity)
}