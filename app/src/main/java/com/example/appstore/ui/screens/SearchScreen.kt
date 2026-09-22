package com.example.appstore.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.appstore.data.models.TargetPlatform
import com.example.appstore.data.models.matchesPlatform
import com.example.appstore.ui.MainViewModel
import com.example.appstore.ui.components.AppCard
import com.example.appstore.ui.components.SkeletonLoaderList
import com.example.appstore.ui.theme.*

@Composable
fun SearchScreen(
    viewModel: MainViewModel,
    onNavigateToDetail: (owner: String, repo: String) -> Unit
) {
    val query by viewModel.searchQuery.collectAsState()
    val results by viewModel.searchResults.collectAsState()
    val isSearching by viewModel.isSearching.collectAsState()
    val error by viewModel.searchError.collectAsState()
    val installedApps by viewModel.installedApps.collectAsState()
    val installProgressMap by viewModel.installProgressMap.collectAsState()
    val selectedPlatform by viewModel.selectedPlatform.collectAsState()

    val filteredResults = remember(results, selectedPlatform) {
        if (results == null) null
        else {
            results!!.filter { it.matchesPlatform(selectedPlatform) }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Search",
                    style = MaterialTheme.typography.headlineLarge,
                    color = TextPrimary
                )
                Text(
                    text = "Find any GitHub project that publishes releases across all platforms.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { viewModel.onSearchQueryChanged(it) },
                placeholder = { Text("e.g. neovim, zed, obsidian, ollama…", color = TextMuted) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = TextSecondary) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear", tint = TextSecondary)
                        }
                    }
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = AppSurface,
                    unfocusedContainerColor = AppSurface,
                    focusedBorderColor = AppPrimary,
                    unfocusedBorderColor = AppBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_input")
            )
        }

        // Platform OS Filters
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Filter by Platform OS",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_platform_selector")
                ) {
                    items(TargetPlatform.entries) { plat ->
                        val isSelected = plat == selectedPlatform
                        val count = results?.count { it.matchesPlatform(plat) }

                        FilterChip(
                            selected = isSelected,
                            onClick = { viewModel.setPlatform(plat) },
                            leadingIcon = {
                                Icon(
                                    imageVector = getSearchPlatformIcon(plat),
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
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }
            }
        }

        if (error != null) {
            item {
                Text(
                    text = "Search failed: $error",
                    color = AppDanger,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        if (isSearching) {
            item {
                SkeletonLoaderList(count = 3)
            }
        }

        if (filteredResults != null && filteredResults.isEmpty() && !isSearching) {
            item {
                Text(
                    text = if (selectedPlatform != TargetPlatform.ALL) {
                        "No releases for ${selectedPlatform.title} matched \"$query\"."
                    } else {
                        "No releases matched \"$query\"."
                    },
                    color = TextMuted,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            }
        }

        if (filteredResults != null && filteredResults.isNotEmpty()) {
            items(filteredResults) { app ->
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
                    onClick = { onNavigateToDetail(owner, repo) }
                )
            }
        }
    }
}

private fun getSearchPlatformIcon(platform: TargetPlatform): ImageVector {
    return when (platform) {
        TargetPlatform.ALL -> Icons.Default.Devices
        TargetPlatform.ANDROID -> Icons.Default.PhoneAndroid
        TargetPlatform.LINUX -> Icons.Default.Terminal
        TargetPlatform.MACOS -> Icons.Default.LaptopMac
        TargetPlatform.WINDOWS -> Icons.Default.DesktopWindows
        TargetPlatform.IOS -> Icons.Default.PhoneIphone
    }
}
