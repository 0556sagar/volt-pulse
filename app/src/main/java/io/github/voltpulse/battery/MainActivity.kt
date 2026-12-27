package io.github.voltpulse.battery

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.topjohnwu.superuser.Shell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    VoltPulseApp()
                }
            }
        }
    }
}

@Composable
fun RootStatusBadge(rootAvailable: Boolean?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "System Access",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        val (label, containerColor, contentColor) = when (rootAvailable) {
            true -> Triple(
                "Root: Available",
                MaterialTheme.colorScheme.primary,
                MaterialTheme.colorScheme.onPrimary
            )
            false -> Triple(
                "Root: Denied (Limited)",
                MaterialTheme.colorScheme.error,
                MaterialTheme.colorScheme.onError
            )
            null -> Triple(
                "Root: Checking...",
                MaterialTheme.colorScheme.surfaceVariant,
                MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        AssistChip(
            onClick = {},
            label = { Text(text = label, style = MaterialTheme.typography.labelMedium) },
            colors = AssistChipDefaults.assistChipColors(
                containerColor = containerColor,
                labelColor = contentColor
            )
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoltPulseApp() {
    val batteryData = remember { mutableStateOf(BatteryData.readFromSysfs()) }
    val rootResult = remember { mutableStateOf<Boolean?>(null) }

    LaunchedEffect(Unit) {
        rootResult.value = withContext(Dispatchers.IO) {
            try {
                Shell.getShell().isRoot
            } catch (e: Exception) {
                false
            }
        }
        batteryData.value = withContext(Dispatchers.IO) {
            BatteryData.readFromSysfs()
        }
    }

    val data = batteryData.value
    val healthPercentage = if (data.chargeFullDesign > 0) {
        ((data.chargeFull.toFloat() / data.chargeFullDesign.toFloat()) * 100).toInt().coerceIn(0, 100)
    } else {
        data.capacity.coerceIn(0, 100)
    }

    val estimatedCycleHealth = calculateCycleEstimatedHealth(data.cycleCount)
    val liveWattage = calculateWattage(data.voltageNow, data.currentNow)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "VoltPulse") },
                navigationIcon = {
                    IconButton(onClick = { /* Drawer */ }) {
                        Icon(Icons.Default.Menu, contentDescription = "Menu")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item {
                RootStatusBadge(rootAvailable = rootResult.value)
            }

            item {
                BatteryHealthGauge(
                    healthPercentage = healthPercentage,
                    designMilliampHours = data.chargeFullDesign,
                    measuredMilliampHours = data.chargeFull
                )
            }

            item {
                LivePillGrid(
                    voltageMv = data.voltageNow,
                    currentMa = data.currentNow,
                    wattageW = liveWattage,
                    temperatureC = data.temperature
                )
            }

            item {
                BatteryInfoCard(
                    icon = Icons.Default.BatteryFull,
                    title = "Hardware Cycle Count",
                    value = "${data.cycleCount} cycles",
                    subtitle = "Fuel gauge cycle counter",
                    color = MaterialTheme.colorScheme.primary
                )
            }

            item {
                BatteryInfoCard(
                    icon = Icons.Default.History,
                    title = "Software Tracked Health",
                    value = "$estimatedCycleHealth% estimated",
                    subtitle = "Cycle-based wear estimation",
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            item { AnalyticsAndCyclesSection() }
            item { KernelSysfsSection() }
            item { SettingsSection() }
        }
    }
}

@Composable
fun BatteryInfoCard(
    icon: ImageVector,
    title: String,
    value: String,
    subtitle: String,
    color: Color
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(32.dp)
            )
            Column {
                Text(text = title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun AnalyticsAndCyclesSection() {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Analytics & Cycles",
                style = MaterialTheme.typography.titleMedium
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .background(
                        MaterialTheme.colorScheme.surfaceVariant,
                        RoundedCornerShape(8.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Charge history chart will appear after logging cycles",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun KernelSysfsSection() {
    var refreshCount by remember { mutableStateOf(0) }
    val sysfsData = remember(refreshCount) { BatteryData.readFromSysfs() }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Kernel Sysfs Nodes",
                    style = MaterialTheme.typography.titleMedium
                )
                TextButton(onClick = { refreshCount++ }) {
                    Text("Refresh")
                }
            }
            Text(
                text = sysfsData.currentSystemSysfs.ifBlank { "/sys/class/power_supply/battery" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun SettingsSection() {
    var designCapacity by remember { mutableStateOf("4500") }
    var backgroundLogging by remember { mutableStateOf(true) }

            Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.titleMedium
            )
            OutlinedTextField(
                value = designCapacity,
                onValueChange = { designCapacity = it.filter { ch -> ch.isDigit() } },
                label = { Text("Design Capacity (mAh)") },
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Background logging")
                Switch(
                    checked = backgroundLogging,
                    onCheckedChange = { backgroundLogging = it }
                )
            }
        }
    }
}

@Composable
fun BatteryHealthGauge(
    healthPercentage: Int,
    designMilliampHours: Long,
    measuredMilliampHours: Long
) {
    val gaugeColor = when {
        healthPercentage >= 80 -> MaterialTheme.colorScheme.primary
        healthPercentage >= 50 -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.error
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(160.dp),
            contentAlignment = Alignment.Center
        ) {
            ArcGraphic(
                progress = healthPercentage / 100f,
                strokeWidth = 12.dp,
                colorWhenFull = gaugeColor,
                colorWhenEmpty = MaterialTheme.colorScheme.surfaceVariant
            )

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "$healthPercentage%",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "$measuredMilliampHours / $designMilliampHours mAh",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun LivePillGrid(
    voltageMv: Long,
    currentMa: Long,
    wattageW: Float,
    temperatureC: Float
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        BatteryPill(
            modifier = Modifier.weight(1f),
            icon = Icons.Default.BatteryFull,
            label = "$voltageMv mV",
            subtitle = "Voltage",
            color = MaterialTheme.colorScheme.primary
        )
        BatteryPill(
            modifier = Modifier.weight(1f),
            icon = Icons.Default.BatteryAlert,
            label = "$currentMa mA",
            subtitle = "Current",
            color = MaterialTheme.colorScheme.secondary
        )
        BatteryPill(
            modifier = Modifier.weight(1f),
            icon = Icons.Default.BatteryChargingFull,
            label = String.format("%.1f W", wattageW),
            subtitle = "Power",
            color = MaterialTheme.colorScheme.tertiary
        )
        BatteryPill(
            modifier = Modifier.weight(1f),
            icon = Icons.Default.Thermostat,
            label = String.format("%.1f°C", temperatureC),
            subtitle = "Temp",
            color = MaterialTheme.colorScheme.error
        )
    }
}

@Composable
fun BatteryPill(
    icon: ImageVector,
    label: String,
    subtitle: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                tint = color,
                contentDescription = subtitle,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = color,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun SettingsSection() {
    var designCapacity by remember { mutableStateOf("4500") }
    var backgroundLogging by remember { mutableStateOf(true) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.titleMedium
            )
            OutlinedTextField(
                value = designCapacity,
                onValueChange = { designCapacity = it.filter { ch -> ch.isDigit() } },
                label = { Text("Design Capacity (mAh)") },
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Background logging")
                Switch(
                    checked = backgroundLogging,
                    onCheckedChange = { backgroundLogging = it }
                )
            }
        }
    }
}
