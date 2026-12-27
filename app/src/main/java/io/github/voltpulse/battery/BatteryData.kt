package io.github.voltpulse.battery

import com.topjohnwu.superuser.Shell
import kotlin.math.abs

data class BatteryData(
    val cycleCount: Int = 0,
    val chargeFull: Long = 0,          // µAh
    val chargeFullDesign: Long = 0,    // µAh
    val chargeCounter: Long = 0,       // µAh
    val capacity: Int = 0,             // OS percentage
    val capacityRaw: Int = 0,          // Raw fuel gauge percentage
    val currentNow: Long = 0,          // mA (normalized)
    val voltageNow: Long = 0,          // mV (normalized)
    val temperature: Float = 0f,       // °C
    val status: String = "Unknown",
    val health: String = "Unknown",
    val chargeType: String = "Unknown",
    val technology: String = "Unknown",
    val inputCurrentLimit: Long = 0,   // µA
    val currentSystemSysfs: String = ""
) {
    companion object {
        fun empty(): BatteryData = BatteryData()

        private fun readSysfsNode(path: String): String {
            return try {
                val res = Shell.cmd("cat $path").exec()
                if (res.isSuccess && res.out.isNotEmpty()) {
                    res.out.joinToString("\n").trim()
                } else {
                    ""
                }
            } catch (e: Exception) {
                ""
            }
        }

        fun readFromSysfs(): BatteryData {
            val base = "/sys/class/power_supply/battery"
            val cycleCount = readSysfsNode("$base/cycle_count").toIntOrNull() ?: 0
            val chargeFull = readSysfsNode("$base/charge_full").toLongOrNull() ?: 0L
            val chargeFullDesign = readSysfsNode("$base/charge_full_design").toLongOrNull() ?: 0L
            val chargeCounter = readSysfsNode("$base/charge_counter").toLongOrNull() ?: 0L
            val capacity = readSysfsNode("$base/capacity").toIntOrNull() ?: 0
            val capacityRaw = readSysfsNode("$base/capacity_raw").toIntOrNull() ?: 0
            val rawCurrent = readSysfsNode("$base/current_now").toLongOrNull() ?: 0L
            val rawVoltage = readSysfsNode("$base/voltage_now").toLongOrNull() ?: 0L
            val rawTemp = readSysfsNode("$base/temp").toIntOrNull() ?: 0
            val status = readSysfsNode("$base/status").ifBlank { "Unknown" }
            val health = readSysfsNode("$base/health").ifBlank { "Unknown" }
            val chargeType = readSysfsNode("$base/charge_type").ifBlank { "Unknown" }
            val technology = readSysfsNode("$base/technology").ifBlank { "Unknown" }
            val inputCurrentLimit = readSysfsNode("$base/input_current_limit").toLongOrNull() ?: 0L

            val normalizedCurrentMa = abs(rawCurrent) / 1000L
            val normalizedVoltageMv = if (rawVoltage > 0) rawVoltage / 1000L else 0L
            val normalizedTempC = if (rawTemp != 0) rawTemp / 10f else 0f

            val sysfsSummary = buildString {
                appendLine("status: $status | health: $health")
                appendLine("charge_full: $chargeFull µAh | design: $chargeFullDesign µAh")
                appendLine("voltage_now: $normalizedVoltageMv mV | current_now: $normalizedCurrentMa mA")
                append("cycle_count: $cycleCount | temp: ${normalizedTempC}°C")
            }

            return BatteryData(
                cycleCount = cycleCount,
                chargeFull = chargeFull,
                chargeFullDesign = chargeFullDesign,
                chargeCounter = chargeCounter,
                capacity = capacity,
                capacityRaw = capacityRaw,
                currentNow = normalizedCurrentMa,
                voltageNow = normalizedVoltageMv,
                temperature = normalizedTempC,
                status = status,
                health = health,
                chargeType = chargeType,
                technology = technology,
                inputCurrentLimit = inputCurrentLimit,
                currentSystemSysfs = sysfsSummary
            )
        }
    }
}

fun calculateCycleEstimatedHealth(cycleCount: Int): Int {
    val estimatedLoss = (cycleCount / 500f) * 20f
    return (100f - estimatedLoss).toInt().coerceIn(0, 100)
}

fun calculateWattage(voltageMv: Long, currentMa: Long): Float {
    return (voltageMv * currentMa) / 1_000_000f
}
