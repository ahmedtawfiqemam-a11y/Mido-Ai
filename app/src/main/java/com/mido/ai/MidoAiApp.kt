package com.mido.ai

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import com.mido.ai.data.agy.AgyGrpcClient
import com.mido.ai.data.agy.AgyHubManager
import com.mido.ai.data.agy.AgyInstaller
import com.mido.ai.data.local.AppDatabase
import com.mido.ai.data.local.SettingsManager
import com.mido.ai.data.remote.AiClient
import com.mido.ai.data.remote.CloudSyncManager
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import java.io.File
import kotlin.system.exitProcess

class MidoAiApp : Application() {

    lateinit var database: AppDatabase
        private set

    lateinit var settingsManager: SettingsManager
        private set

    lateinit var aiClient: AiClient
        private set

    lateinit var cloudSyncManager: CloudSyncManager
        private set

    lateinit var agyInstaller: AgyInstaller
        private set

    lateinit var agyHubManager: AgyHubManager
        private set

    lateinit var agyGrpcClient: AgyGrpcClient
        private set

    @Volatile
    var startupInitError: String? = null
        private set

    override fun onCreate() {
        super.onCreate()
        if (isCrashProcess()) return

        installCrashRecorder()
        try {
            PDFBoxResourceLoader.init(applicationContext)
            database = AppDatabase.getInstance(this)
            settingsManager = SettingsManager(this)
            aiClient = AiClient(settingsManager)
            cloudSyncManager = CloudSyncManager(this, database.chatDao(), settingsManager)
            agyInstaller = AgyInstaller(this)
            agyHubManager = AgyHubManager(this, agyInstaller)
            agyGrpcClient = AgyGrpcClient(agyHubManager)
            settingsManager.onSyncedSettingsChanged = { cloudSyncManager.schedulePushSettings() }
        } catch (t: Throwable) {
            val report = formatCrashReport("MidoAiApp.onCreate", t)
            startupInitError = report
            saveCrashReportSync(report)
        }
    }

    private fun isCrashProcess(): Boolean {
        val name = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            getProcessName()
        } else {
            val pid = Process.myPid()
            val am = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            am?.runningAppProcesses?.firstOrNull { it.pid == pid }?.processName.orEmpty()
        }
        return name.endsWith(":crash")
    }

    private fun installCrashRecorder() {
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            val report = formatCrashReport("Thread:${thread.name}", throwable)
            saveCrashReportSync(report)
            try {
                val intent = Intent(this, CrashFallbackActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    putExtra(CrashFallbackActivity.EXTRA_CRASH_REPORT, report)
                }
                startActivity(intent)
            } catch (_: Throwable) {
                // Fallback file + prefs already committed for next launch
            }
            Process.killProcess(Process.myPid())
            exitProcess(10)
        }
    }

    fun formatCrashReport(where: String, throwable: Throwable): String = buildString {
        appendLine("App: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (SDK ${Build.VERSION.SDK_INT})")
        appendLine("Where: $where")
        appendLine("Error: ${throwable::class.java.name}: ${throwable.message}")
        appendLine()
        append(throwable.stackTraceToString().take(6000))
    }

    fun saveCrashReportSync(report: String) {
        runCatching {
            File(filesDir, CrashFallbackActivity.CRASH_FILE_NAME).writeText(report)
        }
        runCatching {
            getSharedPreferences(CrashFallbackActivity.CRASH_PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(CrashFallbackActivity.KEY_LAST_CRASH, report)
                .commit()
        }
    }

    fun getLastCrashReport(): String? {
        val currentTag = "(${BuildConfig.VERSION_CODE})"
        val raw = startupInitError
            ?: runCatching {
                File(filesDir, CrashFallbackActivity.CRASH_FILE_NAME)
                    .takeIf { it.isFile }
                    ?.readText()
                    ?.takeIf { it.isNotBlank() }
            }.getOrNull()
            ?: runCatching {
                getSharedPreferences(CrashFallbackActivity.CRASH_PREFS, Context.MODE_PRIVATE)
                    .getString(CrashFallbackActivity.KEY_LAST_CRASH, null)
                    ?.takeIf { it.isNotBlank() }
            }.getOrNull()
            ?: return null

        val firstLine = raw.lineSequence().firstOrNull().orEmpty()
        if (firstLine.startsWith("App:") && !firstLine.contains(currentTag)) {
            clearLastCrashReport()
            return null
        }
        return raw
    }

    fun clearLastCrashReport() {
        startupInitError = null
        CrashFallbackActivity.clearSavedCrashState(this)
    }
}
