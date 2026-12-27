package io.github.voltpulse.battery

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "charging_sessions")
data class ChargingSession(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,

    /** Hardware-reported cycle count at start of session */
    val hardwareCycleCountAtStart: Int = 0,

    /** Software-tracked cycles accumulated during this session */
    val softwareCyclesThisSession: Float = 0.0f,

    /** Start percentage when charging began */
    val startPercentage: Int = 0,

    /** End percentage when charging ended (or current if charging) */
    val endPercentage: Int = 0,

    /** Start mAh when charging began */
    val startMilliampHours: Long = 0,

    /** End mAh when charging ended (or current if charging) */
    val endMilliampHours: Long = 0,

    /** Peak temperature in °C during this session */
    val peakTemperatureC: Float = 0.0f,

    /** Peak wattage in Watts during this session */
    val peakWattageW: Float = 0.0f,

    /** Timestamp when session started (epoch ms) */
    val startTimeMs: Long = 0,

    /** Timestamp when session ended (epoch ms, 0 if still charging) */
    val endTimeMs: Long = 0,

    /** Total duration in seconds */
    val durationSeconds: Int = 0,

    /** Whether this was a full 0-100 cycle */
    val wasFullCycle: Boolean = false,

    /** Raw JSON string of additional session data */
    val jsonData: String = ""
)