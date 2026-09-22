package com.example.appstore.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.appstore.data.db.AppPermissionEntity
import com.example.appstore.data.db.InstalledAppEntity
import com.example.appstore.ui.MainViewModel
import com.example.appstore.ui.theme.*

private enum class PermissionFilter(val title: String) {
    ALL("All"),
    STORAGE("Storage"),
    NETWORK("Network"),
    CAMERA("Camera")
}

@Composable
fun PermissionsManagerCard(
    viewModel: MainViewModel,
    onNavigateToBrowse: (() -> Unit)? = null
) {
    val installedApps by viewModel.installedApps.collectAsState()
    val permissionsList by viewModel.appPermissions.collectAsState()

    var selectedFilter by remember { mutableStateOf(PermissionFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var showInfoDialog by remember { mutableStateOf(false) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }

    // Map permissions by slug for fast lookup with defaults
    val permissionsMap = remember(permissionsList, installedApps) {
        val map = permissionsList.associateBy { it.slug }.toMutableMap()
        installedApps.forEach { app ->
            if (!map.containsKey(app.slug)) {
                map[app.slug] = AppPermissionEntity(
                    slug = app.slug,
                    storageGranted = true,
                    cameraGranted = false,
                    networkGranted = true
                )
            }
        }
        map
    }

    // Counts
    val storageCount = permissionsMap.values.count { it.storageGranted }
    val networkCount = permissionsMap.values.count { it.networkGranted }
    val cameraCount = permissionsMap.values.count { it.cameraGranted }

    val filteredApps = remember(installedApps, permissionsMap, selectedFilter, searchQuery) {
        installedApps.filter { app ->
            val matchesSearch = searchQuery.isBlank() ||
                    app.slug.contains(searchQuery, ignoreCase = true) ||
                    app.repo.contains(searchQuery, ignoreCase = true)
            val perm = permissionsMap[app.slug]
            val matchesFilter = when (selectedFilter) {
                PermissionFilter.ALL -> true
                PermissionFilter.STORAGE -> perm?.storageGranted == true
                PermissionFilter.NETWORK -> perm?.networkGranted == true
                PermissionFilter.CAMERA -> perm?.cameraGranted == true
            }
            matchesSearch && matchesFilter
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = AppSurface),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, AppBorder, RoundedCornerShape(12.dp))
            .testTag("permissions_manager_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(AppPrimary.copy(alpha = 0.15f), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = AppPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Permissions Manager",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Granular sandbox & hardware access control",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }

                IconButton(
                    onClick = { showInfoDialog = true },
                    modifier = Modifier.testTag("permission_info_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Permission Policy Info",
                        tint = TextSecondary
                    )
                }
            }

            // Summary Stats Card
            Surface(
                color = AppSurfaceVariant,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = AppSuccess,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Security Status: Sandbox Enforced",
                                style = MaterialTheme.typography.bodySmall,
                                color = AppSuccess,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Text(
                            text = "${installedApps.size} Installed ${if (installedApps.size == 1) "App" else "Apps"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    // Metrics Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatMetricPill(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Default.Folder,
                            label = "Storage",
                            count = storageCount,
                            activeColor = AppPrimary
                        )
                        StatMetricPill(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Default.Wifi,
                            label = "Network",
                            count = networkCount,
                            activeColor = AppSuccess
                        )
                        StatMetricPill(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Default.PhotoCamera,
                            label = "Camera",
                            count = cameraCount,
                            activeColor = if (cameraCount > 0) GoldStar else TextMuted
                        )
                    }
                }
            }

            if (installedApps.isNotEmpty()) {
                // Global Quick Batch Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            viewModel.revokeAllPermissionsGlobally()
                            feedbackMessage = "Revoked all permissions across installed apps"
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("global_revoke_all_btn"),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AppDanger),
                        border = ButtonDefaults.outlinedButtonBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(AppDanger.copy(alpha = 0.5f)))
                    ) {
                        Icon(Icons.Default.Block, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Revoke All", fontSize = 12.sp)
                    }

                    OutlinedButton(
                        onClick = {
                            viewModel.grantRecommendedPermissionsGlobally()
                            feedbackMessage = "Reset to recommended sandbox permissions"
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("global_reset_recommended_btn"),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AppPrimary),
                        border = ButtonDefaults.outlinedButtonBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(AppPrimary.copy(alpha = 0.5f)))
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Recommended", fontSize = 12.sp)
                    }
                }

                // Filter Chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PermissionFilter.entries.forEach { filter ->
                        val isSelected = filter == selectedFilter
                        val count = when (filter) {
                            PermissionFilter.ALL -> installedApps.size
                            PermissionFilter.STORAGE -> storageCount
                            PermissionFilter.NETWORK -> networkCount
                            PermissionFilter.CAMERA -> cameraCount
                        }

                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedFilter = filter },
                            label = { Text("${filter.title} ($count)", fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AppPrimary,
                                selectedLabelColor = Color.White,
                                containerColor = AppSurfaceVariant,
                                labelColor = TextSecondary
                            ),
                            border = null,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("filter_perm_${filter.name.lowercase()}")
                        )
                    }
                }

                // Temporary Feedback message
                AnimatedVisibility(
                    visible = feedbackMessage != null,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    feedbackMessage?.let { msg ->
                        Surface(
                            color = AppPrimary.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(msg, style = MaterialTheme.typography.bodySmall, color = AppPrimary)
                                IconButton(
                                    onClick = { feedbackMessage = null },
                                    modifier = Modifier.size(20.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = AppPrimary, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }

                // App List
                if (filteredApps.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No installed apps match the '${selectedFilter.title}' filter.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        filteredApps.forEach { app ->
                            val perm = permissionsMap[app.slug] ?: AppPermissionEntity(
                                slug = app.slug,
                                storageGranted = true,
                                cameraGranted = false,
                                networkGranted = true
                            )

                            AppPermissionItemCard(
                                app = app,
                                permission = perm,
                                onStorageChanged = { granted ->
                                    viewModel.updatePermission(app.slug, storage = granted, camera = perm.cameraGranted, network = perm.networkGranted)
                                    feedbackMessage = "${if (granted) "Granted" else "Revoked"} storage access for ${app.slug}"
                                },
                                onCameraChanged = { granted ->
                                    viewModel.updatePermission(app.slug, storage = perm.storageGranted, camera = granted, network = perm.networkGranted)
                                    feedbackMessage = "${if (granted) "Granted" else "Revoked"} camera access for ${app.slug}"
                                },
                                onNetworkChanged = { granted ->
                                    viewModel.updatePermission(app.slug, storage = perm.storageGranted, camera = perm.cameraGranted, network = granted)
                                    feedbackMessage = "${if (granted) "Granted" else "Revoked"} network access for ${app.slug}"
                                },
                                onRevokeAll = {
                                    viewModel.revokeAllPermissions(app.slug)
                                    feedbackMessage = "Revoked all permissions for ${app.slug}"
                                },
                                onResetDefaults = {
                                    viewModel.resetDefaultPermissions(app.slug)
                                    feedbackMessage = "Reset permissions to default for ${app.slug}"
                                }
                            )
                        }
                    }
                }
            } else {
                // Empty state when no apps are installed
                Surface(
                    color = AppSurfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Apps,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "No Installed Apps to Manage",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Applications you install from the repository catalog will appear here. You can review, grant, or revoke storage, camera, and network privileges at any time.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }
                }
            }
        }
    }

    if (showInfoDialog) {
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            containerColor = AppSurface,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = AppPrimary)
                    Text("Sandbox Permission Model", color = TextPrimary)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "AppStore enforces zero-trust sandboxing for all installed command-line utilities and applications:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )

                    PermissionExplainerRow(
                        icon = Icons.Default.Folder,
                        title = "Storage Access",
                        description = "Permits the application to read and write in its isolated /home/sandbox workspace. When revoked, the app operates in read-only mode."
                    )

                    PermissionExplainerRow(
                        icon = Icons.Default.Wifi,
                        title = "Network Access",
                        description = "Enables outbound HTTP/socket communication. Revoking this isolates the app entirely from internet resources."
                    )

                    PermissionExplainerRow(
                        icon = Icons.Default.PhotoCamera,
                        title = "Camera Access",
                        description = "Grants optical hardware capture. Disabled by default for all utilities to guarantee privacy."
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showInfoDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = AppPrimary)
                ) {
                    Text("Got it")
                }
            }
        )
    }
}

@Composable
private fun StatMetricPill(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    count: Int,
    activeColor: Color
) {
    Surface(
        color = AppBackground,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (count > 0) activeColor else TextMuted,
                modifier = Modifier.size(16.dp)
            )
            Column {
                Text(
                    text = "$count $label",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun AppPermissionItemCard(
    app: InstalledAppEntity,
    permission: AppPermissionEntity,
    onStorageChanged: (Boolean) -> Unit,
    onCameraChanged: (Boolean) -> Unit,
    onNetworkChanged: (Boolean) -> Unit,
    onRevokeAll: () -> Unit,
    onResetDefaults: () -> Unit
) {
    var isExpanded by remember { mutableStateOf(true) }

    val activeCount = listOf(permission.storageGranted, permission.networkGranted, permission.cameraGranted).count { it }
    val securityPillText = when {
        activeCount == 0 -> "Fully Isolated (0 Grants)"
        permission.cameraGranted -> "Hardware Access Granted"
        permission.storageGranted && permission.networkGranted -> "Standard Sandbox"
        permission.storageGranted -> "Local Storage Only"
        permission.networkGranted -> "Network Only"
        else -> "Restricted"
    }

    val securityPillColor = when {
        activeCount == 0 -> AppDanger
        permission.cameraGranted -> GoldStar
        else -> AppPrimary
    }

    Surface(
        color = AppSurfaceVariant,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, AppBorder.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("app_permission_card_${app.slug}")
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // App Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    val avatarUrl = "https://github.com/${app.repo.split("/").firstOrNull() ?: ""}.png?size=64"
                    AsyncImage(
                        model = avatarUrl,
                        contentDescription = null,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(AppBorder),
                        contentScale = ContentScale.Crop
                    )

                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = app.slug,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Surface(
                                color = securityPillColor.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = securityPillText,
                                    color = securityPillColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "${app.repo} • ${app.version}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }

                IconButton(
                    onClick = { isExpanded = !isExpanded },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = "Toggle expansion",
                        tint = TextSecondary
                    )
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider(color = AppBorder.copy(alpha = 0.5f), thickness = 0.5.dp)

                    // 1. Storage Permission Toggle
                    PermissionToggleRow(
                        icon = Icons.Default.Folder,
                        title = "Storage Access",
                        description = if (permission.storageGranted) {
                            "Read & write access to isolated sandbox files (/home/sandbox)"
                        } else {
                            "Revoked • Filesystem operates in read-only sandbox mode"
                        },
                        isGranted = permission.storageGranted,
                        onToggle = onStorageChanged,
                        activeColor = AppPrimary,
                        testTag = "storage_perm_switch_${app.slug}"
                    )

                    // 2. Network Permission Toggle
                    PermissionToggleRow(
                        icon = Icons.Default.Wifi,
                        title = "Network Access",
                        description = if (permission.networkGranted) {
                            "Outbound socket & remote API/Git communication allowed"
                        } else {
                            "Revoked • Sockets and external network connections blocked"
                        },
                        isGranted = permission.networkGranted,
                        onToggle = onNetworkChanged,
                        activeColor = AppSuccess,
                        testTag = "network_perm_switch_${app.slug}"
                    )

                    // 3. Camera Permission Toggle
                    PermissionToggleRow(
                        icon = Icons.Default.PhotoCamera,
                        title = "Camera Access",
                        description = if (permission.cameraGranted) {
                            "Optical camera hardware feed access granted"
                        } else {
                            "Revoked • Camera sensor hardware blocked (Default)"
                        },
                        isGranted = permission.cameraGranted,
                        onToggle = onCameraChanged,
                        activeColor = GoldStar,
                        testTag = "camera_perm_switch_${app.slug}"
                    )

                    // App-level Action Buttons
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = onRevokeAll,
                            colors = ButtonDefaults.textButtonColors(contentColor = AppDanger),
                            modifier = Modifier.testTag("revoke_all_btn_${app.slug}")
                        ) {
                            Icon(Icons.Default.Block, contentDescription = null, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Revoke All", fontSize = 11.sp)
                        }

                        Spacer(Modifier.width(8.dp))

                        TextButton(
                            onClick = onResetDefaults,
                            colors = ButtonDefaults.textButtonColors(contentColor = AppPrimary),
                            modifier = Modifier.testTag("reset_defaults_btn_${app.slug}")
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Reset Defaults", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionToggleRow(
    icon: ImageVector,
    title: String,
    description: String,
    isGranted: Boolean,
    onToggle: (Boolean) -> Unit,
    activeColor: Color,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle(!isGranted) }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(
                        if (isGranted) activeColor.copy(alpha = 0.15f) else AppBackground,
                        RoundedCornerShape(6.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isGranted) activeColor else TextMuted,
                    modifier = Modifier.size(16.dp)
                )
            }

            Column(modifier = Modifier.padding(end = 8.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isGranted) TextSecondary else TextMuted,
                    fontSize = 11.sp
                )
            }
        }

        Switch(
            checked = isGranted,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = activeColor,
                uncheckedThumbColor = TextMuted,
                uncheckedTrackColor = AppBackground
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun PermissionExplainerRow(
    icon: ImageVector,
    title: String,
    description: String
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = AppPrimary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp)
        )
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    }
}
