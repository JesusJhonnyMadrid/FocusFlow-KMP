package com.app.data.updater

import com.app.domain.model.UpdateInfo
import com.app.domain.repository.UpdateChecker
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class GitHubReleaseResponse(
    @SerialName("tag_name") val tagName: String,
    @SerialName("html_url") val htmlUrl: String,
    val body: String? = null,
    val assets: List<GitHubAsset> = emptyList(),
)

@Serializable
private data class GitHubAsset(
    val name: String,
    @SerialName("browser_download_url") val downloadUrl: String,
)

class GitHubReleaseUpdateChecker(
    private val repoOwner: String = "JesusJhonnyMadrid",
    private val repoName: String = "FocusFlow-KMP",
    private val preferredAssetExtension: String = ".msi",
) : UpdateChecker {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
    }

    private val httpClient = HttpClient()

    override suspend fun checkLatestRelease(currentVersion: String): Result<UpdateInfo> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = "https://api.github.com/repos/$repoOwner/$repoName/releases/latest"
                val response = httpClient.get(url) {
                    header("Accept", "application/vnd.github+json")
                    header("User-Agent", "FocusFlow-KMP")
                }
                if (!response.status.isSuccess()) {
                    error("GitHub API respondió HTTP ${response.status.value}")
                }
                val rawBody = response.bodyAsText()
                val release = json.decodeFromString<GitHubReleaseResponse>(rawBody)

                val latestClean = release.tagName.removePrefix("v")
                val currentClean = currentVersion.removePrefix("v")
                val asset = release.assets.firstOrNull {
                    it.name.endsWith(preferredAssetExtension, ignoreCase = true)
                }

                UpdateInfo(
                    latestVersion = release.tagName,
                    releaseUrl = release.htmlUrl,
                    downloadUrl = asset?.downloadUrl,
                    releaseNotes = release.body.orEmpty(),
                    isUpdateAvailable = isNewerSemVer(latestClean, currentClean),
                )
            }
        }

    internal fun isNewerSemVer(latest: String, current: String): Boolean {
        val latestParts = latest.split(".").map { it.toIntOrNull() ?: 0 }
        val currentParts = current.split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(latestParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val l = latestParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (l > c) return true
            if (l < c) return false
        }
        return false
    }
}
