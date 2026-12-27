package io.github.voltpulse.battery

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.theme.TextTheme
import androidx.compose.ui.text.compose.runOnui
import com.github.topjohnwu.libsu.Libsu
import com.github.topjohnwu.libsu.SuResult

@Composable
fun VoltPulseTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ColorScheme(
            primary = androidx.compose.ui.graphics.Color(0xFF6750A4),
            secondary = androidx.compose.ui.graphics.Color(0xFFFF6B6B),
            surface = androidx.compose.ui.graphics.Color(0xFF1E1E1E),
            onSurface = androidx.compose.ui.graphics.Color(0xFFFFFFFF),
            error = androidx.compose.ui.graphics.Color(0xFFF44336),
            onError = androidx.compose.ui.graphics.Color(0xFFFFFFFF),
        ),
        typography = Typography(),
        textStyle = androidx.compose.ui.platform.Systems.currentSystemUiMode().let {
            when {
                it.isNight -> TextStyle(
                    fontWeight = FontWeight.Normal,
                    fontSize = 16.sp
                )
                else -> TextStyle(
                    fontWeight = FontWeight.Normal,
                    fontSize = 16.sp
                )
            }
        }
    ) {
        content()
    }
}

@Composable
fun InstantRootStatusBadge(showNotice: Boolean = false) {
    val rootResult = remember { mutableStateOf<SuResult?>(null) }

    LaunchedEffect(Unit) {
        rootResult.value = Libsu.checkRoot()
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (rootResult.value?.isSuccess == true) {
            Chip(
                label = {
                    Text(
                        text = "Root: Available",
                        style = MaterialTheme.typography.bodySmall
                    )
                },
                backgroundColor = MaterialTheme.colorScheme.primary,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        } else {
            if (showNotice) {
                Chip(
                    label = {
                        Text(
                            text = "Root: Denied - Limited functionality",
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    backgroundColor = MaterialTheme.colorScheme.error,
                    color = MaterialTheme.colorScheme.onError,
                )
            } else {
                Chip(
                    label = {
                        Text(
                            text = "Root: Not Checked",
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
fun BatteryHealthGauge(healthPercentage: Int, designMilliampHours: Long, measuredMilliampHours: Long) {
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Circular gauge using a composant approach
        Box(
            modifier = Modifier
                .size(160.dp)
                .padding(4.dp)
        ) {
            // Background circle
            CircleStroke(
                width = 12.dp,
                color = MaterialTheme.colorScheme.surfaceVariant,
            )

            // Health percentage arc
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

            // Center text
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

        // Details disclosure
        Button(
            onClick = { expanded = !expanded },
            modifier = Modifier.padding(vertical = 4.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
            ) {
                Text(
                    text = "Health Details",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Icon(
                    imageVector = if (expanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                    contentDescription = null
                )
            }
        }
    }
}

@Composable
fun ArcGraphic(
    progress: Float,
    strokeWidth: Dp = 8.dp,
    colorWhenFull: Color = androidx.compose.ui.graphics.Color(0xFFFF6B6B),
    colorWhenEmpty: Color = androidx.compose.ui.graphics.Color(0xFFE0E0E0)
) {
    val theta = progress * 360f
    val coloredProgress = if (theta > 180) {
        // Full half + partial third
        progress
    } else {
        progress
    }

    Canvas(modifier = Modifier.size(160.dp)) {
        // Draw full circle background
        drawArc(
            size = Size(160.dp, 160.dp),
            arcStart = -90f,
            sweep = 360f,
            useCenter = false,
            color = colorWhenEmpty
        )

        // Draw progress arc - split into good/neutral/bad segments
        if (theta > 0) {
            val goodSegment = minOf(theta, 180f) / 180f
            val remaining = theta - 180f
            val badSegment = if (remaining > 0) minOf(remaining, 180f) / 180f else 0f
            val neutralSegment = if (theta > 180) remaining - 180f else 0f

            // Green segment (0-80%)
            drawArc(
                size = Size(160.dp, 160.dp),
                arcStart = -90f,
                sweep = goodSegment * 180f,
                useCenter = false,
                color = colorWhenFull.copy(alpha = 0.8f)
            )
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
        // Voltage pill
        BatteryPill(
            icon = Icons.BatteryFull,
            label = "$voltageMv mV",
            subtitle = "Voltage",
            color = MaterialTheme.colorScheme.primary
        )

        // Current pill
        BatteryPill(
            icon = Icons.BatteryAlert,
            label = "$currentMa mA",
            subtitle = "Current",
            color = MaterialTheme.colorScheme.secondary
        )

        // Wattage pill
        BatteryPill(
            icon = Icons.BatteryChargingFull,
            label = "$wattageW W",
            subtitle = "Wattage",
            color = MaterialTheme.colorScheme.onSurface
        )

        // Temperature pill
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
                text = isCharging ? "Charging" : "Discharging",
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