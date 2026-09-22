package com.example.appstore.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.appstore.data.db.InstalledAppEntity
import com.example.appstore.data.models.InstallProgress
import com.example.appstore.data.models.ResolvedApp
import com.example.appstore.data.models.TargetPlatform
import com.example.appstore.data.models.detectPlatforms
import com.example.appstore.ui.theme.*

@Composable
fun AppCard(
    app: ResolvedApp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    installed: InstalledAppEntity? = null,
    progress: InstallProgress? = null,
    onAddToCollection: (() -> Unit)? = null
) {
    val isPending = progress != null && progress.stage != "done" && progress.stage != "error"
    val isOutdated = installed != null && app.latestRelease != null && installed.version != app.latestRelease.tagName

    Card(
        colors = CardDefaults.cardColors(containerColor = AppSurface),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = if (isPending || isOutdated) 1.5.dp else 1.dp,
                color = when {
                    isPending -> AppPrimary
                    isOutdated -> AppPrimary.copy(alpha = 0.6f)
                    installed != null -> AppSuccess.copy(alpha = 0.4f)
                    else -> AppBorder
                },
                shape = RoundedCornerShape(12.dp)
            )
            .clickable { onClick() }
            .testTag("app_card_${app.slug}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AsyncImage(
                    model = app.icon,
                    contentDescription = app.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(AppSurfaceVariant)
                )

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = app.name,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (app.verified) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Verified",
                                tint = AppSuccess,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Text(
                        text = app.repo,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                AppStatusBadge(
                    installed = installed,
                    latestVersion = app.latestRelease?.tagName,
                    progress = progress
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = if (app.tagline.isNotBlank()) app.tagline else "No description provided.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.heightIn(min = 36.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Multi-Platform Supported OS Badges
            val platforms = remember(app) { app.detectPlatforms() }
            if (platforms.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    platforms.take(4).forEach { plat ->
                        val (bgColor, textColor, label) = when (plat) {
                            TargetPlatform.ANDROID -> Triple(Color(0xFF3DDC84).copy(alpha = 0.15f), Color(0xFF2E7D32), "Android")
                            TargetPlatform.LINUX -> Triple(Color(0xFFFF9800).copy(alpha = 0.15f), Color(0xFFE65100), "Linux/Kali")
                            TargetPlatform.MACOS -> Triple(Color(0xFF9C27B0).copy(alpha = 0.15f), Color(0xFF7B1FA2), "macOS")
                            TargetPlatform.WINDOWS -> Triple(Color(0xFF00A4EF).copy(alpha = 0.15f), Color(0xFF0288D1), "Windows")
                            TargetPlatform.IOS -> Triple(Color(0xFFE91E63).copy(alpha = 0.15f), Color(0xFFC2185B), "iOS")
                            TargetPlatform.ALL -> Triple(AppSurfaceVariant, TextSecondary, "All OS")
                        }

                        Surface(
                            color = bgColor,
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = label,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = textColor,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }

                    if (platforms.size > 4) {
                        Surface(
                            color = AppSurfaceVariant,
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "+${platforms.size - 4}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextMuted,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Stars",
                        tint = GoldStar,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = formatCount(app.stars),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary
                    )
                }

                if (!app.license.isNullOrBlank()) {
                    Surface(
                        color = AppSurfaceVariant,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = app.license,
                            style = MaterialTheme.typography.labelMedium,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                if (app.latestRelease != null) {
                    Surface(
                        color = AppPrimary.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = app.latestRelease.tagName,
                            style = MaterialTheme.typography.labelMedium,
                            color = AppPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                if (onAddToCollection != null) {
                    IconButton(
                        onClick = onAddToCollection,
                        modifier = Modifier.size(24.dp).testTag("card_add_to_collection_${app.slug}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.BookmarkAdd,
                            contentDescription = "Add to collection",
                            tint = TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            if (isPending && progress != null) {
                Spacer(modifier = Modifier.height(10.dp))
                val progressVal = if (progress.bytesTotal > 0) {
                    (progress.bytesDownloaded.toFloat() / progress.bytesTotal.toFloat()).coerceIn(0f, 1f)
                } else 0.5f

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LinearProgressIndicator(
                        progress = { progressVal },
                        modifier = Modifier.fillMaxWidth().height(4.dp),
                        color = AppPrimary,
                        trackColor = AppSurfaceVariant
                    )
                    Text(
                        text = progress.message ?: "Installing...",
                        style = MaterialTheme.typography.labelMedium,
                        color = AppPrimary,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun AppStatusBadge(
    installed: InstalledAppEntity?,
    latestVersion: String?,
    progress: InstallProgress?
) {
    val isPending = progress != null && progress.stage != "done" && progress.stage != "error"
    val isOutdated = installed != null && latestVersion != null && installed.version != latestVersion

    when {
        isPending -> {
            Surface(
                color = AppPrimary.copy(alpha = 0.2f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(12.dp),
                        strokeWidth = 1.5.dp,
                        color = AppPrimary
                    )
                    Text(
                        text = "Pending",
                        style = MaterialTheme.typography.labelMedium,
                        color = AppPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }
        }
        isOutdated -> {
            Surface(
                color = AppPrimary.copy(alpha = 0.18f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SystemUpdate,
                        contentDescription = "Update available",
                        tint = AppPrimary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Update",
                        style = MaterialTheme.typography.labelMedium,
                        color = AppPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }
        }
        installed != null -> {
            Surface(
                color = AppSuccess.copy(alpha = 0.15f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Installed",
                        tint = AppSuccess,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Installed",
                        style = MaterialTheme.typography.labelMedium,
                        color = AppSuccess,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

private fun formatCount(n: Int): String {
    return if (n >= 1000) {
        val k = n / 1000.0
        if (n >= 10000) String.format("%.0fk", k) else String.format("%.1fk", k)
    } else {
        n.toString()
    }
}
