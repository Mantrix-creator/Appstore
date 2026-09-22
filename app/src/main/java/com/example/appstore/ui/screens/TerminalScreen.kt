package com.example.appstore.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.appstore.data.sandbox.LineType
import com.example.appstore.data.sandbox.TerminalLine
import com.example.appstore.ui.MainViewModel
import com.example.appstore.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun TerminalScreen(viewModel: MainViewModel) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()

    val installedApps by viewModel.installedApps.collectAsState()
    val appPermissions by viewModel.appPermissions.collectAsState()
    val terminalLines by viewModel.sandboxEngine.lines.collectAsState()
    val currentDir by viewModel.sandboxEngine.currentDir.collectAsState()
    val sandboxStatus by viewModel.sandboxEngine.sandboxStatus.collectAsState()
    val executionMode by viewModel.sandboxEngine.executionMode.collectAsState()
    val terminalTheme by viewModel.terminalTheme.collectAsState()

    val scheme = remember(terminalTheme) { TerminalThemes.getScheme(terminalTheme) }

    var inputText by remember { mutableStateOf("") }
    var showSandboxDialog by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()

    // Auto-scroll to bottom on new terminal output
    LaunchedEffect(terminalLines.size) {
        if (terminalLines.isNotEmpty()) {
            listState.animateScrollToItem(terminalLines.size - 1)
        }
    }

    val isSandboxMode = executionMode == com.example.appstore.data.models.InstallTarget.SANDBOX

    val quickCommands = remember(installedApps, executionMode) {
        val base = if (isSandboxMode) {
            mutableListOf("help", "mode phone", "sandbox status", "permissions", "pkg list", "ls -la", "cat welcome.txt")
        } else {
            mutableListOf("help", "mode sandbox", "uname -a", "whoami", "ls -la", "cat device_info.txt", "pkg list")
        }
        installedApps.forEach { app ->
            when (app.slug) {
                "ripgrep" -> base.add(0, "rg \"TODO\"")
                "bat" -> base.add(0, "bat notes.md")
                "starship" -> base.add(0, "starship init")
                "fd" -> base.add(0, "fd .")
                "neovim" -> base.add(0, "nvim notes.md")
                "helix" -> base.add(0, "hx sample.rs")
                "lazygit" -> base.add(0, "lazygit")
                "lazydocker" -> base.add(0, "lazydocker")
                "ollama" -> base.add(0, "ollama list")
                else -> base.add(0, "${app.slug} --help")
            }
        }
        base
    }

    val executeCurrentCommand: (String) -> Unit = { cmdToRun ->
        if (cmdToRun.isNotBlank()) {
            viewModel.sandboxEngine.execute(
                commandInput = cmdToRun,
                installedApps = installedApps,
                permissions = appPermissions,
                onTriggerInstall = { slug ->
                    viewModel.installBySlug(slug)
                }
            )
            inputText = ""
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Section
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Terminal",
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextPrimary
                    )
                    // Execution mode badge (Sandbox vs Phone Direct)
                    Surface(
                        color = if (isSandboxMode) AppSuccess.copy(alpha = 0.15f) else AppWarning.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(8.dp),
                        border = CardDefaults.outlinedCardBorder().copy(
                            brush = androidx.compose.ui.graphics.SolidColor(
                                if (isSandboxMode) AppSuccess.copy(alpha = 0.5f) else AppWarning.copy(alpha = 0.5f)
                            )
                        ),
                        modifier = Modifier
                            .clickable {
                                val nextMode = if (isSandboxMode) com.example.appstore.data.models.InstallTarget.PHONE
                                else com.example.appstore.data.models.InstallTarget.SANDBOX
                                viewModel.sandboxEngine.setExecutionMode(nextMode)
                            }
                            .testTag("terminal_mode_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (isSandboxMode) AppSuccess else AppWarning)
                            )
                            Text(
                                text = if (isSandboxMode) "SANDBOX JAIL" else "PHONE DIRECT",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSandboxMode) AppSuccess else AppWarning
                            )
                        }
                    }
                }
                Text(
                    text = if (isSandboxMode) {
                        "Isolated runtime environment for installed CLI packages."
                    } else {
                        "Direct native phone host environment (/data/local/bin)."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            // Action Buttons (Mode Switcher, Theme Switcher, Copy, Clear, Info)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                // Quick Sandbox/Phone Target Toggle
                IconButton(
                    onClick = {
                        val nextMode = if (isSandboxMode) com.example.appstore.data.models.InstallTarget.PHONE
                        else com.example.appstore.data.models.InstallTarget.SANDBOX
                        viewModel.sandboxEngine.setExecutionMode(nextMode)
                        Toast.makeText(
                            context,
                            if (nextMode == com.example.appstore.data.models.InstallTarget.SANDBOX) "Switched to Sandbox Jail" else "Switched to Direct Phone Mode",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    modifier = Modifier.testTag("terminal_mode_toggle_btn")
                ) {
                    Icon(
                        imageVector = if (isSandboxMode) Icons.Default.Security else Icons.Default.PhoneAndroid,
                        contentDescription = "Switch Terminal Execution Mode",
                        tint = if (isSandboxMode) AppPrimary else AppWarning,
                        modifier = Modifier.size(20.dp)
                    )
                }
                // Theme Toggle Button
                IconButton(
                    onClick = {
                        val nextTheme = if (terminalTheme.equals("light", ignoreCase = true)) "dark" else "light"
                        viewModel.setTerminalTheme(nextTheme)
                        Toast.makeText(
                            context,
                            "Switched to ${if (nextTheme == "light") "Light Paper" else "Dark Matrix"} theme",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    modifier = Modifier.testTag("terminal_theme_toggle_btn")
                ) {
                    Icon(
                        imageVector = if (scheme.isDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                        contentDescription = "Switch Terminal Theme (${if (scheme.isDark) "Switch to Light" else "Switch to Dark"})",
                        tint = if (scheme.isDark) GoldStar else AppPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = {
                        val fullOutput = terminalLines.joinToString("\n") { it.text }
                        clipboardManager.setText(AnnotatedString(fullOutput))
                        Toast.makeText(context, "Terminal output copied to clipboard", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.testTag("terminal_copy_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy Output",
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = { viewModel.sandboxEngine.clearOutput() },
                    modifier = Modifier.testTag("terminal_clear_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteSweep,
                        contentDescription = "Clear Terminal",
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = { showSandboxDialog = true },
                    modifier = Modifier.testTag("terminal_info_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Sandbox Info",
                        tint = AppPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Quick Action Command Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            quickCommands.forEach { cmd ->
                Surface(
                    color = AppSurface,
                    shape = RoundedCornerShape(8.dp),
                    border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(AppBorder)),
                    modifier = Modifier
                        .clickable {
                            inputText = cmd
                            executeCurrentCommand(cmd)
                        }
                        .testTag("quick_cmd_$cmd")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "$",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppPrimary
                        )
                        Text(
                            text = cmd,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = TextPrimary
                        )
                    }
                }
            }
        }

        // Terminal Console Buffer Canvas with Dynamic Theme
        Card(
            colors = CardDefaults.cardColors(containerColor = scheme.background),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .border(1.dp, scheme.border, RoundedCornerShape(12.dp))
                .testTag("terminal_screen_canvas")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp)
            ) {
                // Terminal window top bar dots
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(0xFFFF5F56)))
                        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(0xFFFFBD2E)))
                        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(0xFF27C93F)))
                    }
                    Text(
                        text = "appstore@sandbox:${if (currentDir.startsWith("/home/sandbox")) currentDir.replaceFirst("/home/sandbox", "~") else currentDir}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = scheme.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (scheme.isDark) "dark" else "light",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = scheme.command
                        )
                        Text(
                            text = "• zsh (sandbox)",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = scheme.textMuted
                        )
                    }
                }

                HorizontalDivider(color = scheme.border, thickness = 1.dp)

                // Scrollable Console Log
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(terminalLines) { line ->
                        TerminalLineItem(line, scheme)
                    }
                }
            }
        }

        // Quick Keyboard Accessory Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val keys = listOf("Tab", "Ctrl+C", "|", "-", "--help", "..", "clear", "pkg list", "permissions")
            keys.forEach { key ->
                Surface(
                    color = scheme.accessoryKeyBg,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(0.5.dp, scheme.border.copy(alpha = 0.6f)),
                    modifier = Modifier.clickable {
                        when (key) {
                            "Tab" -> {
                                if (inputText.isNotBlank()) {
                                    val match = quickCommands.find { it.startsWith(inputText) }
                                    if (match != null) inputText = match
                                }
                            }
                            "Ctrl+C" -> {
                                inputText = ""
                                viewModel.sandboxEngine.execute("^C", installedApps, appPermissions)
                            }
                            "clear" -> viewModel.sandboxEngine.clearOutput()
                            "pkg list" -> executeCurrentCommand("pkg list")
                            "permissions" -> executeCurrentCommand("permissions")
                            else -> inputText += " $key "
                        }
                    }
                ) {
                    Text(
                        text = key,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = scheme.accessoryKeyText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Command Input Field
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // History Up/Down Icons
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                IconButton(
                    onClick = {
                        val prev = viewModel.sandboxEngine.getPreviousHistory()
                        if (prev != null) inputText = prev
                    },
                    modifier = Modifier.size(36.dp).testTag("terminal_history_up_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowUp,
                        contentDescription = "Previous Command",
                        tint = TextSecondary
                    )
                }
                IconButton(
                    onClick = {
                        val next = viewModel.sandboxEngine.getNextHistory()
                        if (next != null) inputText = next
                    },
                    modifier = Modifier.size(36.dp).testTag("terminal_history_down_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Next Command",
                        tint = TextSecondary
                    )
                }
            }

            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                modifier = Modifier
                    .weight(1f)
                    .testTag("terminal_command_input"),
                placeholder = {
                    Text(
                        text = "Enter command (e.g. rg, bat, pkg list)...",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                        color = TextMuted
                    )
                },
                leadingIcon = {
                    Text(
                        text = "$",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.prompt,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { executeCurrentCommand(inputText) }),
                textStyle = LocalTextStyle.current.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp,
                    color = TextPrimary
                ),
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = AppSurface,
                    unfocusedContainerColor = AppSurface,
                    focusedBorderColor = AppPrimary,
                    unfocusedBorderColor = AppBorder,
                    cursorColor = AppPrimary
                )
            )

            Button(
                onClick = { executeCurrentCommand(inputText) },
                colors = ButtonDefaults.buttonColors(containerColor = AppPrimary),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                modifier = Modifier.testTag("terminal_send_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Run Command",
                    tint = TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }

    // Sandbox Info, Security & Terminal Theme Settings Dialog
    if (showSandboxDialog) {
        AlertDialog(
            onDismissRequest = { showSandboxDialog = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Terminal, contentDescription = null, tint = AppPrimary)
                    Text("Terminal & Sandbox Settings", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Color Scheme & Theme Selection:",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )

                    // Quick Theme Toggle Selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TerminalThemeOption.entries.forEach { option ->
                            val isSelected = option.id.equals(terminalTheme, ignoreCase = true)
                            Surface(
                                color = if (isSelected) AppPrimary.copy(alpha = 0.18f) else AppSurfaceVariant,
                                shape = RoundedCornerShape(8.dp),
                                border = if (isSelected) BorderStroke(1.5.dp, AppPrimary) else BorderStroke(1.dp, AppBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { viewModel.setTerminalTheme(option.id) }
                                    .testTag("dialog_theme_${option.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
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
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isSelected) AppPrimary else TextPrimary,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = AppBorder.copy(alpha = 0.5f))

                    Text(
                        text = "Sandbox Runtime Environment:",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )

                    Surface(
                        color = AppSurfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("🛡️ Virtual Root: /sandbox", fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = TextPrimary)
                            Text("🔒 Isolation: Enforced strict sandbox jail", fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = AppSuccess)
                            Text("⚡ Storage Limit: ${sandboxStatus.storageLimitMb} MB quota", fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = TextSecondary)
                            Text("🧠 Memory Cap: ${sandboxStatus.memoryLimitMb} MB isolated RAM", fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = TextSecondary)
                            Text("📦 Active Packages: ${installedApps.size} installed", fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = AppPrimary)
                        }
                    }

                    Text(
                        text = "Tools run in ephemeral sandboxed processes and cannot modify private host data.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showSandboxDialog = false }) {
                    Text("Close", color = AppPrimary)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        viewModel.sandboxEngine.execute("reset", installedApps, appPermissions)
                        showSandboxDialog = false
                    }
                ) {
                    Text("Reset Sandbox FS", color = AppDanger)
                }
            },
            containerColor = AppSurface,
            shape = RoundedCornerShape(16.dp)
        )
    }
}

@Composable
fun TerminalLineItem(line: TerminalLine, scheme: TerminalColorScheme) {
    val color = when (line.type) {
        LineType.COMMAND -> scheme.command
        LineType.HEADER -> scheme.header
        LineType.SUCCESS -> scheme.success
        LineType.ERROR -> scheme.error
        LineType.WARNING -> scheme.warning
        LineType.SANDBOX_INFO -> scheme.sandboxInfo
        LineType.OUTPUT -> scheme.text
    }

    val fontWeight = when (line.type) {
        LineType.COMMAND, LineType.HEADER, LineType.SUCCESS -> FontWeight.SemiBold
        else -> FontWeight.Normal
    }

    Text(
        text = line.text,
        fontFamily = FontFamily.Monospace,
        fontSize = 12.sp,
        fontWeight = fontWeight,
        color = color,
        lineHeight = 18.sp
    )
}

