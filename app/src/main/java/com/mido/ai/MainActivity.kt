package com.mido.ai

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mido.ai.ui.ChatViewModel
import com.mido.ai.ui.screens.ChatRootScreen
import com.mido.ai.ui.theme.MidoAiTheme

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

            MidoAiTheme(
                pureOledBlack = settings.oledPureBlack,
                fontStyle = settings.fontStyle,
                customFontPath = settings.customFontPath
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    ChatRootScreen(viewModel = chatViewModel)
                }
            }
        }
    }
}
