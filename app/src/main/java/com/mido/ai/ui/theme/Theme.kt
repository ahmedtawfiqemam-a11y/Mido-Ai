package com.mido.ai.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import com.mido.ai.R
import com.mido.ai.data.local.AppFontStyle
import java.io.File

enum class AppColorMode(val id: String) {
    LIGHT("light"),
    DARK("dark"),
    SYSTEM("system");

    companion object {
        fun fromId(id: String?): AppColorMode =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: DARK
    }
}

/**
 * 10 Accent Colors matching the exact picker palette & order:
 * Blue, Cyan, Green, Lime, Yellow, Orange, Pink, Soft Orchid, Purple (default), White.
 */
enum class AppAccentColor(
    val id: String,
    val swatchColor: Color
) {
    BLUE("blue", Color(0xFF3B82F6)),
    CYAN("cyan", Color(0xFF0EA5E9)),
    GREEN("green", Color(0xFF10B981)),
    LIME("lime", Color(0xFF84CC16)),
    YELLOW("yellow", Color(0xFFFACC15)),
    ORANGE("orange", Color(0xFFF97316)),
    PINK("pink", Color(0xFFF472B6)),
    ORCHID("orchid", Color(0xFFC060D8)),
    PURPLE("purple", Color(0xFFA855F7)),
    WHITE("white", Color(0xFFF5F5F7));

    fun resolvePrimary(isDarkTheme: Boolean): Color = when {
        this == WHITE && !isDarkTheme -> Color(0xFF1C1C24)
        else -> swatchColor
    }

    fun resolveOnPrimary(isDarkTheme: Boolean): Color {
        val primary = resolvePrimary(isDarkTheme)
        return if (primary.luminance() > 0.52f) Color(0xFF0B0B0E) else Color.White
    }

    fun resolveLightStop(isDarkTheme: Boolean): Color =
        lerp(resolvePrimary(isDarkTheme), Color.White, if (this == WHITE) 0.12f else 0.30f)

    fun resolveDarkStop(isDarkTheme: Boolean): Color =
        lerp(resolvePrimary(isDarkTheme), Color.Black, if (this == WHITE && !isDarkTheme) 0.1f else 0.25f)

    companion object {
        fun fromId(id: String?): AppAccentColor =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: PURPLE
    }
}

val LocalMidoDarkTheme = staticCompositionLocalOf { true }
val LocalMidoAccent = staticCompositionLocalOf { AppAccentColor.PURPLE }

object MidoColors {
    var IsDarkTheme by mutableStateOf(true)
    var OledBlack by mutableStateOf(Color(0xFF000000))
    var SoftBlack by mutableStateOf(Color(0xFF0B0B0E))
    var ScaffoldBg by mutableStateOf(Color(0xFF000000))
    var SurfaceCard by mutableStateOf(Color(0xFF16161A))
    var CapsuleSurface by mutableStateOf(Color(0xFF1E1E22))
    var InputSurface by mutableStateOf(Color(0xFF202025))
    var GlassSurface by mutableStateOf(Color(0xFF17171D))
    var GlassPopoverBg by mutableStateOf(Color(0xFF26262C))
    var SheetBg by mutableStateOf(Color(0xFF0E0E13))
    var DrawerBg by mutableStateOf(Color(0xFF131317))
    var DrawerActiveRow by mutableStateOf(Color(0xFF2B2B31))
    var UserBubble by mutableStateOf(Color(0xFF232328))
    var CodeBlockBg by mutableStateOf(Color(0xFF101014))
    var CodeHeaderBg by mutableStateOf(Color(0xFF181820))
    var BorderSubtle by mutableStateOf(Color(0xFF2C2C32))
    var DividerSubtle by mutableStateOf(Color(0xFF24242A))

    var PurpleAccent by mutableStateOf(AppAccentColor.PURPLE.resolvePrimary(true))
    var OnAccent by mutableStateOf(AppAccentColor.PURPLE.resolveOnPrimary(true))
    var AccentGradientLight by mutableStateOf(AppAccentColor.PURPLE.resolveLightStop(true))
    var AccentGradientDark by mutableStateOf(AppAccentColor.PURPLE.resolveDarkStop(true))
    var PurpleDim by mutableStateOf(lerp(AppAccentColor.PURPLE.resolvePrimary(true), Color(0xFF141418), 0.70f))

    var TextPrimary by mutableStateOf(Color(0xFFF5F5F7))
    var TextSecondary by mutableStateOf(Color(0xFF8E8E93))
    val SuccessGreen = Color(0xFF34D399)
    val ErrorRed = Color(0xFFF87171)
    val WarningAmber = Color(0xFFFBBF24)

    fun applyTheme(
        isDark: Boolean,
        pureOledBlack: Boolean,
        accent: AppAccentColor
    ) {
        val primary = accent.resolvePrimary(isDark)
        val onPrimary = accent.resolveOnPrimary(isDark)
        val lightStop = accent.resolveLightStop(isDark)
        val darkStop = accent.resolveDarkStop(isDark)
        val dim = lerp(primary, if (isDark) Color(0xFF141418) else Color(0xFFEAEAEE), 0.70f)

        Snapshot.withoutReadObservation {
            if (IsDarkTheme != isDark) IsDarkTheme = isDark
            if (PurpleAccent != primary) PurpleAccent = primary
            if (OnAccent != onPrimary) OnAccent = onPrimary
            if (AccentGradientLight != lightStop) AccentGradientLight = lightStop
            if (AccentGradientDark != darkStop) AccentGradientDark = darkStop
            if (PurpleDim != dim) PurpleDim = dim

            if (isDark) {
                val oled = Color(0xFF000000)
                val soft = Color(0xFF0B0B0E)
                val bg = if (pureOledBlack) oled else soft
                if (OledBlack != oled) OledBlack = oled
                if (SoftBlack != soft) SoftBlack = soft
                if (ScaffoldBg != bg) ScaffoldBg = bg
                if (SurfaceCard != Color(0xFF16161A)) SurfaceCard = Color(0xFF16161A)
                if (CapsuleSurface != Color(0xFF1E1E22)) CapsuleSurface = Color(0xFF1E1E22)
                if (InputSurface != Color(0xFF202025)) InputSurface = Color(0xFF202025)
                if (GlassSurface != Color(0xFF17171D)) GlassSurface = Color(0xFF17171D)
                if (GlassPopoverBg != Color(0xFF26262C)) GlassPopoverBg = Color(0xFF26262C)
                if (SheetBg != Color(0xFF0E0E13)) SheetBg = Color(0xFF0E0E13)
                if (DrawerBg != Color(0xFF131317)) DrawerBg = Color(0xFF131317)
                if (DrawerActiveRow != Color(0xFF2B2B31)) DrawerActiveRow = Color(0xFF2B2B31)
                if (UserBubble != Color(0xFF232328)) UserBubble = Color(0xFF232328)
                if (CodeBlockBg != Color(0xFF101014)) CodeBlockBg = Color(0xFF101014)
                if (CodeHeaderBg != Color(0xFF181820)) CodeHeaderBg = Color(0xFF181820)
                if (BorderSubtle != Color(0xFF2C2C32)) BorderSubtle = Color(0xFF2C2C32)
                if (DividerSubtle != Color(0xFF24242A)) DividerSubtle = Color(0xFF24242A)
                if (TextPrimary != Color(0xFFF5F5F7)) TextPrimary = Color(0xFFF5F5F7)
                if (TextSecondary != Color(0xFF8E8E93)) TextSecondary = Color(0xFF8E8E93)
            } else {
                val lightBg = Color(0xFFF6F6FA)
                val lightSoft = Color(0xFFFDFDFF)
                if (OledBlack != lightBg) OledBlack = lightBg
                if (SoftBlack != lightSoft) SoftBlack = lightSoft
                if (ScaffoldBg != lightBg) ScaffoldBg = lightBg
                if (SurfaceCard != Color(0xFFFFFFFF)) SurfaceCard = Color(0xFFFFFFFF)
                if (CapsuleSurface != Color(0xFFECECF2)) CapsuleSurface = Color(0xFFECECF2)
                if (InputSurface != Color(0xFFFFFFFF)) InputSurface = Color(0xFFFFFFFF)
                if (GlassSurface != Color(0xFFFEFEFF)) GlassSurface = Color(0xFFFEFEFF)
                if (GlassPopoverBg != Color(0xFFFFFFFF)) GlassPopoverBg = Color(0xFFFFFFFF)
                if (SheetBg != Color(0xFFF7F7FB)) SheetBg = Color(0xFFF7F7FB)
                if (DrawerBg != Color(0xFFF3F3F8)) DrawerBg = Color(0xFFF3F3F8)
                if (DrawerActiveRow != Color(0xFFE3E3EC)) DrawerActiveRow = Color(0xFFE3E3EC)
                if (UserBubble != Color(0xFFE8E8F0)) UserBubble = Color(0xFFE8E8F0)
                if (CodeBlockBg != Color(0xFF14141A)) CodeBlockBg = Color(0xFF14141A)
                if (CodeHeaderBg != Color(0xFF1E1E27)) CodeHeaderBg = Color(0xFF1E1E27)
                if (BorderSubtle != Color(0xFFDCDCE6)) BorderSubtle = Color(0xFFDCDCE6)
                if (DividerSubtle != Color(0xFFE6E6EF)) DividerSubtle = Color(0xFFE6E6EF)
                if (TextPrimary != Color(0xFF111116)) TextPrimary = Color(0xFF111116)
                if (TextSecondary != Color(0xFF63636D)) TextSecondary = Color(0xFF63636D)
            }
        }
    }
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
    colorMode: AppColorMode = AppColorMode.DARK,
    pureOledBlack: Boolean = true,
    accentColor: AppAccentColor = AppAccentColor.PURPLE,
    fontStyle: AppFontStyle = AppFontStyle.IBM_PLEX_ARABIC,
    customFontPath: String = "",
    language: AppLanguage = AppLanguage.ARABIC,
    hapticGlassEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (colorMode) {
        AppColorMode.DARK -> true
        AppColorMode.LIGHT -> false
        AppColorMode.SYSTEM -> systemDark
    }

    MidoColors.applyTheme(isDark = isDark, pureOledBlack = pureOledBlack, accent = accentColor)

    val bg = MidoColors.ScaffoldBg
    val fontFamily = rememberAppFontFamily(fontStyle = fontStyle, customFontPath = customFontPath)
    val typography = remember(fontFamily) { buildMidoTypography(fontFamily) }
    val strings = remember(language) { stringsFor(language) }
    val layoutDir = if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = MidoColors.PurpleAccent,
            onPrimary = MidoColors.OnAccent,
            background = bg,
            onBackground = MidoColors.TextPrimary,
            surface = MidoColors.SurfaceCard,
            onSurface = MidoColors.TextPrimary,
            surfaceVariant = MidoColors.CapsuleSurface,
            onSurfaceVariant = MidoColors.TextSecondary,
            outline = MidoColors.BorderSubtle,
            error = MidoColors.ErrorRed
        )
    } else {
        lightColorScheme(
            primary = MidoColors.PurpleAccent,
            onPrimary = MidoColors.OnAccent,
            background = bg,
            onBackground = MidoColors.TextPrimary,
            surface = MidoColors.SurfaceCard,
            onSurface = MidoColors.TextPrimary,
            surfaceVariant = MidoColors.CapsuleSurface,
            onSurfaceVariant = MidoColors.TextSecondary,
            outline = MidoColors.BorderSubtle,
            error = MidoColors.ErrorRed
        )
    }

    CompositionLocalProvider(
        LocalAppStrings provides strings,
        LocalLayoutDirection provides layoutDir,
        LocalHapticGlassEnabled provides hapticGlassEnabled,
        LocalMidoDarkTheme provides isDark,
        LocalMidoAccent provides accentColor
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}
