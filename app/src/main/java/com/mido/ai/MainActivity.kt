package com.mido.ai

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mido.ai.ui.ChatViewModel
import com.mido.ai.ui.screens.ChatRootScreen
import com.mido.ai.ui.theme.AppColorMode
import com.mido.ai.ui.theme.MidoAiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val app = applicationContext as? MidoAiApp
        val previousCrash = app?.getLastCrashReport()
        if (previousCrash != null) {
            openCrashFallback(previousCrash)
            return
        }

        try {
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
                navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
            )
            setContent {
                val chatViewModel: ChatViewModel = viewModel()
                val settings by chatViewModel.settings.collectAsState()
                val systemDark = isSystemInDarkTheme()
                val isDark = when (settings.colorMode) {
                    AppColorMode.DARK -> true
                    AppColorMode.LIGHT -> false
                    AppColorMode.SYSTEM -> systemDark
                }

                val view = LocalView.current
                LaunchedEffect(isDark, view) {
                    runCatching {
                        val controller = WindowCompat.getInsetsController(window, view)
                        controller.isAppearanceLightStatusBars = !isDark
                        controller.isAppearanceLightNavigationBars = !isDark
                    }
                }

                MidoAiTheme(
                    colorMode = settings.colorMode,
                    pureOledBlack = settings.oledPureBlack,
                    accentColor = settings.accentColor,
                    fontStyle = settings.fontStyle,
                    customFontPath = settings.customFontPath,
                    language = settings.language,
                    hapticGlassEnabled = settings.hapticGlassEnabled
                ) {
                    ChatRootScreen(viewModel = chatViewModel)
                }
            }
        } catch (t: Throwable) {
            val report = app?.formatCrashReport("MainActivity.onCreate", t)
                ?: t.stackTraceToString()
            app?.saveCrashReportSync(report)
            openCrashFallback(report)
        }
    }

    private fun openCrashFallback(report: String) {
        startActivity(
            Intent(this, CrashFallbackActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                putExtra(CrashFallbackActivity.EXTRA_CRASH_REPORT, report)
            }
        )
        finish()
    }
}
