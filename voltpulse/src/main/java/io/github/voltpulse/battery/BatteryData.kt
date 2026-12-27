package io.github.voltpulse.battery

import com.github.topjohnwu.libsu.Libsu
import com.github.topjohnwu.libsu.SuResult

data class BatteryData(
    val cycleCount: Int = 0,
    val chargeFull: Long = 0,      // µAh
    val chargeFullDesign: Long = 0, // µAh
    val chargeCounter: Long = 0,    // µAh
    val capacity: Int = 0,          // OS percentage
    val capacityRaw: Int = 0,       // Raw fuel gauge percentage
    val currentNow: Long = 0,       // µA (auto-normalized polarity)
    val voltageNow: Long = 0,       // µV -> mV
    val temperature: Int = 0,       // tenths of °C -> °C
    val status: String = "Unknown", // charging/discharging/idle
    val health: String = "Unknown",
    val chargeType: String = "Unknown",
    val technology: String = "Unknown",
    val inputCurrentLimit: Long = 0 // µA
)

object BatteryData {
    fun empty(): BatteryData = BatteryData()

    /** Read all battery sysfs entries via libsu root shell. */
    suspend fun readFromSysfs(): BatteryData = withContext(Dispatchers.Default) {
        val su = Libsu.shell()
        try {
            val result = mutableListOf<String>()

            // Helper to read a file, return "0" if not found or empty
            fun readFile(path: String): String {
                return try {
                    su.runCaptitive("cat $path".split(" ").toList())
                        .let { output ->
                            String(output.stdoutBytes).trim()
                        } catch (e: Exception) {
                            "0"
                        }
                } catch (e: Exception) {
                    "0"
                }
            }

            val cycleCount = readFile("/sys/class/power_supply/battery/cycle_count").toIntOrNull() ?: 0
            val chargeFull = readFile("/sys/class/power_supply/battery/charge_full").toLongOrNull() ?: 0
            val chargeFullDesign = readFile("/sys/class/power_supply/battery/charge_full_design").toLongOrNull() ?: 0
            val chargeCounter = readFile("/sys/class/power_supply/battery/charge_counter").toLongOrNull() ?: 0
            val capacity = readFile("/sys/class/power_supply/battery/capacity").toIntOrNull() ?: 0
            val capacityRaw = readFile("/sys/class/power_supply/battery/capacity_raw").toIntOrNull() ?: 0
            val currentNow = readFile("/sys/class/power_supply/battery/current_now").toLongOrNull() ?: 0
            val voltageNow = readFile("/sys/class/power_supply/battery/voltage_now").toLongOrNull() ?: 0
            val temperature = readFile("/sys/class/power_supply/battery/temp").toIntOrNull() ?: 0
            val status = readFile("/sys/class/power_supply/battery/status")
            val health = readFile("/sys/class/power_supply/battery/health")
            val chargeType = readFile("/sys/class/power_supply/battery/charge_type")
            val technology = readFile("/sys/class/power_supply/battery/technology")
            val inputCurrentLimit = readFile("/sys/class/power_supply/battery/input_current_limit").toLongOrNull() ?: 0

            // Normalize current polarity: if kernel reports negative for discharging,
            // we store absolute value but track direction separately
            val normalizedCurrent = math.abs(currentNow)

            // Convert voltage from µV to mV
            val normalizedVoltage = if (voltageNow > 0) voltageNow / 1000 else 0L

            // Convert temperature from tenths of °C to °C
            val normalizedTemp = if (temperature > 0) temperature / 10 else 0

            BatteryData(
                cycleCount = cycleCount,
                chargeFull = chargeFull,
                chargeFullDesign = chargeFullDesign,
                chargeCounter = chargeCounter,
                capacity = capacity,
                capacityRaw = capacityRaw,
                currentNow = normalizedCurrent,
                voltageNow = normalizedVoltage,
                temperature = normalizedTemp,
                status = status,
                health = health,
                chargeType = chargeType,
                technology = technology,
                inputCurrentLimit = inputCurrentLimit
            )
        } finally {
            su.close()
        }
    }
}