package com.example.appstore

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.appstore.ui.MainViewModel
import com.example.appstore.ui.screens.*
import com.example.appstore.ui.theme.AppBackground
import com.example.appstore.ui.theme.AppBorder
import com.example.appstore.ui.theme.AppStoreTheme
import com.example.appstore.ui.theme.AppSurface
import com.example.appstore.ui.theme.TextPrimary
import com.example.appstore.ui.theme.TextSecondary

enum class NavItem(
    val route: String,
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    Browse("browse", "Browse", Icons.Filled.Explore, Icons.Outlined.Explore),
    Search("search", "Search", Icons.Filled.Search, Icons.Outlined.Search),
    Installed("installed", "Installed", Icons.Filled.Download, Icons.Outlined.Download),
    Terminal("terminal", "Terminal", Icons.Filled.Terminal, Icons.Outlined.Terminal),
    Settings("settings", "Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
}

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleAuthIntent(intent)

        setContent {
            AppStoreTheme {
                MainAppStructure(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleAuthIntent(intent)
    }

    private fun handleAuthIntent(intent: Intent?) {
        val uri = intent?.data ?: return
        if (uri.scheme == "appstore" && uri.host == "oauth-callback") {
            val code = uri.getQueryParameter("code")
            val state = uri.getQueryParameter("state")
            if (!code.isNullOrBlank()) {
                viewModel.handleWebOAuthRedirect(code, state)
            }
        }
    }
}

@Composable
fun MainAppStructure(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val showBottomBar = currentRoute in NavItem.entries.map { it.route }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = AppSurface,
                    contentColor = TextPrimary,
                    tonalElevation = NavigationBarDefaults.Elevation
                ) {
                    NavItem.entries.forEach { item ->
                        val selected = currentRoute == item.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.title
                                )
                            },
                            label = { Text(item.title) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = TextPrimary,
                                unselectedIconColor = TextSecondary,
                                selectedTextColor = TextPrimary,
                                unselectedTextColor = TextSecondary,
                                indicatorColor = AppBorder
                            ),
                            modifier = Modifier.testTag("nav_${item.route}")
                        )
                    }
                }
            }
        },
        containerColor = AppBackground
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = NavItem.Browse.route,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable(NavItem.Browse.route) {
                BrowseScreen(
                    viewModel = viewModel,
                    onNavigateToDetail = { owner, repo ->
                        navController.navigate("app/$owner/$repo")
                    },
                    onNavigateToSettings = {
                        navController.navigate(NavItem.Settings.route)
                    }
                )
            }

            composable(NavItem.Search.route) {
                SearchScreen(
                    viewModel = viewModel,
                    onNavigateToDetail = { owner, repo ->
                        navController.navigate("app/$owner/$repo")
                    }
                )
            }

            composable(NavItem.Installed.route) {
                InstalledScreen(
                    viewModel = viewModel,
                    onNavigateToDetail = { owner, repo ->
                        navController.navigate("app/$owner/$repo")
                    },
                    onNavigateToBrowse = {
                        navController.navigate(NavItem.Browse.route)
                    },
                    onNavigateToTerminal = {
                        navController.navigate(NavItem.Terminal.route)
                    }
                )
            }

            composable(NavItem.Terminal.route) {
                TerminalScreen(viewModel = viewModel)
            }

            composable(NavItem.Settings.route) {
                SettingsScreen(viewModel = viewModel)
            }

            composable(
                route = "app/{owner}/{repo}",
                arguments = listOf(
                    navArgument("owner") { type = NavType.StringType },
                    navArgument("repo") { type = NavType.StringType }
                )
            ) { backStackEntry ->
                val owner = backStackEntry.arguments?.getString("owner") ?: ""
                val repo = backStackEntry.arguments?.getString("repo") ?: ""
                AppDetailScreen(
                    owner = owner,
                    repo = repo,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onNavigateToTerminal = {
                        navController.navigate(NavItem.Terminal.route)
                    }
                )
            }
        }
    }
}
