package com.mido.ai.data.agy

import android.content.Context
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream

sealed interface AgyInstallState {
    data object NotInstalled : AgyInstallState
    data class Installed(val version: String, val binaryPath: String) : AgyInstallState
    data class Downloading(val progressPct: Int, val versionLabel: String) : AgyInstallState
    data class Extracting(val versionLabel: String) : AgyInstallState
    data class Error(val message: String) : AgyInstallState
}

/**
 * Downloads, SHA-512 verifies, and installs the official Google Antigravity CLI (`agy`)
 * native Android binary into app-private storage (requires targetSdk = 28 for direct exec).
 */
class AgyInstaller(context: Context) {

    private val appContext = context.applicationContext
    private val installMutex = Mutex()

    private val binDir = File(appContext.filesDir, "agy/bin")
    private val binaryFile = File(binDir, "agy")

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val _state = MutableStateFlow<AgyInstallState>(
        if (binaryFile.isFile && binaryFile.length() > 1_000_000L) {
            AgyInstallState.Installed(version = "", binaryPath = binaryFile.absolutePath)
        } else {
            AgyInstallState.NotInstalled
        }
    )
    val state: StateFlow<AgyInstallState> = _state.asStateFlow()

    fun isInstalled(): Boolean = binaryFile.isFile && binaryFile.length() > 1_000_000L

    fun binaryPath(): String = binaryFile.absolutePath

    suspend fun refreshInstalledState(): AgyInstallState = withContext(Dispatchers.IO) {
        if (!isInstalled()) {
            val current = AgyInstallState.NotInstalled
            _state.value = current
            return@withContext current
        }
        binaryFile.setExecutable(true, true)
        val ver = readBinaryVersion()
        val installed = AgyInstallState.Installed(version = ver, binaryPath = binaryFile.absolutePath)
        _state.value = installed
        installed
    }

    suspend fun installOrUpdate(): Result<AgyInstallState.Installed> = installMutex.withLock {
        withContext(Dispatchers.IO) {
            runCatching {
                val platform = resolveAndroidPlatform()
                val manifestUrl = "$DOWNLOAD_BASE_URL/manifests/$platform.json"
                val manifestReq = Request.Builder().url(manifestUrl).get().build()
                val manifestJson = httpClient.newCall(manifestReq).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        error("تعذر جلب بيانات التثبيت من جوجل (HTTP ${resp.code})")
                    }
                    resp.body?.string().orEmpty()
                }
                val json = JSONObject(manifestJson)
                val version = json.optString("version").trim()
                val url = json.optString("url").trim()
                val expectedSha512 = json.optString("sha512").trim().lowercase()
                if (url.isBlank() || expectedSha512.isBlank()) {
                    error("بيانات إصدار Antigravity غير مكتملة")
                }

                _state.value = AgyInstallState.Downloading(0, version)

                val stagingDir = File(appContext.cacheDir, "agy_staging").apply { mkdirs() }
                val archiveFile = File(stagingDir, "cli_android.tar.gz")
                val tmpBinFile = File(binDir, "agy.tmp")

                try {
                    binDir.mkdirs()
                    downloadWithProgress(url, archiveFile) { pct ->
                        _state.value = AgyInstallState.Downloading(pct, version)
                    }

                    _state.value = AgyInstallState.Extracting(version)
                    val actualSha512 = sha512Hex(archiveFile)
                    if (!actualSha512.equals(expectedSha512, ignoreCase = true)) {
                        error("فشل التحقق الأمني من ملف التثبيت (SHA-512 mismatch)")
                    }

                    val extracted = if (url.contains(".tar.gz", ignoreCase = true)) {
                        extractAntigravityFromTarGz(archiveFile, tmpBinFile)
                    } else {
                        archiveFile.copyTo(tmpBinFile, overwrite = true)
                        true
                    }
                    if (!extracted || !tmpBinFile.isFile || tmpBinFile.length() < 1_000_000L) {
                        error("تعذر استخراج ملف agy من الحزمة")
                    }

                    if (binaryFile.exists()) {
                        binaryFile.delete()
                    }
                    if (!tmpBinFile.renameTo(binaryFile)) {
                        tmpBinFile.copyTo(binaryFile, overwrite = true)
                        tmpBinFile.delete()
                    }
                    binaryFile.setReadable(true, true)
                    binaryFile.setExecutable(true, true)

                    val resolvedVersion = readBinaryVersion().ifBlank { version }
                    val installedState = AgyInstallState.Installed(
                        version = resolvedVersion,
                        binaryPath = binaryFile.absolutePath
                    )
                    _state.value = installedState
                    installedState
                } finally {
                    archiveFile.delete()
                    tmpBinFile.delete()
                }
            }.onFailure { err ->
                _state.value = AgyInstallState.Error(err.localizedMessage ?: "فشل تثبيت Antigravity")
            }
        }
    }

    private fun resolveAndroidPlatform(): String {
        val abis = Build.SUPPORTED_ABIS.orEmpty()
        return when {
            abis.any { it.equals("arm64-v8a", ignoreCase = true) } -> "android_arm64"
            abis.any { it.equals("x86_64", ignoreCase = true) } -> "android_amd64"
            else -> error("المعالج غير مدعوم (يتطلب جهاز 64-bit arm64)")
        }
    }

    private fun downloadWithProgress(
        url: String,
        dest: File,
        onProgress: (Int) -> Unit
    ) {
        val req = Request.Builder().url(url).get().build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                error("فشل تنزيل حزمة Antigravity (HTTP ${resp.code})")
            }
            val body = resp.body ?: error("استجابة تنزيل فارغة")
            val total = body.contentLength()
            var downloaded = 0L
            var lastPct = -1

            body.byteStream().use { input ->
                FileOutputStream(dest).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (total > 0L) {
                            val pct = ((downloaded * 100L) / total).toInt().coerceIn(0, 100)
                            if (pct != lastPct) {
                                lastPct = pct
                                onProgress(pct)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun sha512Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-512")
        FileInputStream(file).use { input ->
            val buf = ByteArray(32 * 1024)
            while (true) {
                val r = input.read(buf)
                if (r < 0) break
                digest.update(buf, 0, r)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun extractAntigravityFromTarGz(archive: File, outFile: File): Boolean {
        GZIPInputStream(BufferedInputStream(FileInputStream(archive))).use { tar ->
            val header = ByteArray(512)
            while (readFully(tar, header)) {
                if (header.all { it == 0.toByte() }) break

                val rawName = readTarString(header, 0, 100)
                val prefix = readTarString(header, 345, 155)
                val fullName = if (prefix.isNotEmpty()) "$prefix/$rawName" else rawName
                val sizeStr = readTarString(header, 124, 12).trim()
                val fileSize = sizeStr.toLongOrNull(8) ?: 0L
                val typeFlag = header[156].toInt().toChar()

                val cleanName = fullName.trimStart('.', '/')
                val isRegularFile = typeFlag == '0' || typeFlag == '\u0000'
                val isTargetBinary = isRegularFile && (
                    cleanName == "antigravity" ||
                        cleanName.endsWith("/antigravity") ||
                        cleanName == "agy" ||
                        cleanName.endsWith("/agy")
                    )

                if (isTargetBinary && fileSize > 0L) {
                    FileOutputStream(outFile).use { out ->
                        copyExact(tar, out, fileSize)
                    }
                    return true
                }

                skipTarBytes(tar, fileSize)
                val remainder = (fileSize % 512L).toInt()
                if (remainder > 0) {
                    skipTarBytes(tar, (512 - remainder).toLong())
                }
            }
        }
        return false
    }

    private fun readFully(input: GZIPInputStream, dst: ByteArray): Boolean {
        var offset = 0
        while (offset < dst.size) {
            val read = input.read(dst, offset, dst.size - offset)
            if (read < 0) return offset > 0 && offset == dst.size
            offset += read
        }
        return true
    }

    private fun readTarString(buf: ByteArray, offset: Int, len: Int): String {
        var end = offset
        val limit = (offset + len).coerceAtMost(buf.size)
        while (end < limit && buf[end] != 0.toByte()) {
            end++
        }
        return String(buf, offset, end - offset, Charsets.UTF_8)
    }

    private fun copyExact(input: GZIPInputStream, out: FileOutputStream, totalBytes: Long) {
        val buf = ByteArray(16 * 1024)
        var remaining = totalBytes
        while (remaining > 0L) {
            val toRead = minOf(remaining, buf.size.toLong()).toInt()
            val r = input.read(buf, 0, toRead)
            if (r < 0) error("نهاية غير متوقعة للأرشيف أثناء الاستخراج")
            out.write(buf, 0, r)
            remaining -= r
        }
    }

    private fun skipTarBytes(input: GZIPInputStream, totalBytes: Long) {
        var remaining = totalBytes
        val scratch = ByteArray(8192)
        while (remaining > 0L) {
            val toRead = minOf(remaining, scratch.size.toLong()).toInt()
            val r = input.read(scratch, 0, toRead)
            if (r < 0) break
            remaining -= r
        }
    }

    private fun readBinaryVersion(): String {
        if (!isInstalled()) return ""
        return runCatching {
            val proc = ProcessBuilder(binaryFile.absolutePath, "--version")
                .redirectErrorStream(false)
                .start()
            val out = proc.inputStream.bufferedReader().readText().trim()
            proc.waitFor(5, TimeUnit.SECONDS)
            proc.destroy()
            out.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty()
        }.getOrDefault("")
    }

    companion object {
        private const val DOWNLOAD_BASE_URL =
            "https://antigravity-cli-auto-updater-974169037036.us-central1.run.app"
    }
}
