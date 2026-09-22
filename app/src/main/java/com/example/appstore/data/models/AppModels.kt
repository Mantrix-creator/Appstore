package com.example.appstore.data.models

import com.google.gson.annotations.SerializedName

enum class InstallTarget(val id: String, val title: String, val description: String) {
    SANDBOX("sandbox", "Isolated Sandbox", "Safe jailed container segregated from host OS data and settings"),
    PHONE("phone", "Direct on Device (Native)", "Direct install to Android OS storage/system for native CLI & APK performance");

    companion object {
        fun fromId(id: String?): InstallTarget {
            return entries.find { it.id.equals(id, ignoreCase = true) } ?: SANDBOX
        }
    }
}

enum class TargetPlatform(
    val id: String,
    val title: String,
    val shortName: String,
    val extensions: List<String>,
    val osKeywords: List<String>
) {
    ALL("all", "All Platforms", "All", emptyList(), emptyList()),
    ANDROID("android", "Android", "Android", listOf(".apk", ".aab"), listOf("android")),
    LINUX("linux", "Linux / Kali", "Linux/Kali", listOf(".deb", ".rpm", ".appimage", ".tar.gz", ".tgz", ".sh", ".bin", ".tar.xz", ".tar.bz2", ".pkg.tar.zst"), listOf("linux", "kali", "debian", "ubuntu", "arch", "musl", "gnu", "unknown-linux")),
    MACOS("macos", "macOS (Apple)", "macOS", listOf(".dmg", ".pkg", ".zip", ".tar.gz"), listOf("darwin", "macos", "osx", "apple", "apple-darwin")),
    WINDOWS("windows", "Windows", "Windows", listOf(".exe", ".msi", ".msix", ".zip"), listOf("windows", "win64", "win32", "pc-windows", "msvc", "mingw")),
    IOS("ios", "iOS (Apple)", "iOS", listOf(".ipa"), listOf("ios", "iphone", "ipad"));

    companion object {
        fun fromId(id: String?): TargetPlatform {
            return entries.find { it.id.equals(id, ignoreCase = true) } ?: ALL
        }

        fun detectPlatformForAsset(assetName: String): TargetPlatform {
            val lower = assetName.lowercase()
            
            // Explicit iOS check
            if (lower.endsWith(".ipa") || (lower.contains("ios") && lower.endsWith(".zip"))) {
                return IOS
            }
            
            // Android check
            if (lower.endsWith(".apk") || lower.endsWith(".aab") || (lower.contains("android") && (lower.endsWith(".zip") || lower.endsWith(".tar.gz")))) {
                return ANDROID
            }
            
            // macOS / Apple check
            if (lower.endsWith(".dmg") || lower.endsWith(".pkg") || lower.contains("darwin") || lower.contains("macos") || lower.contains("osx") || lower.contains("apple-darwin")) {
                return MACOS
            }
            
            // Windows check
            if (lower.endsWith(".exe") || lower.endsWith(".msi") || lower.endsWith(".msix") || lower.contains("pc-windows") || lower.contains("win64") || lower.contains("win32") || (lower.contains("windows") && lower.endsWith(".zip"))) {
                return WINDOWS
            }
            
            // Linux / Kali check
            if (lower.endsWith(".deb") || lower.endsWith(".rpm") || lower.endsWith(".appimage") || lower.contains("linux") || lower.contains("kali") || lower.contains("musl") || lower.contains("gnu") || lower.contains("debian") || lower.contains("ubuntu") || lower.contains("alpine") || lower.contains("fedora") || lower.contains("redhat")) {
                return LINUX
            }
            
            return ALL
        }

        fun detectArchForAsset(assetName: String): String {
            val lower = assetName.lowercase()
            return when {
                lower.contains("arm64") || lower.contains("aarch64") || lower.contains("armv8") -> "ARM64"
                lower.contains("x86_64") || lower.contains("amd64") || lower.contains("x64") -> "x86_64"
                lower.contains("armv7") || lower.contains("armhf") || lower.contains("arm32") -> "ARMv7"
                lower.contains("i686") || lower.contains("i386") || lower.contains("x86") -> "x86"
                lower.contains("universal") || lower.contains("all") -> "Universal"
                else -> "Generic"
            }
        }
    }
}

enum class FetchMethod(val id: String, val title: String, val description: String) {
    HYBRID("hybrid", "Smart Hybrid", "Auto-combines Git Atom feed crawler & API with zero rate-limit blocks"),
    CRAWLER("crawler", "Git Feed Crawler", "Direct Atom XML scraper (no API token or rate limit quota used)"),
    REST_API("rest_api", "GitHub REST API", "Official GitHub REST endpoints"),
    OFFLINE("offline", "Bundled Registry", "Local offline manifest registry");

    companion object {
        fun fromId(id: String?): FetchMethod {
            return entries.find { it.id.equals(id, ignoreCase = true) } ?: HYBRID
        }
    }
}

enum class InstallKind(val raw: String) {
    @SerializedName("appimage") APPIMAGE("appimage"),
    @SerializedName("deb") DEB("deb"),
    @SerializedName("rpm") RPM("rpm"),
    @SerializedName("tar.gz") TAR_GZ("tar.gz"),
    @SerializedName("zip") ZIP("zip"),
    @SerializedName("dmg") DMG("dmg"),
    @SerializedName("pkg") PKG("pkg"),
    @SerializedName("exe") EXE("exe"),
    @SerializedName("msi") MSI("msi"),
    @SerializedName("raw-binary") RAW_BINARY("raw-binary"),
    @SerializedName("apk") APK("apk");

    companion object {
        fun fromString(value: String): InstallKind {
            return entries.find { it.raw.equals(value, ignoreCase = true) } ?: RAW_BINARY
        }
    }
}

data class AssetPattern(
    val platform: String = "linux", // linux, macos, windows, android
    val arch: String = "x86_64",    // x86_64, aarch64, i686, armv7
    val kind: String = "raw-binary",
    val match: String = ".*",
    @SerializedName("checksum_match") val checksumMatch: String? = null,
    @SerializedName("binary_name") val binaryName: String? = null
)

data class AppManifest(
    val slug: String,
    val repo: String,
    val name: String? = null,
    val tagline: String? = null,
    val description: String? = null,
    val icon: String? = null,
    val homepage: String? = null,
    val category: String? = "uncategorized",
    val tags: List<String>? = emptyList(),
    val license: String? = null,
    val assets: List<AssetPattern>? = emptyList(),
    val verified: Boolean? = false,
    val featured: Boolean? = false
)

data class RegistryIndex(
    val apps: List<String> = emptyList()
)

data class GitHubOwner(
    val login: String = "",
    @SerializedName("avatar_url") val avatarUrl: String = ""
)

data class GitHubLicense(
    @SerializedName("spdx_id") val spdxId: String? = null,
    val name: String? = null
)

data class GitHubRepo(
    @SerializedName("full_name") val fullName: String = "",
    val name: String = "",
    val owner: GitHubOwner = GitHubOwner(),
    val description: String? = null,
    @SerializedName("html_url") val htmlUrl: String = "",
    val homepage: String? = null,
    @SerializedName("stargazers_count") val stargazersCount: Int = 0,
    @SerializedName("forks_count") val forksCount: Int = 0,
    @SerializedName("open_issues_count") val openIssuesCount: Int = 0,
    val topics: List<String>? = emptyList(),
    val license: GitHubLicense? = null,
    @SerializedName("default_branch") val defaultBranch: String = "main",
    @SerializedName("updated_at") val updatedAt: String = "",
    @SerializedName("pushed_at") val pushedAt: String = "",
    val archived: Boolean = false
)

data class GitHubReleaseAsset(
    val id: Long = 0,
    val name: String = "",
    @SerializedName("browser_download_url") val browserDownloadUrl: String = "",
    val size: Long = 0,
    @SerializedName("content_type") val contentType: String = "",
    @SerializedName("download_count") val downloadCount: Int = 0
)

data class GitHubRelease(
    val id: Long = 0,
    @SerializedName("tag_name") val tagName: String = "",
    val name: String? = null,
    val body: String? = null,
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    @SerializedName("published_at") val publishedAt: String = "",
    @SerializedName("html_url") val htmlUrl: String = "",
    val assets: List<GitHubReleaseAsset> = emptyList()
)

data class GitHubSearchResponse(
    @SerializedName("total_count") val totalCount: Int = 0,
    @SerializedName("incomplete_results") val incompleteResults: Boolean = false,
    val items: List<GitHubRepo> = emptyList()
)

data class GitHubReadme(
    val content: String = "",
    val encoding: String = ""
)

data class ResolvedApp(
    val slug: String,
    val repo: String,
    val name: String,
    val tagline: String,
    val icon: String,
    val homepage: String?,
    val category: String,
    val tags: List<String>,
    val stars: Int,
    val license: String?,
    val latestRelease: GitHubRelease?,
    val verified: Boolean,
    val featured: Boolean,
    val assets: List<AssetPattern>,
    val github: GitHubRepo
)

data class InstallProgress(
    val slug: String,
    val stage: String, // resolving, downloading, verifying, extracting, installing, done, error
    val bytesDownloaded: Long = 0,
    val bytesTotal: Long = 0,
    val message: String? = null
)

data class RateLimit(
    val limit: Int,
    val remaining: Int,
    val reset: Long
)

fun ResolvedApp.detectPlatforms(): List<TargetPlatform> {
    val detected = mutableSetOf<TargetPlatform>()

    // Check defined assets in manifest
    assets.forEach { assetPattern ->
        when (assetPattern.platform.lowercase()) {
            "android" -> detected.add(TargetPlatform.ANDROID)
            "linux", "kali", "debian", "ubuntu" -> detected.add(TargetPlatform.LINUX)
            "macos", "darwin", "osx", "apple" -> detected.add(TargetPlatform.MACOS)
            "windows", "win" -> detected.add(TargetPlatform.WINDOWS)
            "ios" -> detected.add(TargetPlatform.IOS)
        }
    }

    // Check release assets from latest release
    latestRelease?.assets?.forEach { releaseAsset ->
        val platform = TargetPlatform.detectPlatformForAsset(releaseAsset.name)
        if (platform != TargetPlatform.ALL) {
            detected.add(platform)
        }
    }

    // Check tags / category / description keywords
    val allText = "${category.lowercase()} ${tags.joinToString(" ").lowercase()} ${github.description?.lowercase() ?: ""}"
    if (allText.contains("android") || allText.contains("apk")) detected.add(TargetPlatform.ANDROID)
    if (allText.contains("linux") || allText.contains("kali") || allText.contains("debian") || allText.contains("cli") || allText.contains("terminal") || allText.contains("bash")) detected.add(TargetPlatform.LINUX)
    if (allText.contains("macos") || allText.contains("darwin") || allText.contains("apple")) detected.add(TargetPlatform.MACOS)
    if (allText.contains("windows") || allText.contains("win32") || allText.contains("win64")) detected.add(TargetPlatform.WINDOWS)
    if (allText.contains("ios") || allText.contains("iphone") || allText.contains("ipad")) detected.add(TargetPlatform.IOS)

    if (detected.isEmpty()) {
        detected.add(TargetPlatform.LINUX) // Default CLI/tools to Linux/Sandbox
    }

    return detected.toList()
}

fun ResolvedApp.matchesPlatform(targetPlatform: TargetPlatform): Boolean {
    if (targetPlatform == TargetPlatform.ALL) return true
    return detectPlatforms().contains(targetPlatform)
}

