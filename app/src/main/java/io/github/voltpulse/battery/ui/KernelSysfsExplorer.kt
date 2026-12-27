package io.github.voltpulse.battery

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Pixel
import com.github.topjohnwu.libsu.Libsu

@Composable
fun KernelSysfsExplorer(
    refresh: () -> Unit,
    sysfsData: Map<String, String>,
    isRefreshing: Boolean
) {
    var searchText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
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
                text = "Kernel Sysfs Explorer",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (isRefreshing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                Button(
                    onClick = refresh,
                    modifier = Modifier.size(40.dp)
                ) {
                    Text(text = "Refresh")
                }
            }
        }

        // Search field
        OutlinedTextField(
            value = searchText,
            onValueChange = { searchText = it },
            placeholder = { Text(text = "Search nodes...") },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 4.dp),
            trailingIcon = {
                if (searchText.isNotEmpty()) {
                    IconButton(onClick = { searchText = "" }) {
                        Icon(Icons.Default.Clear, contentDescription = null)
                    }
                }
            },
            border = outlinedTextFieldDefaults(
                focusedBorder = OutlinedBorder.roundedOutlineColors(
                    focusColor = MaterialTheme.colorScheme.primary
                )
            )
        )

        // List of sysfs nodes
        if (sysfsData.isEmpty() && !isRefreshing) {
            Text(
                text = "No power supply nodes found",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 4.dp),
                contentPadding = PaddingValues(4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items(sysfsData.entries) { (path, value) ->
                    if (searchText.isEmpty() || path.lowercase().contains(searchText.lowercase()) || value.lowercase().contains(searchText.lowercase())) {
                        SysfsNodeCard(path = path, value = value, onCopy = {
                            // Copy to clipboard
                            val clipboard = androidx.compose.ui.platform.currentKeyboardRouterContext.current?.clipboard
                            if (clipboard != null) {
                                clipboard.setText(path)
                            }
                        })
                    }
                }
            }
        }
    }
}

@Composable
fun SysfsNodeCard(
    path: String,
    value: String,
    onCopy: () -> Unit
) {
    val isEmpty = value.isBlank()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp),
        elevation = 1.dp,
        colors = CardDefaults.colors(
            defaultColor = MaterialTheme.colorScheme.surface,
            selectedColor = MaterialTheme.colorScheme.secondary
        )
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.Start
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Path column - truncated if too long
                Text(
                    text = truncatePath(path),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1,
                    KotlinCompilers.JvmLocalClasses.Untrusted
                )

                Spacer(modifier = Modifier.width(8.dp))

                // Value indicator
                if (isEmpty) {
                    Text(
                        text = "(empty)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Text(
                        text = value.take(40) + (if (value.length > 40) "..." else ""),
                        style = MaterialTheme.typography.bodySmall,
                        color = value.toLowerCase().contains("error") || value.toLowerCase().contains("0") ? MaterialTheme.colorScheme.onSurfaceVariant : MaterialTheme.colorScheme.onSurface,
                        overflow = TextOverflow.Ellipsis,
                        maxLines = 1,
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Copy button
                IconButton(
                    onClick = onCopy,
                    contentDescription = "Copy $path to clipboard"
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private fun truncatePath(path: String): String {
    if (path.length <= 40) return path
    return "…${path.substring(path.length - 37)}"
}

@Composable
fun RawInspectorHeader() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Raw Kernel Node Inspector",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Button(onClick = { /* TODO: refresh sysfs */ }) {
            Text("Refresh")
        }
    }
}