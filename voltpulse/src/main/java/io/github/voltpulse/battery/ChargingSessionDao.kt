package io.github.voltpulse.battery

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

interface ChargingSessionDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: ChargingSession)

    @Query("SELECT * FROM charging_sessions ORDER BY startTimeMs DESC LIMIT 50")
    suspend fun getRecentSessions(): List<ChargingSession>

    @Query("SELECT SUM(durationSeconds) as totalDuration, COUNT(*) as sessionCount FROM charging_sessions")
    suspend fun getSessionStatistics(): SessionStatistics

    @Query("SELECT MAX(peakTemperatureC) as peakTemp, MAX(peakWattageW) as peakWattage FROM charging_sessions")
    suspend fun getPeakStatistics(): PeakStatistics

    @Query("SELECT * FROM charging_sessions WHERE endTimeMs > 0 ORDER BY durationSeconds DESC")
    suspend fun getLongSessions(): List<ChargingSession>

    @Query("DELETE FROM charging_sessions")
    suspend fun clearAllSessions()
}

data class SessionStatistics(
    val totalDurationSeconds: Int,
    val sessionCount: Int
)

data class PeakStatistics(
    val peakTemperatureC: Float,
    val peakWattageW: Float
)