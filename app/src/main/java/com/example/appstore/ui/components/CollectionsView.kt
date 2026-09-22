package com.example.appstore.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.appstore.data.db.AppCollectionEntity
import com.example.appstore.data.db.CollectionItemEntity
import com.example.appstore.ui.MainViewModel
import com.example.appstore.ui.theme.*

@Composable
fun CollectionsView(
    viewModel: MainViewModel,
    onNavigateToDetail: ((String, String) -> Unit)? = null,
    onOpenOAuthLogin: (() -> Unit)? = null
) {
    val collections by viewModel.collections.collectAsState()
    val allItems by viewModel.allCollectionItems.collectAsState()
    val isAccountLinked by viewModel.isAccountLinked.collectAsState()
    val isSyncingStars by viewModel.isSyncingStars.collectAsState()
    val syncMessage by viewModel.syncMessage.collectAsState()

    var selectedCollectionId by remember { mutableStateOf<Long?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var exportMarkdownText by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current

    val selectedCollection = remember(collections, selectedCollectionId) {
        collections.find { it.id == selectedCollectionId }
    }

    val selectedCollectionItems = remember(allItems, selectedCollectionId) {
        if (selectedCollectionId == null) emptyList()
        else allItems.filter { it.collectionId == selectedCollectionId }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("collections_view"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (selectedCollection == null) {
            // ==========================================
            // Main Collections Overview
            // ==========================================

            // Header Row with Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "App Collections",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${collections.size} lists · ${allItems.size} curated items",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }

                Button(
                    onClick = { showCreateDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = AppPrimary),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("create_collection_fab_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("New List")
                }
            }

            // GitHub Star Sync Card
            Surface(
                color = if (isAccountLinked) Color(0xFF1E293B) else AppSurfaceVariant,
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, if (isAccountLinked) Color(0xFF3B82F6).copy(alpha = 0.4f) else AppBorder),
                modifier = Modifier.fillMaxWidth().testTag("github_star_sync_card")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFFB300).copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFFB300), modifier = Modifier.size(22.dp))
                        }
                        Column {
                            Text(
                                text = "GitHub Stars Synchronization",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isAccountLinked) {
                                    syncMessage ?: "Sync your personal starred repositories as an app collection."
                                } else {
                                    "Link your GitHub account to sync starred repositories."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }

                    Spacer(Modifier.width(8.dp))

                    if (isAccountLinked) {
                        Button(
                            onClick = { viewModel.syncGitHubStarred() },
                            enabled = !isSyncingStars,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB300)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("sync_github_stars_btn")
                        ) {
                            if (isSyncingStars) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.Black, strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.Sync, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Sync Stars", color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = { onOpenOAuthLogin?.invoke() },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("link_account_for_sync_btn")
                        ) {
                            Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Link Account")
                        }
                    }
                }
            }

            // Collections Grid/List
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                collections.forEach { collection ->
                    val itemCount = allItems.count { it.collectionId == collection.id }
                    CollectionCard(
                        collection = collection,
                        itemCount = itemCount,
                        onClick = { selectedCollectionId = collection.id }
                    )
                }
            }
        } else {
            // ==========================================
            // Selected Collection Details View
            // ==========================================
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // Back & Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = { selectedCollectionId = null },
                            modifier = Modifier.size(36.dp).testTag("back_from_collection_detail_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                        }

                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(selectedCollection.colorHex).copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = getCollectionIcon(selectedCollection.iconName),
                                contentDescription = null,
                                tint = Color(selectedCollection.colorHex),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Column {
                            Text(
                                text = selectedCollection.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${selectedCollectionItems.size} applications",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        // Export Button
                        IconButton(
                            onClick = {
                                viewModel.exportCollection(selectedCollection.id) { md ->
                                    exportMarkdownText = md
                                }
                            },
                            modifier = Modifier.testTag("export_collection_btn")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "Export Collection", tint = AppPrimary)
                        }

                        // Delete Button (if not system)
                        if (!selectedCollection.isSystem) {
                            IconButton(
                                onClick = {
                                    viewModel.deleteCollection(selectedCollection.id)
                                    selectedCollectionId = null
                                    Toast.makeText(context, "Deleted '${selectedCollection.name}'", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.testTag("delete_collection_btn")
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Collection", tint = AppDanger)
                            }
                        }
                    }
                }

                if (selectedCollection.description.isNotBlank()) {
                    Text(
                        text = selectedCollection.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(start = 44.dp)
                    )
                }

                HorizontalDivider(color = AppBorder)

                // Items in collection
                if (selectedCollectionItems.isEmpty()) {
                    Surface(
                        color = AppSurfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Inbox, contentDescription = null, tint = TextMuted, modifier = Modifier.size(40.dp))
                            Text("No apps in this collection yet", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                            Text("Browse or search apps and tap 'Add to Collection' to organize them here.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        selectedCollectionItems.forEach { item ->
                            CollectionItemRow(
                                item = item,
                                onClick = {
                                    val parts = item.repo.split("/")
                                    if (parts.size >= 2) {
                                        onNavigateToDetail?.invoke(parts[0], parts[1])
                                    }
                                },
                                onRemove = {
                                    viewModel.removeAppFromCollection(selectedCollection.id, item.appSlug)
                                    Toast.makeText(context, "Removed ${item.name}", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Create New Collection Dialog
    if (showCreateDialog) {
        CreateCollectionDialog(
            viewModel = viewModel,
            onDismiss = { showCreateDialog = false }
        )
    }

    // Export Markdown Dialog
    if (exportMarkdownText != null) {
        ExportCollectionDialog(
            markdown = exportMarkdownText!!,
            onDismiss = { exportMarkdownText = null }
        )
    }
}

@Composable
private fun CollectionCard(
    collection: AppCollectionEntity,
    itemCount: Int,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = AppSurface),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, AppBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("collection_card_${collection.id}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(collection.colorHex).copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = getCollectionIcon(collection.iconName),
                    contentDescription = null,
                    tint = Color(collection.colorHex),
                    modifier = Modifier.size(24.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = collection.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    if (collection.isGitHubStarredSync) {
                        Surface(
                            color = Color(0xFFFFB300).copy(alpha = 0.2f),
                            shape = CircleShape
                        ) {
                            Text(
                                text = "GitHub Sync",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFFB300),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                if (collection.description.isNotBlank()) {
                    Text(
                        text = collection.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1
                    )
                }
            }

            Surface(
                color = AppSurfaceVariant,
                shape = CircleShape
            ) {
                Text(
                    text = "$itemCount apps",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextSecondary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextMuted)
        }
    }
}

@Composable
private fun CollectionItemRow(
    item: CollectionItemEntity,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    Surface(
        color = AppSurface,
        shape = RoundedCornerShape(10.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, AppBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("collection_item_row_${item.appSlug}")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!item.iconUrl.isNullOrBlank()) {
                AsyncImage(
                    model = item.iconUrl,
                    contentDescription = item.name,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(AppPrimary.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(item.name.take(1).uppercase(), fontWeight = FontWeight.Bold, color = AppPrimary)
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(item.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                Text(item.tagline, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1)
            }

            if (item.stars > 0) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFFB300), modifier = Modifier.size(12.dp))
                    Text("${item.stars}", fontSize = 11.sp, color = TextSecondary)
                }
            }

            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(28.dp).testTag("remove_from_collection_${item.appSlug}")
            ) {
                Icon(Icons.Default.Close, contentDescription = "Remove", tint = TextMuted, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun CreateCollectionDialog(
    viewModel: MainViewModel,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var selectedIcon by remember { mutableStateOf("star") }
    var selectedColor by remember { mutableLongStateOf(0xFF4F46E5) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .wrapContentHeight()
                .border(1.dp, AppBorder, RoundedCornerShape(16.dp))
                .testTag("create_collection_dialog"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = AppSurface)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Create New Collection", style = MaterialTheme.typography.titleLarge, color = TextPrimary, fontWeight = FontWeight.Bold)

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("List Name") },
                    placeholder = { Text("e.g. Kali Pen-Testing") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("modal_collection_name")
                )

                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Description") },
                    placeholder = { Text("Tools and apps for penetration testing") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("modal_collection_desc")
                )

                Text("Icon:", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CollectionIconChoices) { (id, icon) ->
                        val isSelected = selectedIcon == id
                        Surface(
                            color = if (isSelected) AppPrimary else AppSurfaceVariant,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.size(36.dp).clickable { selectedIcon = id }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(icon, contentDescription = null, tint = if (isSelected) Color.White else TextSecondary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                Text("Color:", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CollectionColorPalette) { colorHex ->
                        val isSelected = selectedColor == colorHex
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(colorHex))
                                .border(if (isSelected) 2.5.dp else 0.dp, if (isSelected) Color.White else Color.Transparent, CircleShape)
                                .clickable { selectedColor = colorHex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (name.isNotBlank()) {
                                viewModel.createCollection(name, desc, selectedIcon, selectedColor)
                                onDismiss()
                            }
                        },
                        enabled = name.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = AppPrimary),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f).testTag("modal_create_collection_btn")
                    ) {
                        Text("Create")
                    }

                    OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(8.dp)) {
                        Text("Cancel")
                    }
                }
            }
        }
    }
}

@Composable
private fun ExportCollectionDialog(
    markdown: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .wrapContentHeight()
                .border(1.dp, AppBorder, RoundedCornerShape(16.dp))
                .testTag("export_collection_dialog"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = AppSurface)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Exported Collection", style = MaterialTheme.typography.titleLarge, color = TextPrimary, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary)
                    }
                }

                Surface(
                    color = Color(0xFF1E293B),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp)
                ) {
                    Text(
                        text = markdown,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = Color(0xFFE2E8F0),
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("App Collection Markdown", markdown))
                            Toast.makeText(context, "Copied Markdown to clipboard!", Toast.LENGTH_SHORT).show()
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AppPrimary),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f).testTag("copy_export_md_btn")
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy Markdown")
                    }

                    OutlinedButton(
                        onClick = {
                            val sendIntent = Intent().apply {
                                action = Intent.ACTION_SEND
                                putExtra(Intent.EXTRA_TEXT, markdown)
                                type = "text/plain"
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share Collection"))
                        },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}
