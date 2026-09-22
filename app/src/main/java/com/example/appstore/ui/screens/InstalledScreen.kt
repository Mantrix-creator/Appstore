package com.example.appstore.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.appstore.data.db.InstalledAppEntity
import com.example.appstore.ui.MainViewModel
import com.example.appstore.ui.theme.*

@Composable
fun InstalledScreen(
    viewModel: MainViewModel,
    onNavigateToDetail: (owner: String, repo: String) -> Unit,
    onNavigateToBrowse: () -> Unit,
    onNavigateToTerminal: (slug: String) -> Unit = {}
) {
    val installed by viewModel.installedApps.collectAsState()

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
                    text = "Installed apps",
                    style = MaterialTheme.typography.headlineLarge,
                    color = TextPrimary
                )
                Text(
                    text = "Apps managed by AppStore. Each install is a verified download from GitHub Releases.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        if (installed.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Nothing installed yet.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextMuted
                    )
                    Button(
                        onClick = onNavigateToBrowse,
                        colors = ButtonDefaults.buttonColors(containerColor = AppPrimary)
                    ) {
                        Text("Browse the registry →")
                    }
                }
            }
        } else {
            items(installed) { app ->
                val (owner, repo) = remember(app.repo) {
                    val parts = app.repo.split("/")
                    Pair(parts.getOrElse(0) { "" }, parts.getOrElse(1) { "" })
                }

                InstalledAppCard(
                    app = app,
                    onClick = { onNavigateToDetail(owner, repo) },
                    onRunInTerminal = {
                        viewModel.sandboxEngine.execute("${app.slug} --help", installed)
                        onNavigateToTerminal(app.slug)
                    },
                    onUninstall = { viewModel.uninstallApp(app.slug) }
                )
            }
        }
    }
}

@Composable
private fun InstalledAppCard(
    app: InstalledAppEntity,
    onClick: () -> Unit,
    onRunInTerminal: () -> Unit,
    onUninstall: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = AppSurface),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, AppBorder, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .testTag("installed_card_${app.slug}")
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.slug,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = app.repo,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(Modifier.height(6.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = AppSuccess.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = app.version,
                            style = MaterialTheme.typography.labelMedium,
                            color = AppSuccess,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    Surface(
                        color = AppSurfaceVariant,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = app.kind,
                            style = MaterialTheme.typography.labelMedium,
                            color = TextMuted,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    Text(
                        text = "Installed ${app.installedAt.take(10)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextMuted
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(
                    onClick = onRunInTerminal,
                    colors = IconButtonDefaults.iconButtonColors(contentColor = AppPrimary),
                    modifier = Modifier.testTag("run_terminal_btn_${app.slug}")
                ) {
                    Icon(Icons.Default.Terminal, contentDescription = "Run in Terminal")
                }

                IconButton(
                    onClick = onUninstall,
                    colors = IconButtonDefaults.iconButtonColors(contentColor = AppDanger),
                    modifier = Modifier.testTag("uninstall_btn_${app.slug}")
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Uninstall")
                }
            }
        }
    }
}
