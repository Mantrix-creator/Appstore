package com.example.appstore.ui.components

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.appstore.data.db.AppCollectionEntity
import com.example.appstore.data.models.ResolvedApp
import com.example.appstore.ui.MainViewModel
import com.example.appstore.ui.theme.*

fun getCollectionIcon(name: String): ImageVector {
    return when (name.lowercase()) {
        "star", "favorite" -> Icons.Default.Star
        "security", "shield" -> Icons.Default.Security
        "terminal", "shell", "cli" -> Icons.Default.Terminal
        "rocket", "fast" -> Icons.Default.RocketLaunch
        "code", "dev" -> Icons.Default.Code
        "work", "productivity" -> Icons.Default.Work
        "heart" -> Icons.Default.Favorite
        "palette", "art" -> Icons.Default.Palette
        "folder" -> Icons.Default.Folder
        else -> Icons.Default.CollectionsBookmark
    }
}

val CollectionColorPalette = listOf(
    0xFF4F46E5, // Indigo
    0xFF059669, // Emerald
    0xFFDC2626, // Red
    0xFFD97706, // Amber
    0xFF2563EB, // Blue
    0xFF7C3AED, // Purple
    0xFFDB2777, // Pink
    0xFF0891B2  // Cyan
)

val CollectionIconChoices = listOf(
    "star" to Icons.Default.Star,
    "security" to Icons.Default.Security,
    "rocket" to Icons.Default.RocketLaunch,
    "terminal" to Icons.Default.Terminal,
    "code" to Icons.Default.Code,
    "favorite" to Icons.Default.Favorite,
    "work" to Icons.Default.Work,
    "folder" to Icons.Default.Folder
)

@Composable
fun AddToCollectionDialog(
    app: ResolvedApp,
    viewModel: MainViewModel,
    onDismiss: () -> Unit
) {
    val collections by viewModel.collections.collectAsState()
    val allItems by viewModel.allCollectionItems.collectAsState()

    // Determine which collections currently contain this app
    val appCollectionIds = remember(allItems, app.slug) {
        allItems.filter { it.appSlug.equals(app.slug, ignoreCase = true) }
            .map { it.collectionId }
            .toSet()
    }

    var showCreateForm by remember { mutableStateOf(false) }
    var newCollectionName by remember { mutableStateOf("") }
    var newCollectionDesc by remember { mutableStateOf("") }
    var selectedIcon by remember { mutableStateOf("star") }
    var selectedColor by remember { mutableLongStateOf(0xFF4F46E5) }

    val context = LocalContext.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .wrapContentHeight()
                .border(1.dp, AppBorder, RoundedCornerShape(16.dp))
                .testTag("add_to_collection_dialog"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = AppSurface)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxWidth(),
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
                        Surface(
                            color = AppPrimary.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Bookmarks, contentDescription = null, tint = AppPrimary)
                            }
                        }
                        Column {
                            Text(
                                text = "App Collections",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Add or remove from custom lists",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp).testTag("close_add_to_collection_btn")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary)
                    }
                }

                // App Preview Card
                Surface(
                    color = AppSurfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, AppBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (!app.icon.isNullOrBlank()) {
                            AsyncImage(
                                model = app.icon,
                                contentDescription = app.name,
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
                                Text(
                                    text = app.name.take(1).uppercase(),
                                    fontWeight = FontWeight.Bold,
                                    color = AppPrimary
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = app.repo,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }

                // Collections List
                Text(
                    text = "Select Collections:",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                    fontWeight = FontWeight.SemiBold
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(collections, key = { it.id }) { collection ->
                        val isChecked = appCollectionIds.contains(collection.id)

                        Surface(
                            color = if (isChecked) AppPrimary.copy(alpha = 0.12f) else AppSurfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            border = if (isChecked) {
                                androidx.compose.foundation.BorderStroke(1.5.dp, AppPrimary)
                            } else {
                                androidx.compose.foundation.BorderStroke(1.dp, AppBorder)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.toggleAppInCollection(collection.id, app)
                                }
                                .testTag("collection_item_${collection.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(Color(collection.colorHex).copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = getCollectionIcon(collection.iconName),
                                        contentDescription = null,
                                        tint = Color(collection.colorHex),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = collection.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (collection.description.isNotBlank()) {
                                        Text(
                                            text = collection.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            maxLines = 1
                                        )
                                    }
                                }

                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = {
                                        viewModel.toggleAppInCollection(collection.id, app)
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = AppPrimary,
                                        uncheckedColor = TextSecondary
                                    )
                                )
                            }
                        }
                    }
                }

                // Create New Collection Toggle / Section
                if (!showCreateForm) {
                    OutlinedButton(
                        onClick = { showCreateForm = true },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_create_collection_form_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Create New Collection")
                    }
                } else {
                    Surface(
                        color = AppSurfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, AppBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "New Collection Details",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )

                            OutlinedTextField(
                                value = newCollectionName,
                                onValueChange = { newCollectionName = it },
                                label = { Text("Collection Name") },
                                placeholder = { Text("e.g. Pentest Tools") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("new_collection_name_input")
                            )

                            OutlinedTextField(
                                value = newCollectionDesc,
                                onValueChange = { newCollectionDesc = it },
                                label = { Text("Description (Optional)") },
                                placeholder = { Text("Brief note about this collection") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("new_collection_desc_input")
                            )

                            // Icon Chooser
                            Text("Choose Icon:", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(CollectionIconChoices) { (id, icon) ->
                                    val isSelected = selectedIcon == id
                                    Surface(
                                        color = if (isSelected) AppPrimary else AppBackground,
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clickable { selectedIcon = id }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = null,
                                                tint = if (isSelected) Color.White else TextSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Color Chooser
                            Text("Choose Color:", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(CollectionColorPalette) { colorHex ->
                                    val isSelected = selectedColor == colorHex
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(Color(colorHex))
                                            .border(
                                                if (isSelected) 2.5.dp else 0.dp,
                                                if (isSelected) Color.White else Color.Transparent,
                                                CircleShape
                                            )
                                            .clickable { selectedColor = colorHex },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        if (newCollectionName.isNotBlank()) {
                                            viewModel.createCollection(
                                                name = newCollectionName,
                                                description = newCollectionDesc,
                                                iconName = selectedIcon,
                                                colorHex = selectedColor
                                            )
                                            Toast.makeText(context, "Created '$newCollectionName'", Toast.LENGTH_SHORT).show()
                                            newCollectionName = ""
                                            newCollectionDesc = ""
                                            showCreateForm = false
                                        }
                                    },
                                    enabled = newCollectionName.isNotBlank(),
                                    colors = ButtonDefaults.buttonColors(containerColor = AppPrimary),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("save_new_collection_btn")
                                ) {
                                    Text("Create Collection")
                                }

                                OutlinedButton(
                                    onClick = { showCreateForm = false },
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("Cancel")
                                }
                            }
                        }
                    }
                }

                // Done Button
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = AppSurfaceVariant, contentColor = TextPrimary),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("done_collection_btn")
                ) {
                    Text("Done")
                }
            }
        }
    }
}
