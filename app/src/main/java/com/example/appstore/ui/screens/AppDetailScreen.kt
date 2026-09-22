package com.example.appstore.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.appstore.data.models.GitHubRelease
import com.example.appstore.data.models.GitHubReleaseAsset
import com.example.appstore.data.models.InstallTarget
import com.example.appstore.data.models.ResolvedApp
import com.example.appstore.data.models.TargetPlatform
import com.example.appstore.data.models.detectPlatforms
import com.example.appstore.ui.MainViewModel
import com.example.appstore.ui.components.AddToCollectionDialog
import com.example.appstore.ui.components.InstallButton
import com.example.appstore.ui.theme.*
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDetailScreen(
    owner: String,
    repo: String,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onNavigateToTerminal: () -> Unit = {}
) {
    val context = LocalContext.current

    val app by viewModel.selectedApp.collectAsState()
    val readme by viewModel.readmeText.collectAsState()
    val versionHistory by viewModel.versionHistory.collectAsState()
    val isLoadingHistory by viewModel.isLoadingHistory.collectAsState()
    val error by viewModel.detailError.collectAsState()
    val installedApps by viewModel.installedApps.collectAsState()
    val progressMap by viewModel.installProgressMap.collectAsState()

    var selectedDetailTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(owner, repo) {
        viewModel.loadAppDetail(owner, repo)
    }

    var showAddToCollection by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(app?.name ?: "$owner/$repo", maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                },
                actions = {
                    if (app != null) {
                        IconButton(
                            onClick = { showAddToCollection = true },
                            modifier = Modifier.testTag("detail_add_to_collection_btn")
                        ) {
                            Icon(Icons.Default.BookmarkAdd, contentDescription = "Add to Collection", tint = AppPrimary)
                        }
                    }
                    IconButton(
                        onClick = {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/$owner/$repo"))
                            context.startActivity(intent)
                        },
                        modifier = Modifier.testTag("detail_open_github_btn")
                    ) {
                        Icon(Icons.Default.OpenInNew, contentDescription = "Open on GitHub", tint = TextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = AppBackground,
                    titleContentColor = TextPrimary
                )
            )
        },
        containerColor = AppBackground
    ) { innerPadding ->
        if (error != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Failed to load app: $error", color = AppDanger)
                    Button(onClick = onBack) {
                        Text("Back to Browse")
                    }
                }
            }
        } else if (app == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = AppPrimary)
            }
        } else {
            val resolvedApp = app!!
            val installed = installedApps.find { it.slug == resolvedApp.slug }
            val progress = progressMap[resolvedApp.slug]
            val release = resolvedApp.latestRelease

            var selectedAssetPlatform by remember { mutableStateOf(TargetPlatform.ALL) }
            var assetsExpanded by remember { mutableStateOf(true) }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Header section
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AsyncImage(
                            model = resolvedApp.icon,
                            contentDescription = resolvedApp.name,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(AppSurfaceVariant)
                        )

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = resolvedApp.name,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = TextPrimary
                                )
                                if (resolvedApp.verified) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Verified",
                                        tint = AppSuccess,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            TextButton(
                                onClick = {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(resolvedApp.github.htmlUrl))
                                    context.startActivity(intent)
                                },
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text("${resolvedApp.repo} ↗", color = AppPrimary, fontSize = 14.sp)
                            }

                            if (resolvedApp.tagline.isNotBlank()) {
                                Text(
                                    text = resolvedApp.tagline,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }

                            Spacer(Modifier.height(8.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Star, contentDescription = "Stars", tint = GoldStar, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(2.dp))
                                    Text(
                                        text = resolvedApp.stars.toString(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary
                                    )
                                }

                                if (resolvedApp.license != null) {
                                    Text(text = resolvedApp.license, style = MaterialTheme.typography.labelMedium, color = TextMuted)
                                }

                                if (release != null) {
                                    Text(text = "Latest: ${release.tagName}", style = MaterialTheme.typography.labelMedium, color = AppPrimary)
                                }
                            }
                        }
                    }
                }

                // Supported Platforms Pills
                item {
                    val supportedPlats = remember(resolvedApp) { resolvedApp.detectPlatforms() }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Supported Operating Systems",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            supportedPlats.forEach { plat ->
                                val (bgColor, textColor, label) = when (plat) {
                                    TargetPlatform.ANDROID -> Triple(Color(0xFF3DDC84).copy(alpha = 0.15f), Color(0xFF2E7D32), "Android")
                                    TargetPlatform.LINUX -> Triple(Color(0xFFFF9800).copy(alpha = 0.15f), Color(0xFFE65100), "Linux / Kali")
                                    TargetPlatform.MACOS -> Triple(Color(0xFF9C27B0).copy(alpha = 0.15f), Color(0xFF7B1FA2), "macOS (Apple)")
                                    TargetPlatform.WINDOWS -> Triple(Color(0xFF00A4EF).copy(alpha = 0.15f), Color(0xFF0288D1), "Windows")
                                    TargetPlatform.IOS -> Triple(Color(0xFFE91E63).copy(alpha = 0.15f), Color(0xFFC2185B), "iOS (Apple)")
                                    TargetPlatform.ALL -> Triple(AppSurfaceVariant, TextSecondary, "All OS")
                                }

                                Surface(
                                    color = bgColor,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = getDetailPlatformIcon(plat),
                                            contentDescription = null,
                                            tint = textColor,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = label,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = textColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Install Button
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        InstallButton(
                            app = resolvedApp,
                            installed = installed,
                            progress = progress,
                            onInstall = { downloadUrl, kind, target ->
                                viewModel.installApp(resolvedApp, downloadUrl, kind, target)
                            },
                            onUninstall = {
                                viewModel.uninstallApp(resolvedApp.slug)
                            }
                        )

                        if (installed != null) {
                            val isPhoneTarget = installed.installTarget.equals("PHONE", ignoreCase = true)
                            OutlinedButton(
                                onClick = {
                                    viewModel.sandboxEngine.setExecutionMode(
                                        if (isPhoneTarget) InstallTarget.PHONE
                                        else InstallTarget.SANDBOX
                                    )
                                    viewModel.sandboxEngine.execute("${resolvedApp.slug} --help", installedApps)
                                    onNavigateToTerminal()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("detail_run_terminal_btn"),
                                shape = RoundedCornerShape(8.dp),
                                border = ButtonDefaults.outlinedButtonBorder().copy(
                                    brush = androidx.compose.ui.graphics.SolidColor(if (isPhoneTarget) AppWarning else AppPrimary)
                                ),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = if (isPhoneTarget) AppWarning else AppPrimary)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Terminal,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(if (isPhoneTarget) "Run in Phone Terminal" else "Run in Terminal Sandbox")
                            }
                        }
                    }
                }

                // Navigation Tabs: [Overview & README] and [Version History]
                item {
                    TabRow(
                        selectedTabIndex = selectedDetailTab,
                        containerColor = AppSurface,
                        contentColor = AppPrimary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, AppBorder, RoundedCornerShape(10.dp))
                    ) {
                        Tab(
                            selected = selectedDetailTab == 0,
                            onClick = { selectedDetailTab = 0 },
                            text = { Text("Overview & README", fontWeight = FontWeight.SemiBold) },
                            icon = { Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            selectedContentColor = AppPrimary,
                            unselectedContentColor = TextSecondary,
                            modifier = Modifier.testTag("tab_overview_readme")
                        )
                        Tab(
                            selected = selectedDetailTab == 1,
                            onClick = { selectedDetailTab = 1 },
                            text = {
                                val count = versionHistory.size
                                Text(
                                    if (count > 0) "Version History ($count)" else "Version History",
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            icon = { Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            selectedContentColor = AppPrimary,
                            unselectedContentColor = TextSecondary,
                            modifier = Modifier.testTag("tab_version_history")
                        )
                    }
                }

                if (selectedDetailTab == 0) {
                    // TAB 0: Current Release Artifacts & README Content
                    if (release != null) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = AppSurface),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, AppBorder, RoundedCornerShape(12.dp))
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column {
                                            Text(
                                                text = "Release: ${release.tagName}",
                                                style = MaterialTheme.typography.titleLarge,
                                                color = TextPrimary
                                            )
                                            val publishedDate = remember(release.publishedAt) {
                                                try { release.publishedAt.take(10) } catch (e: Exception) { "" }
                                            }
                                            if (publishedDate.isNotEmpty()) {
                                                Text("Published $publishedDate", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                            }
                                        }

                                        TextButton(onClick = {
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(release.htmlUrl))
                                            context.startActivity(intent)
                                        }) {
                                            Text("GitHub ↗", color = AppPrimary)
                                        }
                                    }

                                    Spacer(Modifier.height(12.dp))

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Multi-Platform Artifacts (${release.assets.size})",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TextPrimary
                                        )
                                        IconButton(onClick = { assetsExpanded = !assetsExpanded }) {
                                            Icon(
                                                imageVector = if (assetsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                contentDescription = "Toggle Assets",
                                                tint = TextSecondary
                                            )
                                        }
                                    }

                                    if (assetsExpanded) {
                                        Spacer(Modifier.height(6.dp))

                                        // OS Filter chips for artifacts
                                        LazyRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            items(TargetPlatform.entries) { plat ->
                                                val assetCount = if (plat == TargetPlatform.ALL) {
                                                    release.assets.size
                                                } else {
                                                    release.assets.count { TargetPlatform.detectPlatformForAsset(it.name) == plat }
                                                }

                                                if (plat == TargetPlatform.ALL || assetCount > 0) {
                                                    val isSelected = plat == selectedAssetPlatform
                                                    FilterChip(
                                                        selected = isSelected,
                                                        onClick = { selectedAssetPlatform = plat },
                                                        label = {
                                                            Text("${plat.shortName} ($assetCount)", fontSize = 11.sp)
                                                        },
                                                        leadingIcon = {
                                                            Icon(
                                                                imageVector = getDetailPlatformIcon(plat),
                                                                contentDescription = null,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                        },
                                                        colors = FilterChipDefaults.filterChipColors(
                                                            selectedContainerColor = AppPrimary,
                                                            selectedLabelColor = TextPrimary,
                                                            containerColor = AppSurfaceVariant,
                                                            labelColor = TextSecondary
                                                        ),
                                                        shape = RoundedCornerShape(8.dp)
                                                    )
                                                }
                                            }
                                        }

                                        Spacer(Modifier.height(10.dp))

                                        val filteredAssets = remember(release.assets, selectedAssetPlatform) {
                                            if (selectedAssetPlatform == TargetPlatform.ALL) release.assets
                                            else release.assets.filter { TargetPlatform.detectPlatformForAsset(it.name) == selectedAssetPlatform }
                                        }

                                        if (filteredAssets.isEmpty()) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(16.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    "No artifacts found for ${selectedAssetPlatform.title}.",
                                                    color = TextMuted,
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                            }
                                        } else {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                filteredAssets.forEach { asset ->
                                                    ReleaseAssetCard(
                                                        asset = asset,
                                                        app = resolvedApp,
                                                        onInstall = {
                                                            viewModel.installApp(
                                                                resolvedApp,
                                                                asset.browserDownloadUrl,
                                                                if (asset.name.endsWith(".apk", ignoreCase = true)) "apk" else "raw-binary",
                                                                InstallTarget.SANDBOX
                                                            )
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // README
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "README",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = TextPrimary
                                )

                                if (!readme.isNullOrBlank()) {
                                    IconButton(
                                        onClick = {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            val clip = ClipData.newPlainText("README", readme)
                                            clipboard.setPrimaryClip(clip)
                                            Toast.makeText(context, "Copied README to clipboard", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy README", tint = TextSecondary, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }

                            Card(
                                colors = CardDefaults.cardColors(containerColor = AppSurface),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, AppBorder, RoundedCornerShape(12.dp))
                            ) {
                                Box(modifier = Modifier.padding(16.dp)) {
                                    if (readme.isNullOrBlank()) {
                                        Text("No README available.", color = TextMuted)
                                    } else {
                                        Text(
                                            text = cleanMarkdown(readme!!),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextPrimary,
                                            lineHeight = 22.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // TAB 1: Version History
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Version History",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Past releases, changelogs & download artifacts",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }

                            TextButton(onClick = {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/$owner/$repo/releases"))
                                context.startActivity(intent)
                            }) {
                                Text("Releases ↗", color = AppPrimary)
                            }
                        }
                    }

                    if (isLoadingHistory) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = AppSurface),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, AppBorder, RoundedCornerShape(12.dp))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CircularProgressIndicator(color = AppPrimary, modifier = Modifier.size(28.dp), strokeWidth = 2.dp)
                                        Text("Loading version history from GitHub...", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                }
                            }
                        }
                    } else if (versionHistory.isEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = AppSurface),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, AppBorder, RoundedCornerShape(12.dp))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("No release history recorded for this repository.", color = TextMuted)
                                }
                            }
                        }
                    } else {
                        items(versionHistory) { rel ->
                            val isLatest = rel.tagName == release?.tagName
                            VersionHistoryItemCard(
                                release = rel,
                                app = resolvedApp,
                                isLatest = isLatest,
                                onInstallAsset = { asset ->
                                    viewModel.installApp(
                                        resolvedApp,
                                        asset.browserDownloadUrl,
                                        if (asset.name.endsWith(".apk", ignoreCase = true)) "apk" else "raw-binary",
                                        InstallTarget.SANDBOX
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddToCollection && app != null) {
        AddToCollectionDialog(
            app = app!!,
            viewModel = viewModel,
            onDismiss = { showAddToCollection = false }
        )
    }
}

@Composable
private fun ReleaseAssetCard(
    asset: GitHubReleaseAsset,
    app: ResolvedApp,
    onInstall: () -> Unit
) {
    val context = LocalContext.current
    val detectedPlatform = remember(asset.name) { TargetPlatform.detectPlatformForAsset(asset.name) }
    val detectedArch = remember(asset.name) { TargetPlatform.detectArchForAsset(asset.name) }

    val (platformBadgeColor, platformTextColor, platformName) = when (detectedPlatform) {
        TargetPlatform.ANDROID -> Triple(Color(0xFF3DDC84).copy(alpha = 0.15f), Color(0xFF2E7D32), "Android")
        TargetPlatform.LINUX -> Triple(Color(0xFFFF9800).copy(alpha = 0.15f), Color(0xFFE65100), "Linux/Kali")
        TargetPlatform.MACOS -> Triple(Color(0xFF9C27B0).copy(alpha = 0.15f), Color(0xFF7B1FA2), "macOS")
        TargetPlatform.WINDOWS -> Triple(Color(0xFF00A4EF).copy(alpha = 0.15f), Color(0xFF0288D1), "Windows")
        TargetPlatform.IOS -> Triple(Color(0xFFE91E63).copy(alpha = 0.15f), Color(0xFFC2185B), "iOS")
        TargetPlatform.ALL -> Triple(AppSurfaceVariant, TextSecondary, "Binary/Package")
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = AppSurfaceVariant),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Platform & Architecture badges
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = platformBadgeColor,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = platformName,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = platformTextColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    if (detectedArch != "Generic") {
                        Surface(
                            color = AppPrimary.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = detectedArch,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                val mb = String.format(Locale.US, "%.1f MB", asset.size / (1024.0 * 1024.0))
                Text(text = mb, style = MaterialTheme.typography.labelSmall, color = TextMuted)
            }

            Spacer(Modifier.height(6.dp))

            Text(
                text = asset.name,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                maxLines = 2
            )

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Copy Link Button
                IconButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = ClipData.newPlainText("Download URL", asset.browserDownloadUrl)
                        clipboard.setPrimaryClip(clip)
                        Toast.makeText(context, "Copied direct download link to clipboard", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy Download Link",
                        tint = TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Spacer(Modifier.width(8.dp))

                // Direct Download / Open Button
                FilledTonalButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(asset.browserDownloadUrl))
                        context.startActivity(intent)
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = AppPrimary.copy(alpha = 0.2f),
                        contentColor = AppPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = when (detectedPlatform) {
                            TargetPlatform.ANDROID -> "Get APK"
                            TargetPlatform.MACOS -> "Get macOS Build"
                            TargetPlatform.WINDOWS -> "Get Windows Build"
                            TargetPlatform.IOS -> "Get iOS IPA"
                            TargetPlatform.LINUX -> "Get Linux Build"
                            TargetPlatform.ALL -> "Download"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun VersionHistoryItemCard(
    release: GitHubRelease,
    app: ResolvedApp,
    isLatest: Boolean,
    onInstallAsset: (GitHubReleaseAsset) -> Unit
) {
    val context = LocalContext.current
    var isExpanded by remember { mutableStateOf(isLatest) }
    var showAssets by remember { mutableStateOf(false) }

    val publishedDate = remember(release.publishedAt) {
        try { release.publishedAt.take(10) } catch (e: Exception) { "" }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = AppSurface),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (isLatest) AppPrimary.copy(alpha = 0.5f) else AppBorder,
                RoundedCornerShape(12.dp)
            )
            .testTag("version_history_item_${release.tagName}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Version Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = if (isLatest) AppPrimary.copy(alpha = 0.15f) else AppSurfaceVariant,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = release.tagName,
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = if (isLatest) AppPrimary else TextPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    if (isLatest) {
                        Surface(
                            color = AppSuccess.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "LATEST",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppSuccess,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    if (release.prerelease) {
                        Surface(
                            color = AppWarning.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "PRE-RELEASE",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppWarning,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = {
                        val url = if (release.htmlUrl.isNotBlank()) release.htmlUrl else "https://github.com/${app.repo}/releases/tag/${release.tagName}"
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                        context.startActivity(intent)
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.OpenInNew,
                        contentDescription = "View on GitHub",
                        tint = TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Release Title & Date
            if (!release.name.isNullOrBlank() && release.name != release.tagName) {
                Text(
                    text = release.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
            }

            if (publishedDate.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Default.DateRange, contentDescription = null, tint = TextMuted, modifier = Modifier.size(14.dp))
                    Text(
                        text = "Released $publishedDate",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
            }

            // Release Notes / Changelog (Collapsible)
            if (!release.body.isNullOrBlank()) {
                HorizontalDivider(color = AppBorder)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { isExpanded = !isExpanded }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Release Notes / Changelog",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = TextSecondary
                    )
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = "Toggle Changelog",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                if (isExpanded) {
                    Surface(
                        color = AppSurfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = cleanMarkdown(release.body),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            lineHeight = 18.sp,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            // Artifacts / Downloads for this version
            if (release.assets.isNotEmpty()) {
                HorizontalDivider(color = AppBorder)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { showAssets = !showAssets }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Archive, contentDescription = null, tint = AppPrimary, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Downloadable Artifacts (${release.assets.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary
                        )
                    }
                    Icon(
                        imageVector = if (showAssets) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = "Toggle Assets",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                if (showAssets) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        release.assets.forEach { asset ->
                            ReleaseAssetCard(
                                asset = asset,
                                app = app,
                                onInstall = { onInstallAsset(asset) }
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun getDetailPlatformIcon(platform: TargetPlatform): ImageVector {
    return when (platform) {
        TargetPlatform.ALL -> Icons.Default.Devices
        TargetPlatform.ANDROID -> Icons.Default.PhoneAndroid
        TargetPlatform.LINUX -> Icons.Default.Terminal
        TargetPlatform.MACOS -> Icons.Default.LaptopMac
        TargetPlatform.WINDOWS -> Icons.Default.DesktopWindows
        TargetPlatform.IOS -> Icons.Default.PhoneIphone
    }
}

private fun cleanMarkdown(markdown: String): String {
    // Basic Markdown cleanups for Android text view display
    return markdown
        .replace(Regex("#+\\s*"), "")
        .replace(Regex("\\[(.*?)\\]\\((.*?)\\)"), "$1 ($2)")
        .replace(Regex("`{3}.*?\\n"), "")
        .replace(Regex("`"), "")
        .replace(Regex("<.*?>"), "")
        .trim()
}
