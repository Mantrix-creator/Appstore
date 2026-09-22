package com.example.appstore.ui.components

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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.appstore.data.models.AppBatteryUsage
import com.example.appstore.data.models.BatteryTimeframe
import com.example.appstore.data.models.SystemBatteryInfo
import com.example.appstore.ui.MainViewModel
import com.example.appstore.ui.theme.*

@Composable
fun BatteryUsageMonitorCard(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val systemBattery by viewModel.systemBatteryInfo.collectAsState()
    val timeframe by viewModel.batteryTimeframe.collectAsState()
    val appUsages by viewModel.appBatteryUsages.collectAsState()

    var expandedSlug by remember { mutableStateOf<String?>(null) }
    var sortByHighestDrain by remember { mutableStateOf(true) }

    val sortedUsages = remember(appUsages, sortByHighestDrain) {
        if (sortByHighestDrain) {
            appUsages.sortedByDescending { it.consumedMah }
        } else {
            appUsages.sortedBy { it.appName.lowercase() }
        }
    }

    val totalAppsMah = remember(appUsages) {
        appUsages.sumOf { it.consumedMah }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = AppSurface),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, AppBorder, RoundedCornerShape(12.dp))
            .testTag("battery_usage_monitor_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Row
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
                            .background(
                                color = if (systemBattery.isCharging) AppSuccess.copy(alpha = 0.18f) else AppPrimary.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(10.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when {
                                systemBattery.isCharging -> Icons.Default.BatteryChargingFull
                                systemBattery.percentage > 80 -> Icons.Default.BatteryFull
                                systemBattery.percentage > 50 -> Icons.Default.Battery5Bar
                                systemBattery.percentage > 20 -> Icons.Default.Battery3Bar
                                else -> Icons.Default.BatteryAlert
                            },
                            contentDescription = null,
                            tint = if (systemBattery.isCharging) AppSuccess else if (systemBattery.percentage > 20) AppPrimary else AppDanger,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Battery Usage",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                color = if (systemBattery.isCharging) AppSuccess.copy(alpha = 0.2f) else AppSurfaceVariant,
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "${systemBattery.percentage}%",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (systemBattery.isCharging) AppSuccess else TextPrimary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "Tracks power consumption relative to the system",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }

                // Refresh Button
                IconButton(
                    onClick = {
                        viewModel.refreshBatteryTelemetry()
                        Toast.makeText(context, "Battery telemetry updated", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.testTag("battery_refresh_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh Battery Telemetry",
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // System Battery Overview Banner
            SystemBatteryBanner(systemBattery = systemBattery)

            // Timeframe Selector Tabs
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Usage Timeframe",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                    fontWeight = FontWeight.SemiBold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BatteryTimeframe.entries.forEach { tf ->
                        val isSelected = tf == timeframe
                        Surface(
                            color = if (isSelected) AppPrimary else AppSurfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            border = if (isSelected) null else BorderStroke(1.dp, AppBorder.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { viewModel.setBatteryTimeframe(tf) }
                                .testTag("timeframe_tab_${tf.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = tf.title,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else TextPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // High-level Aggregation Stats Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatCard(
                    title = "App Consumption",
                    value = String.format("%.1f mAh", totalAppsMah),
                    subtitle = "${appUsages.size} packages tracked",
                    icon = Icons.Default.Bolt,
                    iconColor = AppWarning,
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    title = "System Share",
                    value = String.format("%.1f%%", (totalAppsMah / systemBattery.capacityMah * 100.0).coerceIn(0.1, 100.0)),
                    subtitle = "Of total ${systemBattery.capacityMah} mAh",
                    icon = Icons.Default.PieChart,
                    iconColor = AppPrimary,
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    title = "Sleeping / Opt.",
                    value = "${appUsages.count { it.isDeepSleeping || it.optimizationMode == "RESTRICTED" }}",
                    subtitle = "Low power mode",
                    icon = Icons.Default.Bedtime,
                    iconColor = AppSuccess,
                    modifier = Modifier.weight(1f)
                )
            }

            // Quick Actions & Optimization Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        viewModel.optimizeAllBatteryApps()
                        Toast.makeText(context, "Optimized all installed apps for low battery drain", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppSuccess),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("battery_optimize_all_btn")
                ) {
                    Icon(Icons.Default.EnergySavingsLeaf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Optimize All Apps", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Sort by drain", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Switch(
                        checked = sortByHighestDrain,
                        onCheckedChange = { sortByHighestDrain = it },
                        modifier = Modifier.testTag("battery_sort_toggle")
                    )
                }
            }

            Divider(color = AppBorder, thickness = 1.dp)

            // Installed Applications List
            if (sortedUsages.isEmpty()) {
                Surface(
                    color = AppSurfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = AppSuccess,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = "No Installed Apps Draining Power",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Install tools from the Browse catalog or run commands in the Terminal to start measuring real-time battery usage.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            } else {
                Text(
                    text = "Power Consumption Breakdown (${sortedUsages.size} Installed Apps)",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    sortedUsages.forEach { appUsage ->
                        AppBatteryUsageItem(
                            usage = appUsage,
                            isExpanded = expandedSlug == appUsage.slug,
                            onToggleExpand = {
                                expandedSlug = if (expandedSlug == appUsage.slug) null else appUsage.slug
                            },
                            onSetOptimizationMode = { mode ->
                                viewModel.setBatteryOptimizationMode(appUsage.slug, mode)
                                Toast.makeText(context, "${appUsage.appName} set to $mode", Toast.LENGTH_SHORT).show()
                            },
                            onToggleDeepSleep = {
                                viewModel.toggleDeepSleep(appUsage.slug)
                                val actionStr = if (appUsage.isDeepSleeping) "Awoken" else "Put into Deep Sleep"
                                Toast.makeText(context, "${appUsage.appName} $actionStr", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SystemBatteryBanner(systemBattery: SystemBatteryInfo) {
    Surface(
        color = AppSurfaceVariant,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, AppBorder.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Level Bar with animated gauge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "System Power",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "• ${systemBattery.status} (${systemBattery.chargePlug})",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (systemBattery.isCharging) AppSuccess else TextSecondary
                    )
                }

                Text(
                    text = if (systemBattery.isCharging) {
                        "~${systemBattery.estimatedTimeRemainingMinutes}m to full"
                    } else {
                        "~${systemBattery.estimatedTimeRemainingMinutes / 60}h ${systemBattery.estimatedTimeRemainingMinutes % 60}m remaining"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (systemBattery.isCharging) AppSuccess else AppPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Power Progress Bar
            val progress = (systemBattery.percentage / 100f).coerceIn(0f, 1f)
            val barColor = when {
                systemBattery.isCharging -> AppSuccess
                systemBattery.percentage > 40 -> AppPrimary
                systemBattery.percentage > 20 -> AppWarning
                else -> AppDanger
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = barColor,
                trackColor = AppBorder
            )

            // Sensor Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SensorChip(label = "Health", value = systemBattery.health, icon = Icons.Default.HealthAndSafety)
                SensorChip(label = "Temp", value = "${String.format("%.1f", systemBattery.temperatureCelsius)}°C", icon = Icons.Default.Thermostat)
                SensorChip(label = "Voltage", value = "${String.format("%.2f", systemBattery.voltageVolts)}V", icon = Icons.Default.ElectricMeter)
                SensorChip(label = "Capacity", value = "${systemBattery.capacityMah}mAh", icon = Icons.Default.BatteryStd)
            }
        }
    }
}

@Composable
private fun SensorChip(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = null, tint = TextMuted, modifier = Modifier.size(13.dp))
        Text(text = "$label: ", fontSize = 11.sp, color = TextMuted)
        Text(text = value, fontSize = 11.sp, color = TextPrimary, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun StatCard(
    title: String,
    value: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = AppSurfaceVariant,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, AppBorder.copy(alpha = 0.5f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(14.dp))
                Text(text = title, fontSize = 11.sp, color = TextSecondary, maxLines = 1)
            }
            Text(text = value, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Text(text = subtitle, fontSize = 10.sp, color = TextMuted, maxLines = 1)
        }
    }
}

@Composable
private fun AppBatteryUsageItem(
    usage: AppBatteryUsage,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onSetOptimizationMode: (String) -> Unit,
    onToggleDeepSleep: () -> Unit
) {
    val isPhone = usage.installTarget.equals("PHONE", ignoreCase = true)
    val gaugeColor = when {
        usage.isDeepSleeping -> AppSuccess
        usage.percentOfTotalAppsDrain > 35f -> AppDanger
        usage.percentOfTotalAppsDrain > 18f -> AppWarning
        else -> AppPrimary
    }

    Surface(
        color = AppSurfaceVariant,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (isExpanded) AppPrimary.copy(alpha = 0.6f) else AppBorder.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggleExpand() }
            .testTag("battery_app_item_${usage.slug}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // App summary row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    // App Initial Avatar
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(
                                if (usage.isDeepSleeping) AppBorder else AppPrimary.copy(alpha = 0.2f),
                                RoundedCornerShape(8.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = usage.appName.take(1).uppercase(),
                            fontWeight = FontWeight.Bold,
                            color = if (usage.isDeepSleeping) TextMuted else AppPrimary,
                            fontSize = 16.sp
                        )
                    }

                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = usage.appName,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            // Target Badge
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
                            if (usage.isDeepSleeping) {
                                Surface(
                                    color = AppBorder,
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = "Sleeping",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextMuted,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = "FG: ${usage.foregroundMinutes}m • BG: ${usage.backgroundMinutes}m • ${usage.wakeLocks} wakeups",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                // Consumption & Efficiency Rating
                Column(horizontalAlignment = Alignment.End) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${usage.consumedMah} mAh",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        // Rating Badge
                        Surface(
                            color = when (usage.efficiencyRating) {
                                "A+" -> AppSuccess.copy(alpha = 0.2f)
                                "A" -> AppPrimary.copy(alpha = 0.2f)
                                "B" -> AppWarning.copy(alpha = 0.2f)
                                else -> AppDanger.copy(alpha = 0.2f)
                            },
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = usage.efficiencyRating,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = when (usage.efficiencyRating) {
                                    "A+" -> AppSuccess
                                    "A" -> AppPrimary
                                    "B" -> AppWarning
                                    else -> AppDanger
                                },
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Text(
                        text = "${usage.percentOfTotalAppsDrain}% apps (${usage.percentOfSystemDrain}% system)",
                        style = MaterialTheme.typography.labelSmall,
                        color = gaugeColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Relative Consumption Gauge
            val fraction = (usage.percentOfTotalAppsDrain / 100f).coerceIn(0.01f, 1f)
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = gaugeColor,
                trackColor = AppBorder.copy(alpha = 0.6f)
            )

            // Expanded Battery Optimization & Details Panel
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Divider(color = AppBorder.copy(alpha = 0.5f), thickness = 1.dp)

                    Text(
                        text = "Power & Background Execution Policy",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )

                    // Optimization Mode Selector (Optimized, Restricted, Unrestricted)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OptimizationModeButton(
                            title = "Optimized",
                            subtitle = "Default",
                            isSelected = usage.optimizationMode == "OPTIMIZED" && !usage.isDeepSleeping,
                            activeColor = AppPrimary,
                            onClick = { onSetOptimizationMode("OPTIMIZED") },
                            modifier = Modifier.weight(1f)
                        )
                        OptimizationModeButton(
                            title = "Restricted",
                            subtitle = "Save Battery",
                            isSelected = usage.optimizationMode == "RESTRICTED" && !usage.isDeepSleeping,
                            activeColor = AppWarning,
                            onClick = { onSetOptimizationMode("RESTRICTED") },
                            modifier = Modifier.weight(1f)
                        )
                        OptimizationModeButton(
                            title = "Unrestricted",
                            subtitle = "Full Power",
                            isSelected = usage.optimizationMode == "UNRESTRICTED" && !usage.isDeepSleeping,
                            activeColor = AppDanger,
                            onClick = { onSetOptimizationMode("UNRESTRICTED") },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Deep Sleep Toggle Action
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Put App in Deep Sleep",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Completely halts background daemon execution and prevents battery wakeups until launched.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }

                        Button(
                            onClick = onToggleDeepSleep,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (usage.isDeepSleeping) AppSuccess else AppSurface
                            ),
                            border = BorderStroke(1.dp, if (usage.isDeepSleeping) AppSuccess else AppBorder),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("deep_sleep_btn_${usage.slug}")
                        ) {
                            Icon(
                                imageVector = if (usage.isDeepSleeping) Icons.Default.WbSunny else Icons.Default.Bedtime,
                                contentDescription = null,
                                tint = if (usage.isDeepSleeping) Color.White else TextPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (usage.isDeepSleeping) "Wake Up" else "Sleep",
                                fontSize = 12.sp,
                                color = if (usage.isDeepSleeping) Color.White else TextPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OptimizationModeButton(
    title: String,
    subtitle: String,
    isSelected: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (isSelected) activeColor.copy(alpha = 0.15f) else AppSurface,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(
            1.5.dp,
            if (isSelected) activeColor else AppBorder.copy(alpha = 0.6f)
        ),
        modifier = modifier.clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) activeColor else TextPrimary
            )
            Text(
                text = subtitle,
                fontSize = 10.sp,
                color = TextSecondary
            )
        }
    }
}
