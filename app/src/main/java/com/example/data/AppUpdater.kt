package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

sealed class UpdateCheckResult {
    data class Found(
        val tagName: String,
        val publishedDate: String,
        val downloadUrl: String,
        val fileName: String,
        val releasePageUrl: String
    ) : UpdateCheckResult()

    data class NotFound(val message: String) : UpdateCheckResult()
    data class Error(val message: String) : UpdateCheckResult()
}

data class BuildInProgress(
    val runName: String,
    val status: String,
    val startedAt: String
)

object AppUpdater {
    private const val PREFS_NAME = "preet_updater_prefs"
    private const val KEY_REPO_OR_URL = "repo_or_apk_url"
    private const val KEY_HANDLED_TAG = "last_handled_release_tag"
    const val DEFAULT_REPO = "nakulsali4-code/Preet-News-Paper-"

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    fun getSavedTarget(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_REPO_OR_URL, DEFAULT_REPO).orEmpty().ifBlank { DEFAULT_REPO }
    }

    fun getLastHandledTag(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_HANDLED_TAG, "").orEmpty()
    }

    fun markTagHandled(context: Context, tagName: String) {
        val cleaned = tagName.trim()
        if (cleaned.isEmpty()) return
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_HANDLED_TAG, cleaned)
            .apply()
    }

    fun isNewerVersion(remoteTag: String, currentVersionName: String): Boolean {
        val cleanRemote = remoteTag.trim().removePrefix("v").removePrefix("V")
        val cleanCurrent = currentVersionName.trim().removePrefix("v").removePrefix("V")
        if (cleanRemote.isEmpty() || cleanRemote == "ડાયરેક્ટ લિંક") return false
        val remoteParts = cleanRemote.split('.').map { it.takeWhile { ch -> ch.isDigit() }.toIntOrNull() }
        val currentParts = cleanCurrent.split('.').map { it.takeWhile { ch -> ch.isDigit() }.toIntOrNull() }
        if (remoteParts.any { it == null } || currentParts.any { it == null }) {
            return !cleanRemote.equals(cleanCurrent, ignoreCase = true)
        }
        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrNull(i) ?: 0
            val c = currentParts.getOrNull(i) ?: 0
            if (r != c) return r > c
        }
        return false
    }

    fun shouldPromptAutoUpdate(context: Context, foundTag: String, currentVersionName: String): Boolean {
        val tag = foundTag.trim()
        if (tag.isEmpty() || tag == "ડાયરેક્ટ લિંક") return false
        if (!isNewerVersion(tag, currentVersionName)) return false
        val handled = getLastHandledTag(context)
        if (handled.equals(tag, ignoreCase = true)) return false
        return true
    }

    fun saveTarget(context: Context, raw: String): Boolean {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return false
        val isValidDirectUrl = cleaned.startsWith("https://", ignoreCase = true)
        val isValidRepoSlug = Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$").matches(cleaned)
        val normalized = if (cleaned.startsWith("https://github.com/", ignoreCase = true)) {
            extractRepoSlug(cleaned) ?: cleaned
        } else {
            cleaned
        }
        if (!isValidDirectUrl && !isValidRepoSlug) return false
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_REPO_OR_URL, normalized)
            .apply()
        return true
    }

    private fun extractRepoSlug(url: String): String? {
        val match = Regex("https://github\\.com/([A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+)").find(url)
        return match?.groupValues?.getOrNull(1)?.removeSuffix(".git")
    }

    suspend fun checkLatestUpdate(
        context: Context,
        targetOverride: String? = null
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val target = targetOverride?.trim()?.takeIf { it.isNotEmpty() } ?: getSavedTarget(context).trim()

        // Direct APK link mode (e.g. Google Drive / direct HTTPS URL)
        if (target.startsWith("https://", ignoreCase = true) && !target.contains("github.com/")) {
            return@withContext UpdateCheckResult.Found(
                tagName = "ડાયરેક્ટ લિંક",
                publishedDate = "",
                downloadUrl = target,
                fileName = "PREET-NEWS-PAPER.apk",
                releasePageUrl = target
            )
        }

        val slug = if (target.startsWith("https://github.com/", ignoreCase = true)) {
            extractRepoSlug(target)
        } else {
            target
        }

        if (slug.isNullOrBlank() || !Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$").matches(slug)) {
            return@withContext UpdateCheckResult.NotFound(
                "માન્ય GitHub રિપોઝિટરી (owner/repo) અથવા https:// APK લિંક સેટ કરો."
            )
        }

        val apiUrl = "https://api.github.com/repos/$slug/releases/latest"
        try {
            val req = Request.Builder()
                .url(apiUrl)
                .cacheControl(CacheControl.FORCE_NETWORK)
                .header("Accept", "application/vnd.github+json")
                .header("Cache-Control", "no-cache")
                .header("User-Agent", "PreetNewsPaperApp")
                .build()

            client.newCall(req).execute().use { resp ->
                if (resp.code == 404) {
                    return@withContext UpdateCheckResult.NotFound(
                        "\"$slug\" પર હજી કોઈ નવું રિલીઝ મળ્યું નથી.\nનવું GitHub રિપોઝિટરી બનાવ્યું હોય તો નીચે તેની લિંક સેટ કરો."
                    )
                }
                if (!resp.isSuccessful) {
                    return@withContext UpdateCheckResult.Error("સર્વર જવાબ: HTTP ${resp.code}")
                }
                val body = resp.body?.string().orEmpty()
                val json = JSONObject(body)
                val tag = json.optString("tag_name", "નવું વર્ઝન")
                val publishedRaw = json.optString("published_at", "")
                val publishedDate = publishedRaw.take(10)
                val releasePageUrl = json.optString("html_url", "https://github.com/$slug/releases/latest")
                val assets = json.optJSONArray("assets")

                var apkUrl = ""
                var apkName = "PREET-NEWS-PAPER.apk"
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val a = assets.optJSONObject(i) ?: continue
                        val name = a.optString("name", "")
                        val dl = a.optString("browser_download_url", "")
                        if (name.endsWith(".apk", ignoreCase = true) && dl.startsWith("https://")) {
                            apkUrl = dl
                            apkName = name
                            if (name.equals("PREET-NEWS-PAPER.apk", ignoreCase = true)) break
                        }
                    }
                }

                if (apkUrl.isBlank()) {
                    apkUrl = releasePageUrl
                }

                UpdateCheckResult.Found(
                    tagName = tag,
                    publishedDate = publishedDate,
                    downloadUrl = apkUrl,
                    fileName = apkName,
                    releasePageUrl = releasePageUrl
                )
            }
        } catch (e: Exception) {
            UpdateCheckResult.Error("ઇન્ટરનેટ / કનેક્શન ભૂલ: ${e.message ?: "કનેક્ટ ન થઈ શકાયું"}")
        }
    }

    /**
     * Checks GitHub Actions workflow runs for an active/queued APK build so the app can
     * completely block opening or making any entries while an update/build is underway.
     */
    suspend fun checkBuildInProgress(
        context: Context,
        targetOverride: String? = null
    ): BuildInProgress? = withContext(Dispatchers.IO) {
        val target = targetOverride?.trim()?.takeIf { it.isNotEmpty() } ?: getSavedTarget(context).trim()
        val slug = if (target.startsWith("https://github.com/", ignoreCase = true)) {
            extractRepoSlug(target)
        } else {
            target
        }
        if (slug.isNullOrBlank() || !Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$").matches(slug)) {
            return@withContext null
        }
        val activeStatuses = setOf("queued", "in_progress", "waiting", "pending", "requested")
        val url = "https://api.github.com/repos/$slug/actions/runs?per_page=5"
        try {
            val req = Request.Builder()
                .url(url)
                .cacheControl(CacheControl.FORCE_NETWORK)
                .header("Accept", "application/vnd.github+json")
                .header("Cache-Control", "no-cache")
                .header("User-Agent", "PreetNewsPaperApp")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val body = resp.body?.string().orEmpty()
                val runs = JSONObject(body).optJSONArray("workflow_runs") ?: return@withContext null
                val nowMs = System.currentTimeMillis()
                val isoFmt = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US).apply {
                    timeZone = java.util.TimeZone.getTimeZone("UTC")
                }
                for (i in 0 until runs.length()) {
                    val run = runs.optJSONObject(i) ?: continue
                    val status = run.optString("status", "").lowercase()
                    if (status !in activeStatuses) continue
                    val startedRaw = run.optString("created_at", "")
                    val startedMs = try { isoFmt.parse(startedRaw)?.time ?: nowMs } catch (_: Exception) { nowMs }
                    // Ignore abandoned stale runs older than 30 minutes
                    if (nowMs - startedMs > 30 * 60 * 1000L) continue
                    val name = run.optString("name", "APK Build").ifBlank { "APK Build" }
                    val statusGu = when (status) {
                        "queued", "waiting", "pending", "requested" -> "કતારમાં છે (Waiting)"
                        "in_progress" -> "બિલ્ડ થઈ રહ્યું છે..."
                        else -> status
                    }
                    return@withContext BuildInProgress(
                        runName = name,
                        status = statusGu,
                        startedAt = startedRaw
                    )
                }
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    fun openDownloadUrl(context: Context, url: String): Boolean {
        val safeUrl = url.trim()
        if (!safeUrl.startsWith("https://", ignoreCase = true)) return false
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
