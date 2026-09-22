package com.example.appstore.data.api

import com.example.appstore.data.models.GitHubReadme
import com.example.appstore.data.models.GitHubRelease
import com.example.appstore.data.models.GitHubRepo
import com.example.appstore.data.models.GitHubSearchResponse
import com.example.appstore.data.models.GitHubUser
import com.example.appstore.data.models.RateLimit
import com.example.appstore.data.preferences.UserPreferences
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Url

interface GitHubApiService {

    @GET("user")
    suspend fun getCurrentUser(): GitHubUser

    @GET("user/starred")
    suspend fun getStarredRepos(
        @Query("per_page") perPage: Int = 30,
        @Query("page") page: Int = 1
    ): List<GitHubRepo>

    @GET("user/starred/{owner}/{repo}")
    suspend fun isRepoStarred(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<Unit>

    @PUT("user/starred/{owner}/{repo}")
    suspend fun starRepo(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<Unit>

    @DELETE("user/starred/{owner}/{repo}")
    suspend fun unstarRepo(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<Unit>

    @GET("repos/{owner}/{name}")
    suspend fun getRepo(
        @Path("owner") owner: String,
        @Path("name") name: String
    ): GitHubRepo

    @GET("repos/{owner}/{name}/releases/latest")
    suspend fun getLatestRelease(
        @Path("owner") owner: String,
        @Path("name") name: String
    ): GitHubRelease

    @GET("repos/{owner}/{name}/releases")
    suspend fun listReleases(
        @Path("owner") owner: String,
        @Path("name") name: String,
        @Query("per_page") perPage: Int = 20
    ): List<GitHubRelease>

    @GET("search/repositories")
    suspend fun searchRepos(
        @Query("q") query: String,
        @Query("sort") sort: String? = "stars",
        @Query("per_page") perPage: Int = 20,
        @Query("page") page: Int = 1
    ): GitHubSearchResponse

    @GET("repos/{owner}/{name}/readme")
    suspend fun getReadme(
        @Path("owner") owner: String,
        @Path("name") name: String,
        @Query("ref") ref: String? = null
    ): GitHubReadme

    @GET
    suspend fun getRawManifest(@Url url: String): String

    companion object {
        private const val BASE_URL = "https://api.github.com/"
        var lastRateLimit: RateLimit? = null
            private set

        fun create(userPreferences: UserPreferences): GitHubApiService {
            val client = OkHttpClient.Builder()
                .addInterceptor(Interceptor { chain ->
                    val original = chain.request()
                    val requestBuilder = original.newBuilder()
                        .header("Accept", "application/vnd.github+json")
                        .header("X-GitHub-Api-Version", "2022-11-28")
                        .header("User-Agent", "appstore-client-android")

                    val token = userPreferences.githubToken
                    if (!token.isNullOrBlank()) {
                        requestBuilder.header("Authorization", "Bearer $token")
                    }

                    val response = chain.proceed(requestBuilder.build())

                    val limit = response.header("x-ratelimit-limit")?.toIntOrNull() ?: 0
                    val remaining = response.header("x-ratelimit-remaining")?.toIntOrNull() ?: 0
                    val reset = response.header("x-ratelimit-reset")?.toLongOrNull() ?: 0L
                    if (limit > 0) {
                        lastRateLimit = RateLimit(limit, remaining, reset)
                    }

                    response
                })
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(GitHubApiService::class.java)
        }
    }
}
