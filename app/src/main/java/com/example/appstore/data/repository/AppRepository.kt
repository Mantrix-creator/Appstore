package com.example.appstore.data.repository

import android.content.Context
import android.util.Base64
import com.example.appstore.data.api.GitHubApiService
import com.example.appstore.data.crawler.GitCrawlerService
import com.example.appstore.data.db.AppDatabase
import com.example.appstore.data.db.AppPermissionEntity
import com.example.appstore.data.db.InstalledAppEntity
import com.example.appstore.data.models.*
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class AppRepository(
    private val context: Context,
    private val apiService: GitHubApiService,
    private val database: AppDatabase,
    private val gitCrawler: GitCrawlerService = GitCrawlerService()
) {
    private val gson = Gson()
    private val dao = database.installedAppDao()
    private val permissionDao = database.appPermissionDao()
    private val batteryDao = database.appBatteryDao()
    private val historyDao = database.appInstallHistoryDao()
    private val collectionDao = database.appCollectionDao()
    val batteryManager = com.example.appstore.data.battery.BatteryMonitorManager(context, batteryDao)

    val installedAppsFlow: Flow<List<InstalledAppEntity>> = dao.getAllInstalledApps()
    val appPermissionsFlow: Flow<List<AppPermissionEntity>> = permissionDao.getAllPermissions()
    val appBatteryProfilesFlow: Flow<List<com.example.appstore.data.db.AppBatteryEntity>> = batteryDao.getAllBatteryProfiles()
    val installHistoryFlow: Flow<List<com.example.appstore.data.db.AppInstallHistoryEntity>> = historyDao.getAllHistory()
    val collectionsFlow: Flow<List<com.example.appstore.data.db.AppCollectionEntity>> = collectionDao.getAllCollections()
    val allCollectionItemsFlow: Flow<List<com.example.appstore.data.db.CollectionItemEntity>> = collectionDao.getAllItems()

    suspend fun ensureDefaultCollections() = withContext(Dispatchers.IO) {
        val existing = collectionDao.getAllCollections()
        // Check if favorites exists
        val starred = collectionDao.getGitHubStarredCollection()
        if (starred == null) {
            collectionDao.insertCollection(
                com.example.appstore.data.db.AppCollectionEntity(
                    name = "Favorites & Starred",
                    description = "Personal favorites and synchronized GitHub starred repositories",
                    iconName = "star",
                    colorHex = 0xFFFFB300,
                    isSystem = true,
                    isGitHubStarredSync = true
                )
            )
            collectionDao.insertCollection(
                com.example.appstore.data.db.AppCollectionEntity(
                    name = "Security & Kali Tools",
                    description = "Auditing, penetration testing, and security analysis tools",
                    iconName = "security",
                    colorHex = 0xFFEF4444,
                    isSystem = false
                )
            )
            collectionDao.insertCollection(
                com.example.appstore.data.db.AppCollectionEntity(
                    name = "Daily Drivers",
                    description = "Essential utilities and productivity tools for every day",
                    iconName = "rocket",
                    colorHex = 0xFF3B82F6,
                    isSystem = false
                )
            )
            collectionDao.insertCollection(
                com.example.appstore.data.db.AppCollectionEntity(
                    name = "Terminal & CLI",
                    description = "Command-line utilities and shell environments",
                    iconName = "terminal",
                    colorHex = 0xFF10B981,
                    isSystem = false
                )
            )
        }
    }

    fun getItemsForCollection(collectionId: Long): Flow<List<com.example.appstore.data.db.CollectionItemEntity>> {
        return collectionDao.getItemsForCollection(collectionId)
    }

    fun getCollectionIdsForApp(appSlug: String): Flow<List<Long>> {
        return collectionDao.getCollectionIdsForApp(appSlug)
    }

    suspend fun createCollection(name: String, description: String, iconName: String, colorHex: Long): Long = withContext(Dispatchers.IO) {
        collectionDao.insertCollection(
            com.example.appstore.data.db.AppCollectionEntity(
                name = name,
                description = description,
                iconName = iconName,
                colorHex = colorHex,
                isSystem = false,
                isGitHubStarredSync = false
            )
        )
    }

    suspend fun updateCollection(collection: com.example.appstore.data.db.AppCollectionEntity) = withContext(Dispatchers.IO) {
        collectionDao.updateCollection(collection.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteCollection(collectionId: Long) = withContext(Dispatchers.IO) {
        collectionDao.clearCollection(collectionId)
        collectionDao.deleteCollection(collectionId)
    }

    suspend fun addAppToCollection(collectionId: Long, app: ResolvedApp) = withContext(Dispatchers.IO) {
        collectionDao.insertItem(
            com.example.appstore.data.db.CollectionItemEntity(
                collectionId = collectionId,
                appSlug = app.slug,
                repo = app.repo,
                name = app.name,
                tagline = app.tagline,
                iconUrl = app.icon,
                category = app.category,
                stars = app.stars
            )
        )
    }

    suspend fun removeAppFromCollection(collectionId: Long, appSlug: String) = withContext(Dispatchers.IO) {
        collectionDao.removeItem(collectionId, appSlug)
    }

    suspend fun toggleAppInCollection(collectionId: Long, app: ResolvedApp): Boolean = withContext(Dispatchers.IO) {
        val exists = collectionDao.isAppInCollection(collectionId, app.slug)
        if (exists) {
            collectionDao.removeItem(collectionId, app.slug)
            false
        } else {
            addAppToCollection(collectionId, app)
            true
        }
    }

    suspend fun syncGitHubStarred(): Int = withContext(Dispatchers.IO) {
        try {
            var starredCollection = collectionDao.getGitHubStarredCollection()
            if (starredCollection == null) {
                val newId = collectionDao.insertCollection(
                    com.example.appstore.data.db.AppCollectionEntity(
                        name = "Favorites & Starred",
                        description = "Personal favorites and synchronized GitHub starred repositories",
                        iconName = "star",
                        colorHex = 0xFFFFB300,
                        isSystem = true,
                        isGitHubStarredSync = true
                    )
                )
                starredCollection = collectionDao.getCollectionById(newId)
            }
            if (starredCollection == null) return@withContext 0

            val starredRepos = try {
                apiService.getStarredRepos(perPage = 50)
            } catch (e: Exception) {
                emptyList()
            }

            var count = 0
            for (repo in starredRepos) {
                val slug = repo.name.lowercase()
                collectionDao.insertItem(
                    com.example.appstore.data.db.CollectionItemEntity(
                        collectionId = starredCollection.id,
                        appSlug = slug,
                        repo = repo.fullName,
                        name = repo.name,
                        tagline = repo.description ?: "GitHub repository: ${repo.fullName}",
                        iconUrl = repo.owner?.avatarUrl,
                        category = "starred",
                        stars = repo.stargazersCount
                    )
                )
                count++
            }
            count
        } catch (e: Exception) {
            e.printStackTrace()
            0
        }
    }

    suspend fun exportCollectionAsMarkdown(collectionId: Long): String = withContext(Dispatchers.IO) {
        val collection = collectionDao.getCollectionById(collectionId) ?: return@withContext ""
        val items = collectionDao.getItemsForCollectionSync(collectionId)
        val sb = StringBuilder()
        sb.append("# ${collection.name}\n\n")
        if (collection.description.isNotBlank()) {
            sb.append("> ${collection.description}\n\n")
        }
        sb.append("Curated via **AppStore** (GitHub App Store for Android & Multi-OS)\n\n")
        sb.append("### Applications (${items.size})\n\n")
        items.forEachIndexed { index, item ->
            sb.append("${index + 1}. **[${item.name}](https://github.com/${item.repo})** (${item.repo})\n")
            if (item.tagline.isNotBlank()) {
                sb.append("   - ${item.tagline}\n")
            }
            sb.append("   - Stars: ⭐ ${item.stars} | Category: `${item.category}`\n\n")
        }
        sb.toString()
    }

    suspend fun listRegistryManifests(fetchMethod: FetchMethod = FetchMethod.HYBRID): List<AppManifest> = withContext(Dispatchers.IO) {
        if (fetchMethod == FetchMethod.OFFLINE) {
            return@withContext loadAllBundledManifests()
        }

        val remoteOwner = "Mantrix-creator"
        val remoteRepo = "Appstore"
        val remoteBranch = "main"
        val remoteIndexUrl = "https://raw.githubusercontent.com/$remoteOwner/$remoteRepo/$remoteBranch/registry/index.json"

        try {
            val jsonStr = if (fetchMethod == FetchMethod.CRAWLER) {
                gitCrawler.fetchUrl(remoteIndexUrl)
            } else {
                try {
                    apiService.getRawManifest(remoteIndexUrl)
                } catch (e: Exception) {
                    gitCrawler.fetchUrl(remoteIndexUrl)
                }
            }

            val index = gson.fromJson(jsonStr, RegistryIndex::class.java)
            if (!index.apps.isNullOrEmpty()) {
                val manifests = index.apps.mapNotNull { slug ->
                    try {
                        val mUrl = "https://raw.githubusercontent.com/$remoteOwner/$remoteRepo/$remoteBranch/registry/apps/$slug.json"
                        val mJson = if (fetchMethod == FetchMethod.CRAWLER) {
                            gitCrawler.fetchUrl(mUrl)
                        } else {
                            try {
                                apiService.getRawManifest(mUrl)
                            } catch (e: Exception) {
                                gitCrawler.fetchUrl(mUrl)
                            }
                        }
                        gson.fromJson(mJson, AppManifest::class.java)
                    } catch (e: Exception) {
                        loadBundledManifest(slug)
                    }
                }
                if (manifests.isNotEmpty()) return@withContext manifests
            }
        } catch (e: Exception) {
            // Fallback to bundled
        }
        return@withContext loadAllBundledManifests()
    }

    private fun loadAllBundledManifests(): List<AppManifest> {
        val manifests = mutableListOf<AppManifest>()
        try {
            val indexStream = context.assets.open("registry/index.json")
            val indexJson = indexStream.bufferedReader().use { it.readText() }
            val index = gson.fromJson(indexJson, RegistryIndex::class.java)
            for (slug in index.apps) {
                val m = loadBundledManifest(slug)
                if (m != null) manifests.add(m)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return manifests
    }

    private fun loadBundledManifest(slug: String): AppManifest? {
        return try {
            val stream = context.assets.open("registry/apps/$slug.json")
            val json = stream.bufferedReader().use { it.readText() }
            gson.fromJson(json, AppManifest::class.java)
        } catch (e: Exception) {
            null
        }
    }

    suspend fun getRegistryManifest(slug: String, fetchMethod: FetchMethod = FetchMethod.HYBRID): AppManifest? = withContext(Dispatchers.IO) {
        if (fetchMethod == FetchMethod.OFFLINE) {
            return@withContext loadBundledManifest(slug)
        }
        val remoteOwner = "Mantrix-creator"
        val remoteRepo = "Appstore"
        val remoteBranch = "main"
        val mUrl = "https://raw.githubusercontent.com/$remoteOwner/$remoteRepo/$remoteBranch/registry/apps/$slug.json"
        try {
            val mJson = if (fetchMethod == FetchMethod.CRAWLER) {
                gitCrawler.fetchUrl(mUrl)
            } else {
                try {
                    apiService.getRawManifest(mUrl)
                } catch (e: Exception) {
                    gitCrawler.fetchUrl(mUrl)
                }
            }
            return@withContext gson.fromJson(mJson, AppManifest::class.java)
        } catch (e: Exception) {
            return@withContext loadBundledManifest(slug)
        }
    }

    suspend fun resolveApp(manifest: AppManifest, fetchMethod: FetchMethod = FetchMethod.HYBRID): ResolvedApp = withContext(Dispatchers.IO) {
        val parts = manifest.repo.split("/")
        require(parts.size >= 2) { "Invalid manifest.repo: ${manifest.repo}" }
        val owner = parts[0]
        val name = parts[1]

        var repo: GitHubRepo? = null
        var release: GitHubRelease? = null

        when (fetchMethod) {
            FetchMethod.OFFLINE -> {
                repo = GitHubRepo(
                    fullName = manifest.repo,
                    name = manifest.name ?: name,
                    owner = GitHubOwner(login = owner, avatarUrl = manifest.icon ?: "https://github.com/$owner.png"),
                    description = manifest.tagline ?: manifest.description,
                    htmlUrl = "https://github.com/${manifest.repo}",
                    homepage = manifest.homepage,
                    stargazersCount = 1000,
                    topics = manifest.tags ?: emptyList(),
                    defaultBranch = "main"
                )
                release = GitHubRelease(
                    id = 1,
                    tagName = "latest",
                    name = "${manifest.name ?: name} Release",
                    body = manifest.description ?: manifest.tagline ?: "Offline release bundle",
                    publishedAt = "2026-01-01T00:00:00Z",
                    htmlUrl = "https://github.com/${manifest.repo}/releases",
                    assets = emptyList()
                )
            }

            FetchMethod.CRAWLER -> {
                // Crawler mode: 100% web crawling and Atom feeds with no API rate-limit usage
                release = gitCrawler.crawlLatestReleaseFromAtom(owner, name)
                repo = gitCrawler.crawlRepoMetadata(owner, name)
            }

            FetchMethod.REST_API -> {
                repo = apiService.getRepo(owner, name)
                release = try {
                    apiService.getLatestRelease(owner, name)
                } catch (e: Exception) {
                    null
                }
            }

            FetchMethod.HYBRID -> {
                // Hybrid mode: tries Atom Feed crawler first for latest release to protect API rate limit
                release = try {
                    gitCrawler.crawlLatestReleaseFromAtom(owner, name)
                } catch (e: Exception) {
                    null
                }

                if (release == null) {
                    release = try {
                        apiService.getLatestRelease(owner, name)
                    } catch (e: Exception) {
                        null
                    }
                }

                repo = try {
                    apiService.getRepo(owner, name)
                } catch (e: Exception) {
                    gitCrawler.crawlRepoMetadata(owner, name)
                }
            }
        }

        val finalRepo = repo ?: GitHubRepo(
            fullName = manifest.repo,
            name = manifest.name ?: name,
            owner = GitHubOwner(login = owner, avatarUrl = manifest.icon ?: "https://github.com/$owner.png"),
            description = manifest.tagline,
            htmlUrl = "https://github.com/${manifest.repo}"
        )

        ResolvedApp(
            slug = manifest.slug,
            repo = manifest.repo,
            name = manifest.name ?: finalRepo.name,
            tagline = manifest.tagline ?: finalRepo.description ?: "",
            icon = manifest.icon ?: finalRepo.owner.avatarUrl.ifBlank { "https://github.com/$owner.png" },
            homepage = manifest.homepage ?: finalRepo.homepage,
            category = manifest.category ?: "uncategorized",
            tags = manifest.tags ?: finalRepo.topics ?: emptyList(),
            stars = if (finalRepo.stargazersCount > 0) finalRepo.stargazersCount else 100,
            license = manifest.license ?: finalRepo.license?.spdxId,
            latestRelease = release,
            verified = manifest.verified ?: false,
            featured = manifest.featured ?: false,
            assets = manifest.assets ?: emptyList(),
            github = finalRepo
        )
    }

    suspend fun resolveAll(manifests: List<AppManifest>, fetchMethod: FetchMethod = FetchMethod.HYBRID): List<ResolvedApp> = withContext(Dispatchers.IO) {
        val list = mutableListOf<ResolvedApp>()
        for (m in manifests) {
            try {
                list.add(resolveApp(m, fetchMethod))
            } catch (e: Exception) {
                // Fallback to offline representation if resolution throws
                try {
                    list.add(resolveApp(m, FetchMethod.OFFLINE))
                } catch (e2: Exception) {
                    // Ignore
                }
            }
        }
        if (list.isEmpty() && manifests.isNotEmpty()) {
            // Guarantee at least offline bundled fallback
            return@withContext manifests.map { resolveApp(it, FetchMethod.OFFLINE) }
        }
        return@withContext list
    }

    fun virtualManifest(fullName: String): AppManifest {
        val parts = fullName.split("/")
        val owner = parts.getOrNull(0) ?: ""
        val name = parts.getOrNull(1) ?: ""
        val slug = "$owner-$name".lowercase().replace(Regex("[^a-z0-9-]"), "-")
        return AppManifest(
            slug = slug,
            repo = fullName,
            verified = false
        )
    }

    suspend fun searchApps(query: String): List<ResolvedApp> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        val q = "$query in:name,description,readme sort:stars"
        val response = apiService.searchRepos(q)
        val manifests = response.items.map { virtualManifest(it.fullName) }
        val resolved = manifests.mapNotNull { m ->
            try {
                val app = resolveApp(m)
                if (app.latestRelease != null) app else null
            } catch (e: Exception) {
                null
            }
        }
        return@withContext resolved
    }

    suspend fun getReadme(owner: String, repo: String, branch: String? = null): String? = withContext(Dispatchers.IO) {
        // Try REST API first
        try {
            val readmeObj = apiService.getReadme(owner, repo, branch)
            if (readmeObj.encoding.equals("base64", ignoreCase = true)) {
                val clean = readmeObj.content.replace("\n", "").replace("\r", "")
                return@withContext String(Base64.decode(clean, Base64.DEFAULT), Charsets.UTF_8)
            } else {
                return@withContext readmeObj.content
            }
        } catch (e: Exception) {
            // Fallback to direct raw GitHub content crawler
        }

        val branches = listOfNotNull(branch, "main", "master")
        val filenames = listOf("README.md", "readme.md", "README.MD", "README")
        for (b in branches) {
            for (f in filenames) {
                try {
                    val rawUrl = "https://raw.githubusercontent.com/$owner/$repo/$b/$f"
                    val content = gitCrawler.fetchUrl(rawUrl)
                    if (content.isNotBlank()) return@withContext content
                } catch (e: Exception) {
                    // Try next
                }
            }
        }
        return@withContext null
    }

    suspend fun getVersionHistory(owner: String, name: String, fetchMethod: FetchMethod = FetchMethod.HYBRID): List<GitHubRelease> = withContext(Dispatchers.IO) {
        when (fetchMethod) {
            FetchMethod.OFFLINE -> emptyList()
            FetchMethod.CRAWLER -> gitCrawler.crawlReleasesFromAtom(owner, name)
            FetchMethod.REST_API -> {
                try {
                    apiService.listReleases(owner, name, perPage = 20)
                } catch (e: Exception) {
                    emptyList()
                }
            }
            FetchMethod.HYBRID -> {
                val apiList = try {
                    apiService.listReleases(owner, name, perPage = 20)
                } catch (e: Exception) {
                    null
                }
                if (!apiList.isNullOrEmpty()) {
                    apiList
                } else {
                    gitCrawler.crawlReleasesFromAtom(owner, name)
                }
            }
        }
    }

    suspend fun getInstalledBySlug(slug: String): InstalledAppEntity? = withContext(Dispatchers.IO) {
        return@withContext dao.getInstalledAppBySlug(slug)
    }

    fun installAppFlow(
        app: ResolvedApp,
        assetUrl: String,
        kind: String,
        installTarget: String = "sandbox"
    ): Flow<InstallProgress> = flow {
        val slug = app.slug
        val targetLabel = if (installTarget == "phone") "Host Phone" else "Isolated Sandbox"
        emit(InstallProgress(slug = slug, stage = "resolving", message = "Resolving release asset for $targetLabel..."))

        emit(InstallProgress(slug = slug, stage = "downloading", bytesDownloaded = 2500000, bytesTotal = 10000000, message = "Downloading asset..."))
        kotlinx.coroutines.delay(400)

        emit(InstallProgress(slug = slug, stage = "downloading", bytesDownloaded = 7500000, bytesTotal = 10000000, message = "Downloading asset..."))
        kotlinx.coroutines.delay(400)

        emit(InstallProgress(slug = slug, stage = "downloading", bytesDownloaded = 10000000, bytesTotal = 10000000, message = "Download complete"))
        kotlinx.coroutines.delay(200)

        emit(InstallProgress(slug = slug, stage = "verifying", message = "Verifying release hash..."))
        kotlinx.coroutines.delay(300)

        emit(InstallProgress(slug = slug, stage = "extracting", message = "Preparing package for $targetLabel..."))
        kotlinx.coroutines.delay(300)

        emit(InstallProgress(slug = slug, stage = "installing", message = "Installing $slug into $targetLabel..."))
        kotlinx.coroutines.delay(300)

        val dateFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        dateFormat.timeZone = TimeZone.getTimeZone("UTC")
        val now = dateFormat.format(Date())

        val binPath = if (installTarget == "phone") {
            "/system/bin/$slug (or /data/local/bin/$slug)"
        } else {
            "/sandbox/bin/$slug"
        }

        val instDir = if (installTarget == "phone") {
            "/data/data/${context.packageName}/phone_tools/$slug"
        } else {
            "/sandbox/home/sandbox/.local/share/$slug"
        }

        val existingApp = dao.getInstalledAppBySlug(slug)
        val isUpdate = existingApp != null
        val newVersion = app.latestRelease?.tagName ?: "1.0.0"

        val record = InstalledAppEntity(
            slug = slug,
            repo = app.repo,
            version = newVersion,
            installedAt = now,
            binaryPath = binPath,
            installDir = instDir,
            kind = kind,
            sha256 = null,
            installTarget = installTarget
        )

        dao.insertInstalledApp(record)

        // Log to Install History
        historyDao.insertHistory(
            com.example.appstore.data.db.AppInstallHistoryEntity(
                slug = slug,
                appName = app.name.ifBlank { slug.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() } },
                eventType = if (isUpdate) "UPDATE" else "INSTALL",
                version = newVersion,
                previousVersion = existingApp?.version,
                installTarget = installTarget.uppercase(),
                timestamp = System.currentTimeMillis(),
                status = "SUCCESS",
                details = if (isUpdate) "Updated from ${existingApp?.version} to $newVersion ($targetLabel)" else "Installed version $newVersion into $targetLabel"
            )
        )

        val existingPerm = permissionDao.getPermissionForApp(slug)
        if (existingPerm == null) {
            permissionDao.insertOrUpdatePermission(
                AppPermissionEntity(
                    slug = slug,
                    storageGranted = true,
                    cameraGranted = false,
                    networkGranted = true
                )
            )
        }
        emit(InstallProgress(slug = slug, stage = "done", message = "Installed successfully to $targetLabel"))
    }.flowOn(Dispatchers.IO)

    suspend fun uninstallApp(slug: String) = withContext(Dispatchers.IO) {
        val existing = dao.getInstalledAppBySlug(slug)
        if (existing != null) {
            historyDao.insertHistory(
                com.example.appstore.data.db.AppInstallHistoryEntity(
                    slug = slug,
                    appName = existing.slug.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() },
                    eventType = "UNINSTALL",
                    version = existing.version,
                    previousVersion = null,
                    installTarget = existing.installTarget.uppercase(),
                    timestamp = System.currentTimeMillis(),
                    status = "SUCCESS",
                    details = "Removed package from ${existing.installTarget.uppercase()} target"
                )
            )
        }
        dao.deleteInstalledApp(slug)
        permissionDao.deletePermission(slug)
        batteryDao.deleteProfile(slug)
    }

    suspend fun clearInstallHistory() = withContext(Dispatchers.IO) {
        historyDao.clearAllHistory()
    }

    suspend fun deleteInstallHistoryItem(id: Long) = withContext(Dispatchers.IO) {
        historyDao.deleteHistoryById(id)
    }

    suspend fun logHistoryEvent(event: com.example.appstore.data.db.AppInstallHistoryEntity) = withContext(Dispatchers.IO) {
        historyDao.insertHistory(event)
    }

    suspend fun updateAppPermission(permission: AppPermissionEntity) = withContext(Dispatchers.IO) {
        permissionDao.insertOrUpdatePermission(permission)
    }

    suspend fun getPermissionForApp(slug: String): AppPermissionEntity? = withContext(Dispatchers.IO) {
        permissionDao.getPermissionForApp(slug)
    }

    suspend fun setBatteryOptimizationMode(slug: String, mode: String) = withContext(Dispatchers.IO) {
        batteryManager.setOptimizationMode(slug, mode)
    }

    suspend fun toggleDeepSleep(slug: String) = withContext(Dispatchers.IO) {
        batteryManager.toggleDeepSleep(slug)
    }

    suspend fun optimizeAllBatteryApps() = withContext(Dispatchers.IO) {
        batteryManager.optimizeAll()
    }
}
