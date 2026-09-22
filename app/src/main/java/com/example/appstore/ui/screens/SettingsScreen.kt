package com.example.appstore.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.appstore.data.models.FetchMethod
import com.example.appstore.ui.MainViewModel
import com.example.appstore.ui.components.BatteryUsageMonitorCard
import com.example.appstore.ui.components.CollectionsView
import com.example.appstore.ui.components.InstallHistoryView
import com.example.appstore.ui.components.OAuthLoginDialog
import com.example.appstore.ui.components.PermissionsManagerCard
import com.example.appstore.ui.theme.*
import coil.compose.AsyncImage
import java.text.SimpleDateFormat
import java.util.*

enum class SettingsTab(val id: String, val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    ACCOUNT("account", "Account", Icons.Default.AccountCircle),
    COLLECTIONS("collections", "Collections", Icons.Default.Bookmarks),
    GENERAL("general", "General", Icons.Default.Tune),
    HISTORY("history", "Install History", Icons.Default.History),
    BATTERY("battery", "Battery", Icons.Default.BatteryChargingFull),
    PERMISSIONS("permissions", "Permissions", Icons.Default.Security)
}

@Composable
fun SettingsScreen(viewModel: MainViewModel) {
    val token by viewModel.githubToken.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val isAccountLinked by viewModel.isAccountLinked.collectAsState()
    val rateLimit by viewModel.rateLimit.collectAsState()
    val fetchMethod by viewModel.fetchMethod.collectAsState()
    val terminalTheme by viewModel.terminalTheme.collectAsState()
    val installHistory by viewModel.installHistory.collectAsState()
    val collections by viewModel.collections.collectAsState()
    val isSyncingStars by viewModel.isSyncingStars.collectAsState()
    val syncMessage by viewModel.syncMessage.collectAsState()

    var selectedTab by remember { mutableStateOf(SettingsTab.ACCOUNT) }
    var draftToken by remember(token) { mutableStateOf(token ?: "") }
    var savedMessage by remember { mutableStateOf(false) }
    var showOAuthDialog by remember { mutableStateOf(false) }
    var showSignOutConfirm by remember { mutableStateOf(false) }

    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.updateRateLimit()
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
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineLarge,
                    color = TextPrimary
                )
                Text(
                    text = "Configure installation history, battery usage, app permissions, terminal appearance, and GitHub access.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        // Settings Navigation Tabs
        item {
            ScrollableTabRow(
                selectedTabIndex = selectedTab.ordinal,
                containerColor = AppSurface,
                contentColor = AppPrimary,
                edgePadding = 0.dp,
                divider = {},
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab.ordinal]),
                        color = AppPrimary,
                        height = 3.dp
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, AppBorder, RoundedCornerShape(10.dp))
                    .clip(RoundedCornerShape(10.dp))
                    .testTag("settings_tab_row")
            ) {
                SettingsTab.entries.forEach { tab ->
                    val isSelected = selectedTab == tab
                    Tab(
                        selected = isSelected,
                        onClick = { selectedTab = tab },
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = null,
                                    tint = if (isSelected) AppPrimary else TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = tab.title,
                                    color = if (isSelected) AppPrimary else TextSecondary,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 13.sp
                                )

                                if (tab == SettingsTab.HISTORY && installHistory.isNotEmpty()) {
                                    Surface(
                                        color = if (isSelected) AppPrimary else AppSurfaceVariant,
                                        shape = CircleShape
                                    ) {
                                        Text(
                                            text = "${installHistory.size}",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) androidx.compose.ui.graphics.Color.White else TextSecondary,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        },
                        modifier = Modifier.testTag("settings_tab_${tab.id}")
                    )
                }
            }
        }

        when (selectedTab) {
            SettingsTab.ACCOUNT -> {
                item {
                    if (isAccountLinked && currentUser != null) {
                        // Linked Profile Card
                        Card(
                            colors = CardDefaults.cardColors(containerColor = AppSurface),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, AppBorder, RoundedCornerShape(12.dp))
                                .testTag("account_profile_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                // User Info Row
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    if (!currentUser?.avatarUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = currentUser?.avatarUrl,
                                            contentDescription = currentUser?.login,
                                            modifier = Modifier
                                                .size(60.dp)
                                                .clip(CircleShape)
                                                .border(2.dp, AppPrimary, CircleShape)
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(60.dp)
                                                .clip(CircleShape)
                                                .background(AppPrimary.copy(alpha = 0.2f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Default.AccountCircle, contentDescription = null, tint = AppPrimary, modifier = Modifier.size(36.dp))
                                        }
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = currentUser?.name ?: currentUser?.login ?: "GitHub User",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "@${currentUser?.login}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = AppPrimary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        if (!currentUser?.bio.isNullOrBlank()) {
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = currentUser?.bio ?: "",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary,
                                                maxLines = 2
                                            )
                                        }
                                    }
                                }

                                // Metadata Badges (Company, Location)
                                val location = currentUser?.location
                                val company = currentUser?.company
                                if (!location.isNullOrBlank() || !company.isNullOrBlank()) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (!location.isNullOrBlank()) {
                                            Surface(color = AppSurfaceVariant, shape = RoundedCornerShape(6.dp)) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(Icons.Default.Place, contentDescription = null, tint = TextMuted, modifier = Modifier.size(12.dp))
                                                    Text(location, fontSize = 11.sp, color = TextSecondary)
                                                }
                                            }
                                        }
                                        if (!company.isNullOrBlank()) {
                                            Surface(color = AppSurfaceVariant, shape = RoundedCornerShape(6.dp)) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(Icons.Default.Business, contentDescription = null, tint = TextMuted, modifier = Modifier.size(12.dp))
                                                    Text(company, fontSize = 11.sp, color = TextSecondary)
                                                }
                                            }
                                        }
                                    }
                                }

                                HorizontalDivider(color = AppBorder)

                                // Quick Stats Grid
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceAround
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("${currentUser?.publicRepos ?: 0}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
                                        Text("Public Repos", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("${currentUser?.followers ?: 0}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
                                        Text("Followers", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("${collections.size}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = AppPrimary)
                                        Text("Collections", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    }
                                }

                                HorizontalDivider(color = AppBorder)

                                // Actions
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { viewModel.syncGitHubStarred() },
                                        enabled = !isSyncingStars,
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB300)),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.weight(1f).testTag("account_sync_stars_btn")
                                    ) {
                                        if (isSyncingStars) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.Black, strokeWidth = 2.dp)
                                            Spacer(Modifier.width(6.dp))
                                            Text("Syncing...", color = Color.Black)
                                        } else {
                                            Icon(Icons.Default.Sync, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Sync Stars", color = Color.Black, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = { showSignOutConfirm = true },
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.testTag("account_sign_out_btn")
                                    ) {
                                        Text("Sign Out", color = AppDanger)
                                    }
                                }

                                if (syncMessage != null) {
                                    Text(
                                        text = syncMessage ?: "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AppSuccess,
                                        modifier = Modifier.align(Alignment.CenterHorizontally)
                                    )
                                }
                            }
                        }
                    } else {
                        // Unauthenticated - Prompt to link
                        Card(
                            colors = CardDefaults.cardColors(containerColor = AppSurface),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, AppBorder, RoundedCornerShape(12.dp))
                                .testTag("link_github_prompt_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFF24292F)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.AccountCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                                    }
                                    Column {
                                        Text("Link GitHub Account", style = MaterialTheme.typography.titleLarge, color = TextPrimary, fontWeight = FontWeight.Bold)
                                        Text("Unlock OAuth & Personal Collections", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                }

                                Text(
                                    text = "Connecting your GitHub account enables:",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )

                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = AppSuccess, modifier = Modifier.size(16.dp))
                                        Text("5,000 API requests/hour (vs. 60 anonymous)", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = AppSuccess, modifier = Modifier.size(16.dp))
                                        Text("Sync GitHub Starred repositories into your store collections", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = AppSuccess, modifier = Modifier.size(16.dp))
                                        Text("Curate, export, and organize apps across all OS platforms", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                    }
                                }

                                Spacer(Modifier.height(4.dp))

                                Button(
                                    onClick = { showOAuthDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = AppPrimary),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("open_oauth_login_btn")
                                ) {
                                    Icon(Icons.Default.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Sign In with GitHub OAuth")
                                }

                                OutlinedButton(
                                    onClick = { viewModel.loginWithDemoAccount() },
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("connect_demo_account_btn")
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Instant Demo Account (Offline / Test)")
                                }
                            }
                        }
                    }
                }
            }
            SettingsTab.COLLECTIONS -> {
                item {
                    CollectionsView(
                        viewModel = viewModel,
                        onOpenOAuthLogin = { showOAuthDialog = true }
                    )
                }
            }
            SettingsTab.HISTORY -> {
                item {
                    InstallHistoryView(viewModel = viewModel)
                }
            }
            SettingsTab.BATTERY -> {
                // Battery Usage Monitor Section
                item {
                    BatteryUsageMonitorCard(viewModel = viewModel)
                }
            }
            SettingsTab.PERMISSIONS -> {
                // Permissions Manager Section
                item {
                    PermissionsManagerCard(viewModel = viewModel)
                }
            }
            SettingsTab.GENERAL -> {
                // Terminal Appearance & Color Scheme Section
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = AppSurface),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, AppBorder, RoundedCornerShape(12.dp))
                            .testTag("terminal_settings_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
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
                                        imageVector = Icons.Default.Terminal,
                                        contentDescription = null,
                                        tint = AppPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Terminal Color Scheme",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Switch between light and dark terminal themes for CLI output",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }

                            Text(
                                text = "Choose the display theme for the sandboxed terminal console and command outputs:",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )

                            // Theme Options
                            TerminalThemeOption.entries.forEach { option ->
                                val isSelected = option.id.equals(terminalTheme, ignoreCase = true)
                                val scheme = if (option == TerminalThemeOption.LIGHT) TerminalThemes.LightScheme else TerminalThemes.DarkScheme

                                Surface(
                                    color = if (isSelected) AppPrimary.copy(alpha = 0.12f) else AppSurfaceVariant,
                                    shape = RoundedCornerShape(10.dp),
                                    border = if (isSelected) {
                                        androidx.compose.foundation.BorderStroke(1.5.dp, AppPrimary)
                                    } else {
                                        androidx.compose.foundation.BorderStroke(1.dp, AppBorder.copy(alpha = 0.5f))
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.setTerminalTheme(option.id) }
                                        .testTag("terminal_theme_option_${option.id}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                RadioButton(
                                                    selected = isSelected,
                                                    onClick = { viewModel.setTerminalTheme(option.id) },
                                                    colors = RadioButtonDefaults.colors(
                                                        selectedColor = AppPrimary,
                                                        unselectedColor = TextSecondary
                                                    )
                                                )
                                                Column {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = if (option == TerminalThemeOption.LIGHT) Icons.Default.LightMode else Icons.Default.DarkMode,
                                                            contentDescription = null,
                                                            tint = if (isSelected) AppPrimary else TextSecondary,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                        Text(
                                                            text = option.title,
                                                            style = MaterialTheme.typography.titleMedium,
                                                            color = TextPrimary,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                    }
                                                    Text(
                                                        text = option.description,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = TextSecondary
                                                    )
                                                }
                                            }

                                            if (isSelected) {
                                                Surface(
                                                    color = AppPrimary,
                                                    shape = RoundedCornerShape(4.dp)
                                                ) {
                                                    Text(
                                                        text = "ACTIVE",
                                                        color = androidx.compose.ui.graphics.Color.White,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }

                                        // Live Mini-Terminal Preview
                                        Surface(
                                            color = scheme.background,
                                            shape = RoundedCornerShape(6.dp),
                                            border = androidx.compose.foundation.BorderStroke(1.dp, scheme.border),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 36.dp, top = 2.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = "$ pkg list",
                                                    color = scheme.command,
                                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = "  [INSTALLED] ripgrep @ v14.1.0",
                                                    color = scheme.success,
                                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                                    fontSize = 10.sp
                                                )
                                                Text(
                                                    text = "appstore@sandbox:~$ _",
                                                    color = scheme.prompt,
                                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                                    fontSize = 10.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Data Sync & Crawling Provider
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = AppSurface),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, AppBorder, RoundedCornerShape(12.dp))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.CloudSync, contentDescription = null, tint = AppPrimary)
                                Text(
                                    text = "Data Retrieval & Crawling Method",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TextPrimary
                                )
                            }

                            Text(
                                text = "Choose how the client resolves repository metadata, releases, and APK assets from GitHub:",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )

                            FetchMethod.entries.forEach { method ->
                                val isSelected = method == fetchMethod
                                Surface(
                                    color = if (isSelected) AppPrimary.copy(alpha = 0.15f) else AppSurfaceVariant,
                                    shape = RoundedCornerShape(10.dp),
                                    border = if (isSelected) CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(AppPrimary)) else null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.setFetchMethod(method) }
                                        .testTag("settings_fetch_${method.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        RadioButton(
                                            selected = isSelected,
                                            onClick = { viewModel.setFetchMethod(method) },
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
                    }
                }

                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = AppSurface),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, AppBorder, RoundedCornerShape(12.dp))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "GitHub Personal Access Token",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Anonymous API access is limited to 60 requests per hour. Adding a token raises that to 5,000/hour. If rate limits are exhausted, you can also use 'Git Feed Crawler' which requires no token.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            Spacer(Modifier.height(16.dp))

                            OutlinedTextField(
                                value = draftToken,
                                onValueChange = { draftToken = it },
                                placeholder = { Text("ghp_…", color = TextMuted) },
                                leadingIcon = { Icon(Icons.Default.Key, contentDescription = null, tint = TextSecondary) },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = AppSurfaceVariant,
                                    unfocusedContainerColor = AppSurfaceVariant,
                                    focusedBorderColor = AppPrimary,
                                    unfocusedBorderColor = AppBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pat_token_input")
                            )

                            Spacer(Modifier.height(12.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = {
                                        viewModel.setToken(draftToken.ifBlank { null })
                                        savedMessage = true
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = AppPrimary),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.testTag("save_token_btn")
                                ) {
                                    Text("Save")
                                }

                                Button(
                                    onClick = {
                                        viewModel.setToken(null)
                                        draftToken = ""
                                        savedMessage = false
                                    },
                                    enabled = !token.isNullOrBlank(),
                                    colors = ButtonDefaults.buttonColors(containerColor = AppSurfaceVariant, contentColor = TextPrimary),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.testTag("clear_token_btn")
                                ) {
                                    Text("Clear")
                                }

                                if (savedMessage) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = AppSuccess, modifier = Modifier.size(16.dp))
                                        Text("Saved", color = AppSuccess, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            TextButton(
                                onClick = {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/settings/tokens/new?description=AppStore&scopes="))
                                    context.startActivity(intent)
                                }
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Create a new token on GitHub", color = AppPrimary)
                                    Icon(Icons.Default.OpenInNew, contentDescription = null, tint = AppPrimary, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }

                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = AppSurface),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, AppBorder, RoundedCornerShape(12.dp))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "API Quota",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                            Spacer(Modifier.height(12.dp))

                            if (rateLimit != null) {
                                val resetDate = remember(rateLimit) {
                                    val time = rateLimit!!.reset * 1000L
                                    SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(time))
                                }

                                QuotaRow(label = "Limit", value = "${rateLimit!!.limit} requests/hour")
                                QuotaRow(label = "Remaining", value = "${rateLimit!!.remaining}")
                                QuotaRow(label = "Resets at", value = resetDate)
                            } else {
                                Text(
                                    text = "No API calls recorded yet. Visit Browse or Search to populate quota statistics.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }

                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = AppSurface),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, AppBorder, RoundedCornerShape(12.dp))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "About",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "AppStore is a decentralized, GitHub-native application store. It supports multi-source resolution including GitHub REST API, Git Atom feed crawling, raw tree scraping, and local offline catalogs.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                lineHeight = 20.sp
                            )
                        }
                    }
                }
            }
        }
    }

    // GitHub OAuth Login Dialog
    if (showOAuthDialog) {
        OAuthLoginDialog(
            viewModel = viewModel,
            onDismiss = { showOAuthDialog = false }
        )
    }

    // Sign out confirmation dialog
    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            title = { Text("Sign Out of GitHub?", fontWeight = FontWeight.Bold) },
            text = { Text("Unlinking your account will revoke current token access and reset your rate limit to anonymous quota (60/hr). Your local collections will be preserved.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.unlinkGitHubAccount()
                        showSignOutConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppDanger)
                ) {
                    Text("Sign Out")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showSignOutConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun QuotaRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Text(text = value, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, fontWeight = FontWeight.SemiBold)
    }
}
