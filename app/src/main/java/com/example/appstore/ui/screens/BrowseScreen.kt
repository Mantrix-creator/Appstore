package com.example.appstore.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.appstore.data.models.FetchMethod
import com.example.appstore.data.models.ResolvedApp
import com.example.appstore.data.models.TargetPlatform
import com.example.appstore.data.models.matchesPlatform
import com.example.appstore.ui.MainViewModel
import com.example.appstore.ui.components.AddToCollectionDialog
import com.example.appstore.ui.components.AppCard
import com.example.appstore.ui.components.SkeletonLoaderList
import com.example.appstore.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowseScreen(
    viewModel: MainViewModel,
    onNavigateToDetail: (owner: String, repo: String) -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val apps by viewModel.browseApps.collectAsState()
    val error by viewModel.browseError.collectAsState()
    val category by viewModel.selectedCategory.collectAsState()
    val selectedPlatform by viewModel.selectedPlatform.collectAsState()
    val installedApps by viewModel.installedApps.collectAsState()
    val installProgressMap by viewModel.installProgressMap.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val currentFetchMethod by viewModel.fetchMethod.collectAsState()

    var showFetchMethodDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var collectionAppTarget by remember { mutableStateOf<ResolvedApp?>(null) }

    val defaultCategories = listOf("all", "tools", "games", "productivity", "developer-tools")

    val categories = remember(apps) {
        val extraCategories = mutableSetOf<String>()
        apps?.forEach { app ->
            val cat = app.category.lowercase()
            if (!defaultCategories.contains(cat)) {
                extraCategories.add(cat)
            }
        }
        defaultCategories + extraCategories.sorted()
    }

    val filtered = remember(apps, category, selectedPlatform, searchQuery) {
        if (apps == null) emptyList()
        else {
            val list = apps!!.filter { app ->
                val matchesCat = matchesCategory(app, category)
                val matchesPlat = app.matchesPlatform(selectedPlatform)
                val matchesName = if (searchQuery.isBlank()) {
                    true
                } else {
                    val q = searchQuery.trim()
                    app.name.contains(q, ignoreCase = true) ||
                    app.slug.contains(q, ignoreCase = true) ||
                    app.tagline.contains(q, ignoreCase = true) ||
                    app.tags.any { it.contains(q, ignoreCase = true) }
                }
                matchesCat && matchesPlat && matchesName
            }
            list.sortedWith(compareByDescending<ResolvedApp> { it.featured }.thenByDescending { it.stars })
        }
    }

    val featured = remember(apps) {
        apps?.filter { it.featured } ?: emptyList()
    }

    val refreshRotation by rememberInfiniteTransition(label = "spin").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotate"
    )

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = { viewModel.refresh() },
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .testTag("browse_pull_to_refresh")
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Browse",
                            style = MaterialTheme.typography.headlineLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "Curated open-source apps — installed directly from GitHub Releases.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    // Manual Sync / Refresh Button
                    IconButton(
                        onClick = { viewModel.refresh() },
                        enabled = !isRefreshing,
                        modifier = Modifier
                            .testTag("manual_refresh_btn")
                            .background(AppSurface, RoundedCornerShape(12.dp))
                            .border(1.dp, AppBorder, RoundedCornerShape(12.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh catalog",
                            tint = if (isRefreshing) AppPrimary else TextPrimary,
                            modifier = if (isRefreshing) Modifier.rotate(refreshRotation) else Modifier
                        )
                    }
                }
            }

            // Fetch Source & Method Banner Pill
            item {
                Surface(
                    color = AppSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(AppBorder)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showFetchMethodDialog = true }
                        .testTag("fetch_method_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = when (currentFetchMethod) {
                                    FetchMethod.HYBRID -> Icons.Default.Bolt
                                    FetchMethod.CRAWLER -> Icons.Default.RssFeed
                                    FetchMethod.REST_API -> Icons.Default.CloudDownload
                                    FetchMethod.OFFLINE -> Icons.Default.FolderZip
                                },
                                contentDescription = null,
                                tint = AppPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Sync Method:",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                    Text(
                                        text = currentFetchMethod.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = if (isRefreshing) "Refreshing from server..." else "Pull down to update • Tap to change engine",
                                    fontSize = 11.sp,
                                    color = if (isRefreshing) AppPrimary else TextMuted
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.Default.SwapVert,
                            contentDescription = "Change sync method",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Real-Time Searchable TextField
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("app_search_text_field"),
                    placeholder = {
                        Text(
                            text = "Search apps by name, tag, or slug...",
                            color = TextMuted,
                            fontSize = 14.sp
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = if (searchQuery.isNotEmpty()) AppPrimary else TextSecondary
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.testTag("clear_search_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear search",
                                    tint = TextSecondary
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = AppSurface,
                        unfocusedContainerColor = AppSurface,
                        focusedBorderColor = AppPrimary,
                        unfocusedBorderColor = AppBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = AppPrimary
                    )
                )
            }

            // Horizontal Multi-Platform OS Filter Selector
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Platform OS",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (selectedPlatform != TargetPlatform.ALL) {
                            TextButton(
                                onClick = { viewModel.setPlatform(TargetPlatform.ALL) },
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text("Reset OS", fontSize = 12.sp, color = AppPrimary)
                            }
                        }
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("platform_chip_selector")
                    ) {
                        items(TargetPlatform.entries) { plat ->
                            val isSelected = plat == selectedPlatform
                            val count = apps?.count { it.matchesPlatform(plat) }

                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.setPlatform(plat) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = getPlatformIcon(plat),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = if (isSelected) TextPrimary else TextSecondary
                                    )
                                },
                                label = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = plat.shortName,
                                            fontSize = 13.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                        if (count != null && count > 0 && plat != TargetPlatform.ALL) {
                                            Surface(
                                                color = if (isSelected) AppPrimary.copy(alpha = 0.25f) else AppSurfaceVariant,
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = count.toString(),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (isSelected) TextPrimary else TextMuted,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AppPrimary,
                                    selectedLabelColor = TextPrimary,
                                    containerColor = AppSurface,
                                    labelColor = TextSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    borderColor = AppBorder,
                                    selectedBorderColor = AppPrimary,
                                    enabled = true,
                                    selected = isSelected
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("platform_chip_${plat.id}")
                            )
                        }
                    }
                }
            }

            // Horizontal Category Chip Selector
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Categories",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("category_chip_selector")
                    ) {
                        items(categories) { cat ->
                            val isSelected = cat.equals(category, ignoreCase = true)
                            val count = apps?.count { matchesCategory(it, cat) }

                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.setCategory(cat) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = getCategoryIcon(cat),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = if (isSelected) TextPrimary else TextSecondary
                                    )
                                },
                                label = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = prettyCategory(cat),
                                            fontSize = 13.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                        if (count != null && count > 0) {
                                            Surface(
                                                color = if (isSelected) AppPrimary.copy(alpha = 0.25f) else AppSurfaceVariant,
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = count.toString(),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (isSelected) TextPrimary else TextMuted,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AppPrimary,
                                    selectedLabelColor = TextPrimary,
                                    containerColor = AppSurface,
                                    labelColor = TextSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    borderColor = AppBorder,
                                    selectedBorderColor = AppPrimary,
                                    enabled = true,
                                    selected = isSelected
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("category_chip_$cat")
                            )
                        }
                    }
                }
            }

            if (error != null) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = AppDanger.copy(alpha = 0.15f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, AppDanger.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = AppDanger)
                                Text(
                                    text = "Failed to load registry: $error",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = TextPrimary
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Try switching to 'Git Feed Crawler' mode (uses no API quota) or add a Personal Access Token in Settings.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { viewModel.setFetchMethod(FetchMethod.CRAWLER) }) {
                                    Text("Switch to Git Crawler →", color = AppPrimary)
                                }
                                TextButton(onClick = onNavigateToSettings) {
                                    Text("Settings →", color = AppPrimary)
                                }
                            }
                        }
                    }
                }
            }

            if (apps == null && error == null) {
                item {
                    SkeletonLoaderList(count = 5)
                }
            }

            if (featured.isNotEmpty() && category == "all" && searchQuery.isBlank()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Featured",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                        featured.take(4).forEach { app ->
                            val (owner, repo) = remember(app.repo) {
                                val parts = app.repo.split("/")
                                Pair(parts.getOrElse(0) { "" }, parts.getOrElse(1) { "" })
                            }
                            val installed = installedApps.find { it.slug == app.slug }
                            val progress = installProgressMap[app.slug]
                            AppCard(
                                app = app,
                                installed = installed,
                                progress = progress,
                                onClick = { onNavigateToDetail(owner, repo) },
                                onAddToCollection = { collectionAppTarget = app }
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                }
            }

            if (apps != null) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val headerTitle = when {
                            searchQuery.isNotBlank() -> "Search Results (${filtered.size})"
                            selectedPlatform != TargetPlatform.ALL && category != "all" -> "${selectedPlatform.title} • ${prettyCategory(category)} (${filtered.size})"
                            selectedPlatform != TargetPlatform.ALL -> "${selectedPlatform.title} Apps (${filtered.size})"
                            category == "all" -> "All apps (${filtered.size})"
                            else -> "${prettyCategory(category)} (${filtered.size})"
                        }
                        Text(
                            text = headerTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                    }
                }

                items(filtered) { app ->
                    val (owner, repo) = remember(app.repo) {
                        val parts = app.repo.split("/")
                        Pair(parts.getOrElse(0) { "" }, parts.getOrElse(1) { "" })
                    }
                    val installed = installedApps.find { it.slug == app.slug }
                    val progress = installProgressMap[app.slug]
                    AppCard(
                        app = app,
                        installed = installed,
                        progress = progress,
                        onClick = { onNavigateToDetail(owner, repo) },
                        onAddToCollection = { collectionAppTarget = app }
                    )
                }

                if (filtered.isEmpty()) {
                    item {
                        if (searchQuery.isNotBlank()) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = AppSurface),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, AppBorder, RoundedCornerShape(12.dp))
                                    .padding(vertical = 8.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SearchOff,
                                        contentDescription = null,
                                        tint = TextMuted,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Text(
                                        text = "No apps found matching \"$searchQuery\"",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Try checking the spelling or searching across all categories.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Button(
                                        onClick = {
                                            searchQuery = ""
                                            viewModel.setCategory("all")
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = AppPrimary),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.testTag("reset_search_filter_btn")
                                    ) {
                                        Text("Clear Filters", color = TextPrimary)
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = "No apps in this category yet.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextMuted,
                                modifier = Modifier.padding(vertical = 32.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showFetchMethodDialog) {
        AlertDialog(
            onDismissRequest = { showFetchMethodDialog = false },
            title = {
                Text(
                    text = "Select Fetch / Sync Method",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Choose how AppStore queries repository and release data:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )

                    FetchMethod.entries.forEach { method ->
                        val isSelected = method == currentFetchMethod
                        Surface(
                            color = if (isSelected) AppPrimary.copy(alpha = 0.15f) else AppSurfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            border = if (isSelected) CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(AppPrimary)) else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.setFetchMethod(method)
                                    showFetchMethodDialog = false
                                }
                                .testTag("fetch_option_${method.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = {
                                        viewModel.setFetchMethod(method)
                                        showFetchMethodDialog = false
                                    },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = AppPrimary,
                                        unselectedColor = TextSecondary
                                    )
                                )
                                Column {
                                    Text(
                                        text = method.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = method.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFetchMethodDialog = false }) {
                    Text("Close", color = AppPrimary)
                }
            },
            containerColor = AppSurface,
            shape = RoundedCornerShape(16.dp)
        )
    }

    if (collectionAppTarget != null) {
        AddToCollectionDialog(
            app = collectionAppTarget!!,
            viewModel = viewModel,
            onDismiss = { collectionAppTarget = null }
        )
    }
}

private fun matchesCategory(app: ResolvedApp, category: String): Boolean {
    if (category.equals("all", ignoreCase = true)) return true
    val catLower = category.lowercase().trim()
    val appCatLower = app.category.lowercase().trim()

    return when (catLower) {
        "tools" -> {
            appCatLower == "tools" ||
            appCatLower == "developer-tools" ||
            app.tags.any { it.equals("tools", ignoreCase = true) || it.equals("cli", ignoreCase = true) }
        }
        "games" -> {
            appCatLower == "games" ||
            appCatLower == "game" ||
            app.tags.any { it.contains("game", ignoreCase = true) }
        }
        "productivity" -> {
            appCatLower == "productivity" ||
            app.tags.any { it.contains("productivity", ignoreCase = true) || it.contains("notes", ignoreCase = true) }
        }
        "developer-tools" -> {
            appCatLower == "developer-tools" ||
            app.tags.any { it.contains("git", ignoreCase = true) || it.contains("cli", ignoreCase = true) || it.contains("tui", ignoreCase = true) }
        }
        else -> {
            appCatLower == catLower || app.tags.any { it.equals(catLower, ignoreCase = true) }
        }
    }
}

private fun getCategoryIcon(cat: String): ImageVector {
    return when (cat.lowercase().trim()) {
        "all" -> Icons.Default.Apps
        "tools" -> Icons.Default.Build
        "games" -> Icons.Default.SportsEsports
        "productivity" -> Icons.Default.Assignment
        "developer-tools" -> Icons.Default.Code
        else -> Icons.Default.Category
    }
}

private fun prettyCategory(slug: String): String {
    return when (slug.lowercase().trim()) {
        "all" -> "All"
        "tools" -> "Tools"
        "games" -> "Games"
        "productivity" -> "Productivity"
        "developer-tools" -> "Dev Tools"
        else -> slug
            .split("-")
            .joinToString(" ") { it.replaceFirstChar { char -> char.uppercase() } }
    }
}

private fun getPlatformIcon(platform: TargetPlatform): ImageVector {
    return when (platform) {
        TargetPlatform.ALL -> Icons.Default.Devices
        TargetPlatform.ANDROID -> Icons.Default.PhoneAndroid
        TargetPlatform.LINUX -> Icons.Default.Terminal
        TargetPlatform.MACOS -> Icons.Default.LaptopMac
        TargetPlatform.WINDOWS -> Icons.Default.DesktopWindows
        TargetPlatform.IOS -> Icons.Default.PhoneIphone
    }
}


