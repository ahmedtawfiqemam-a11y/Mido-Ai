package com.mido.ai.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.mido.ai.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

data class UpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val changelog: String,
    val force: Boolean
)

sealed class UpdateState {
    data object Idle : UpdateState()
    data object Checking : UpdateState()
    data class Available(val info: UpdateInfo) : UpdateState()
    data class Downloading(val info: UpdateInfo, val progressPercent: Int) : UpdateState()
    data class NeedInstallPermission(val info: UpdateInfo, val apkFile: File) : UpdateState()
    data object UpToDate : UpdateState()
    data class Error(val message: String) : UpdateState()
}

class AppUpdater(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    suspend fun checkForUpdate(repoSlug: String): Result<UpdateInfo?> = withContext(Dispatchers.IO) {
        val cleanRepo = repoSlug.trim().trim('/')
        if (!cleanRepo.contains('/')) {
            return@withContext Result.failure(IllegalArgumentException("اسم المستودع غير صحيح"))
        }

        // 1. Primary: direct version.json asset (bypasses GitHub API 60 req/hr unauthenticated limit)
        val directUrl = "https://github.com/$cleanRepo/releases/latest/download/version.json"
        try {
            val req = Request.Builder()
                .url(directUrl)
                .header("Cache-Control", "no-cache")
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val raw = resp.body?.string().orEmpty()
                    if (raw.isNotBlank()) {
                        val json = JSONObject(raw)
                        val remoteCode = json.optInt("versionCode", 0)
                        val remoteName = json.optString("versionName", "")
                        val apkUrl = json.optString("apkUrl", "").ifBlank {
                            "https://github.com/$cleanRepo/releases/latest/download/Mido-Ai.apk"
                        }
                        val changelog = json.optString("changelog", "تحسينات وميزات جديدة")
                        val force = json.optBoolean("force", false)

                        val isNewer = remoteCode > BuildConfig.VERSION_CODE ||
                            (remoteCode == 0 && compareVersionNames(remoteName, BuildConfig.VERSION_NAME) > 0)

                        return@withContext Result.success(
                            if (isNewer) {
                                UpdateInfo(
                                    versionCode = remoteCode,
                                    versionName = remoteName.ifBlank { remoteCode.toString() },
                                    apkUrl = apkUrl,
                                    changelog = changelog,
                                    force = force
                                )
                            } else {
                                null
                            }
                        )
                    }
                }
            }
        } catch (_: Exception) {
            // Fall through to GitHub API check
        }

        // 2. Fallback: GitHub Releases API
        try {
            val apiReq = Request.Builder()
                .url("https://api.github.com/repos/$cleanRepo/releases/latest")
                .header("Accept", "application/vnd.github+json")
                .build()

            client.newCall(apiReq).execute().use { resp ->
                if (resp.code == 404) {
                    return@withContext Result.success(null)
                }
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("فشل فحص التحديث (HTTP ${resp.code})"))
                }
                val raw = resp.body?.string().orEmpty()
                val json = JSONObject(raw)
                val tag = json.optString("tag_name", "").removePrefix("v").trim()
                val body = json.optString("body", "").trim()
                val force = body.contains("[force]", ignoreCase = true)
                val assets = json.optJSONArray("assets")

                var apkUrl = ""
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.getJSONObject(i)
                        val name = asset.optString("name", "")
                        if (name.endsWith(".apk", ignoreCase = true)) {
                            apkUrl = asset.optString("browser_download_url", "")
                            break
                        }
                    }
                }

                if (apkUrl.isNotBlank() && compareVersionNames(tag, BuildConfig.VERSION_NAME) > 0) {
                    return@withContext Result.success(
                        UpdateInfo(
                            versionCode = BuildConfig.VERSION_CODE + 1,
                            versionName = tag,
                            apkUrl = apkUrl,
                            changelog = body.replace("[force]", "").trim().ifBlank { "إصدار جديد متاح" },
                            force = force
                        )
                    )
                }
                Result.success(null)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun downloadApk(
        info: UpdateInfo,
        onProgress: (Int) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            updatesDir.listFiles()?.forEach { it.delete() }
            val outFile = File(updatesDir, "Mido-Ai-${info.versionName}.apk")

            val req = Request.Builder().url(info.apkUrl).build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("فشل تحميل التحديث (HTTP ${resp.code})"))
                }
                val body = resp.body ?: return@withContext Result.failure(IllegalStateException("ملف التحميل فارغ"))
                val totalBytes = body.contentLength()

                body.byteStream().use { input ->
                    outFile.outputStream().use { output ->
                        val buffer = ByteArray(8192)
                        var downloaded = 0L
                        var lastPct = -1
                        var read: Int
                        while (input.read(buffer).also { read = it } != -1) {
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (totalBytes > 0) {
                                val pct = ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                if (pct != lastPct) {
                                    lastPct = pct
                                    onProgress(pct)
                                }
                            }
                        }
                        output.flush()
                    }
                }
            }
            onProgress(100)
            Result.success(outFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun canInstallPackages(): Boolean = context.packageManager.canRequestPackageInstalls()

    fun openInstallPermissionSettings() {
        val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun launchApkInstaller(apkFile: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    private fun compareVersionNames(remote: String, current: String): Int {
        val rParts = remote.removePrefix("v").split('.').map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val cParts = current.removePrefix("v").split('.').map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val maxLen = maxOf(rParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (r != c) return r.compareTo(c)
        }
        return 0
    }
}
