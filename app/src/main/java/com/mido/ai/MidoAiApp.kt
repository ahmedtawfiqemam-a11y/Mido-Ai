package com.mido.ai

import android.app.Application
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
        PDFBoxResourceLoader.init(applicationContext)
        database = AppDatabase.getInstance(this)
        settingsManager = SettingsManager(this)
        aiClient = AiClient(settingsManager)
        cloudSyncManager = CloudSyncManager(this, database.chatDao(), settingsManager)
        settingsManager.onSyncedSettingsChanged = { cloudSyncManager.schedulePushSettings() }
    }
}
