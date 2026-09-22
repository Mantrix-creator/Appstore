package com.example.appstore.data.models

import com.google.gson.annotations.SerializedName

data class GitHubUser(
    val id: Long = 0,
    val login: String = "",
    val name: String? = null,
    @SerializedName("avatar_url") val avatarUrl: String? = null,
    val bio: String? = null,
    val company: String? = null,
    val location: String? = null,
    val email: String? = null,
    @SerializedName("html_url") val htmlUrl: String = "",
    @SerializedName("public_repos") val publicRepos: Int = 0,
    @SerializedName("public_gists") val publicGists: Int = 0,
    val followers: Int = 0,
    val following: Int = 0,
    @SerializedName("created_at") val createdAt: String? = null
)

data class GitHubDeviceCodeResponse(
    @SerializedName("device_code") val deviceCode: String,
    @SerializedName("user_code") val userCode: String,
    @SerializedName("verification_uri") val verificationUri: String,
    @SerializedName("expires_in") val expiresIn: Int = 900,
    val interval: Int = 5
)

data class GitHubOAuthTokenResponse(
    @SerializedName("access_token") val accessToken: String? = null,
    @SerializedName("token_type") val tokenType: String? = null,
    val scope: String? = null,
    val error: String? = null,
    @SerializedName("error_description") val errorDescription: String? = null,
    @SerializedName("error_uri") val errorUri: String? = null
)

enum class AuthState {
    IDLE,
    INITIATING_DEVICE_FLOW,
    AWAITING_USER_CONFIRMATION,
    POLLING_TOKEN,
    AUTHENTICATED,
    ERROR
}
