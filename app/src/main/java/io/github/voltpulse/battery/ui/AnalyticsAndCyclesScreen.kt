package io.github.voltpulse.battery

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import com.github.topjohnwu.libsu.Libsu

@Composable
fun AnalyticsAndCyclesScreen() {
    var designCapacity by remember { mutableStateOf(4000) }
    var showDesignCapacityDialog by remember { mutableStateOf(false) }

    // Load battery data
    val batteryData by remember {
        mutableStateOf(BatteryData.readFromSysfs())
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.Start
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Analytics & Cycles",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Button(onClick = { showDesignCapacityDialog = true }) {
                Text("Design\nCapacity")
            }
        }

        // Design capacity input row
        if (showDesignCapacityDialog) {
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
                        onValueChange = { designCapacity = it.toInt() },
                        placeholder = { Text("mAh") },
                        trailingIcon = {
                            IconButton(onClick = { showDesignCapacityDialog = false }) {
                                Icon(Icons.Default.Close, contentDescription = null)
                            }
                        }
                    )
                    Button(onClick = { showDesignCapacityDialog = false; /* Apply */ }) {
                        Text("Apply")
                    }
                }
            }
        }

        // Cycle count and health cards
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Hardware Cycle Count Card
            BatteryInfoCard(
                icon = Icons.Battery,
                title = "Hardware Cycle Count",
                value = "${batteryData.cycleCount}",
                subtitle = "Charge cycles recorded by hardware fuel gauge",
                color = MaterialTheme.colorScheme.primary
            )

            // Software Tracked Cycles Card
            BatteryInfoCard(
                icon = Icons.History,
                title = "Software Tracked Cycles",
                value = "0", // Would be stored in DB
                subtitle = "Partial cycles logged by app",
                color = MaterialTheme.colorScheme.secondary
            )
        }

        // Charge cycle degradation chart placeholder
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Charge Cycle Degradation Chart",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        // Chart would go here - using smart-dviz skill later
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .background(MaterialTheme.colorScheme.surface)
        )

        // Charging session history
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Charging Session History",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        // Session history list would go here
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .background(MaterialTheme.colorScheme.surface)
        )
    }
}

@Composable
fun BatteryInfoCard(
    icon: androidx.compose.material.Icon.Vector,
    title: String,
    value: String,
    subtitle: String,
    color: Color
) {
    Card(
        modifier = Modifier
            .fillMaxWidth(0.45f)
            .padding(vertical = 4.dp),
        elevation = 2.dp,
        colors = CardDefaults.colors(
            defaultColor = color.copy(alpha = 0.1f),
            selectedColor = color.copy(alpha = 0.2f)
        )
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.Start
        ) {
            Icon(
                imageVector = icon,
                tint = color,
                contentDescription = null,
                modifier = Modifier.size(28.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = color,
                modifier = Modifier.padding(top = 4.dp),
            )
            Text(
                text = value,
                style = MaterialTheme.typography.h5,
                color = color,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.caption,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
