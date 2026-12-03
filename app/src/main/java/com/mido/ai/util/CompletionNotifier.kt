package com.mido.ai.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.mido.ai.MainActivity
import com.mido.ai.R
import com.mido.ai.data.local.AppSettings
import com.mido.ai.data.local.CompletionSoundMode
import com.mido.ai.data.local.SettingsManager
import java.io.File

object CompletionNotifier {

    private const val CHANNEL_ID = "mido_ai_completion"
    private const val CHANNEL_NAME = "Mido AI Responses"
    private const val NOTIF_ID = 4401

    @Volatile
    private var activePlayer: MediaPlayer? = null

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Alerts when Mido AI finishes generating an answer"
                    // Silent channel so alternating MediaPlayer chimes (#3 & #4) play cleanly without system conflict
                    setSound(null, null)
                    enableVibration(false)
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    fun playCompletionSound(
        context: Context,
        settings: AppSettings,
        settingsManager: SettingsManager,
        previewSpecificMode: CompletionSoundMode? = null
    ) {
        val mode = previewSpecificMode ?: settings.completionSoundMode
        if (mode == CompletionSoundMode.OFF) return

        val appCtx = context.applicationContext
        val rawRes: Int? = when (mode) {
            CompletionSoundMode.ALTERNATING -> {
                val idx = settingsManager.consumeNextAlternatingSoundIndex()
                if (idx == 0) R.raw.sound_warm_marimba else R.raw.sound_ai_velvet
            }
            CompletionSoundMode.MARIMBA -> R.raw.sound_warm_marimba
            CompletionSoundMode.VELVET -> R.raw.sound_ai_velvet
            CompletionSoundMode.CUSTOM -> null
            CompletionSoundMode.OFF -> null
        }

        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        runCatching {
            activePlayer?.runCatching {
                if (isPlaying) stop()
                release()
            }
            activePlayer = null

            val player = MediaPlayer().apply {
                setAudioAttributes(attrs)
                if (mode == CompletionSoundMode.CUSTOM && settings.customSoundPath.isNotBlank() && File(settings.customSoundPath).isFile) {
                    setDataSource(appCtx, Uri.fromFile(File(settings.customSoundPath)))
                } else {
                    val resId = rawRes ?: R.raw.sound_warm_marimba
                    val uri = Uri.parse("android.resource://${appCtx.packageName}/$resId")
                    setDataSource(appCtx, uri)
                }
                setOnCompletionListener { mp ->
                    mp.release()
                    if (activePlayer === mp) activePlayer = null
                }
                setOnErrorListener { mp, _, _ ->
                    mp.release()
                    if (activePlayer === mp) activePlayer = null
                    true
                }
                prepareAsync()
                setOnPreparedListener { mp ->
                    mp.start()
                }
            }
            activePlayer = player
        }
    }

    fun showCompletionNotification(
        context: Context,
        title: String,
        shortSummary: String
    ) {
        val appCtx = context.applicationContext
        ensureChannel(appCtx)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                appCtx,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val launchIntent = Intent(appCtx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            appCtx,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(appCtx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_mido)
            .setContentTitle(title)
            .setContentText(shortSummary)
            .setStyle(NotificationCompat.BigTextStyle().bigText(shortSummary))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setSilent(true)
            .setContentIntent(pi)

        runCatching {
            NotificationManagerCompat.from(appCtx).notify(NOTIF_ID, builder.build())
        }
    }
}
