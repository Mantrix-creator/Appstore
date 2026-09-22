package com.example.appstore.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.appstore.data.api.GitHubApiService
import com.example.appstore.data.auth.GitHubOAuthService
import com.example.appstore.data.db.AppBatteryEntity
import com.example.appstore.data.db.AppCollectionEntity
import com.example.appstore.data.db.AppDatabase
import com.example.appstore.data.db.AppInstallHistoryEntity
import com.example.appstore.data.db.AppPermissionEntity
import com.example.appstore.data.db.CollectionItemEntity
import com.example.appstore.data.db.InstalledAppEntity
import com.example.appstore.data.models.*
import com.example.appstore.data.preferences.UserPreferences
import com.example.appstore.data.repository.AppRepository
import com.example.appstore.data.sandbox.SandboxEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    val userPreferences = UserPreferences(application)
    private var apiService = GitHubApiService.create(userPreferences)
    private val database = AppDatabase.getDatabase(application)
    private val repository = AppRepository(application, apiService, database)
    val oauthService = GitHubOAuthService(application, userPreferences)

    // Sandboxed CLI Environment Engine
    val sandboxEngine = SandboxEngine()

    // GitHub User & Auth State
    private val _currentUser = MutableStateFlow<GitHubUser?>(
        if (userPreferences.isAccountLinked) {
            GitHubUser(
                login = userPreferences.githubUserLogin ?: "",
                name = userPreferences.githubUserName,
                avatarUrl = userPreferences.githubUserAvatar,
                bio = userPreferences.githubUserBio,
                email = userPreferences.githubUserEmail
            )
        } else null
    )
    val currentUser: StateFlow<GitHubUser?> = _currentUser.asStateFlow()

    private val _isAccountLinked = MutableStateFlow(userPreferences.isAccountLinked)
    val isAccountLinked: StateFlow<Boolean> = _isAccountLinked.asStateFlow()

    private val _authState = MutableStateFlow(AuthState.IDLE)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _deviceCodeResponse = MutableStateFlow<GitHubDeviceCodeResponse?>(null)
    val deviceCodeResponse: StateFlow<GitHubDeviceCodeResponse?> = _deviceCodeResponse.asStateFlow()

    private val _authStatusMessage = MutableStateFlow<String?>(null)
    val authStatusMessage: StateFlow<String?> = _authStatusMessage.asStateFlow()

    private var oauthPollingJob: Job? = null

    // Collections State
    private val _collections = MutableStateFlow<List<AppCollectionEntity>>(emptyList())
    val collections: StateFlow<List<AppCollectionEntity>> = _collections.asStateFlow()

    private val _allCollectionItems = MutableStateFlow<List<CollectionItemEntity>>(emptyList())
    val allCollectionItems: StateFlow<List<CollectionItemEntity>> = _allCollectionItems.asStateFlow()

    private val _isSyncingStars = MutableStateFlow(false)
    val isSyncingStars: StateFlow<Boolean> = _isSyncingStars.asStateFlow()

    private val _syncMessage = MutableStateFlow<String?>(null)
    val syncMessage: StateFlow<String?> = _syncMessage.asStateFlow()

    // Fetch Method State
    private val _fetchMethod = MutableStateFlow(FetchMethod.fromId(userPreferences.fetchMethod))
    val fetchMethod: StateFlow<FetchMethod> = _fetchMethod.asStateFlow()

    // Terminal Theme State
    private val _terminalTheme = MutableStateFlow(userPreferences.terminalTheme)
    val terminalTheme: StateFlow<String> = _terminalTheme.asStateFlow()

    // Pull-to-refresh & Loading State
    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    // Browse State
    private val _browseApps = MutableStateFlow<List<ResolvedApp>?>(null)
    val browseApps: StateFlow<List<ResolvedApp>?> = _browseApps.asStateFlow()

    private val _browseError = MutableStateFlow<String?>(null)
    val browseError: StateFlow<String?> = _browseError.asStateFlow()

    private val _selectedCategory = MutableStateFlow("all")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _selectedPlatform = MutableStateFlow(com.example.appstore.data.models.TargetPlatform.ALL)
    val selectedPlatform: StateFlow<com.example.appstore.data.models.TargetPlatform> = _selectedPlatform.asStateFlow()

    // Search State
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchResults = MutableStateFlow<List<ResolvedApp>?>(null)
    val searchResults: StateFlow<List<ResolvedApp>?> = _searchResults.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _searchError = MutableStateFlow<String?>(null)
    val searchError: StateFlow<String?> = _searchError.asStateFlow()

    private var searchJob: Job? = null

    // Installed Apps State
    private val _installedApps = MutableStateFlow<List<InstalledAppEntity>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppEntity>> = _installedApps.asStateFlow()

    // App Permissions State
    private val _appPermissions = MutableStateFlow<List<AppPermissionEntity>>(emptyList())
    val appPermissions: StateFlow<List<AppPermissionEntity>> = _appPermissions.asStateFlow()

    // Progress State by Slug
    private val _installProgressMap = MutableStateFlow<Map<String, InstallProgress>>(emptyMap())
    val installProgressMap: StateFlow<Map<String, InstallProgress>> = _installProgressMap.asStateFlow()

    // Settings / Token / Quota
    private val _githubToken = MutableStateFlow(userPreferences.githubToken)
    val githubToken: StateFlow<String?> = _githubToken.asStateFlow()

    private val _rateLimit = MutableStateFlow<RateLimit?>(null)
    val rateLimit: StateFlow<RateLimit?> = _rateLimit.asStateFlow()

    // App Detail State
    private val _selectedApp = MutableStateFlow<ResolvedApp?>(null)
    val selectedApp: StateFlow<ResolvedApp?> = _selectedApp.asStateFlow()

    private val _readmeText = MutableStateFlow<String?>(null)
    val readmeText: StateFlow<String?> = _readmeText.asStateFlow()

    private val _versionHistory = MutableStateFlow<List<GitHubRelease>>(emptyList())
    val versionHistory: StateFlow<List<GitHubRelease>> = _versionHistory.asStateFlow()

    private val _isLoadingHistory = MutableStateFlow(false)
    val isLoadingHistory: StateFlow<Boolean> = _isLoadingHistory.asStateFlow()

    private val _detailError = MutableStateFlow<String?>(null)
    val detailError: StateFlow<String?> = _detailError.asStateFlow()

    // Battery Usage Monitor State
    val systemBatteryInfo: StateFlow<SystemBatteryInfo> = repository.batteryManager.systemBatteryInfo
    val batteryTimeframe: StateFlow<BatteryTimeframe> = repository.batteryManager.selectedTimeframe

    private val _appBatteryProfiles = MutableStateFlow<List<AppBatteryEntity>>(emptyList())
    val appBatteryProfiles: StateFlow<List<AppBatteryEntity>> = _appBatteryProfiles.asStateFlow()

    private val _appBatteryUsages = MutableStateFlow<List<AppBatteryUsage>>(emptyList())
    val appBatteryUsages: StateFlow<List<AppBatteryUsage>> = _appBatteryUsages.asStateFlow()

    // Install History State
    private val _installHistory = MutableStateFlow<List<AppInstallHistoryEntity>>(emptyList())
    val installHistory: StateFlow<List<AppInstallHistoryEntity>> = _installHistory.asStateFlow()

    init {
        loadRegistryApps()
        observeInstalledApps()
        observeAppPermissions()
        observeBatteryProfiles()
        observeInstallHistory()
        observeCollections()
        initializeDefaultCollections()
    }

    private fun initializeDefaultCollections() {
        viewModelScope.launch {
            repository.ensureDefaultCollections()
        }
    }

    private fun observeCollections() {
        viewModelScope.launch {
            repository.collectionsFlow.collectLatest { list ->
                _collections.value = list
            }
        }
        viewModelScope.launch {
            repository.allCollectionItemsFlow.collectLatest { items ->
                _allCollectionItems.value = items
            }
        }
    }

    private fun observeInstallHistory() {
        viewModelScope.launch {
            repository.installHistoryFlow.collectLatest { historyList ->
                _installHistory.value = historyList
            }
        }
    }

    fun clearInstallHistory() {
        viewModelScope.launch {
            repository.clearInstallHistory()
        }
    }

    fun deleteInstallHistoryItem(id: Long) {
        viewModelScope.launch {
            repository.deleteInstallHistoryItem(id)
        }
    }

    private fun observeBatteryProfiles() {
        viewModelScope.launch {
            repository.appBatteryProfilesFlow.collectLatest { profiles ->
                _appBatteryProfiles.value = profiles
                recalculateBatteryUsages()
            }
        }
    }

    private fun recalculateBatteryUsages() {
        _appBatteryUsages.value = repository.batteryManager.calculateAppBatteryUsages(
            installedApps = _installedApps.value,
            profiles = _appBatteryProfiles.value,
            timeframe = repository.batteryManager.selectedTimeframe.value
        )
    }

    fun refreshBatteryTelemetry() {
        repository.batteryManager.refreshTelemetry()
        recalculateBatteryUsages()
    }

    fun setBatteryTimeframe(timeframe: BatteryTimeframe) {
        repository.batteryManager.setTimeframe(timeframe)
        recalculateBatteryUsages()
    }

    fun setBatteryOptimizationMode(slug: String, mode: String) {
        viewModelScope.launch {
            repository.setBatteryOptimizationMode(slug, mode)
        }
    }

    fun toggleDeepSleep(slug: String) {
        viewModelScope.launch {
            repository.toggleDeepSleep(slug)
        }
    }

    fun optimizeAllBatteryApps() {
        viewModelScope.launch {
            repository.optimizeAllBatteryApps()
        }
    }

    private fun observeAppPermissions() {
        viewModelScope.launch {
            repository.appPermissionsFlow.collectLatest { list ->
                _appPermissions.value = list
            }
        }
    }

    fun updatePermission(slug: String, storage: Boolean, camera: Boolean, network: Boolean) {
        viewModelScope.launch {
            repository.updateAppPermission(
                AppPermissionEntity(
                    slug = slug,
                    storageGranted = storage,
                    cameraGranted = camera,
                    networkGranted = network,
                    lastUpdated = System.currentTimeMillis()
                )
            )
        }
    }

    fun revokeAllPermissions(slug: String) {
        viewModelScope.launch {
            repository.updateAppPermission(
                AppPermissionEntity(
                    slug = slug,
                    storageGranted = false,
                    cameraGranted = false,
                    networkGranted = false,
                    lastUpdated = System.currentTimeMillis()
                )
            )
        }
    }

    fun resetDefaultPermissions(slug: String) {
        viewModelScope.launch {
            repository.updateAppPermission(
                AppPermissionEntity(
                    slug = slug,
                    storageGranted = true,
                    cameraGranted = false,
                    networkGranted = true,
                    lastUpdated = System.currentTimeMillis()
                )
            )
        }
    }

    fun revokeAllPermissionsGlobally() {
        viewModelScope.launch {
            _installedApps.value.forEach { app ->
                repository.updateAppPermission(
                    AppPermissionEntity(
                        slug = app.slug,
                        storageGranted = false,
                        cameraGranted = false,
                        networkGranted = false,
                        lastUpdated = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun grantRecommendedPermissionsGlobally() {
        viewModelScope.launch {
            _installedApps.value.forEach { app ->
                repository.updateAppPermission(
                    AppPermissionEntity(
                        slug = app.slug,
                        storageGranted = true,
                        cameraGranted = false,
                        networkGranted = true,
                        lastUpdated = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun updateRateLimit() {
        _rateLimit.value = GitHubApiService.lastRateLimit
    }

    fun setFetchMethod(method: FetchMethod) {
        userPreferences.fetchMethod = method.id
        _fetchMethod.value = method
        loadRegistryApps()
    }

    fun refresh() {
        loadRegistryApps(isRefresh = true)
    }

    fun loadRegistryApps(isRefresh: Boolean = false) {
        viewModelScope.launch {
            if (isRefresh) {
                _isRefreshing.value = true
            }
            _browseError.value = null
            try {
                val method = _fetchMethod.value
                val manifests = repository.listRegistryManifests(method)
                val resolved = repository.resolveAll(manifests, method)
                _browseApps.value = resolved
                updateRateLimit()
            } catch (e: Exception) {
                _browseError.value = e.message ?: "Failed to load registry apps"
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    fun setCategory(category: String) {
        _selectedCategory.value = category
    }

    fun setPlatform(platform: com.example.appstore.data.models.TargetPlatform) {
        _selectedPlatform.value = platform
    }

    private fun observeInstalledApps() {
        viewModelScope.launch {
            repository.installedAppsFlow.collectLatest { list ->
                _installedApps.value = list
                recalculateBatteryUsages()
            }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
        searchJob?.cancel()

        if (query.isBlank()) {
            _searchResults.value = null
            _isSearching.value = false
            return
        }

        searchJob = viewModelScope.launch {
            delay(400) // Debounce
            _isSearching.value = true
            _searchError.value = null
            try {
                val results = repository.searchApps(query)
                _searchResults.value = results
                updateRateLimit()
            } catch (e: Exception) {
                _searchError.value = e.message ?: "Search failed"
            } finally {
                _isSearching.value = false
            }
        }
    }

    fun loadAppDetail(owner: String, repoName: String) {
        viewModelScope.launch {
            _selectedApp.value = null
            _readmeText.value = null
            _versionHistory.value = emptyList()
            _isLoadingHistory.value = true
            _detailError.value = null

            try {
                val method = _fetchMethod.value
                val slug = "$owner-$repoName".lowercase().replace(Regex("[^a-z0-9-]"), "-")
                val manifestFromRegistry = repository.getRegistryManifest(slug, method)
                val manifest = manifestFromRegistry ?: repository.virtualManifest("$owner/$repoName")

                val resolved = repository.resolveApp(manifest, method)
                _selectedApp.value = resolved

                val readme = repository.getReadme(owner, repoName, resolved.github.defaultBranch)
                _readmeText.value = readme

                try {
                    val history = repository.getVersionHistory(owner, repoName, method)
                    _versionHistory.value = if (history.isNotEmpty()) history else listOfNotNull(resolved.latestRelease)
                } catch (e: Exception) {
                    _versionHistory.value = listOfNotNull(resolved.latestRelease)
                }

                updateRateLimit()
            } catch (e: Exception) {
                _detailError.value = e.message ?: "Failed to load app details"
            } finally {
                _isLoadingHistory.value = false
            }
        }
    }

    fun installApp(app: ResolvedApp, downloadUrl: String, kind: String, installTarget: InstallTarget = InstallTarget.SANDBOX) {
        viewModelScope.launch {
            repository.installAppFlow(app, downloadUrl, kind, installTarget.name.lowercase()).collect { progress ->
                _installProgressMap.value = _installProgressMap.value.toMutableMap().apply {
                    put(app.slug, progress)
                }
            }
        }
    }

    fun installApp(app: ResolvedApp, downloadUrl: String, kind: String, installTarget: String) {
        val target = try {
            InstallTarget.valueOf(installTarget.uppercase())
        } catch (e: Exception) {
            InstallTarget.SANDBOX
        }
        installApp(app, downloadUrl, kind, target)
    }

    fun installBySlug(slug: String, installTarget: InstallTarget = InstallTarget.SANDBOX) {
        viewModelScope.launch {
            try {
                val method = _fetchMethod.value
                val manifest = repository.getRegistryManifest(slug, method) ?: repository.virtualManifest(slug)
                val resolved = repository.resolveApp(manifest, method)
                val asset = resolved.latestRelease?.assets?.firstOrNull {
                    it.name.endsWith(".tar.gz") || it.name.endsWith(".zip") || it.name.endsWith(".apk")
                } ?: resolved.latestRelease?.assets?.firstOrNull()
                val url = asset?.browserDownloadUrl ?: "https://github.com/${resolved.repo}/releases"
                installApp(resolved, url, if (url.endsWith(".apk")) "apk" else "binary", installTarget)
            } catch (e: Exception) {
                // Ignore failure
            }
        }
    }

    fun uninstallApp(slug: String) {
        viewModelScope.launch {
            repository.uninstallApp(slug)
            _installProgressMap.value = _installProgressMap.value.toMutableMap().apply {
                remove(slug)
            }
        }
    }

    fun setToken(token: String?) {
        userPreferences.githubToken = token
        _githubToken.value = token
        // Re-create API service with new token
        apiService = GitHubApiService.create(userPreferences)
    }

    fun setTerminalTheme(theme: String) {
        userPreferences.terminalTheme = theme
        _terminalTheme.value = theme
    }

    // ==========================================
    // GitHub OAuth & Account Operations
    // ==========================================

    fun startOAuthDeviceFlow() {
        oauthPollingJob?.cancel()
        _authState.value = AuthState.INITIATING_DEVICE_FLOW
        _authError.value = null
        _authStatusMessage.value = "Requesting device code from GitHub..."

        viewModelScope.launch {
            val result = oauthService.requestDeviceCode()
            result.onSuccess { response ->
                _deviceCodeResponse.value = response
                _authState.value = AuthState.AWAITING_USER_CONFIRMATION
                _authStatusMessage.value = "Waiting for verification on GitHub..."

                // Begin background polling
                oauthPollingJob = viewModelScope.launch {
                    val pollResult = oauthService.pollForDeviceToken(
                        deviceCode = response.deviceCode,
                        intervalSeconds = response.interval,
                        expiresInSeconds = response.expiresIn,
                        onStatusUpdate = { msg -> _authStatusMessage.value = msg }
                    )
                    pollResult.onSuccess { token ->
                        handleSuccessfulToken(token)
                    }.onFailure { error ->
                        _authState.value = AuthState.ERROR
                        _authError.value = error.message ?: "Authentication failed"
                    }
                }
            }.onFailure { error ->
                _authState.value = AuthState.ERROR
                _authError.value = error.message ?: "Failed to initiate device authorization"
            }
        }
    }

    fun handleWebOAuthRedirect(code: String, clientSecret: String? = null) {
        _authState.value = AuthState.POLLING_TOKEN
        _authStatusMessage.value = "Exchanging OAuth authorization code..."
        viewModelScope.launch {
            val result = oauthService.exchangeWebOAuthCode(code, clientSecret)
            result.onSuccess { token ->
                handleSuccessfulToken(token)
            }.onFailure { error ->
                _authState.value = AuthState.ERROR
                _authError.value = error.message ?: "Failed to exchange OAuth code"
            }
        }
    }

    fun loginWithPersonalAccessToken(token: String) {
        if (token.isBlank()) return
        _authState.value = AuthState.POLLING_TOKEN
        _authStatusMessage.value = "Validating token with GitHub API..."
        _authError.value = null

        viewModelScope.launch {
            handleSuccessfulToken(token.trim())
        }
    }

    fun loginWithDemoAccount() {
        val demoUser = oauthService.loginWithDemoAccount()
        setToken("ghp_demo_mock_token_for_offline_testing")
        _currentUser.value = demoUser
        _isAccountLinked.value = true
        _authState.value = AuthState.AUTHENTICATED
        _authError.value = null
        _authStatusMessage.value = "Signed in as demo account @${demoUser.login}"
        updateRateLimit()
    }

    private suspend fun handleSuccessfulToken(token: String) {
        setToken(token)
        val profileResult = oauthService.fetchUserProfile(token)
        profileResult.onSuccess { user ->
            _currentUser.value = user
            _isAccountLinked.value = true
            _authState.value = AuthState.AUTHENTICATED
            _authError.value = null
            _authStatusMessage.value = "Successfully linked GitHub account: ${user.login}"
            updateRateLimit()
            // Proactively sync user's starred repos into Favorites & Starred collection
            syncGitHubStarred()
        }.onFailure { error ->
            // Token might be valid but profile call failed or rate limit
            _isAccountLinked.value = true
            _currentUser.value = GitHubUser(
                login = userPreferences.githubUserLogin ?: "GitHub User",
                name = userPreferences.githubUserName
            )
            _authState.value = AuthState.AUTHENTICATED
            updateRateLimit()
        }
    }

    fun cancelOAuthFlow() {
        oauthPollingJob?.cancel()
        _authState.value = AuthState.IDLE
        _deviceCodeResponse.value = null
        _authError.value = null
        _authStatusMessage.value = null
    }

    fun unlinkGitHubAccount() {
        oauthPollingJob?.cancel()
        oauthService.signOut()
        setToken(null)
        _currentUser.value = null
        _isAccountLinked.value = false
        _authState.value = AuthState.IDLE
        _deviceCodeResponse.value = null
        _authError.value = null
        _authStatusMessage.value = null
        updateRateLimit()
    }

    // ==========================================
    // Collections Management Operations
    // ==========================================

    fun createCollection(name: String, description: String, iconName: String = "star", colorHex: Long = 0xFF4F46E5) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createCollection(
                name = name.trim(),
                description = description.trim(),
                iconName = iconName,
                colorHex = colorHex
            )
        }
    }

    fun updateCollection(collection: AppCollectionEntity) {
        viewModelScope.launch {
            repository.updateCollection(collection)
        }
    }

    fun deleteCollection(collectionId: Long) {
        viewModelScope.launch {
            repository.deleteCollection(collectionId)
        }
    }

    fun addAppToCollection(collectionId: Long, app: ResolvedApp) {
        viewModelScope.launch {
            repository.addAppToCollection(collectionId, app)
        }
    }

    fun removeAppFromCollection(collectionId: Long, appSlug: String) {
        viewModelScope.launch {
            repository.removeAppFromCollection(collectionId, appSlug)
        }
    }

    fun toggleAppInCollection(collectionId: Long, app: ResolvedApp) {
        viewModelScope.launch {
            repository.toggleAppInCollection(collectionId, app)
        }
    }

    fun getItemsForCollection(collectionId: Long): Flow<List<CollectionItemEntity>> {
        return repository.getItemsForCollection(collectionId)
    }

    fun getCollectionIdsForApp(appSlug: String): Flow<List<Long>> {
        return repository.getCollectionIdsForApp(appSlug)
    }

    fun syncGitHubStarred() {
        viewModelScope.launch {
            _isSyncingStars.value = true
            _syncMessage.value = "Synchronizing starred repositories from GitHub..."
            val count = repository.syncGitHubStarred()
            _isSyncingStars.value = false
            _syncMessage.value = if (count > 0) "Synced $count repositories to Favorites" else "Stars up to date"
            delay(3000)
            _syncMessage.value = null
        }
    }

    fun exportCollection(collectionId: Long, onResult: (String) -> Unit) {
        viewModelScope.launch {
            val md = repository.exportCollectionAsMarkdown(collectionId)
            onResult(md)
        }
    }
}
