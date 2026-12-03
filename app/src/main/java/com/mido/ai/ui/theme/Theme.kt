package com.mido.ai.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import com.mido.ai.R
import com.mido.ai.data.local.AppFontStyle
import java.io.File

object MidoColors {
    val OledBlack = Color(0xFF000000)
    val SoftBlack = Color(0xFF0B0B0E)
    val SurfaceCard = Color(0xFF161618)
    val CapsuleSurface = Color(0xFF1E1E20)
    val InputSurface = Color(0xFF202022)
    val UserBubble = Color(0xFF232327)
    val CodeBlockBg = Color(0xFF101013)
    val BorderSubtle = Color(0xFF2C2C30)
    val DividerSubtle = Color(0xFF242428)

    val PurpleAccent = Color(0xFFA855F7)
    val PurpleDim = Color(0xFF472C63)
    val TextPrimary = Color(0xFFF5F5F7)
    val TextSecondary = Color(0xFF8E8E93)
    val SuccessGreen = Color(0xFF34D399)
    val ErrorRed = Color(0xFFF87171)
    val WarningAmber = Color(0xFFFBBF24)
}

val IbmPlexArabicFontFamily = FontFamily(
    Font(R.font.ibm_plex_sans_arabic_light, FontWeight.Light),
    Font(R.font.ibm_plex_sans_arabic_regular, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_arabic_medium, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_arabic_semibold, FontWeight.SemiBold),
    Font(R.font.ibm_plex_sans_arabic_bold, FontWeight.Bold)
)

@Composable
private fun rememberAppFontFamily(
    fontStyle: AppFontStyle,
    customFontPath: String
): FontFamily = remember(fontStyle, customFontPath) {
    when (fontStyle) {
        AppFontStyle.IBM_PLEX_ARABIC -> IbmPlexArabicFontFamily
        AppFontStyle.SYSTEM_DEFAULT -> FontFamily.Default
        AppFontStyle.CUSTOM_FILE -> {
            val file = customFontPath.takeIf { it.isNotBlank() }?.let(::File)
            if (file != null && file.isFile) {
                runCatching { FontFamily(Font(file = file, weight = FontWeight.Normal)) }
                    .getOrDefault(IbmPlexArabicFontFamily)
            } else {
                IbmPlexArabicFontFamily
            }
        }
    }
}

private fun buildMidoTypography(fontFamily: FontFamily): Typography {
    val base = Typography()
    return Typography(
        displayLarge = base.displayLarge.copy(fontFamily = fontFamily),
        displayMedium = base.displayMedium.copy(fontFamily = fontFamily),
        displaySmall = base.displaySmall.copy(fontFamily = fontFamily),
        headlineLarge = base.headlineLarge.copy(fontFamily = fontFamily),
        headlineMedium = base.headlineMedium.copy(fontFamily = fontFamily),
        headlineSmall = base.headlineSmall.copy(fontFamily = fontFamily),
        titleLarge = base.titleLarge.copy(fontFamily = fontFamily),
        titleMedium = base.titleMedium.copy(fontFamily = fontFamily),
        titleSmall = base.titleSmall.copy(fontFamily = fontFamily),
        bodyLarge = base.bodyLarge.copy(fontFamily = fontFamily),
        bodyMedium = base.bodyMedium.copy(fontFamily = fontFamily),
        bodySmall = base.bodySmall.copy(fontFamily = fontFamily),
        labelLarge = base.labelLarge.copy(fontFamily = fontFamily),
        labelMedium = base.labelMedium.copy(fontFamily = fontFamily),
        labelSmall = base.labelSmall.copy(fontFamily = fontFamily)
    )
}

@Composable
fun MidoAiTheme(
    pureOledBlack: Boolean = true,
    fontStyle: AppFontStyle = AppFontStyle.IBM_PLEX_ARABIC,
    customFontPath: String = "",
    language: AppLanguage = AppLanguage.ARABIC,
    hapticGlassEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val bg = if (pureOledBlack) MidoColors.OledBlack else MidoColors.SoftBlack
    val fontFamily = rememberAppFontFamily(fontStyle = fontStyle, customFontPath = customFontPath)
    val typography = remember(fontFamily) { buildMidoTypography(fontFamily) }
    val strings = remember(language) { stringsFor(language) }
    val layoutDir = if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val colorScheme = darkColorScheme(
        primary = MidoColors.PurpleAccent,
        onPrimary = Color.White,
        background = bg,
        onBackground = MidoColors.TextPrimary,
        surface = MidoColors.SurfaceCard,
        onSurface = MidoColors.TextPrimary,
        surfaceVariant = MidoColors.CapsuleSurface,
        onSurfaceVariant = MidoColors.TextSecondary,
        outline = MidoColors.BorderSubtle,
        error = MidoColors.ErrorRed
    )

    CompositionLocalProvider(
        LocalAppStrings provides strings,
        LocalLayoutDirection provides layoutDir,
        LocalHapticGlassEnabled provides hapticGlassEnabled
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}
