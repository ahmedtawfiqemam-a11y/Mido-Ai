package com.mido.ai.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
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
import com.mido.ai.ui.components.MidoGlobeSearchIcon
import com.mido.ai.ui.components.MidoInfoCircleIcon
import com.mido.ai.ui.components.MidoLanguageIcon
import com.mido.ai.ui.components.MidoLockIcon
import com.mido.ai.ui.components.MidoSearchIcon
import com.mido.ai.ui.components.MidoShieldCheckIcon
import com.mido.ai.ui.components.MidoSparkAnalyzeIcon
import com.mido.ai.ui.components.MidoStorageIcon
import com.mido.ai.ui.components.MidoUsageMonitorIcon
import com.mido.ai.ui.components.MidoVoiceWaveIcon
import com.mido.ai.ui.components.WhatsNewDialog
import com.mido.ai.ui.theme.AppStrings
import com.mido.ai.ui.theme.LocalAppStrings
import com.mido.ai.ui.theme.MidoColors
import com.mido.ai.ui.theme.liquidGlassClickable
import com.mido.ai.ui.theme.liquidGlassSurface
import com.mido.ai.update.UpdateState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class SettingsPage {
    MAIN,
    ACCOUNT,
    CUSTOMIZE,
    USAGE,
    GENERAL,
    VOICE,
    PROVIDERS,
    STORAGE,
    UPDATES;

    fun localizedTitle(s: AppStrings): String = when (this) {
        MAIN -> s.pageMain
        ACCOUNT -> s.pageAccount
        CUSTOMIZE -> s.pageCustomize
        USAGE -> s.pageUsage
        GENERAL -> s.pageGeneral
        VOICE -> s.pageVoice
        PROVIDERS -> s.pageProviders
        STORAGE -> s.pageStorage
        UPDATES -> s.pageUpdates
    }
}

private val GlassCardBg = Color(0xFF15151C)
private val CircleHeaderBg = Color(0xFF1B1B22)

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
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    val isRtl = settings.language.isRtl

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
    var showAgentModeDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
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
                            Toast.makeText(context, strings.fontActivatedToast(name), Toast.LENGTH_SHORT).show()
                        },
                        onFailure = { err ->
                            Toast.makeText(
                                context,
                                err.message ?: strings.fontLoadErrorToast,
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
                Toast.makeText(context, strings.updatesUpToDateToast("v${BuildConfig.VERSION_NAME}"), Toast.LENGTH_SHORT).show()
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
        AppFontStyle.IBM_PLEX_ARABIC -> strings.currentFontIbm
        AppFontStyle.SYSTEM_DEFAULT -> strings.currentFontSystem
        AppFontStyle.CUSTOM_FILE -> settings.customFontName.ifBlank { strings.currentFontCustom }
    }
    val bgColor = if (settings.oledPureBlack) MidoColors.OledBlack else MidoColors.SoftBlack

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Header with Liquid Glass Circular Buttons
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            CircleHeaderButton(
                onClick = { navigateBack() },
                modifier = Modifier.align(Alignment.CenterStart)
            ) {
                MidoBackArrowRtlIcon(iconSize = 20.dp, isRtl = isRtl)
            }

            Text(
                text = currentPage.localizedTitle(strings),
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

        // Scrollable Page Content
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
                    isRtl = isRtl,
                    cloudUser = cloudUser,
                    activeFontLabel = activeFontLabel,
                    onNavigate = ::navigateTo,
                    onOpenLanguage = { showLanguageDialog = true },
                    onOpenFontPicker = { showFontPickerDialog = true },
                    onOpenMemory = { showMemoryDialog = true },
                    onOpenPersona = { showPersonaDialog = true },
                    onOpenAgentMode = { showAgentModeDialog = true },
                    onEditProvider = { editingProvider = it },
                    onOpenAbout = { showAboutDevDialog = true }
                )

                SettingsPage.ACCOUNT -> AccountSyncContent(
                    isRtl = isRtl,
                    cloudUser = cloudUser,
                    cloudSyncState = cloudSyncState,
                    isCloudConfigured = cloudSyncManager.isCloudConfigured,
                    onGoogleSignIn = {
                        scope.launch {
                            val res = cloudSyncManager.signInWithGoogle(context)
                            res.onSuccess { user ->
                                Toast.makeText(
                                    context,
                                    strings.cloudWelcomeToast(user.displayName.ifBlank { user.email }),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }.onFailure { err ->
                                Toast.makeText(context, err.localizedMessage ?: strings.emailAuthGenericError, Toast.LENGTH_LONG).show()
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
                                Toast.makeText(context, err.localizedMessage ?: strings.emailAuthGenericError, Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    onSignOut = {
                        scope.launch {
                            cloudSyncManager.signOut()
                            Toast.makeText(context, strings.cloudSignedOutToast, Toast.LENGTH_SHORT).show()
                        }
                    }
                )

                SettingsPage.CUSTOMIZE -> CustomizeContent(
                    settings = settings,
                    isRtl = isRtl,
                    activeProvidersCount = settingsManager.getTotalActiveProvidersCount(),
                    totalKeysCount = settingsManager.getTotalConfiguredKeysCount(),
                    activeFontLabel = activeFontLabel,
                    onOpenProviders = { navigateTo(SettingsPage.PROVIDERS) },
                    onOpenMemory = { showMemoryDialog = true },
                    onOpenPersona = { showPersonaDialog = true },
                    onOpenAgentMode = { showAgentModeDialog = true },
                    onOpenFontPicker = { showFontPickerDialog = true },
                    onToggleOled = { settingsManager.setOledPureBlack(!settings.oledPureBlack) },
                    onOpenUpdates = { navigateTo(SettingsPage.UPDATES) }
                )

                SettingsPage.USAGE -> UsageLimitsContent(
                    settings = settings,
                    activeProvidersCount = settingsManager.getTotalActiveProvidersCount(),
                    resetDateText = settingsManager.getFormattedResetDate(settings.language),
                    onOpenProviders = { navigateTo(SettingsPage.PROVIDERS) }
                )

                SettingsPage.GENERAL -> {
                    GroupedGlassCard {
                        MinimalActionRow(
                            icon = { MidoLanguageIcon(iconSize = 22.dp) },
                            title = strings.languageTitle,
                            valueText = settings.language.nativeName,
                            valueColor = MidoColors.PurpleAccent,
                            isRtl = isRtl,
                            onClick = { showLanguageDialog = true }
                        )
                        CardDivider()
                        SettingsToggleRow(
                            icon = { MidoGearIcon(iconSize = 22.dp) },
                            title = strings.oledBlackTitle,
                            checked = settings.oledPureBlack,
                            onCheckedChange = { settingsManager.setOledPureBlack(it) }
                        )
                        CardDivider()
                        MinimalActionRow(
                            icon = { BadgeFontPurple(iconSize = 22.dp) },
                            title = strings.appFontTitle,
                            valueText = activeFontLabel,
                            isRtl = isRtl,
                            onClick = { showFontPickerDialog = true }
                        )
                        CardDivider()
                        SettingsToggleRow(
                            icon = { MidoGlobeSearchIcon(iconSize = 21.dp) },
                            title = strings.autoDeepSearchTitle,
                            subtitle = strings.autoDeepSearchSub,
                            checked = settings.autoDeepSearch,
                            onCheckedChange = { settingsManager.setAutoDeepSearch(it) }
                        )
                        CardDivider()
                        SettingsToggleRow(
                            icon = { MidoSparkAnalyzeIcon(iconSize = 21.dp) },
                            title = strings.autoMemoryTitle,
                            subtitle = strings.autoMemorySub,
                            checked = settings.autoMemory,
                            onCheckedChange = { settingsManager.setAutoMemory(it) }
                        )
                        CardDivider()
                        SettingsToggleRow(
                            icon = { MidoCustomizeSlidersIcon(iconSize = 21.dp) },
                            title = strings.autoSwitchProvidersTitle,
                            checked = settings.autoFallback,
                            onCheckedChange = { settingsManager.setAutoFallback(it) }
                        )
                        CardDivider()
                        SettingsToggleRow(
                            icon = { MidoInfoCircleIcon(iconSize = 21.dp) },
                            title = strings.hapticGlassTitle,
                            checked = settings.hapticGlassEnabled,
                            onCheckedChange = { settingsManager.setHapticGlassEnabled(it) }
                        )
                    }
                }

                SettingsPage.VOICE -> {
                    GroupedGlassCard {
                        SettingsToggleRow(
                            icon = { MidoVoiceWaveIcon(iconSize = 22.dp) },
                            title = strings.autoSpeakTitle,
                            checked = settings.autoSpeakReplies,
                            onCheckedChange = { settingsManager.setAutoSpeakReplies(it) }
                        )
                        CardDivider()
                        SettingsToggleRow(
                            icon = { MidoBellIcon(iconSize = 22.dp) },
                            title = strings.autoSendVoiceTitle,
                            checked = settings.autoSendVoice,
                            onCheckedChange = { settingsManager.setAutoSendVoice(it) }
                        )
                    }
                }

                SettingsPage.PROVIDERS -> {
                    GroupedGlassCard {
                        AiProvider.entries.forEachIndexed { index, provider ->
                            val effectiveCount = settingsManager.getEffectiveKeys(provider).size
                            val hasSecret = settingsManager.hasBuiltInSecret(provider)
                            val statusLabel = when {
                                effectiveCount > 0 && hasSecret -> strings.statusEnabledCount(effectiveCount)
                                effectiveCount > 0 -> strings.statusUserKeyCount(effectiveCount)
                                else -> strings.statusDisabled
                            }
                            MinimalActionRow(
                                icon = { MidoLockIcon(iconSize = 21.dp) },
                                title = provider.localizedName(strings),
                                valueText = statusLabel,
                                valueColor = if (effectiveCount > 0) MidoColors.SuccessGreen else MidoColors.TextSecondary,
                                isRtl = isRtl,
                                onClick = { editingProvider = provider }
                            )
                            if (index < AiProvider.entries.lastIndex) CardDivider()
                        }
                    }
                }

                SettingsPage.STORAGE -> {
                    GroupedGlassCard {
                        SettingsToggleRow(
                            icon = { MidoStorageIcon(iconSize = 22.dp) },
                            title = strings.storageSaveHistory,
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
                            title = strings.storageClearAll,
                            titleColor = MidoColors.ErrorRed,
                            isRtl = isRtl,
                            onClick = { showClearConfirm = true }
                        )
                    }
                }

                SettingsPage.UPDATES -> {
                    GroupedGlassCard {
                        SettingsToggleRow(
                            icon = { MidoBellIcon(iconSize = 22.dp) },
                            title = strings.updatesAutoCheck,
                            checked = settings.autoCheckUpdates,
                            onCheckedChange = { settingsManager.setAutoCheckUpdates(it) }
                        )
                        CardDivider()
                        MinimalActionRow(
                            icon = { MidoShieldCheckIcon(iconSize = 22.dp) },
                            title = strings.updatesCheckNow,
                            valueText = if (updateState is UpdateState.Checking) strings.updatesChecking else "v${BuildConfig.VERSION_NAME}",
                            valueColor = MidoColors.PurpleAccent,
                            isRtl = isRtl,
                            onClick = {
                                if (updateState !is UpdateState.Checking) onCheckUpdates()
                            }
                        )
                        CardDivider()
                        MinimalActionRow(
                            icon = { MidoGearIcon(iconSize = 22.dp) },
                            title = strings.updatesRepoTitle,
                            valueText = settings.updateRepo.substringAfterLast("/"),
                            isRtl = isRtl,
                            onClick = { showUpdateRepoDialog = true }
                        )
                        CardDivider()
                        MinimalActionRow(
                            icon = { MidoInfoCircleIcon(iconSize = 22.dp) },
                            title = strings.updatesWhatsNew,
                            valueText = "v${BuildConfig.VERSION_NAME}",
                            isRtl = isRtl,
                            onClick = { showWhatsNewDialog = true }
                        )
                    }
                }
            }

            // Developer Contact Card on Main screen (with @Dev_Mido + phone)
            if (currentPage == SettingsPage.MAIN && searchQuery.isBlank()) {
                GroupedGlassCard {
                    MinimalActionRow(
                        icon = { MidoInfoCircleIcon(iconSize = 21.dp) },
                        title = strings.devFooterSummary,
                        valueText = strings.devPhoneValue,
                        valueColor = MidoColors.SuccessGreen,
                        isRtl = isRtl,
                        onClick = { showAboutDevDialog = true }
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }

        // Liquid Glass Floating Bottom Search Bar on MAIN
        if (currentPage == SettingsPage.MAIN) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .height(50.dp)
                    .liquidGlassSurface(CircleShape, tintColor = Color(0xFF191922))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MidoSearchIcon(tint = MidoColors.TextSecondary, iconSize = 19.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = LocalTextStyle.current.copy(
                            color = MidoColors.TextPrimary,
                            fontSize = 15.sp,
                            textDirection = TextDirection.Content
                        ),
                        cursorBrush = SolidColor(MidoColors.PurpleAccent),
                        decorationBox = { inner ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = strings.searchSettingsPlaceholder,
                                        color = MidoColors.TextSecondary,
                                        fontSize = 15.sp
                                    )
                                }
                                inner()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    if (searchQuery.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .liquidGlassClickable(CircleShape) { searchQuery = "" },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = strings.closeDesc,
                                tint = MidoColors.TextSecondary,
                                modifier = Modifier.size(18.dp)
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
                Toast.makeText(context, strings.memorySavedToast, Toast.LENGTH_SHORT).show()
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

    if (showAgentModeDialog) {
        AgentModePickerDialog(
            currentMode = settings.agentMode,
            onSelectMode = { settingsManager.setAgentMode(it) },
            onDismiss = { showAgentModeDialog = false }
        )
    }

    if (showLanguageDialog) {
        LanguagePickerDialog(
            currentLanguage = settings.language,
            onSelectLanguage = { settingsManager.setLanguage(it) },
            onDismiss = { showLanguageDialog = false }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = Color(0xFF14141A),
            titleContentColor = MidoColors.TextPrimary,
            textContentColor = MidoColors.TextSecondary,
            title = { Text(strings.storageClearConfirmTitle, fontWeight = FontWeight.Bold) },
            text = { Text(strings.storageClearConfirmBody) },
            confirmButton = {
                Box(
                    modifier = Modifier
                        .liquidGlassSurface(CircleShape, tintColor = MidoColors.ErrorRed, accentColor = MidoColors.ErrorRed, selected = true)
                        .liquidGlassClickable(CircleShape) {
                            onClearAllHistory()
                            showClearConfirm = false
                        }
                        .padding(horizontal = 18.dp, vertical = 9.dp)
                ) {
                    Text(strings.storageDeleteAllBtn, color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                Box(
                    modifier = Modifier
                        .liquidGlassClickable(CircleShape) { showClearConfirm = false }
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Text(strings.cancel, color = MidoColors.TextSecondary)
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
                Toast.makeText(context, strings.repoUpdatedToast, Toast.LENGTH_SHORT).show()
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
    isRtl: Boolean,
    cloudUser: CloudUserProfile?,
    activeFontLabel: String,
    onNavigate: (SettingsPage) -> Unit,
    onOpenLanguage: () -> Unit,
    onOpenFontPicker: () -> Unit,
    onOpenMemory: () -> Unit,
    onOpenPersona: () -> Unit,
    onOpenAgentMode: () -> Unit,
    onEditProvider: (AiProvider) -> Unit,
    onOpenAbout: () -> Unit
) {
    val strings = LocalAppStrings.current
    val q = searchQuery.trim()
    val personaTitle = strings.personaLabels[settings.persona.id] ?: settings.persona.labelAr

    if (q.isEmpty()) {
        GroupedGlassCard {
            MinimalActionRow(
                icon = { MidoShieldCheckIcon(iconSize = 21.dp) },
                title = strings.navAccount,
                valueText = cloudUser?.displayName?.ifBlank { cloudUser.email } ?: strings.accountNotSignedIn,
                valueColor = if (cloudUser != null) MidoColors.SuccessGreen else MidoColors.PurpleAccent,
                isRtl = isRtl,
                onClick = { onNavigate(SettingsPage.ACCOUNT) }
            )
            CardDivider()
            MinimalActionRow(
                icon = { MidoLanguageIcon(iconSize = 21.dp) },
                title = strings.languageTitle,
                valueText = settings.language.nativeName,
                valueColor = MidoColors.PurpleAccent,
                isRtl = isRtl,
                onClick = onOpenLanguage
            )
            CardDivider()
            MinimalActionRow(
                icon = { MidoGearIcon(iconSize = 21.dp) },
                title = strings.navGeneral,
                valueText = activeFontLabel,
                isRtl = isRtl,
                onClick = { onNavigate(SettingsPage.GENERAL) }
            )
            CardDivider()
            MinimalActionRow(
                icon = { MidoCustomizeSlidersIcon(iconSize = 21.dp) },
                title = strings.navCustomize,
                valueText = personaTitle,
                isRtl = isRtl,
                onClick = { onNavigate(SettingsPage.CUSTOMIZE) }
            )
            CardDivider()
            MinimalActionRow(
                icon = { MidoUsageMonitorIcon(iconSize = 21.dp) },
                title = strings.navUsage,
                isRtl = isRtl,
                onClick = { onNavigate(SettingsPage.USAGE) }
            )
            CardDivider()
            MinimalActionRow(
                icon = { MidoBellIcon(iconSize = 21.dp) },
                title = strings.navUpdates,
                valueText = "v${BuildConfig.VERSION_NAME}",
                isRtl = isRtl,
                onClick = { onNavigate(SettingsPage.UPDATES) }
            )
            CardDivider()
            MinimalActionRow(
                icon = { MidoVoiceWaveIcon(iconSize = 21.dp) },
                title = strings.navVoice,
                isRtl = isRtl,
                onClick = { onNavigate(SettingsPage.VOICE) }
            )
            CardDivider()
            MinimalActionRow(
                icon = { MidoLockIcon(iconSize = 21.dp) },
                title = strings.navSecurityKeys,
                isRtl = isRtl,
                onClick = { onNavigate(SettingsPage.PROVIDERS) }
            )
            CardDivider()
            MinimalActionRow(
                icon = { MidoStorageIcon(iconSize = 21.dp) },
                title = strings.navStorage,
                isRtl = isRtl,
                onClick = { onNavigate(SettingsPage.STORAGE) }
            )
        }
        return
    }

    val searchItems = listOf(
        Triple(strings.navAccount, "account google email cloud sync حساب جوجل تسجيل دخول مزامنة") { onNavigate(SettingsPage.ACCOUNT) },
        Triple(strings.languageTitle, "language arabic english لغة عربي انجليزي") { onOpenLanguage() },
        Triple(strings.navCustomize, "customize persona memory تخصيص شخصية ذاكرة") { onNavigate(SettingsPage.CUSTOMIZE) },
        Triple(strings.agentModeDialogTitle, "agent deep search analysis بحث عميق تحليل") { onOpenAgentMode() },
        Triple("${strings.appFontTitle} ($activeFontLabel)", "font ttf otf خط") { onOpenFontPicker() },
        Triple(strings.memoryDialogTitle, "memory system prompt ذاكرة تعليمات") { onOpenMemory() },
        Triple("${strings.personaDialogTitle} ($personaTitle)", "persona شخصية احترافي مبرمج") { onOpenPersona() },
        Triple(strings.oledBlackTitle, "oled dark black theme اسود مظهر") { onNavigate(SettingsPage.GENERAL) },
        Triple(strings.navUsage, "usage quota limits استخدام حدود") { onNavigate(SettingsPage.USAGE) },
        Triple(strings.navVoice, "voice mic speech صوت ميكروفون") { onNavigate(SettingsPage.VOICE) },
        Triple(strings.navStorage, "storage history clear delete تخزين سجل مسح") { onNavigate(SettingsPage.STORAGE) },
        Triple(strings.navUpdates, "updates github version تحديثات اصدار") { onNavigate(SettingsPage.UPDATES) },
        Triple(AiProvider.GROQ.localizedName(strings), "groq api key جروك مفتاح") { onEditProvider(AiProvider.GROQ) },
        Triple(AiProvider.OPENROUTER.localizedName(strings), "openrouter api key راوتر مفتاح") { onEditProvider(AiProvider.OPENROUTER) },
        Triple(AiProvider.GEMINI.localizedName(strings), "gemini google api key جيميناي مفتاح") { onEditProvider(AiProvider.GEMINI) },
        Triple(AiProvider.NVIDIA.localizedName(strings), "nvidia api key انفيديا مفتاح") { onEditProvider(AiProvider.NVIDIA) },
        Triple(strings.devTitle, "developer telegram dev_mido 01098909914 مطور احمد ميدو تليجرام") { onOpenAbout() }
    ).filter { (title, keywords, _) ->
        title.contains(q, ignoreCase = true) || keywords.contains(q, ignoreCase = true)
    }

    GroupedGlassCard {
        if (searchItems.isEmpty()) {
            Text(
                text = strings.noSettingsFound(q),
                color = MidoColors.TextSecondary,
                fontSize = 14.sp,
                modifier = Modifier.padding(20.dp)
            )
        } else {
            searchItems.forEachIndexed { idx, (title, _, action) ->
                MinimalActionRow(
                    icon = { MidoSearchIcon(tint = MidoColors.PurpleAccent, iconSize = 19.dp) },
                    title = title,
                    isRtl = isRtl,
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
    isRtl: Boolean,
    activeProvidersCount: Int,
    totalKeysCount: Int,
    activeFontLabel: String,
    onOpenProviders: () -> Unit,
    onOpenMemory: () -> Unit,
    onOpenPersona: () -> Unit,
    onOpenAgentMode: () -> Unit,
    onOpenFontPicker: () -> Unit,
    onToggleOled: () -> Unit,
    onOpenUpdates: () -> Unit
) {
    val strings = LocalAppStrings.current
    val personaTitle = strings.personaLabels[settings.persona.id] ?: settings.persona.labelAr
    val agentTitle = strings.agentModeLabels[settings.agentMode.id] ?: settings.agentMode.id

    GroupedGlassCard {
        MinimalActionRow(
            icon = { BadgePluginsGreen(iconSize = 25.dp) },
            title = strings.customizePluginsTitle,
            valueText = strings.customizePluginsValue(activeProvidersCount),
            isRtl = isRtl,
            onClick = onOpenProviders
        )
        CardDivider()
        MinimalActionRow(
            icon = { BadgeMemoryBookOrange(iconSize = 25.dp) },
            title = strings.customizeMemoryTitle,
            valueText = if (settings.customMemory.isNotBlank()) strings.customizeMemoryActive else "",
            isRtl = isRtl,
            onClick = onOpenMemory
        )
        CardDivider()
        MinimalActionRow(
            icon = { BadgePersonaBlue(iconSize = 25.dp) },
            title = strings.customizePersonaTitle,
            valueText = personaTitle,
            isRtl = isRtl,
            onClick = onOpenPersona
        )
        CardDivider()
        MinimalActionRow(
            icon = { MidoSparkAnalyzeIcon(tint = MidoColors.PurpleAccent, iconSize = 23.dp) },
            title = strings.customizeAgentModeTitle,
            valueText = agentTitle.substringBefore("(").trim(),
            valueColor = MidoColors.PurpleAccent,
            isRtl = isRtl,
            onClick = onOpenAgentMode
        )
    }

    GroupedGlassCard {
        MinimalActionRow(
            icon = { BadgeFontPurple(iconSize = 25.dp) },
            title = strings.appFontTitle,
            valueText = activeFontLabel,
            valueColor = MidoColors.PurpleAccent,
            isRtl = isRtl,
            onClick = onOpenFontPicker
        )
        CardDivider()
        MinimalActionRow(
            icon = { BadgeOledThemeDark(iconSize = 25.dp) },
            title = strings.oledBlackTitle,
            valueText = if (settings.oledPureBlack) strings.customizeThemeOledValueOn else strings.customizeThemeOledValueOff,
            isRtl = isRtl,
            onClick = onToggleOled
        )
        CardDivider()
        MinimalActionRow(
            icon = { BadgeKeysLockPurple(iconSize = 25.dp) },
            title = strings.customizeVaultTitle,
            valueText = strings.customizeVaultCount(totalKeysCount),
            isRtl = isRtl,
            onClick = onOpenProviders
        )
    }

    GroupedGlassCard {
        MinimalActionRow(
            icon = { BadgeUpdatesCyan(iconSize = 25.dp) },
            title = strings.customizeAutoUpdateTitle,
            valueText = if (settings.autoCheckUpdates) strings.statusOn else strings.statusOff,
            isRtl = isRtl,
            onClick = onOpenUpdates
        )
    }
}

@Composable
private fun UsageLimitsContent(
    settings: AppSettings,
    activeProvidersCount: Int,
    resetDateText: String,
    onOpenProviders: () -> Unit
) {
    val strings = LocalAppStrings.current
    val limit = settings.dailySoftLimit.coerceAtLeast(1)
    val used = settings.todayRequests.coerceAtLeast(0)
    val remainingFraction = ((limit - used).toFloat() / limit.toFloat()).coerceIn(0f, 1f)
    val remainingPercent = (remainingFraction * 100f).toInt()

    Text(
        text = strings.usageAgentHeader,
        color = MidoColors.TextPrimary,
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(horizontal = 6.dp)
    )

    GroupedGlassCard {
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
                    text = strings.usageLimitTitle,
                    color = MidoColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = strings.usageRemainingPercent(remainingPercent),
                    color = MidoColors.TextSecondary,
                    fontSize = 14.sp
                )
            }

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
                text = strings.usageResetInfo(resetDateText, used, settings.totalRequests),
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
            text = strings.usageFreeProvidersHeader,
            color = MidoColors.TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
        MidoInfoCircleIcon(tint = MidoColors.TextPrimary, iconSize = 17.dp)
    }

    GroupedGlassCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassClickable(RoundedCornerShape(24.dp), onClick = onOpenProviders)
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = strings.usageFreeProvidersDesc(activeProvidersCount),
                color = MidoColors.TextPrimary,
                fontSize = 14.sp,
                lineHeight = 22.sp
            )
            Text(
                text = strings.usageManageKeysTap,
                color = MidoColors.PurpleAccent,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun AccountSyncContent(
    isRtl: Boolean,
    cloudUser: CloudUserProfile?,
    cloudSyncState: CloudSyncState,
    isCloudConfigured: Boolean,
    onGoogleSignIn: () -> Unit,
    onOpenEmailAuth: () -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isSyncing = cloudSyncState is CloudSyncState.Syncing

    GroupedGlassCard {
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
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .liquidGlassSurface(CircleShape, tintColor = MidoColors.PurpleAccent, selected = true),
                        contentAlignment = Alignment.Center
                    ) {
                        if (cloudUser.photoUrl.isNotBlank()) {
                            AsyncImage(
                                model = cloudUser.photoUrl,
                                contentDescription = null,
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = cloudUser.displayName.ifBlank { strings.cloudUserDefault },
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
                    is CloudSyncState.Syncing -> strings.cloudSyncing
                    is CloudSyncState.Synced -> cloudSyncState.message
                    is CloudSyncState.Error -> cloudSyncState.message
                    else -> strings.cloudIdleSaved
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
                    text = strings.cloudBackupTitle,
                    color = MidoColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = strings.cloudBackupDesc,
                    color = MidoColors.TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 20.sp
                )
                if (!isCloudConfigured) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassSurface(
                                shape = RoundedCornerShape(12.dp),
                                tintColor = Color(0xFF282012),
                                accentColor = MidoColors.WarningAmber,
                                selected = true
                            )
                            .padding(10.dp)
                    ) {
                        Text(
                            text = strings.cloudNotConfiguredWarn,
                            color = MidoColors.WarningAmber,
                            fontSize = 12.sp,
                            lineHeight = 18.sp
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .liquidGlassSurface(CircleShape, tintColor = MidoColors.PurpleAccent, selected = true)
                        .liquidGlassClickable(CircleShape, enabled = isCloudConfigured && !isSyncing, onClick = onGoogleSignIn),
                    contentAlignment = Alignment.Center
                ) {
                    Text(strings.cloudGoogleBtn, color = Color.White, fontWeight = FontWeight.SemiBold)
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .liquidGlassSurface(CircleShape, tintColor = Color(0xFF1E1E28))
                        .liquidGlassClickable(CircleShape, enabled = isCloudConfigured && !isSyncing, onClick = onOpenEmailAuth),
                    contentAlignment = Alignment.Center
                ) {
                    Text(strings.cloudEmailBtn, color = MidoColors.TextPrimary)
                }
            }
        }
    }

    if (cloudUser != null) {
        GroupedGlassCard {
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
                title = if (isSyncing) strings.cloudSyncingNowBtn else strings.cloudSyncNowBtn,
                showChevron = false,
                isRtl = isRtl,
                onClick = { if (!isSyncing) onSyncNow() }
            )
            CardDivider()
            MinimalActionRow(
                icon = { MidoLockIcon(tint = MidoColors.ErrorRed, iconSize = 21.dp) },
                title = strings.cloudSignOutBtn,
                titleColor = MidoColors.ErrorRed,
                showChevron = false,
                isRtl = isRtl,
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
    Box(
        modifier = modifier
            .size(44.dp)
            .liquidGlassSurface(CircleShape, tintColor = CircleHeaderBg)
            .liquidGlassClickable(CircleShape, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun GroupedGlassCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassSurface(
                shape = RoundedCornerShape(24.dp),
                tintColor = GlassCardBg,
                baseAlpha = 0.80f
            )
    ) {
        content()
    }
}

@Composable
private fun CardDivider() {
    HorizontalDivider(
        color = Color(0xFF25252E),
        thickness = 0.85.dp,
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
    isRtl: Boolean = true,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassClickable(RoundedCornerShape(14.dp), onClick = onClick)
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
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (showChevron) Spacer(modifier = Modifier.width(6.dp))
        }
        if (showChevron) {
            MidoChevronStartIcon(tint = MidoColors.TextSecondary, iconSize = 17.dp, isRtl = isRtl)
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String = "",
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassClickable(RoundedCornerShape(14.dp)) { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon()
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = MidoColors.TextPrimary,
                fontSize = 15.sp
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    color = MidoColors.TextSecondary,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp
                )
            }
        }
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
