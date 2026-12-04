package com.mido.ai.data.agy

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.TimeUnit

enum class AgyHubStatus {
    STOPPED,
    STARTING,
    ONLINE,
    ERROR
}

/**
 * Supervises the local `agy --hub` daemon inside app storage and maintains the CSRF token
 * and detected Google OAuth URL stream.
 */
class AgyHubManager(
    context: Context,
    private val installer: AgyInstaller,
    val hubPort: Int = DEFAULT_HUB_PORT
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lifecycleMutex = Mutex()

    private val homeDir = File(appContext.filesDir, "agy_home")
    private val workspaceDir = File(appContext.filesDir, "agy_workspace")

    private val probeHttpClient = OkHttpClient.Builder()
        .connectTimeout(2, TimeUnit.SECONDS)
        .readTimeout(2, TimeUnit.SECONDS)
        .build()

    private var process: Process? = null

    private val _status = MutableStateFlow(AgyHubStatus.STOPPED)
    val status: StateFlow<AgyHubStatus> = _status.asStateFlow()

    private val _csrfToken = MutableStateFlow("")
    val csrfToken: StateFlow<String> = _csrfToken.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    private val _recentLogs = MutableStateFlow<List<String>>(emptyList())
    val recentLogs: StateFlow<List<String>> = _recentLogs.asStateFlow()

    private val _loginUrls = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val loginUrls: SharedFlow<String> = _loginUrls.asSharedFlow()

    val hubBaseUrl: String
        get() = "http://127.0.0.1:$hubPort"

    fun currentToken(): String = _csrfToken.value

    fun invalidateToken(usedToken: String?) {
        val current = _csrfToken.value
        if (usedToken == null || usedToken == current) {
            _csrfToken.value = ""
        }
    }

    suspend fun ensureOnline(timeoutMs: Long = 25_000L): Result<String> {
        val startResult = startIfNeeded()
        if (startResult.isFailure) {
            return Result.failure(startResult.exceptionOrNull() ?: IllegalStateException("تعذر تشغيل agy --hub"))
        }

        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (_status.value == AgyHubStatus.ERROR) {
                return Result.failure(IllegalStateException(_lastError.value ?: "توقف agy --hub عن العمل"))
            }
            if (isPortAcceptingConnections()) {
                val token = _csrfToken.value.ifBlank { fetchCsrfToken() }
                if (token.isNotBlank()) {
                    _csrfToken.value = token
                    _status.value = AgyHubStatus.ONLINE
                    _lastError.value = null
                    return Result.success(token)
                }
            }
            delay(350)
        }
        return Result.failure(IllegalStateException("انتهى وقت انتظار استجابة agy --hub على المنفذ $hubPort"))
    }

    suspend fun startIfNeeded(): Result<Unit> = lifecycleMutex.withLock {
        withContext(Dispatchers.IO) {
            runCatching {
                if (isPortAcceptingConnections()) {
                    val existingToken = _csrfToken.value.ifBlank { fetchCsrfToken() }
                    if (existingToken.isNotBlank()) {
                        _csrfToken.value = existingToken
                        _status.value = AgyHubStatus.ONLINE
                        _lastError.value = null
                        return@runCatching
                    }
                }

                if (!installer.isInstalled()) {
                    error("ملف Antigravity (agy) غير مثبت بعد")
                }

                val existingProc = process
                if (existingProc != null && existingProc.isAlive) {
                    _status.value = AgyHubStatus.STARTING
                    return@runCatching
                }

                homeDir.mkdirs()
                File(homeDir, ".gemini").mkdirs()
                File(homeDir, ".local/bin").mkdirs()
                workspaceDir.mkdirs()

                val agyFile = File(installer.binaryPath())
                agyFile.setExecutable(true, true)

                _lastError.value = null
                _csrfToken.value = ""
                _status.value = AgyHubStatus.STARTING

                val cmd = listOf(
                    agyFile.absolutePath,
                    "--hub",
                    "--hub-port=$hubPort",
                    "--app_data_dir=antigravity-cli",
                    "--add-dir=${workspaceDir.absolutePath}"
                )

                val pb = ProcessBuilder(cmd)
                pb.directory(workspaceDir)
                val env = pb.environment()
                env["HOME"] = homeDir.absolutePath
                env["USERPROFILE"] = homeDir.absolutePath
                env["PATH"] = "${agyFile.parent}:/system/bin:/system/xbin:${env["PATH"].orEmpty()}"
                env["AGY_ENABLE_HUB"] = "1"
                env["ANTIGRAVITY_VSCODE_HOST"] = "1"
                env["ANTIGRAVITY_AUTH_SUCCESS_APP"] = "vscode"
                env["CI"] = "1"
                env["AGY_NO_UPDATE_PROMPT"] = "1"
                env["DEBIAN_FRONTEND"] = "noninteractive"

                val proc = pb.start()
                process = proc
                appendLog("[hub] started pid=${proc.hashCode()} port=$hubPort")

                scope.launch {
                    readStreamLogs(proc.inputStream)
                }
                scope.launch {
                    readStreamLogs(proc.errorStream)
                }
                scope.launch {
                    val code = proc.waitFor()
                    appendLog("[hub] exited with code=$code")
                    if (process === proc) {
                        process = null
                        _csrfToken.value = ""
                        if (_status.value != AgyHubStatus.STOPPED) {
                            _lastError.value = "انتهى agy --hub (كود الخروج: $code)"
                            _status.value = AgyHubStatus.ERROR
                        }
                    }
                }
            }.onFailure { err ->
                _lastError.value = err.localizedMessage ?: "تعذر بدء تشغيل agy --hub"
                _status.value = AgyHubStatus.ERROR
            }
        }
    }

    suspend fun restart(): Result<String> {
        stop()
        delay(250)
        return ensureOnline()
    }

    suspend fun stop() = lifecycleMutex.withLock {
        withContext(Dispatchers.IO) {
            _status.value = AgyHubStatus.STOPPED
            _csrfToken.value = ""
            val proc = process
            process = null
            if (proc != null) {
                runCatching { proc.destroy() }
                runCatching {
                    if (!proc.waitFor(2, TimeUnit.SECONDS)) {
                        proc.destroyForcibly()
                    }
                }
            }
        }
    }

    suspend fun refreshCsrfToken(): String = withContext(Dispatchers.IO) {
        val tok = fetchCsrfToken()
        if (tok.isNotBlank()) {
            _csrfToken.value = tok
            if (_status.value != AgyHubStatus.ONLINE) {
                _status.value = AgyHubStatus.ONLINE
            }
        }
        tok
    }

    private fun isPortAcceptingConnections(): Boolean = runCatching {
        Socket().use { sock ->
            sock.connect(InetSocketAddress("127.0.0.1", hubPort), 400)
            true
        }
    }.getOrDefault(false)

    private fun fetchCsrfToken(): String {
        val req = Request.Builder()
            .url("http://127.0.0.1:$hubPort/")
            .header("User-Agent", "MidoAi-AgyHub")
            .get()
            .build()

        return runCatching {
            probeHttpClient.newCall(req).execute().use { resp ->
                val headerTok = resp.header("x-codeium-csrf-token")?.trim().orEmpty()
                if (headerTok.isNotEmpty()) return@use headerTok

                val body = resp.body?.string().orEmpty().take(128 * 1024)
                CSRF_JSON_REGEX.find(body)?.groupValues?.getOrNull(1)?.trim()
                    ?.takeIf { it.isNotEmpty() }
                    ?: CSRF_HTML_REGEX.find(body)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            }
        }.getOrDefault("")
    }

    private suspend fun readStreamLogs(stream: java.io.InputStream) {
        runCatching {
            BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).useLines { lines ->
                lines.forEach { rawLine ->
                    val clean = rawLine.trim()
                    if (clean.isEmpty()) return@forEach
                    appendLog(clean)
                    if (clean.contains("accounts.google.com", ignoreCase = true)) {
                        LOGIN_URL_REGEX.findAll(clean).forEach { m ->
                            val url = m.value.trimEnd('.', ',', ')', '"', '\'')
                            if (url.startsWith("https://accounts.google.com", ignoreCase = true)) {
                                _loginUrls.tryEmit(url)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun appendLog(line: String) {
        val current = _recentLogs.value
        val updated = (current + line).takeLast(MAX_LOG_LINES)
        _recentLogs.value = updated
    }

    companion object {
        const val DEFAULT_HUB_PORT = 13235
        private const val MAX_LOG_LINES = 80
        private val LOGIN_URL_REGEX = Regex("https://accounts\\.google\\.com/[^\\s\"'<>]+")
        private val CSRF_JSON_REGEX = Regex("\"csrfToken\"\\s*:\\s*\"([^\"]+)\"")
        private val CSRF_HTML_REGEX = Regex("(?i)(?:csrf[_-]?token|csrfToken)[\"']?\\s*[:=]\\s*[\"']([^\"']+)[\"']")
    }
}
