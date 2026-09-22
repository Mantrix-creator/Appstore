package com.example.appstore.data.auth

import android.content.Context
import android.util.Log
import com.example.appstore.data.models.GitHubDeviceCodeResponse
import com.example.appstore.data.models.GitHubOAuthTokenResponse
import com.example.appstore.data.models.GitHubUser
import com.example.appstore.data.preferences.UserPreferences
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

class GitHubOAuthService(
    private val context: Context,
    private val userPreferences: UserPreferences
) {
    private val client = OkHttpClient.Builder().build()
    private val gson = Gson()

    companion object {
        private const val TAG = "GitHubOAuth"
        // Standard open-source client ID for device authorization (or user-configurable)
        const val DEFAULT_CLIENT_ID = "Iv1.b507a08c87ecfe98"
        const val OAUTH_SCOPE = "read:user,repo,gist"
        const val DEVICE_CODE_URL = "https://github.com/login/device/code"
        const val ACCESS_TOKEN_URL = "https://github.com/login/oauth/access_token"
        const val USER_API_URL = "https://api.github.com/user"
        const val REDIRECT_URI = "appstore://oauth/callback"
    }

    fun getEffectiveClientId(): String {
        return userPreferences.githubOAuthClientId?.takeIf { it.isNotBlank() } ?: DEFAULT_CLIENT_ID
    }

    fun buildAuthorizeUrl(): String {
        val clientId = getEffectiveClientId()
        return "https://github.com/login/oauth/authorize?client_id=$clientId&scope=$OAUTH_SCOPE&redirect_uri=$REDIRECT_URI"
    }

    /**
     * Step 1 of Device Flow: Request user code & verification URL from GitHub
     */
    suspend fun requestDeviceCode(): Result<GitHubDeviceCodeResponse> = withContext(Dispatchers.IO) {
        try {
            val clientId = getEffectiveClientId()
            val formBody = FormBody.Builder()
                .add("client_id", clientId)
                .add("scope", OAUTH_SCOPE)
                .build()

            val request = Request.Builder()
                .url(DEVICE_CODE_URL)
                .header("Accept", "application/json")
                .post(formBody)
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""

            if (!response.isSuccessful) {
                return@withContext Result.failure(IOException("GitHub device code request failed: HTTP ${response.code} $responseBody"))
            }

            val deviceCodeResponse = gson.fromJson(responseBody, GitHubDeviceCodeResponse::class.java)
            if (deviceCodeResponse.userCode.isNullOrBlank()) {
                return@withContext Result.failure(IOException("Invalid response from GitHub: $responseBody"))
            }

            Result.success(deviceCodeResponse)
        } catch (e: Exception) {
            Log.e(TAG, "Error requesting device code", e)
            Result.failure(e)
        }
    }

    /**
     * Step 2 of Device Flow: Poll GitHub access_token endpoint until user confirms or timeout
     */
    suspend fun pollForDeviceToken(
        deviceCode: String,
        intervalSeconds: Int = 5,
        expiresInSeconds: Int = 900,
        onStatusUpdate: ((String) -> Unit)? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        val clientId = getEffectiveClientId()
        val startTime = System.currentTimeMillis()
        val maxDurationMs = expiresInSeconds * 1000L
        var currentInterval = intervalSeconds.coerceAtLeast(5)

        while (System.currentTimeMillis() - startTime < maxDurationMs) {
            delay(currentInterval * 1000L)

            try {
                val formBody = FormBody.Builder()
                    .add("client_id", clientId)
                    .add("device_code", deviceCode)
                    .add("grant_type", "urn:ietf:params:oauth:grant-type:device_code")
                    .build()

                val request = Request.Builder()
                    .url(ACCESS_TOKEN_URL)
                    .header("Accept", "application/json")
                    .post(formBody)
                    .build()

                val response = client.newCall(request).execute()
                val responseBody = response.body?.string() ?: ""

                val tokenResponse = gson.fromJson(responseBody, GitHubOAuthTokenResponse::class.java)

                if (!tokenResponse.accessToken.isNullOrBlank()) {
                    // Success!
                    return@withContext Result.success(tokenResponse.accessToken)
                }

                when (tokenResponse.error) {
                    "authorization_pending" -> {
                        onStatusUpdate?.invoke("Waiting for GitHub approval in browser...")
                    }
                    "slow_down" -> {
                        currentInterval += 5
                        onStatusUpdate?.invoke("Adjusting polling rate...")
                    }
                    "expired_token" -> {
                        return@withContext Result.failure(IOException("The verification code has expired. Please try again."))
                    }
                    "access_denied" -> {
                        return@withContext Result.failure(IOException("Access was denied on GitHub."))
                    }
                    else -> {
                        if (tokenResponse.error != null) {
                            return@withContext Result.failure(IOException("OAuth error: ${tokenResponse.errorDescription ?: tokenResponse.error}"))
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Transient polling error: ${e.message}")
            }
        }

        Result.failure(IOException("Verification timed out. Please retry the login."))
    }

    /**
     * Exchange Web OAuth code for token
     */
    suspend fun exchangeWebOAuthCode(code: String, clientSecret: String? = null): Result<String> = withContext(Dispatchers.IO) {
        try {
            val clientId = getEffectiveClientId()
            val formBuilder = FormBody.Builder()
                .add("client_id", clientId)
                .add("code", code)
                .add("redirect_uri", REDIRECT_URI)

            if (!clientSecret.isNullOrBlank()) {
                formBuilder.add("client_secret", clientSecret)
            }

            val request = Request.Builder()
                .url(ACCESS_TOKEN_URL)
                .header("Accept", "application/json")
                .post(formBuilder.build())
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""

            val tokenResponse = gson.fromJson(responseBody, GitHubOAuthTokenResponse::class.java)
            if (!tokenResponse.accessToken.isNullOrBlank()) {
                Result.success(tokenResponse.accessToken)
            } else {
                Result.failure(IOException(tokenResponse.errorDescription ?: "OAuth exchange failed: $responseBody"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Validate token & fetch user profile
     */
    suspend fun fetchUserProfile(token: String): Result<GitHubUser> = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(USER_API_URL)
                .header("Accept", "application/vnd.github+json")
                .header("Authorization", "Bearer $token")
                .header("X-GitHub-Api-Version", "2022-11-28")
                .header("User-Agent", "appstore-client-android")
                .build()

            val response = client.newCall(request).execute()
            val body = response.body?.string() ?: ""

            if (!response.isSuccessful) {
                return@withContext Result.failure(IOException("Failed to authenticate token with GitHub: HTTP ${response.code}"))
            }

            val user = gson.fromJson(body, GitHubUser::class.java)
            if (user.login.isBlank()) {
                return@withContext Result.failure(IOException("Received invalid user data from GitHub"))
            }

            // Persist profile into preferences
            userPreferences.githubToken = token
            userPreferences.githubUserLogin = user.login
            userPreferences.githubUserName = user.name ?: user.login
            userPreferences.githubUserAvatar = user.avatarUrl
            userPreferences.githubUserBio = user.bio
            userPreferences.githubUserEmail = user.email

            Result.success(user)
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching user profile", e)
            Result.failure(e)
        }
    }

    /**
     * Instant Demo / Testing Account Connection
     */
    fun loginWithDemoAccount(): GitHubUser {
        val demoUser = GitHubUser(
            id = 583231,
            login = "octocat",
            name = "The Octocat",
            avatarUrl = "https://avatars.githubusercontent.com/u/583231?v=4",
            bio = "Open-source enthusiast, terminal hacker, and mobile app developer.",
            company = "GitHub",
            location = "San Francisco, CA",
            email = "octocat@github.com",
            htmlUrl = "https://github.com/octocat",
            publicRepos = 8,
            publicGists = 12,
            followers = 15200,
            following = 9
        )

        userPreferences.githubToken = "ghp_demo_mock_token_for_offline_testing"
        userPreferences.githubUserLogin = demoUser.login
        userPreferences.githubUserName = demoUser.name
        userPreferences.githubUserAvatar = demoUser.avatarUrl
        userPreferences.githubUserBio = demoUser.bio
        userPreferences.githubUserEmail = demoUser.email

        return demoUser
    }

    /**
     * Sign out and clear stored credentials
     */
    fun signOut() {
        userPreferences.clearAuth()
    }
}
