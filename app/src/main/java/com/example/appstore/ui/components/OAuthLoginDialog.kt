package com.example.appstore.ui.components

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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.appstore.data.models.AuthState
import com.example.appstore.ui.MainViewModel
import com.example.appstore.ui.theme.*

@Composable
fun OAuthLoginDialog(
    viewModel: MainViewModel,
    onDismiss: () -> Unit
) {
    val authState by viewModel.authState.collectAsState()
    val authError by viewModel.authError.collectAsState()
    val deviceCodeResponse by viewModel.deviceCodeResponse.collectAsState()
    val authStatusMessage by viewModel.authStatusMessage.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) } // 0: Device Flow, 1: PAT Token, 2: Demo Account
    var patInput by remember { mutableStateOf("") }

    val context = LocalContext.current

    // Auto-close when successfully authenticated
    LaunchedEffect(authState) {
        if (authState == AuthState.AUTHENTICATED) {
            Toast.makeText(context, "GitHub Account Linked Successfully!", Toast.LENGTH_SHORT).show()
            onDismiss()
        }
    }

    Dialog(
        onDismissRequest = {
            if (authState == AuthState.AWAITING_USER_CONFIRMATION || authState == AuthState.POLLING_TOKEN) {
                viewModel.cancelOAuthFlow()
            }
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .wrapContentHeight()
                .border(1.dp, AppBorder, RoundedCornerShape(16.dp))
                .testTag("oauth_login_dialog"),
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
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(Color(0xFF24292F), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountCircle,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Link GitHub Account",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "OAuth 2.0 & Personal Collections",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            viewModel.cancelOAuthFlow()
                            onDismiss()
                        },
                        modifier = Modifier.size(32.dp).testTag("close_oauth_dialog_btn")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary)
                    }
                }

                // Auth Method Tabs
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = AppSurfaceVariant,
                    contentColor = AppPrimary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Device Flow", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                        modifier = Modifier.testTag("oauth_tab_device")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Access Token", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                        modifier = Modifier.testTag("oauth_tab_token")
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("Quick Demo", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                        modifier = Modifier.testTag("oauth_tab_demo")
                    )
                }

                // Error Banner if any
                if (!authError.isNullOrBlank()) {
                    Surface(
                        color = AppDanger.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, AppDanger.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = AppDanger, modifier = Modifier.size(18.dp))
                            Text(
                                text = authError ?: "",
                                color = AppDanger,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                // Tab Content
                when (selectedTab) {
                    0 -> {
                        // Device Flow Tab
                        Column(
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Sign in via GitHub's official OAuth Device Flow without exposing client secrets:",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )

                            if (deviceCodeResponse != null && (authState == AuthState.AWAITING_USER_CONFIRMATION || authState == AuthState.POLLING_TOKEN)) {
                                val userCode = deviceCodeResponse!!.userCode
                                val verificationUri = deviceCodeResponse!!.verificationUri

                                Surface(
                                    color = AppSurfaceVariant,
                                    shape = RoundedCornerShape(12.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.5.dp, AppPrimary.copy(alpha = 0.6f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "YOUR ONE-TIME CODE",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = AppPrimary,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.sp
                                        )

                                        // Big User Code Display
                                        Surface(
                                            color = Color(0xFF1E293B),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.padding(vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = userCode,
                                                style = MaterialTheme.typography.headlineMedium.copy(
                                                    fontFamily = FontFamily.Monospace,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    letterSpacing = 4.sp
                                                ),
                                                color = Color(0xFF38BDF8),
                                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                                                textAlign = TextAlign.Center
                                            )
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(14.dp),
                                                strokeWidth = 2.dp,
                                                color = AppPrimary
                                            )
                                            Text(
                                                text = authStatusMessage ?: "Waiting for browser confirmation...",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary
                                            )
                                        }

                                        Spacer(Modifier.height(4.dp))

                                        Button(
                                            onClick = {
                                                // Copy user code to clipboard
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                clipboard.setPrimaryClip(ClipData.newPlainText("GitHub Code", userCode))
                                                Toast.makeText(context, "Code copied: $userCode", Toast.LENGTH_SHORT).show()

                                                // Launch browser to verification URL
                                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(verificationUri))
                                                context.startActivity(intent)
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = AppPrimary),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("copy_and_open_github_btn")
                                        ) {
                                            Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text("Copy Code & Open GitHub")
                                        }
                                    }
                                }

                                TextButton(
                                    onClick = { viewModel.cancelOAuthFlow() },
                                    modifier = Modifier.align(Alignment.CenterHorizontally)
                                ) {
                                    Text("Cancel Authorization", color = TextMuted)
                                }
                            } else {
                                // Start Device Flow Button
                                Button(
                                    onClick = { viewModel.startOAuthDeviceFlow() },
                                    enabled = authState != AuthState.INITIATING_DEVICE_FLOW,
                                    colors = ButtonDefaults.buttonColors(containerColor = AppPrimary),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("start_device_oauth_btn")
                                ) {
                                    if (authState == AuthState.INITIATING_DEVICE_FLOW) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Requesting Code...")
                                    } else {
                                        Icon(Icons.Default.VpnKey, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Start GitHub Device Authorization")
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        // Personal Access Token Tab
                        Column(
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Authenticate using a GitHub Personal Access Token (PAT) with 'read:user' and 'repo' scopes:",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )

                            OutlinedTextField(
                                value = patInput,
                                onValueChange = { patInput = it },
                                placeholder = { Text("ghp_ or github_pat_...", color = TextMuted) },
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
                                    .testTag("oauth_pat_input")
                            )

                            Button(
                                onClick = { viewModel.loginWithPersonalAccessToken(patInput) },
                                enabled = patInput.isNotBlank() && authState != AuthState.POLLING_TOKEN,
                                colors = ButtonDefaults.buttonColors(containerColor = AppPrimary),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("oauth_validate_pat_btn")
                            ) {
                                if (authState == AuthState.POLLING_TOKEN) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Validating...")
                                } else {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Validate & Link Account")
                                }
                            }

                            TextButton(
                                onClick = {
                                    val intent = Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://github.com/settings/tokens/new?description=AppStore&scopes=read:user,repo,gist")
                                    )
                                    context.startActivity(intent)
                                },
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            ) {
                                Text("Generate a Token on GitHub", color = AppPrimary, fontSize = 13.sp)
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.Default.OpenInNew, contentDescription = null, tint = AppPrimary, modifier = Modifier.size(14.dp))
                            }
                        }
                    }

                    2 -> {
                        // Quick Demo Account Tab
                        Column(
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Instantly explore GitHub account linking, collection curation, and star synchronizing using a pre-configured developer demo account:",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )

                            Surface(
                                color = AppSurfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, AppBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(AppPrimary.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Star, contentDescription = null, tint = AppPrimary)
                                    }
                                    Column {
                                        Text("Developer Demo Account", style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                                        Text("@octocat · San Francisco, CA", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                }
                            }

                            Button(
                                onClick = { viewModel.loginWithDemoAccount() },
                                colors = ButtonDefaults.buttonColors(containerColor = AppSuccess),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("oauth_demo_login_btn")
                            ) {
                                Icon(Icons.Default.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Connect Demo Account Now")
                            }
                        }
                    }
                }
            }
        }
    }
}
