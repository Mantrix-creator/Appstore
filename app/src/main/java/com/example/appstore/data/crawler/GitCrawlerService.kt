package com.example.appstore.data.crawler

import android.util.Xml
import com.example.appstore.data.models.GitHubOwner
import com.example.appstore.data.models.GitHubRelease
import com.example.appstore.data.models.GitHubReleaseAsset
import com.example.appstore.data.models.GitHubRepo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

class GitCrawlerService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {

    suspend fun fetchUrl(url: String): String = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Android; AppStore Crawler/2.0)")
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw Exception("HTTP ${response.code} fetching $url")
            response.body?.string() ?: ""
        }
    }

    suspend fun crawlLatestReleaseFromAtom(owner: String, name: String): GitHubRelease? = withContext(Dispatchers.IO) {
        try {
            val feedUrl = "https://github.com/$owner/$name/releases.atom"
            val xml = fetchUrl(feedUrl)
            val releases = parseAtomFeed(xml, owner, name)
            releases.firstOrNull()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun crawlReleasesFromAtom(owner: String, name: String): List<GitHubRelease> = withContext(Dispatchers.IO) {
        try {
            val feedUrl = "https://github.com/$owner/$name/releases.atom"
            val xml = fetchUrl(feedUrl)
            parseAtomFeed(xml, owner, name)
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun parseAtomFeed(xml: String, owner: String, repoName: String): List<GitHubRelease> {
        val releases = mutableListOf<GitHubRelease>()
        val parser = Xml.newPullParser()
        parser.setInput(StringReader(xml))

        var eventType = parser.eventType
        var inEntry = false
        var currentTitle = ""
        var currentUpdated = ""
        var currentHtmlUrl = ""
        var currentContent = ""
        var currentId = ""

        while (eventType != XmlPullParser.END_DOCUMENT) {
            val tagName = parser.name ?: ""
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    if (tagName.equals("entry", ignoreCase = true)) {
                        inEntry = true
                        currentTitle = ""
                        currentUpdated = ""
                        currentHtmlUrl = ""
                        currentContent = ""
                        currentId = ""
                    } else if (inEntry) {
                        when (tagName.lowercase()) {
                            "title" -> currentTitle = parser.nextText()
                            "updated" -> currentUpdated = parser.nextText()
                            "id" -> currentId = parser.nextText()
                            "content" -> currentContent = parser.nextText()
                            "link" -> {
                                val rel = parser.getAttributeValue(null, "rel")
                                val href = parser.getAttributeValue(null, "href")
                                if (rel == "alternate" || currentHtmlUrl.isEmpty()) {
                                    if (!href.isNullOrBlank()) currentHtmlUrl = href
                                }
                            }
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (tagName.equals("entry", ignoreCase = true) && inEntry) {
                        inEntry = false
                        val tagMatch = Regex("Repository/[0-9]+/([\\S]+)$").find(currentId)
                        val extractedTag = tagMatch?.groupValues?.getOrNull(1)
                            ?: currentHtmlUrl.substringAfterLast("/tag/", currentTitle)

                        val assets = extractAssetsFromContent(currentContent, owner, repoName, extractedTag)

                        releases.add(
                            GitHubRelease(
                                id = (extractedTag.hashCode().toLong() and 0x7FFFFFFF),
                                tagName = extractedTag,
                                name = currentTitle.ifBlank { extractedTag },
                                body = cleanHtmlToMarkdown(currentContent),
                                draft = false,
                                prerelease = currentContent.contains("pre-release", ignoreCase = true) || extractedTag.contains("beta", true) || extractedTag.contains("rc", true) || extractedTag.contains("alpha", true),
                                publishedAt = currentUpdated,
                                htmlUrl = currentHtmlUrl.ifBlank { "https://github.com/$owner/$repoName/releases/tag/$extractedTag" },
                                assets = assets
                            )
                        )
                    }
                }
            }
            eventType = parser.next()
        }
        return releases
    }

    private fun extractAssetsFromContent(html: String, owner: String, repo: String, tag: String): List<GitHubReleaseAsset> {
        val assets = mutableListOf<GitHubReleaseAsset>()
        val assetHrefPattern = Pattern.compile("href=\"([^\"]*?/releases/download/[^\"]+)\"")
        val matcher = assetHrefPattern.matcher(html)

        val seen = mutableSetOf<String>()
        while (matcher.find()) {
            var url = matcher.group(1) ?: continue
            if (!url.startsWith("http")) {
                url = if (url.startsWith("/")) "https://github.com$url" else "https://github.com/$owner/$repo/$url"
            }
            val fileName = url.substringAfterLast("/")
            if (seen.add(fileName)) {
                val kind = when {
                    fileName.endsWith(".apk", true) -> "application/vnd.android.package-archive"
                    fileName.endsWith(".AppImage", true) -> "application/x-executable"
                    fileName.endsWith(".deb", true) -> "application/vnd.debian.binary-package"
                    fileName.endsWith(".rpm", true) -> "application/x-rpm"
                    fileName.endsWith(".zip", true) -> "application/zip"
                    fileName.endsWith(".tar.gz", true) -> "application/gzip"
                    fileName.endsWith(".jar", true) -> "application/java-archive"
                    else -> "application/octet-stream"
                }
                assets.add(
                    GitHubReleaseAsset(
                        id = (url.hashCode().toLong() and 0x7FFFFFFF),
                        name = fileName,
                        browserDownloadUrl = url,
                        size = 0L,
                        contentType = kind,
                        downloadCount = 0
                    )
                )
            }
        }

        // Also synthesize standard direct download links if none parsed in HTML body
        if (assets.isEmpty() && tag.isNotBlank()) {
            val commonApk = "https://github.com/$owner/$repo/releases/download/$tag/$repo-$tag.apk"
            assets.add(
                GitHubReleaseAsset(
                    id = commonApk.hashCode().toLong() and 0x7FFFFFFF,
                    name = "$repo-$tag.apk",
                    browserDownloadUrl = commonApk,
                    size = 0L,
                    contentType = "application/vnd.android.package-archive"
                )
            )
        }

        return assets
    }

    private fun cleanHtmlToMarkdown(html: String): String {
        if (html.isBlank()) return ""
        return html
            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("</p>", RegexOption.IGNORE_CASE), "\n\n")
            .replace(Regex("<li>", RegexOption.IGNORE_CASE), "• ")
            .replace(Regex("</li>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<a\\s+href=\"([^\"]+)\"[^>]*>(.*?)</a>", RegexOption.IGNORE_CASE), "[$2]($1)")
            .replace(Regex("<code[^>]*>(.*?)</code>", RegexOption.IGNORE_CASE), "`$1`")
            .replace(Regex("<pre[^>]*>(.*?)</pre>", RegexOption.IGNORE_CASE), "```\n$1\n```")
            .replace(Regex("<[^>]+>"), "")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .trim()
    }

    suspend fun crawlRepoMetadata(owner: String, name: String): GitHubRepo = withContext(Dispatchers.IO) {
        val repoUrl = "https://github.com/$owner/$name"
        var description: String? = null
        var stars = 0
        var forks = 0
        var topics = mutableListOf<String>()

        try {
            val html = fetchUrl(repoUrl)
            // Extract description
            val descMatch = Regex("<p class=\"f4 my-3\">([\\s\\S]*?)</p>").find(html)
                ?: Regex("<meta property=\"og:description\" content=\"([^\"]*)\"").find(html)
            description = descMatch?.groupValues?.getOrNull(1)?.trim()

            // Extract stars count
            val starsMatch = Regex("id=\"repo-stars-counter-star\"[^>]*title=\"([0-9,]+)\"").find(html)
                ?: Regex("<span id=\"repo-stars-counter-star\"[^>]*>([0-9.,kKmM]+)</span>").find(html)
            val starsRaw = starsMatch?.groupValues?.getOrNull(1)?.replace(",", "")
            stars = parseNumberWithSuffix(starsRaw)

            // Extract forks count
            val forksMatch = Regex("id=\"repo-network-counter\"[^>]*title=\"([0-9,]+)\"").find(html)
                ?: Regex("<span id=\"repo-network-counter\"[^>]*>([0-9.,kKmM]+)</span>").find(html)
            val forksRaw = forksMatch?.groupValues?.getOrNull(1)?.replace(",", "")
            forks = parseNumberWithSuffix(forksRaw)

            // Extract topics
            val topicMatches = Regex("class=\"topic-tag topic-tag-link\"[^>]*>\\s*([a-zA-Z0-9_-]+)\\s*<").findAll(html)
            topics = topicMatches.map { it.groupValues[1].trim() }.toMutableList()
        } catch (e: Exception) {
            // Fallback
        }

        GitHubRepo(
            fullName = "$owner/$name",
            name = name,
            owner = GitHubOwner(login = owner, avatarUrl = "https://github.com/$owner.png"),
            description = description,
            htmlUrl = repoUrl,
            homepage = null,
            stargazersCount = stars,
            forksCount = forks,
            topics = topics,
            defaultBranch = "main"
        )
    }

    private fun parseNumberWithSuffix(str: String?): Int {
        if (str.isNullOrBlank()) return 0
        val clean = str.trim().lowercase()
        return try {
            when {
                clean.endsWith("k") -> (clean.dropLast(1).toDouble() * 1000).toInt()
                clean.endsWith("m") -> (clean.dropLast(1).toDouble() * 1000000).toInt()
                else -> clean.toDouble().toInt()
            }
        } catch (e: Exception) {
            0
        }
    }
}
