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

    Card(modifier = Modifier.fillMaxWidth()) {
