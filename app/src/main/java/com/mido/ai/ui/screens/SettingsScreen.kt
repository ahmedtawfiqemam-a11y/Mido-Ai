package com.mido.ai.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.mido.ai.BuildConfig
import com.mido.ai.data.local.AppFontStyle
import com.mido.ai.data.local.AppSettings
import com.mido.ai.data.local.SettingsManager
import com.mido.ai.data.remote.AiProvider
import com.mido.ai.data.remote.CloudSyncManager
import com.mido.ai.data.remote.CloudSyncState
import com.mido.ai.data.remote.CloudUserProfile
import com.mido.ai.ui.components.BadgeFontPurple
import com.mido.ai.ui.components.BadgeKeysLockPurple
import com.mido.ai.ui.components.BadgeMemoryBookOrange
import com.mido.ai.ui.components.BadgeOledThemeDark
import com.mido.ai.ui.components.BadgePersonaBlue
import com.mido.ai.ui.components.BadgePluginsGreen
import com.mido.ai.ui.components.BadgeUpdatesCyan
import com.mido.ai.ui.components.MidoArchiveBoxIcon
import com.mido.ai.ui.components.MidoBackArrowRtlIcon
import com.mido.ai.ui.components.MidoBellIcon
import com.mido.ai.ui.components.MidoChevronStartIcon
import com.mido.ai.ui.components.MidoCustomizeSlidersIcon
import com.mido.ai.ui.components.MidoGearIcon
import com.mido.ai.ui.components.MidoInfoCircleIcon
import com.mido.ai.ui.components.MidoLockIcon
import com.mido.ai.ui.components.MidoSearchIcon
import com.mido.ai.ui.components.MidoShieldCheckIcon
import com.mido.ai.ui.components.MidoStorageIcon
import com.mido.ai.ui.components.MidoUsageMonitorIcon
import com.mido.ai.ui.components.MidoVoiceWaveIcon
import com.mido.ai.ui.components.WhatsNewDialog
import com.mido.ai.ui.theme.MidoColors
import com.mido.ai.update.UpdateState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class SettingsPage(val titleAr: String) {
    MAIN("الإعدادات"),
    ACCOUNT("الحساب والمزامنة السحابية"),
    CUSTOMIZE("تخصيص"),
    USAGE("الاستخدام والحدود"),
    GENERAL("عام"),
    VOICE("الصوت"),
    PROVIDERS("المزودين والمفاتيح"),
    STORAGE("التخزين والبيانات"),
    UPDATES("التحديثات وما الجديد")
}

private val GroupedCardBg = Color(0xFF18181A)
private val GroupedCardBorder = Color(0xFF26262A)
private val CircleHeaderBg = Color(0xFF1E1E20)
private val CircleHeaderBorder = Color(0xFF2D2D33)

@Composable
fun SettingsScreen(
    settings: AppSettings,
    settingsManager: SettingsManager,
    cloudSyncManager: CloudSyncManager,
    cloudUser: CloudUserProfile?,
    cloudSyncState: CloudSyncState,
    updateState: UpdateState,
    initialPage: SettingsPage = SettingsPage.MAIN,
    onCheckUpdates: () -> Unit,
    onResetUpdateNotice: () -> Unit,
    onTestProvider: suspend (AiProvider) -> Result<String>,
    onClearAllHistory: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    val pageStack = remember(initialPage) { mutableStateListOf(initialPage) }
    val currentPage = pageStack.lastOrNull() ?: SettingsPage.MAIN

    fun navigateTo(page: SettingsPage) {
        if (currentPage != page) pageStack.add(page)
    }

    fun navigateBack() {
        if (pageStack.size > 1) {
            pageStack.removeAt(pageStack.lastIndex)
        } else {
            onBack()
        }
    }

    BackHandler { navigateBack() }

    var searchQuery by remember { mutableStateOf("") }
    var editingProvider by remember { mutableStateOf<AiProvider?>(null) }
    var showMemoryDialog by remember { mutableStateOf(false) }
    var showPersonaDialog by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showUpdateRepoDialog by remember { mutableStateOf(false) }
    var showWhatsNewDialog by remember { mutableStateOf(false) }
    var showFontPickerDialog by remember { mutableStateOf(false) }
    var showAboutDevDialog by remember { mutableStateOf(false) }
    var showEmailAuthDialog by remember { mutableStateOf(false) }

    val fontPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val res = settingsManager.importCustomFontFromUri(uri)
                withContext(Dispatchers.Main) {
                    res.fold(
                        onSuccess = { name ->
                            showFontPickerDialog = false
                            Toast.makeText(context, "تم تفعيل الخط: $name", Toast.LENGTH_SHORT).show()
                        },
                        onFailure = { err ->
                            Toast.makeText(
                                context,
                                err.message ?: "تعذر تحميل ملف الخط",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    )
                }
            }
        }
    }

    LaunchedEffect(updateState) {
        when (updateState) {
            is UpdateState.UpToDate -> {
                Toast.makeText(context, "أنت تستخدم أحدث إصدار (v${BuildConfig.VERSION_NAME})", Toast.LENGTH_SHORT).show()
                onResetUpdateNotice()
            }
            is UpdateState.Error -> {
                Toast.makeText(context, updateState.message, Toast.LENGTH_LONG).show()
                onResetUpdateNotice()
            }
            else -> Unit
        }
    }

    val activeFontLabel = when (settings.fontStyle) {
        AppFontStyle.IBM_PLEX_ARABIC -> "IBM Plex Arabic"
        AppFontStyle.SYSTEM_DEFAULT -> "النظام"
        AppFontStyle.CUSTOM_FILE -> settings.customFontName.ifBlank { "مخصص" }
    }
    val bgColor = if (settings.oledPureBlack) MidoColors.OledBlack else MidoColors.SoftBlack

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(bgColor)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top Bar matching Screenshots 1, 2 & 3 (Circle Back Right, Centered Title, Circle (i) Left on Main)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                CircleHeaderButton(
                    onClick = { navigateBack() },
                    modifier = Modifier.align(Alignment.CenterStart)
                ) {
                    MidoBackArrowRtlIcon(iconSize = 20.dp)
                }

                Text(
                    text = currentPage.titleAr,
                    color = MidoColors.TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.Center)
                )

                if (currentPage == SettingsPage.MAIN) {
                    CircleHeaderButton(
                        onClick = { showAboutDevDialog = true },
                        modifier = Modifier.align(Alignment.CenterEnd)
                    ) {
                        MidoInfoCircleIcon(iconSize = 20.dp)
                    }
                }
            }

            // Scrollable Page Body
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when (currentPage) {
                    SettingsPage.MAIN -> MainSettingsContent(
                        searchQuery = searchQuery,
                        settings = settings,
                        cloudUser = cloudUser,
                        activeFontLabel = activeFontLabel,
                        onNavigate = ::navigateTo,
                        onOpenFontPicker = { showFontPickerDialog = true },
                        onOpenMemory = { showMemoryDialog = true },
                        onOpenPersona = { showPersonaDialog = true },
                        onEditProvider = { editingProvider = it },
                        onOpenAbout = { showAboutDevDialog = true }
                    )

                    SettingsPage.ACCOUNT -> AccountSyncContent(
                        cloudUser = cloudUser,
                        cloudSyncState = cloudSyncState,
                        isCloudConfigured = cloudSyncManager.isCloudConfigured,
                        onGoogleSignIn = {
                            scope.launch {
                                val res = cloudSyncManager.signInWithGoogle(context)
                                res.onSuccess { user ->
                                    Toast.makeText(context, "أهلاً بك ${user.displayName.ifBlank { user.email }}", Toast.LENGTH_SHORT).show()
                                }.onFailure { err ->
                                    Toast.makeText(context, err.localizedMessage ?: "تعذر تسجيل الدخول بجوجل", Toast.LENGTH_LONG).show()
                                }
                            }
                        },
                        onOpenEmailAuth = { showEmailAuthDialog = true },
                        onSyncNow = {
                            scope.launch {
                                val res = cloudSyncManager.syncNow()
                                res.onSuccess { msg ->
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }.onFailure { err ->
                                    Toast.makeText(context, err.localizedMessage ?: "فشلت المزامنة", Toast.LENGTH_LONG).show()
                                }
                            }
                        },
                        onSignOut = {
                            scope.launch {
                                cloudSyncManager.signOut()
                                Toast.makeText(context, "تم تسجيل الخروج", Toast.LENGTH_SHORT).show()
                            }
                        }
                    )

                    SettingsPage.CUSTOMIZE -> CustomizeContent(
                        settings = settings,
                        activeProvidersCount = settingsManager.getTotalActiveProvidersCount(),
                        totalKeysCount = settingsManager.getTotalConfiguredKeysCount(),
                        activeFontLabel = activeFontLabel,
                        onOpenProviders = { navigateTo(SettingsPage.PROVIDERS) },
                        onOpenMemory = { showMemoryDialog = true },
                        onOpenPersona = { showPersonaDialog = true },
                        onOpenFontPicker = { showFontPickerDialog = true },
                        onToggleOled = { settingsManager.setOledPureBlack(!settings.oledPureBlack) },
                        onOpenUpdates = { navigateTo(SettingsPage.UPDATES) }
                    )

                    SettingsPage.USAGE -> UsageLimitsContent(
                        settings = settings,
                        activeProvidersCount = settingsManager.getTotalActiveProvidersCount(),
                        resetDateAr = settingsManager.getFormattedResetDateAr(),
                        onOpenProviders = { navigateTo(SettingsPage.PROVIDERS) }
                    )

                    SettingsPage.GENERAL -> {
                        GroupedSettingsCard {
                            SettingsToggleRow(
                                icon = { MidoGearIcon(iconSize = 22.dp) },
                                title = "مظهر أسود OLED صافي",
                                checked = settings.oledPureBlack,
                                onCheckedChange = { settingsManager.setOledPureBlack(it) }
                            )
                            CardDivider()
                            MinimalActionRow(
                                icon = { BadgeFontPurple(iconSize = 22.dp) },
                                title = "خط التطبيق",
                                valueText = activeFontLabel,
                                onClick = { showFontPickerDialog = true }
                            )
                            CardDivider()
                            SettingsToggleRow(
                                icon = { MidoCustomizeSlidersIcon(iconSize = 22.dp) },
                                title = "التبديل التلقائي بين المزودين",
                                checked = settings.autoFallback,
                                onCheckedChange = { settingsManager.setAutoFallback(it) }
                            )
                        }
                    }

                    SettingsPage.VOICE -> {
                        GroupedSettingsCard {
                            SettingsToggleRow(
                                icon = { MidoVoiceWaveIcon(iconSize = 22.dp) },
                                title = "تشغيل الصوت تلقائيا للردود",
                                checked = settings.autoSpeakReplies,
                                onCheckedChange = { settingsManager.setAutoSpeakReplies(it) }
                            )
                            CardDivider()
                            SettingsToggleRow(
                                icon = { MidoBellIcon(iconSize = 22.dp) },
                                title = "إرسال الصوت مباشرة بعد التسجيل",
                                checked = settings.autoSendVoice,
                                onCheckedChange = { settingsManager.setAutoSendVoice(it) }
                            )
                        }
                    }

                    SettingsPage.PROVIDERS -> {
                        GroupedSettingsCard {
                            AiProvider.entries.forEachIndexed { index, provider ->
                                val effectiveCount = settingsManager.getEffectiveKeys(provider).size
                                val hasSecret = settingsManager.hasBuiltInSecret(provider)
                                val statusLabel = when {
                                    effectiveCount > 0 && hasSecret -> "مفعل ($effectiveCount)"
                                    effectiveCount > 0 -> "مفتاح مضاف ($effectiveCount)"
                                    else -> "غير مفعل"
                                }
                                MinimalActionRow(
                                    icon = { MidoLockIcon(iconSize = 21.dp) },
                                    title = provider.displayNameAr,
                                    valueText = statusLabel,
                                    valueColor = if (effectiveCount > 0) MidoColors.SuccessGreen else MidoColors.TextSecondary,
                                    onClick = { editingProvider = provider }
                                )
                                if (index < AiProvider.entries.lastIndex) CardDivider()
                            }
                        }
                    }

                    SettingsPage.STORAGE -> {
                        GroupedSettingsCard {
                            SettingsToggleRow(
                                icon = { MidoStorageIcon(iconSize = 22.dp) },
                                title = "حفظ سجل المحادثات محليا",
                                checked = settings.saveChatHistory,
                                onCheckedChange = { settingsManager.setSaveChatHistory(it) }
                            )
                            CardDivider()
                            MinimalActionRow(
                                icon = {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        tint = MidoColors.ErrorRed,
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                title = "مسح جميع المحادثات",
                                titleColor = MidoColors.ErrorRed,
                                onClick = { showClearConfirm = true }
                            )
                        }
                    }

                    SettingsPage.UPDATES -> {
                        GroupedSettingsCard {
                            SettingsToggleRow(
                                icon = { MidoBellIcon(iconSize = 22.dp) },
                                title = "فحص التحديثات تلقائيا عند الفتح",
                                checked = settings.autoCheckUpdates,
                                onCheckedChange = { settingsManager.setAutoCheckUpdates(it) }
                            )
                            CardDivider()
                            MinimalActionRow(
                                icon = { MidoShieldCheckIcon(iconSize = 22.dp) },
                                title = "التحقق من التحديثات الآن",
                                valueText = if (updateState is UpdateState.Checking) "جاري الفحص..." else "v${BuildConfig.VERSION_NAME}",
                                valueColor = MidoColors.PurpleAccent,
                                onClick = {
                                    if (updateState !is UpdateState.Checking) onCheckUpdates()
                                }
                            )
                            CardDivider()
                            MinimalActionRow(
                                icon = { MidoGearIcon(iconSize = 22.dp) },
                                title = "مستودع التحديثات (GitHub)",
                                valueText = settings.updateRepo.substringAfterLast("/"),
                                onClick = { showUpdateRepoDialog = true }
                            )
                            CardDivider()
                            MinimalActionRow(
                                icon = { MidoInfoCircleIcon(iconSize = 22.dp) },
                                title = "ما الجديد في هذا الإصدار",
                                valueText = "v${BuildConfig.VERSION_NAME}",
                                onClick = { showWhatsNewDialog = true }
                            )
                        }
                    }
                }

                // Developer footer on Main screen
                if (currentPage == SettingsPage.MAIN && searchQuery.isBlank()) {
                    GroupedSettingsCard {
                        MinimalActionRow(
                            icon = { MidoInfoCircleIcon(iconSize = 21.dp) },
                            title = "المطور: Eng/AhmedMido",
                            valueText = "01098909914",
                            valueColor = MidoColors.SuccessGreen,
                            onClick = {
                                clipboard.setText(AnnotatedString("01098909914"))
                                Toast.makeText(context, "تم نسخ الرقم 01098909914", Toast.LENGTH_SHORT).show()
                                try {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:01098909914")))
                                } catch (_: Exception) {
                                }
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
            }

            // Floating Bottom Pill Search Bar (matching Screenshot 2 "البحث في الإعدادات")
            if (currentPage == SettingsPage.MAIN) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF1E1E22),
                    border = BorderStroke(1.dp, CircleHeaderBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .imePadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .height(50.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MidoSearchIcon(tint = MidoColors.TextSecondary, iconSize = 19.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "البحث في الإعدادات",
                                    color = MidoColors.TextSecondary,
                                    fontSize = 15.sp
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = LocalTextStyle.current.copy(
                                    color = MidoColors.TextPrimary,
                                    fontSize = 15.sp
                                ),
                                cursorBrush = SolidColor(MidoColors.PurpleAccent),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "مسح البحث",
                                tint = MidoColors.TextSecondary,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .clickable { searchQuery = "" }
                            )
                        }
                    }
                }
            }
        }
    }

    editingProvider?.let { provider ->
        ApiKeyEditorDialog(
            provider = provider,
            existingUserKeys = settings.userKeys[provider].orEmpty(),
            hasBuiltInSecret = settingsManager.hasBuiltInSecret(provider),
            onSave = { settingsManager.saveUserApiKeys(provider, it) },
            onTestSuspending = { onTestProvider(provider) },
            onDismiss = { editingProvider = null }
        )
    }

    if (showMemoryDialog) {
        MemoryEditorDialog(
            initialMemory = settings.customMemory,
            initialSystemPrompt = settings.systemPrompt,
            onSave = { mem, sys ->
                settingsManager.updateMemoryAndPrompt(mem, sys)
                showMemoryDialog = false
                Toast.makeText(context, "تم حفظ الذاكرة والتعليمات", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showMemoryDialog = false }
        )
    }

    if (showPersonaDialog) {
        PersonaPickerDialog(
            currentPersona = settings.persona,
            onSelectPersona = { settingsManager.setPersona(it) },
            onDismiss = { showPersonaDialog = false }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = MidoColors.SurfaceCard,
            titleContentColor = MidoColors.TextPrimary,
            textContentColor = MidoColors.TextSecondary,
            title = { Text("مسح جميع المحادثات") },
            text = { Text("هل أنت متأكد من حذف كل المحادثات المحفوظة على جهازك نهائيا؟") },
            confirmButton = {
                Button(
                    onClick = {
                        onClearAllHistory()
                        showClearConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MidoColors.ErrorRed)
                ) {
                    Text("حذف الكل", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("إلغاء", color = MidoColors.TextSecondary)
                }
            }
        )
    }

    if (showUpdateRepoDialog) {
        UpdateRepoDialog(
            initialRepo = settings.updateRepo,
            onSave = { newRepo ->
                settingsManager.setUpdateRepo(newRepo)
                showUpdateRepoDialog = false
                Toast.makeText(context, "تم تحديث مستودع التحديثات", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showUpdateRepoDialog = false }
        )
    }

    if (showWhatsNewDialog) {
        WhatsNewDialog(
            versionName = BuildConfig.VERSION_NAME,
            changelog = BuildConfig.BUILD_CHANGELOG,
            isAfterUpdate = false,
            onDismiss = { showWhatsNewDialog = false }
        )
    }

    if (showFontPickerDialog) {
        FontPickerDialog(
            currentStyle = settings.fontStyle,
            customFontName = settings.customFontName,
            hasCustomFont = settings.customFontPath.isNotBlank(),
            onSelectStyle = { style ->
                settingsManager.setFontStyle(style)
                showFontPickerDialog = false
            },
            onPickCustomFontFile = {
                fontPickerLauncher.launch(
                    arrayOf(
                        "font/ttf",
                        "font/otf",
                        "font/sfnt",
                        "application/x-font-ttf",
                        "application/x-font-opentype",
                        "application/font-sfnt",
                        "application/octet-stream"
                    )
                )
            },
            onDismiss = { showFontPickerDialog = false }
        )
    }

    if (showAboutDevDialog) {
        AboutDeveloperDialog(onDismiss = { showAboutDevDialog = false })
    }

    if (showEmailAuthDialog) {
        EmailAuthDialog(
            onSignInSuspending = { email, pass -> cloudSyncManager.signInWithEmail(email, pass) },
            onRegisterSuspending = { name, email, pass -> cloudSyncManager.registerWithEmail(name, email, pass) },
            onDismiss = { showEmailAuthDialog = false }
        )
    }
}

@Composable
private fun MainSettingsContent(
    searchQuery: String,
    settings: AppSettings,
    cloudUser: CloudUserProfile?,
    activeFontLabel: String,
    onNavigate: (SettingsPage) -> Unit,
    onOpenFontPicker: () -> Unit,
    onOpenMemory: () -> Unit,
    onOpenPersona: () -> Unit,
    onEditProvider: (AiProvider) -> Unit,
    onOpenAbout: () -> Unit
) {
    val q = searchQuery.trim()
    if (q.isEmpty()) {
        // Grouped clean list matching Screenshot 2
        GroupedSettingsCard {
            MinimalActionRow(
                icon = { MidoShieldCheckIcon(iconSize = 21.dp) },
                title = "الحساب والمزامنة السحابية",
                valueText = cloudUser?.displayName?.ifBlank { cloudUser.email } ?: "غير مسجل",
                valueColor = if (cloudUser != null) MidoColors.SuccessGreen else MidoColors.PurpleAccent,
                onClick = { onNavigate(SettingsPage.ACCOUNT) }
            )
            CardDivider()
            MinimalActionRow(
                icon = { MidoGearIcon(iconSize = 21.dp) },
                title = "عام",
                valueText = activeFontLabel,
                onClick = { onNavigate(SettingsPage.GENERAL) }
            )
            CardDivider()
            MinimalActionRow(
                icon = { MidoCustomizeSlidersIcon(iconSize = 21.dp) },
                title = "تخصيص",
                valueText = settings.persona.labelAr,
                onClick = { onNavigate(SettingsPage.CUSTOMIZE) }
            )
            CardDivider()
            MinimalActionRow(
                icon = { MidoUsageMonitorIcon(iconSize = 21.dp) },
                title = "الاستخدام والحدود",
                onClick = { onNavigate(SettingsPage.USAGE) }
            )
            CardDivider()
            MinimalActionRow(
                icon = { MidoBellIcon(iconSize = 21.dp) },
                title = "الإشعارات والتحديثات",
                valueText = "v${BuildConfig.VERSION_NAME}",
                onClick = { onNavigate(SettingsPage.UPDATES) }
            )
            CardDivider()
            MinimalActionRow(
                icon = { MidoVoiceWaveIcon(iconSize = 21.dp) },
                title = "الصوت",
                onClick = { onNavigate(SettingsPage.VOICE) }
            )
            CardDivider()
            MinimalActionRow(
                icon = { MidoLockIcon(iconSize = 21.dp) },
                title = "الأمان والمفاتيح",
                onClick = { onNavigate(SettingsPage.PROVIDERS) }
            )
            CardDivider()
            MinimalActionRow(
                icon = { MidoStorageIcon(iconSize = 21.dp) },
                title = "التخزين",
                onClick = { onNavigate(SettingsPage.STORAGE) }
            )
            CardDivider()
            MinimalActionRow(
                icon = { MidoArchiveBoxIcon(iconSize = 21.dp) },
                title = "السجل والبيانات",
                onClick = { onNavigate(SettingsPage.STORAGE) }
            )
        }
        return
    }

    val searchItems = listOf(
        Triple("الحساب والمزامنة السحابية (Google / Email)", "حساب جوجل تسجيل دخول مزامنة سحابة firestore backup") { onNavigate(SettingsPage.ACCOUNT) },
        Triple("تخصيص • الشخصية والذاكرة", "تخصيص شخصية ذاكرة مكونات") { onNavigate(SettingsPage.CUSTOMIZE) },
        Triple("خط التطبيق ($activeFontLabel)", "خط ايفون ibm plex ttf otf") { onOpenFontPicker() },
        Triple("الذاكرة والتعليمات المخصصة", "ذاكرة memory system prompt") { onOpenMemory() },
        Triple("الشخصية (${settings.persona.labelAr})", "شخصية احترافي مبرمج") { onOpenPersona() },
        Triple("مظهر أسود OLED صافي", "مظهر اسود oled الوان") { onNavigate(SettingsPage.GENERAL) },
        Triple("الاستخدام والحدود اليومية", "استخدام حدود quota نسبة") { onNavigate(SettingsPage.USAGE) },
        Triple("الصوت والتشغيل التلقائي", "صوت مايك ميكروفون") { onNavigate(SettingsPage.VOICE) },
        Triple("التخزين وحفظ المحادثات", "تخزين سجل بيانات مسح حذف") { onNavigate(SettingsPage.STORAGE) },
        Triple("التحديثات وما الجديد", "تحديثات github جديد اصدار") { onNavigate(SettingsPage.UPDATES) },
        Triple("مفاتيح Groq المجانية", "groq مفتاح api") { onEditProvider(AiProvider.GROQ) },
        Triple("مفاتيح OpenRouter المجانية", "openrouter مفتاح api") { onEditProvider(AiProvider.OPENROUTER) },
        Triple("مفاتيح Google Gemini", "gemini google مفتاح api") { onEditProvider(AiProvider.GEMINI) },
        Triple("مفاتيح NVIDIA NIM", "nvidia مفتاح api") { onEditProvider(AiProvider.NVIDIA) },
        Triple("حول المطور Eng/AhmedMido", "مطور احمد ميدو رقم تواصل 01098909914") { onOpenAbout() }
    ).filter { (title, keywords, _) ->
        title.contains(q, ignoreCase = true) || keywords.contains(q, ignoreCase = true)
    }

    GroupedSettingsCard {
        if (searchItems.isEmpty()) {
            Text(
                text = "لا توجد نتائج مطابقة لـ \"$q\"",
                color = MidoColors.TextSecondary,
                fontSize = 14.sp,
                modifier = Modifier.padding(20.dp)
            )
        } else {
            searchItems.forEachIndexed { idx, (title, _, action) ->
                MinimalActionRow(
                    icon = { MidoSearchIcon(tint = MidoColors.PurpleAccent, iconSize = 19.dp) },
                    title = title,
                    onClick = action
                )
                if (idx < searchItems.lastIndex) CardDivider()
            }
        }
    }
}

@Composable
private fun CustomizeContent(
    settings: AppSettings,
    activeProvidersCount: Int,
    totalKeysCount: Int,
    activeFontLabel: String,
    onOpenProviders: () -> Unit,
    onOpenMemory: () -> Unit,
    onOpenPersona: () -> Unit,
    onOpenFontPicker: () -> Unit,
    onToggleOled: () -> Unit,
    onOpenUpdates: () -> Unit
) {
    // Card 1: Matching Screenshot 1 Top Card (Plugins / Memory / Persona)
    GroupedSettingsCard {
        MinimalActionRow(
            icon = { BadgePluginsGreen(iconSize = 25.dp) },
            title = "المزودين الإضافية",
            valueText = "تم تفعيل $activeProvidersCount",
            onClick = onOpenProviders
        )
        CardDivider()
        MinimalActionRow(
            icon = { BadgeMemoryBookOrange(iconSize = 25.dp) },
            title = "الذاكرة",
            valueText = if (settings.customMemory.isNotBlank()) "مفعلة" else "",
            onClick = onOpenMemory
        )
        CardDivider()
        MinimalActionRow(
            icon = { BadgePersonaBlue(iconSize = 25.dp) },
            title = "الشخصية",
            valueText = settings.persona.labelAr,
            onClick = onOpenPersona
        )
    }

    // Card 2: Matching Screenshot 1 Middle Card (Font / Appearance / Keys Vault)
    GroupedSettingsCard {
        MinimalActionRow(
            icon = { BadgeFontPurple(iconSize = 25.dp) },
            title = "خط التطبيق",
            valueText = activeFontLabel,
            valueColor = MidoColors.PurpleAccent,
            onClick = onOpenFontPicker
        )
        CardDivider()
        MinimalActionRow(
            icon = { BadgeOledThemeDark(iconSize = 25.dp) },
            title = "مظهر OLED الأسود",
            valueText = if (settings.oledPureBlack) "مفعّل" else "ناعم",
            onClick = onToggleOled
        )
        CardDivider()
        MinimalActionRow(
            icon = { BadgeKeysLockPurple(iconSize = 25.dp) },
            title = "كلمات المرور والمفاتيح",
            valueText = "$totalKeysCount من العناصر",
            onClick = onOpenProviders
        )
    }

    // Card 3: Matching Screenshot 1 Bottom Card (Auto Updates)
    GroupedSettingsCard {
        MinimalActionRow(
            icon = { BadgeUpdatesCyan(iconSize = 25.dp) },
            title = "التحديث التلقائي",
            valueText = if (settings.autoCheckUpdates) "مفعّل" else "غير مفعّل",
            onClick = onOpenUpdates
        )
    }
}

@Composable
private fun UsageLimitsContent(
    settings: AppSettings,
    activeProvidersCount: Int,
    resetDateAr: String,
    onOpenProviders: () -> Unit
) {
    val limit = settings.dailySoftLimit.coerceAtLeast(1)
    val used = settings.todayRequests.coerceAtLeast(0)
    val remainingFraction = ((limit - used).toFloat() / limit.toFloat()).coerceIn(0f, 1f)
    val remainingPercent = (remainingFraction * 100f).toInt()

    Text(
        text = "حد الاستخدام الوكيل",
        color = MidoColors.TextPrimary,
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(horizontal = 6.dp)
    )

    // Usage Quota Progress Card matching Screenshot 3
    GroupedSettingsCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "حد الاستخدام",
                    color = MidoColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "$remainingPercent% متبقية",
                    color = MidoColors.TextSecondary,
                    fontSize = 14.sp
                )
            }

            // Smooth indigo-blue horizontal bar matching Screenshot 3
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF2D2D35))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(remainingFraction.coerceAtLeast(0.02f))
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(Color(0xFF7D85F7))
                )
            }

            Text(
                text = "يُعاد الضبط $resetDateAr • ($used طلب اليوم / ${settings.totalRequests} إجمالي)",
                color = MidoColors.TextSecondary,
                fontSize = 12.5.sp
            )
        }
    }

    Row(
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "توزيع حدود المزودين المجانية",
            color = MidoColors.TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
        MidoInfoCircleIcon(tint = MidoColors.TextPrimary, iconSize = 17.dp)
    }

    GroupedSettingsCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenProviders)
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "يعمل Mido-Ai بالتبديل التلقائي بين $activeProvidersCount مزود مجاني نشط عند امتلاء حد أي مزود.",
                color = MidoColors.TextPrimary,
                fontSize = 14.sp,
                lineHeight = 22.sp
            )
            Text(
                text = "اضغط هنا لإدارة أو إضافة مفاتيح احتياطية",
                color = MidoColors.PurpleAccent,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun AccountSyncContent(
    cloudUser: CloudUserProfile?,
    cloudSyncState: CloudSyncState,
    isCloudConfigured: Boolean,
    onGoogleSignIn: () -> Unit,
    onOpenEmailAuth: () -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit
) {
    val isSyncing = cloudSyncState is CloudSyncState.Syncing

    GroupedSettingsCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (cloudUser != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MidoColors.PurpleAccent.copy(alpha = 0.22f),
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (cloudUser.photoUrl.isNotBlank()) {
                                AsyncImage(
                                    model = cloudUser.photoUrl,
                                    contentDescription = "صورة الحساب",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(
                                    text = cloudUser.initials,
                                    color = MidoColors.TextPrimary,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = cloudUser.displayName.ifBlank { "مستخدم Mido-Ai" },
                            color = MidoColors.TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = cloudUser.email,
                            color = MidoColors.TextSecondary,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                val statusText = when (cloudSyncState) {
                    is CloudSyncState.Syncing -> "جاري المزامنة السحابية..."
                    is CloudSyncState.Synced -> cloudSyncState.message
                    is CloudSyncState.Error -> cloudSyncState.message
                    else -> "محادثاتك وذاكرتك محفوظة تلقائيا في السحابة"
                }
                Text(
                    text = statusText,
                    color = when (cloudSyncState) {
                        is CloudSyncState.Error -> MidoColors.ErrorRed
                        is CloudSyncState.Synced -> MidoColors.SuccessGreen
                        else -> MidoColors.TextSecondary
                    },
                    fontSize = 12.5.sp
                )
            } else {
                Text(
                    text = "احفظ محادثاتك وذاكرتك سحابيا مهما حصل",
                    color = MidoColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "لو مسحت التطبيق أو غيرت تليفونك، أول ما تسجل بحسابك بترجع كل محادثاتك وإعداداتك تلقائيا عبر Firebase Firestore المجاني.",
                    color = MidoColors.TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 20.sp
                )
                if (!isCloudConfigured) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MidoColors.WarningAmber.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, MidoColors.WarningAmber.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "تنبيه للمطور: أضف GOOGLE_SERVICES_JSON_BASE64 و GOOGLE_WEB_CLIENT_ID في GitHub Secrets لتفعيل المزامنة السحابية في الـ APK.",
                            color = MidoColors.WarningAmber,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                Button(
                    onClick = onGoogleSignIn,
                    enabled = isCloudConfigured && !isSyncing,
                    colors = ButtonDefaults.buttonColors(containerColor = MidoColors.PurpleAccent),
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Text("تسجيل الدخول بحساب جوجل", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onOpenEmailAuth,
                    enabled = isCloudConfigured && !isSyncing,
                    border = BorderStroke(1.dp, MidoColors.BorderSubtle),
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Text("الدخول أو إنشاء حساب بالإيميل", color = MidoColors.TextPrimary)
                }
            }
        }
    }

    if (cloudUser != null) {
        GroupedSettingsCard {
            MinimalActionRow(
                icon = {
                    if (isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MidoColors.PurpleAccent
                        )
                    } else {
                        MidoShieldCheckIcon(tint = MidoColors.SuccessGreen, iconSize = 21.dp)
                    }
                },
                title = if (isSyncing) "جاري المزامنة الآن..." else "مزامنة السحابة الآن",
                showChevron = false,
                onClick = { if (!isSyncing) onSyncNow() }
            )
            CardDivider()
            MinimalActionRow(
                icon = { MidoLockIcon(tint = MidoColors.ErrorRed, iconSize = 21.dp) },
                title = "تسجيل الخروج",
                titleColor = MidoColors.ErrorRed,
                showChevron = false,
                onClick = onSignOut
            )
        }
    }
}

@Composable
private fun CircleHeaderButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = CircleHeaderBg,
        border = BorderStroke(1.dp, CircleHeaderBorder),
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

@Composable
private fun GroupedSettingsCard(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = GroupedCardBg,
        border = BorderStroke(1.dp, GroupedCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column { content() }
    }
}

@Composable
private fun CardDivider() {
    HorizontalDivider(
        color = Color(0xFF26262B),
        thickness = 1.dp,
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

@Composable
private fun MinimalActionRow(
    icon: @Composable () -> Unit,
    title: String,
    valueText: String = "",
    titleColor: Color = MidoColors.TextPrimary,
    valueColor: Color = MidoColors.TextSecondary,
    showChevron: Boolean = true,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon()
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = title,
            color = titleColor,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (valueText.isNotEmpty()) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = valueText,
                color = valueColor,
                fontSize = 13.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (showChevron) Spacer(modifier = Modifier.width(6.dp))
        }
        if (showChevron) {
            MidoChevronStartIcon(tint = MidoColors.TextSecondary, iconSize = 17.dp)
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: @Composable () -> Unit,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon()
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = title,
            color = MidoColors.TextPrimary,
            fontSize = 15.sp,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = MidoColors.PurpleAccent,
                uncheckedThumbColor = MidoColors.TextSecondary,
                uncheckedTrackColor = MidoColors.CapsuleSurface
            )
        )
    }
}
