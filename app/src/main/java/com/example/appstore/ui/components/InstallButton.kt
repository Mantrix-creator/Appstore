package com.example.appstore.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.appstore.data.db.InstalledAppEntity
import com.example.appstore.data.models.InstallProgress
import com.example.appstore.data.models.InstallTarget
import com.example.appstore.data.models.ResolvedApp
import com.example.appstore.ui.theme.*

@Composable
fun InstallButton(
    app: ResolvedApp,
    installed: InstalledAppEntity?,
    progress: InstallProgress?,
    onInstall: (downloadUrl: String, kind: String, target: InstallTarget) -> Unit,
    onUninstall: () -> Unit,
    modifier: Modifier = Modifier
) {
    val release = app.latestRelease

    var showConfirmDialog by remember { mutableStateOf(false) }
    var pendingDownloadUrl by remember { mutableStateOf("") }
    var pendingKind by remember { mutableStateOf("") }
    var isUpdateAction by remember { mutableStateOf(false) }
    var selectedTarget by remember { mutableStateOf(InstallTarget.SANDBOX) }

    if (showConfirmDialog) {
        val targetAsset = release?.assets?.firstOrNull {
            it.name.endsWith(".apk", ignoreCase = true)
        } ?: release?.assets?.firstOrNull()

        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            containerColor = AppSurface,
            shape = RoundedCornerShape(16.dp),
            title = {
                Text(
                    text = if (isUpdateAction) "Update ${app.name}?" else "Install ${app.name}?",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = if (isUpdateAction) {
                            "You are about to update from version ${installed?.version} to ${release?.tagName}."
                        } else {
                            "Select where you want to install this package:"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )

                    // Target Selector: Sandbox vs Direct Phone
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Installation Target",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )

                        // Option 1: Sandbox
                        Surface(
                            color = if (selectedTarget == InstallTarget.SANDBOX) AppPrimary.copy(alpha = 0.12f) else AppSurfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.5.dp,
                                if (selectedTarget == InstallTarget.SANDBOX) AppPrimary else AppBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedTarget = InstallTarget.SANDBOX }
                                .testTag("select_target_sandbox")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                RadioButton(
                                    selected = selectedTarget == InstallTarget.SANDBOX,
                                    onClick = { selectedTarget = InstallTarget.SANDBOX },
                                    colors = RadioButtonDefaults.colors(selectedColor = AppPrimary)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "Isolated Sandbox",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Surface(
                                            color = AppSuccess.copy(alpha = 0.2f),
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                text = "Recommended",
                                                color = AppSuccess,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Runs inside secure container (/sandbox/bin). Safe and isolated.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }

                        // Option 2: Direct on Phone
                        Surface(
                            color = if (selectedTarget == InstallTarget.PHONE) AppWarning.copy(alpha = 0.12f) else AppSurfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.5.dp,
                                if (selectedTarget == InstallTarget.PHONE) AppWarning else AppBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedTarget = InstallTarget.PHONE }
                                .testTag("select_target_phone")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                RadioButton(
                                    selected = selectedTarget == InstallTarget.PHONE,
                                    onClick = { selectedTarget = InstallTarget.PHONE },
                                    colors = RadioButtonDefaults.colors(selectedColor = AppWarning)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "Directly on Phone",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Surface(
                                            color = AppWarning.copy(alpha = 0.2f),
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                text = "Native OS",
                                                color = AppWarning,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Installed to local app storage (/data/local/bin). Direct host execution.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        color = AppSurfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Repository", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                                Text(app.repo, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                            }
                            if (targetAsset != null) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Package", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                                    Text(targetAsset.name, style = MaterialTheme.typography.labelMedium, color = TextPrimary, maxLines = 1)
                                }
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Size", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                                    Text(formatBytes(targetAsset.size), style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDialog = false
                        onInstall(pendingDownloadUrl, pendingKind, selectedTarget)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isUpdateAction) AppPrimary else AppSuccess
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("confirm_install_button")
                ) {
                    Text(if (isUpdateAction) "Update" else "Install")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showConfirmDialog = false },
                    modifier = Modifier.testTag("cancel_install_button")
                ) {
                    Text("Cancel", color = TextSecondary)
                }
            },
            modifier = Modifier.testTag("confirm_install_dialog")
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (installed != null) {
            val isOutdated = release != null && installed.version != release.tagName

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = AppSurfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Installed",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Surface(
                            color = AppSuccess.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = installed.version,
                                style = MaterialTheme.typography.labelMedium,
                                color = AppSuccess,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }

                        // Target badge (Sandbox vs Phone)
                        val isPhoneTarget = installed.installTarget.equals("PHONE", ignoreCase = true)
                        Surface(
                            color = if (isPhoneTarget) AppWarning.copy(alpha = 0.15f) else AppPrimary.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPhoneTarget) Icons.Default.PhoneAndroid else Icons.Default.Security,
                                    contentDescription = null,
                                    tint = if (isPhoneTarget) AppWarning else AppPrimary,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = if (isPhoneTarget) "Phone" else "Sandbox",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontSize = 11.sp,
                                    color = if (isPhoneTarget) AppWarning else AppPrimary
                                )
                            }
                        }
                    }
                }

                if (isOutdated && release != null) {
                    val targetAsset = release.assets.firstOrNull {
                        it.name.endsWith(".apk", ignoreCase = true)
                    } ?: release.assets.firstOrNull()

                    Button(
                        onClick = {
                            val url = targetAsset?.browserDownloadUrl ?: release.htmlUrl
                            val kind = if (targetAsset?.name?.endsWith(".apk", true) == true) "apk" else "raw-binary"
                            pendingDownloadUrl = url
                            pendingKind = kind
                            isUpdateAction = true
                            showConfirmDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AppPrimary),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("update_button_${app.slug}")
                    ) {
                        Icon(Icons.Default.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Update ${release.tagName}", fontSize = 13.sp)
                    }
                }

                Button(
                    onClick = onUninstall,
                    colors = ButtonDefaults.buttonColors(containerColor = AppDanger),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("uninstall_button_${app.slug}")
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Uninstall", fontSize = 13.sp)
                }
            }
        } else if (release == null) {
            Button(
                onClick = {},
                enabled = false,
                modifier = Modifier.fillMaxWidth().testTag("install_disabled_${app.slug}")
            ) {
                Text("No releases published")
            }
        } else {
            val targetAsset = release.assets.firstOrNull {
                it.name.endsWith(".apk", ignoreCase = true)
            } ?: release.assets.firstOrNull()

            val downloadUrl = targetAsset?.browserDownloadUrl ?: release.htmlUrl
            val assetKind = if (targetAsset?.name?.endsWith(".apk", true) == true) "apk" else "raw-binary"

            val isWorking = progress != null && progress.stage != "done" && progress.stage != "error"

            Button(
                onClick = {
                    pendingDownloadUrl = downloadUrl
                    pendingKind = assetKind
                    isUpdateAction = false
                    showConfirmDialog = true
                },
                enabled = !isWorking,
                colors = ButtonDefaults.buttonColors(containerColor = AppSuccess),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("install_button_${app.slug}")
            ) {
                Icon(Icons.Default.Download, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isWorking) prettyStage(progress?.stage) else "Install ${release.tagName}",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (targetAsset != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = targetAsset.name,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextMuted
                    )
                    Text(
                        text = "· ${formatBytes(targetAsset.size)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextMuted
                    )
                }
            }

            if (isWorking && progress != null) {
                val progressVal = if (progress.bytesTotal > 0) {
                    (progress.bytesDownloaded.toFloat() / progress.bytesTotal.toFloat()).coerceIn(0f, 1f)
                } else 0.5f

                LinearProgressIndicator(
                    progress = { progressVal },
                    modifier = Modifier.fillMaxWidth(),
                    color = AppPrimary,
                    trackColor = AppSurfaceVariant
                )
                Text(
                    text = progress.message ?: "",
                    style = MaterialTheme.typography.labelMedium,
                    color = AppPrimary
                )
            }
        }
    }
}

private fun prettyStage(stage: String?): String {
    return when (stage) {
        "resolving" -> "Resolving..."
        "downloading" -> "Downloading..."
        "verifying" -> "Verifying..."
        "extracting" -> "Extracting..."
        "installing" -> "Installing..."
        else -> "Working..."
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val mb = bytes / (1024.0 * 1024.0)
    return String.format("%.1f MB", mb)
}
