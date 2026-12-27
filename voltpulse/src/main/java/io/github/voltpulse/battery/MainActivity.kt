package io.github.voltpulse.battery

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.github.topjohnwu.libsu.Libsu

fun RootStatusBadge() : ComponentActivity {
    val rootResult = remember { mutableStateOf<Boolean?>(null) }

    LaunchedEffect(Unit) {
        rootResult.value = Libsu.checkRoot().isSuccess
    }

    return Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.Start
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "VoltPulse",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )

            when (rootResult.value) {
                true -> Chip(
                    label = {
                        Text(
                            text = "Root: Available",
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    backgroundColor = MaterialTheme.colorScheme.primary,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
                false -> Chip(
                    label = {
                        Text(
                            text = "Root: Denied - Limited functionality",
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    backgroundColor = MaterialTheme.colorScheme.error,
                    color = MaterialTheme.colorScheme.onError,
                )
                null -> Chip(
                    label = {
                        Text(
                            text = "Root: Checking...",
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    backgroundColor = MaterialTheme.colorScheme.onSurface,
                    color = MaterialTheme.colorScheme.surface,
                )
            }
        }
    }
}

@Composable
fun VoltPulseApp() {
    // Load battery telemetry data
    val batteryData = remember {
        mutableStateOf(BatteryData.readFromSysfs())
    }

    // Auto-check root at startup
    val rootResult = remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(Unit) {
        rootResult.value = Libsu.checkRoot().isSuccess
    }

    // Calculated values
    val healthPercentage = if (batteryData.value.chargeFullDesign > 0) {
        (batteryData.value.chargeFull.toFloat() / batteryData.value.chargeFullDesign.toFloat() * 100).toInt()
    } else {
        batteryData.value.capacity
    }

    val estimatedCycleHealth = calculateCycleEstimatedHealth(batteryData.value.cycleCount)
    val liveWattage = calculateWattage(batteryData.value.voltageNow, batteryData.value.currentNow)

    MaterialTheme {
        VoltPulseTheme {
            Scaffold(
                appBar = {
                    AppBarWindow(
                        title = { Text(text = "VoltPulse") },
                        navigationIcon = {
                            IconButton(onClick = { /* TODO: open drawer */ }) {
                                Icon(Icons.Default.Menu, contentDescription = null)
                            }
                        }
                    )
                }
            ) {
                // Root status at top
                RootStatusBadge()

                // Dashboard content
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Battery Health Gauge
                    BatteryHealthGauge(
                        healthPercentage = healthPercentage,
                        designMilliampHours = batteryData.value.chargeFullDesign,
                        measuredMilliampHours = batteryData.value.chargeFull
                    )

                    // Live data grid
                    LivePillGrid(
                        voltageMv = batteryData.value.voltageNow,
                        currentMa = batteryData.value.currentNow,
                        wattageW = liveWattage,
                        temperatureC = batteryData.value.temperature
                    )

                    // Cycle count comparison
                    BatteryInfoCard(
                        icon = Icons.Battery,
                        title = "Hardware Cycle Count",
                        value = batteryData.value.cycleCount.toString(),
                        subtitle = "Charge cycles (fuel gauge)",
                        color = MaterialTheme.colorScheme.primary
                    )

                    BatteryInfoCard(
                        icon = Icons.History,
                        title = "Software Tracked",
                        value = "${estimatedCycleHealth}% estimated",
                        subtitle = "Cycle-based wear estimation",
                        color = MaterialTheme.colorScheme.secondary
                    )

                    // Analytics & Cycles navigation
                    AnalyticsAndCyclesSection()

                    // Kernel Sysfs Explorer
                    KernelSysfsSection()

                    // Settings
                    SettingsSection()
                }
            }
        }
    }
}

@Composable
fun AnalyticsAndCyclesSection() {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = "Analytics & Cycles",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            // Placeholder for chart
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .background(MaterialTheme.colorScheme.surface)
            )
        }
    }
}

@Composable
fun KernelSysfsSection() {
    var refreshTriggered by remember { mutableStateOf(0) }

    // Load sysfs data
    val sysfsData = remember {
        mutableStateOf(BatteryData.readFromSysfs())
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.Start
        ) {
            RawInspectorHeader()
            KernelSysfsExplorer(
                refresh = { refreshTriggered++ },
                sysfsData = sysfsData.value.currentSystemSysfs,
                isRefreshing = refreshTriggered > 0
            )
        }
    }
}

@Composable
fun SettingsSection() {
    var designCapacity by remember { mutableStateOf(4000) }
    var showLogging by remember { mutableStateOf(true) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            // Design capacity input
            OutlinedTextField(
                value = designCapacity.toString(),
                onValueChange = { designCapacity = it.toInt() },
                placeholder = { Text("mAh") }
            )
            // Logging toggle
            Switcher(
                checked = showLogging,
                onCheckedChange = { showLogging = it }
            ) {
                Text("Background logging")
            }
        }
    }
}

@Composable
fun BatteryHealthGauge(healthPercentage: Int, designMilliampHours: Long, measuredMilliampHours: Long) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(160.dp)
                .padding(4.dp)
        ) {
            CircleStroke(
                width = 12.dp,
                color = MaterialTheme.colorScheme.surfaceVariant,
            )

            ArcGraphic(
                progress = healthPercentage / 100.0,
                strokeWidth = 12.dp,
                colorWhenFull = when {
                    healthPercentage >= 80 -> MaterialTheme.colorScheme.primary
                    healthPercentage >= 50 -> MaterialTheme.colorScheme.secondary
                    else -> MaterialTheme.colorScheme.error
                },
                colorWhenEmpty = MaterialTheme.colorScheme.surface,
            )

            Column(
                modifier = Modifier.align(Alignment.Center),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "%${healthPercentage}",
                    style = MaterialTheme.typography.h5,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "${measuredMilliampHours / 1000}mAh / ${designMilliampHours / 1000}mAh",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Button(
            onClick = { /* TODO: open details */ },
            modifier = Modifier.padding(vertical = 4.dp)
        ) {
            Text("Health Details")
        }
    }
}

@Composable
fun LivePillGrid(
    voltageMv: Long,
    currentMa: Long,
    wattageW: Long,
    temperatureC: Int
) {
    val columns = 4
    val columnPadding = 4.dp
    val columnWidth = (TotalWidth - (columns + 1) * columnPadding) / columns

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalArrangement = Arrangement.SpaceEvenly,
        columnSize = ArriverSize.Fill
    ) {
        BatteryPill(
            icon = Icons.BatteryFull,
            label = "$voltageMv mV",
            subtitle = "Voltage",
            color = MaterialTheme.colorScheme.primary
        )

        BatteryPill(
            icon = Icons.BatteryAlert,
            label = "$currentMa mA",
            subtitle = "Current",
            color = MaterialTheme.colorScheme.secondary
        )

        BatteryPill(
            icon = Icons.BatteryChargingFull,
            label = "$wattageW W",
            subtitle = "Wattage",
            color = MaterialTheme.colorScheme.onSurface
        )

        BatteryPill(
            icon = Icons.TemperatureLow,
            label = "$temperatureC°C",
            subtitle = "Temp",
            color = MaterialTheme.colorScheme.error
        )
    }
}

@Composable
fun BatteryPill(
    icon: androidx.compose.material.Icon.Vector,
    label: String,
    subtitle: String,
    color: Color
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(2.dp),
        contentAlignment = Alignment.Center,
        backgroundColor = color.copy(alpha = 0.1f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                tint = color,
                contentDescription = null,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.body1,
                color = color,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.caption,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun DischargeRateCard(
    drainRateW: Float,
    drainRateMa: Float,
    isCharging: Boolean
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        elevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = if (isCharging) "Charging" else "Discharging",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "${drainRateW.toInt()} W",
                style = MaterialTheme.typography.h4,
                color = when {
                    isCharging -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.error
                },
            )
            Text(
                text = "${drainRateMa.toInt()} mA drain",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun ArcGraphic(
    progress: Float,
    strokeWidth: Dp = 8.dp,
    colorWhenFull: Color = MaterialTheme.colorScheme.primary,
    colorWhenEmpty: Color = MaterialTheme.colorScheme.surface
) {
    Canvas(modifier = Modifier.size(160.dp)) {
        drawArc(
            size = Size(160.dp, 160.dp),
            arcStart = -90f,
            sweep = 360f,
            useCenter = false,
            color = colorWhenEmpty
        )

        if (progress * 360f > 0) {
            val goodSegment = minOf(progress * 360f, 180f) / 180f
            val remaining = progress * 360f - 180f
            val badSegment = if (remaining > 0) minOf(remaining, 180f) / 180f else 0f

            drawArc(
                size = Size(160.dp, 160.dp),
                arcStart = -90f,
                sweep = goodSegment * 180f,
                useCenter = false,
                color = colorWhenFull.copy(alpha = 0.8f)
            )

            if (badSegment > 0) {
                drawArc(
                    size = Size(160.dp, 160.dp),
                    arcStart = -90f + 180f,
                    sweep = badSegment * 180f,
                    useCenter = false,
                    color = colorWhenFull.copy(alpha = 0.6f)
                )
            }
        }
    }
}

@Composable
fun CircleStroke(
    width: Dp = 8.dp,
    color: Color = MaterialTheme.colorScheme.outline
) {
    Canvas(modifier = Modifier.size(160.dp)) {
        drawCircle(
            size = Size(160.dp, 160.dp),
            color = color,
            style = PaintingStyle.Stroke,
            strokeWidth = width.dp
        )
    }
}

private val TotalWidth by calc {
    360.dp
}

private val ArriverSize by calc {
    (TotalWidth - 8.dp) / 4
}