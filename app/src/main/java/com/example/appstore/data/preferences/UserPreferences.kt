package com.example.appstore.data.preferences

import android.content.Context
import android.content.SharedPreferences

class UserPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("appstore_prefs", Context.MODE_PRIVATE)

    var githubToken: String?
        get() = prefs.getString("gh_token", null)
        set(value) {
            prefs.edit().putString("gh_token", value?.ifBlank { null }).apply()
        }

    var githubUserLogin: String?
        get() = prefs.getString("gh_user_login", null)
        set(value) {
            prefs.edit().putString("gh_user_login", value?.ifBlank { null }).apply()
        }

    var githubUserName: String?
        get() = prefs.getString("gh_user_name", null)
        set(value) {
            prefs.edit().putString("gh_user_name", value?.ifBlank { null }).apply()
        }

    var githubUserAvatar: String?
        get() = prefs.getString("gh_user_avatar", null)
        set(value) {
            prefs.edit().putString("gh_user_avatar", value?.ifBlank { null }).apply()
        }

    var githubUserBio: String?
        get() = prefs.getString("gh_user_bio", null)
        set(value) {
            prefs.edit().putString("gh_user_bio", value?.ifBlank { null }).apply()
        }

    var githubUserEmail: String?
        get() = prefs.getString("gh_user_email", null)
        set(value) {
            prefs.edit().putString("gh_user_email", value?.ifBlank { null }).apply()
        }

    var githubOAuthClientId: String?
        get() = prefs.getString("gh_oauth_client_id", null)
        set(value) {
            prefs.edit().putString("gh_oauth_client_id", value?.ifBlank { null }).apply()
        }

    var isAccountLinked: Boolean
        get() = !githubToken.isNullOrBlank() && !githubUserLogin.isNullOrBlank()
        set(value) {
            // Derived from token and login
        }

    var fetchMethod: String
        get() = prefs.getString("fetch_method", "hybrid") ?: "hybrid"
        set(value) {
            prefs.edit().putString("fetch_method", value).apply()
        }

    var terminalTheme: String
        get() = prefs.getString("terminal_theme", "dark") ?: "dark"
        set(value) {
            prefs.edit().putString("terminal_theme", value).apply()
        }

    fun clearAuth() {
        prefs.edit()
            .remove("gh_token")
            .remove("gh_user_login")
            .remove("gh_user_name")
            .remove("gh_user_avatar")
            .remove("gh_user_bio")
            .remove("gh_user_email")
            .apply()
    }

    fun clearToken() {
        clearAuth()
    }
}
