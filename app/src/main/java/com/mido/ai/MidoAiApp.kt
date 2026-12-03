package com.mido.ai

import android.app.Application
import android.content.Context
import android.os.Build
import com.mido.ai.data.local.AppDatabase
import com.mido.ai.data.local.SettingsManager
import com.mido.ai.data.remote.AiClient
import com.mido.ai.data.remote.CloudSyncManager
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader

class MidoAiApp : Application() {

    lateinit var database: AppDatabase
        private set

    lateinit var settingsManager: SettingsManager
        private set

    lateinit var aiClient: AiClient
        private set

    lateinit var cloudSyncManager: CloudSyncManager
        private set

    override fun onCreate() {
        super.onCreate()
        installCrashRecorder()
        PDFBoxResourceLoader.init(applicationContext)
        database = AppDatabase.getInstance(this)
        settingsManager = SettingsManager(this)
        aiClient = AiClient(settingsManager)
        cloudSyncManager = CloudSyncManager(this, database.chatDao(), settingsManager)
        settingsManager.onSyncedSettingsChanged = { cloudSyncManager.schedulePushSettings() }
    }

    private fun installCrashRecorder() {
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val report = buildString {
                    appendLine("App: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                    appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (SDK ${Build.VERSION.SDK_INT})")
                    appendLine("Thread: ${thread.name}")
                    appendLine("Error: ${throwable::class.java.name}: ${throwable.message}")
                    appendLine()
                    append(throwable.stackTraceToString().take(6000))
                }
                getSharedPreferences(CRASH_PREFS, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_LAST_CRASH, report)
                    .commit()
            } catch (_: Throwable) {
                // Never mask original crash if SharedPreferences fails
            }
            previousHandler?.uncaughtException(thread, throwable)
        }
    }

    fun getLastCrashReport(): String? = runCatching {
        getSharedPreferences(CRASH_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LAST_CRASH, null)
            ?.takeIf { it.isNotBlank() }
    }.getOrNull()

    fun clearLastCrashReport() {
        runCatching {
            getSharedPreferences(CRASH_PREFS, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_LAST_CRASH)
                .apply()
        }
    }

    companion object {
        private const val CRASH_PREFS = "mido_crash_diag"
        private const val KEY_LAST_CRASH = "last_crash_trace"
    }
}
