package io.github.voltpulse.battery

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface ChargingSessionDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: ChargingSession)

    @Query("SELECT * FROM charging_sessions ORDER BY startTimeMs DESC LIMIT 50")
    suspend fun getRecentSessions(): List<ChargingSession>

    @Query("SELECT COALESCE(SUM(durationSeconds), 0) AS totalDurationSeconds, COUNT(*) AS sessionCount FROM charging_sessions")
    suspend fun getSessionStatistics(): SessionStatistics

    @Query("SELECT COALESCE(MAX(peakTemperatureC), 0.0) AS peakTemperatureC, COALESCE(MAX(peakWattageW), 0.0) AS peakWattageW FROM charging_sessions")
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
