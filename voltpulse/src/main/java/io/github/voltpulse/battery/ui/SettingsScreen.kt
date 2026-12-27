package io.github.voltpulse.battery

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import com.github.topjohnwu.libsu.Libsu

@Composable
fun DashboardScreen() {
    // Load battery data
    val batteryData by remember {
        mutableStateOf(BatteryData.readFromSysfs())
    }

    // Root status
    val rootResult = remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(Unit) {
        rootResult.value = Libsu.checkRoot().isSuccess
    }

    // Calculated values
    val healthPercentage = if (batteryData.chargeFullDesign > 0) {
        (batteryData.chargeFull.toFloat() / batteryData.chargeFullDesign.toFloat() * 100).toInt()
    } else {
        batteryData.capacity
    }

    val estimatedCycleHealth = calculateCycleEstimatedHealth(batteryData.cycleCount)

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.Start
    ) {
        // Top row: Root status + health gauge
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.Center,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            InstantRootStatusBadge(showNotice = rootResult.value == false)

            Column(
                modifier = Modifier.width(0.6f),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BatteryHealthGauge(
                    healthPercentage = healthPercentage,
                    designMilliampHours = batteryData.chargeFullDesign,
                    measuredMilliampHours = batteryData.chargeFull
                )
            }
        }

        // Live data pill grid
        Spacer(modifier = Modifier.height(16.dp))
        LivePillGrid(
            voltageMv = batteryData.voltageNow,
            currentMa = batteryData.currentNow,
            wattageW = calculateWattage(batteryData.voltageNow, batteryData.currentNow),
            temperatureC = batteryData.temperature
        )

        // Bottom row: Cycle count + health comparison
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Hardware cycle count
            BatteryInfoCard(
                icon = Icons.Battery,
                title = "Hardware Cycle Count",
                value = batteryData.cycleCount.toString(),
                subtitle = "Charge cycles (fuel gauge)",
                color = MaterialTheme.colorScheme.primary
            )

            // Software tracked cycles card
            BatteryInfoCard(
                icon = Icons.History,
                title = "Software Tracked",
                value = "0 cycles", // Would come from DB
                subtitle = "Partial cycles logged",
                color = MaterialTheme.colorScheme.secondary
            )
        }

        // Health vs Cycle estimated comparison
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.Center,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Measured Health: $healthPercentage%",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Cycle Est: $estimatedCycleHealth%",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary,
            )
        }
    }
}

@Composable
fun calculateCycleEstimatedHealth(cycleCount: Int): Int {
    // Standard Li-ion degradation curve
    // 80% capacity retention at 500-800 cycles, 60% at 1000 cycles
    if (cycleCount <= 500) {
        return 100 - (cycleCount * 100 / 500).coerceIn(80, 100)
    } else if (cycleCount <= 800) {
        return 80 - ((cycleCount - 500) * 20 / 300).coerceIn(60, 80)
    } else if (cycleCount <= 1000) {
        return 60 - ((cycleCount - 800) * 40 / 200).coerceIn(40, 60)
    } else {
        return 40 - ((cycleCount - 1000) * 20 / 500).coerceIn(0, 40)
    }
}

@Composable
fun calculateWattage(voltage: Long, current: Long): Long {
    // Convert µV to mV and µA to mA, then calculate watts
    val voltageMV = if (voltage > 0) voltage / 1000 else 0L
    val currentMA = if (current > 0) current / 1000 else 0L
    if (voltageMV > 0 && currentMA > 0) {
        (voltageMV.toFloat() * currentMA.toFloat()).toLong()
    } else {
        0L
    }
}

@Composable
fun SettingsScreen(
    var designCapacity: Int,
    var showLogging: Boolean,
    onDesignCapacityChanged: (Int) -> Unit,
    onLoggingChanged: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.Start
    ) {
        // Design capacity input
        Card(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = "Design Capacity (mAh)",
                    style = MaterialTheme.typography.titleMedium,
                )
                OutlinedTextField(
                    value = designCapacity.toString(),
                    onValueChange = { onDesignCapacityChanged(it.toInt()) },
                    placeholder = { Text("mAh") },
                    trailingIcon = {
                        IconButton(onClick = { /* close */ }) {
                            Icon(Icons.Default.Close, contentDescription = null)
                        }
                    }
                )
            }
        }

        // Background logging toggle
        Card(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Switcher(
                checked = showLogging,
                onCheckedChange = { onLoggingChanged(it) }
            ) {
                Text(
                    text = "Background Charging Session Logging",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        // Unit polarity toggle
        Card(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Current Polarity",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Auto-detected",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // JSON backup/restore
        Card(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.Start
            ) {
                OutlinedTextField(
                    value = "JSON backup placeholder",
                    onValueChange = { /* TODO */ },
                    placeholder = { Text("Search JSON...") },
                    isReadOnly = true,
                    trailingIcon = {
                        IconButton(onClick = { /* TODO export */ }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null)
                        }
                    }
                )
            }
        }
    }
}