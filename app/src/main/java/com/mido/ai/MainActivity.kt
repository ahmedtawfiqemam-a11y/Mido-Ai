package com.mido.ai

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mido.ai.ui.ChatViewModel
import com.mido.ai.ui.screens.ChatRootScreen
import com.mido.ai.ui.theme.AppColorMode
import com.mido.ai.ui.theme.AppLanguage
import com.mido.ai.ui.theme.MidoAiTheme
import com.mido.ai.ui.theme.MidoColors

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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

            val app = applicationContext as? MidoAiApp
            var crashReport by remember { mutableStateOf(app?.getLastCrashReport()) }

            MidoAiTheme(
                colorMode = settings.colorMode,
                pureOledBlack = settings.oledPureBlack,
                accentColor = settings.accentColor,
                fontStyle = settings.fontStyle,
                customFontPath = settings.customFontPath,
                language = settings.language,
                hapticGlassEnabled = settings.hapticGlassEnabled
            ) {
                val activeCrash = crashReport
                if (activeCrash != null) {
                    val isAr = settings.language == AppLanguage.ARABIC
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MidoColors.ScaffoldBg)
                    ) {
                        AlertDialog(
                            onDismissRequest = {
                                app?.clearLastCrashReport()
                                crashReport = null
                            },
                            containerColor = MidoColors.GlassPopoverBg,
                            titleContentColor = MidoColors.TextPrimary,
                            textContentColor = MidoColors.TextSecondary,
                            title = {
                                Text(
                                    text = if (isAr) "تقرير الخطأ السابق" else "Previous Crash Report"
                                )
                            },
                            text = {
                                Text(
                                    text = activeCrash,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp,
                                    color = MidoColors.TextSecondary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 280.dp)
                                        .verticalScroll(rememberScrollState())
                                )
                            },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("Mido Crash Log", activeCrash))
                                        Toast.makeText(
                                            this@MainActivity,
                                            if (isAr) "تم نسخ التقرير" else "Report copied",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        app?.clearLastCrashReport()
                                        crashReport = null
                                    }
                                ) {
                                    Text(if (isAr) "نسخ ومتابعة" else "Copy & Continue")
                                }
                            },
                            dismissButton = {
                                TextButton(
                                    onClick = {
                                        app?.clearLastCrashReport()
                                        crashReport = null
                                    }
                                ) {
                                    Text(if (isAr) "تجاهل" else "Dismiss")
                                }
                            }
                        )
                    }
                } else {
                    ChatRootScreen(viewModel = chatViewModel)
                }
            }
        }
    }
}
