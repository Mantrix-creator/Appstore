package com.example.appstore.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.appstore.data.db.AppInstallHistoryEntity
import com.example.appstore.ui.MainViewModel
import com.example.appstore.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

enum class HistoryFilter(val label: String, val eventType: String?) {
    ALL("All Events", null),
    INSTALLS("Installs", "INSTALL"),
    UPDATES("Updates", "UPDATE"),
    UNINSTALLS("Uninstalls", "UNINSTALL")
}

@Composable
fun InstallHistoryView(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val historyList by viewModel.installHistory.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(HistoryFilter.ALL) }
    var showClearDialog by remember { mutableStateOf(false) }

    val filteredList = remember(historyList, searchQuery, selectedFilter) {
        historyList.filter { item ->
            val matchesFilter = when (selectedFilter) {
                HistoryFilter.ALL -> true
                HistoryFilter.INSTALLS -> item.eventType.equals("INSTALL", ignoreCase = true)
                HistoryFilter.UPDATES -> item.eventType.equals("UPDATE", ignoreCase = true)
                HistoryFilter.UNINSTALLS -> item.eventType.equals("UNINSTALL", ignoreCase = true)
            }
            val matchesQuery = if (searchQuery.isBlank()) true else {
                item.slug.contains(searchQuery, ignoreCase = true) ||
                        item.appName.contains(searchQuery, ignoreCase = true) ||
                        item.version.contains(searchQuery, ignoreCase = true) ||
                        (item.details?.contains(searchQuery, ignoreCase = true) == true)
            }
            matchesFilter && matchesQuery
        }
    }

    val totalInstalls = remember(historyList) { historyList.count { it.eventType.equals("INSTALL", ignoreCase = true) } }
    val totalUpdates = remember(historyList) { historyList.count { it.eventType.equals("UPDATE", ignoreCase = true) } }
    val totalUninstalls = remember(historyList) { historyList.count { it.eventType.equals("UNINSTALL", ignoreCase = true) } }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("install_history_view"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Overview Banner Card
        Card(
            colors = CardDefaults.cardColors(containerColor = AppSurface),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, AppBorder, RoundedCornerShape(12.dp))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(AppPrimary.copy(alpha = 0.15f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = null,
                                tint = AppPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Column {
                            Text(
                                text = "Package Activity Log",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Chronological record of installs, updates, and removals",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }

                    // Action buttons (Copy Log / Clear)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (historyList.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val logSummary = buildString {
                                        appendLine("=== App Store Activity History ===")
                                        historyList.forEach { item ->
                                            val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(item.timestamp))
                                            appendLine("[$dateStr] [${item.eventType}] ${item.appName} (${item.slug}) v${item.version} - Target: ${item.installTarget}")
                                        }
                                    }
                                    clipboard.setPrimaryClip(ClipData.newPlainText("Install History", logSummary))
                                    Toast.makeText(context, "History copied to clipboard", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.testTag("copy_history_btn")
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy History", tint = TextSecondary, modifier = Modifier.size(18.dp))
                            }

                            IconButton(
                                onClick = { showClearDialog = true },
                                modifier = Modifier.testTag("clear_history_btn")
                            ) {
                                Icon(Icons.Default.DeleteSweep, contentDescription = "Clear History", tint = AppDanger.copy(alpha = 0.8f), modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }

                // Summary Stats Metrics
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HistoryStatMetric(
                        label = "Total Events",
                        value = "${historyList.size}",
                        icon = Icons.Default.FormatListNumbered,
                        tint = AppPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    HistoryStatMetric(
                        label = "Installs",
                        value = "$totalInstalls",
                        icon = Icons.Default.DownloadDone,
                        tint = AppSuccess,
                        modifier = Modifier.weight(1f)
                    )
                    HistoryStatMetric(
                        label = "Updates",
                        value = "$totalUpdates",
                        icon = Icons.Default.SystemUpdate,
                        tint = AppWarning,
                        modifier = Modifier.weight(1f)
                    )
                    HistoryStatMetric(
                        label = "Removals",
                        value = "$totalUninstalls",
                        icon = Icons.Default.DeleteOutline,
                        tint = AppDanger,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Search and Filter Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Filter by name, slug or version...", color = TextMuted, fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp)) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search", tint = TextMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = AppSurface,
                    unfocusedContainerColor = AppSurface,
                    focusedBorderColor = AppPrimary,
                    unfocusedBorderColor = AppBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("history_search_input")
            )
        }

        // Filter Chips Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HistoryFilter.entries.forEach { filter ->
                val isSelected = filter == selectedFilter
                val chipCount = when (filter) {
                    HistoryFilter.ALL -> historyList.size
                    HistoryFilter.INSTALLS -> totalInstalls
                    HistoryFilter.UPDATES -> totalUpdates
                    HistoryFilter.UNINSTALLS -> totalUninstalls
                }

                Surface(
                    color = if (isSelected) AppPrimary.copy(alpha = 0.2f) else AppSurface,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) AppPrimary else AppBorder
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { selectedFilter = filter }
                        .testTag("history_filter_${filter.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = filter.label,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) AppPrimary else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.width(4.dp))
                        Surface(
                            color = if (isSelected) AppPrimary else AppSurfaceVariant,
                            shape = CircleShape
                        ) {
                            Text(
                                text = "$chipCount",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color.White else TextMuted,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }
        }

        // Timeline Activity Items List
        if (filteredList.isEmpty()) {
            Surface(
                color = AppSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, AppBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (searchQuery.isNotEmpty() || selectedFilter != HistoryFilter.ALL) Icons.Default.FilterAltOff else Icons.Default.HistoryToggleOff,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(40.dp)
                    )
                    Text(
                        text = if (searchQuery.isNotEmpty() || selectedFilter != HistoryFilter.ALL) {
                            "No events match your filter"
                        } else {
                            "No Installation History Yet"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (searchQuery.isNotEmpty() || selectedFilter != HistoryFilter.ALL) {
                            "Try clearing your search query or switching to 'All Events'."
                        } else {
                            "Installed, updated, and removed packages will automatically be logged here with detailed timestamps."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                filteredList.forEach { historyItem ->
                    HistoryItemCard(
                        item = historyItem,
                        onDelete = {
                            viewModel.deleteInstallHistoryItem(historyItem.id)
                            Toast.makeText(context, "Log entry removed", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        }
    }

    // Confirmation Dialog for Clearing History
    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = AppSurface,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = AppDanger)
                    Text("Clear Install History?", color = TextPrimary, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Text(
                    "This will delete all chronological log entries for installations, updates, and package removals. Installed packages themselves will not be affected.",
                    color = TextSecondary,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearInstallHistory()
                        showClearDialog = false
                        Toast.makeText(context, "Install history cleared", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppDanger),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("confirm_clear_history_btn")
                ) {
                    Text("Clear All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun HistoryStatMetric(
    label: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = AppSurfaceVariant,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, AppBorder.copy(alpha = 0.6f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
                Text(text = label, fontSize = 10.sp, color = TextSecondary, maxLines = 1)
            }
            Text(text = value, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        }
    }
}

@Composable
private fun HistoryItemCard(
    item: AppInstallHistoryEntity,
    onDelete: () -> Unit
) {
    val isPhone = item.installTarget.equals("PHONE", ignoreCase = true)
    val eventTypeUpper = item.eventType.uppercase()

    val (badgeColor, badgeIcon, actionLabel) = when (eventTypeUpper) {
        "INSTALL" -> Triple(AppSuccess, Icons.Default.DownloadDone, "Installed")
        "UPDATE" -> Triple(AppPrimary, Icons.Default.SystemUpdate, "Updated")
        "UNINSTALL" -> Triple(AppDanger, Icons.Default.DeleteOutline, "Uninstalled")
        else -> Triple(AppPrimary, Icons.Default.Info, item.eventType)
    }

    val formattedDate = remember(item.timestamp) {
        val date = Date(item.timestamp)
        val sdf = SimpleDateFormat("MMM dd, yyyy • hh:mm:ss a", Locale.getDefault())
        sdf.format(date)
    }

    val relativeTime = remember(item.timestamp) {
        val diff = System.currentTimeMillis() - item.timestamp
        val seconds = diff / 1000
        val minutes = seconds / 60
        val hours = minutes / 60
        val days = hours / 24

        when {
            seconds < 60 -> "Just now"
            minutes < 60 -> "${minutes}m ago"
            hours < 24 -> "${hours}h ago"
            days == 1L -> "Yesterday"
            else -> "${days}d ago"
        }
    }

    var isExpanded by remember { mutableStateOf(false) }

    Surface(
        color = AppSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (isExpanded) badgeColor.copy(alpha = 0.5f) else AppBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { isExpanded = !isExpanded }
            .testTag("history_item_${item.id}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Main Summary Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    // Action Icon Circle
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(badgeColor.copy(alpha = 0.15f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = badgeIcon,
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = item.appName,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )

                            // Action badge
                            Surface(
                                color = badgeColor.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = actionLabel,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeColor,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }

                            // Target badge
                            Surface(
                                color = if (isPhone) AppWarning.copy(alpha = 0.15f) else AppPrimary.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = if (isPhone) "Phone" else "Sandbox",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isPhone) AppWarning else AppPrimary,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }

                        // Version & Package Info
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = item.slug,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(text = "•", color = TextMuted, fontSize = 11.sp)
                            Text(
                                text = if (item.previousVersion != null && item.previousVersion != item.version) {
                                    "${item.previousVersion} → ${item.version}"
                                } else {
                                    item.version
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Medium,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }

                // Timestamp & Relative Time
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = relativeTime,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    Text(
                        text = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(item.timestamp)),
                        fontSize = 10.sp,
                        color = TextMuted,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            // Expanded Details View
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Divider(color = AppBorder.copy(alpha = 0.5f), thickness = 1.dp)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Exact Timestamp: $formattedDate",
                                fontSize = 11.sp,
                                color = TextSecondary
                            )
                            if (!item.details.isNullOrBlank()) {
                                Text(
                                    text = "Details: ${item.details}",
                                    fontSize = 11.sp,
                                    color = TextPrimary
                                )
                            }
                            Text(
                                text = "Target: /data/data/${item.installTarget.lowercase()}/... • Status: ${item.status}",
                                fontSize = 10.sp,
                                color = TextMuted,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete entry",
                                tint = TextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
