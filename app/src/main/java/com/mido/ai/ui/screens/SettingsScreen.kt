package com.mido.ai.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil3.compose.AsyncImage
import com.mido.ai.BuildConfig
import com.mido.ai.data.agy.AgyAuthProfile
import com.mido.ai.data.agy.AgyHubStatus
import com.mido.ai.data.agy.AgyInstallState
import com.mido.ai.data.local.AiAgentMode
import com.mido.ai.data.local.AiPersona
import com.mido.ai.data.local.AppFontStyle
import com.mido.ai.data.local.AppSettings
import com.mido.ai.data.local.CompletionSoundMode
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
import com.mido.ai.ui.components.MidoHapticPhoneIcon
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
import com.mido.ai.ui.theme.AppAccentColor
import com.mido.ai.ui.theme.AppColorMode
import com.mido.ai.ui.theme.AppLanguage
import com.mido.ai.ui.theme.AppStrings
import com.mido.ai.ui.theme.GlassDropdownPopover
import com.mido.ai.ui.theme.GlassPopoverOption
import com.mido.ai.ui.theme.LocalAppStrings
import com.mido.ai.ui.theme.MidoColors
import com.mido.ai.ui.theme.liquidGlassClickable
import com.mido.ai.ui.theme.liquidGlassSurface
import com.mido.ai.update.UpdateState
import com.mido.ai.util.CompletionNotifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class SettingsPage {
    MAIN,
    PROFILE,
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
        PROFILE -> s.profilePageTitle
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
    agyInstallState: AgyInstallState = AgyInstallState.NotInstalled,
    agyHubStatus: AgyHubStatus = AgyHubStatus.STOPPED,
    agyAuthProfile: AgyAuthProfile = AgyAuthProfile(),
    isAgyAuthBusy: Boolean = false,
    agyActionMessage: String? = null,
    onInstallAgy: () -> Unit = {},
    onStartAgyHub: () -> Unit = {},
    onStopAgyHub: () -> Unit = {},
    onLoginAgyGoogle: () -> Unit = {},
    onLogoutAgy: () -> Unit = {},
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

    val soundPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val res = settingsManager.importCustomSoundFromUri(uri)
                withContext(Dispatchers.Main) {
                    res.fold(
                        onSuccess = { name ->
                            Toast.makeText(context, strings.completionCustomSoundPicked(name), Toast.LENGTH_SHORT).show()
                        },
                        onFailure = { err ->
                            Toast.makeText(context, err.localizedMessage ?: strings.bannerAttachFileError, Toast.LENGTH_LONG).show()
                        }
                    )
                }
            }
        }
    }

    val notifyPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            settingsManager.setCompletionNotifyEnabled(true)
        }
    }

    if (currentPage == SettingsPage.PROFILE) {
        ProfileScreen(
            settings = settings,
            settingsManager = settingsManager,
            cloudSyncManager = cloudSyncManager,
            cloudUser = cloudUser,
            isRtl = isRtl,
            onBack = { navigateBack() },
            modifier = modifier
        )
        return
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
    val bgColor = MidoColors.ScaffoldBg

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
                SettingsPage.PROFILE -> Unit

                SettingsPage.MAIN -> MainSettingsContent(
                    searchQuery = searchQuery,
                    settings = settings,
                    isRtl = isRtl,
                    cloudUser = cloudUser,
                    activeFontLabel = activeFontLabel,
                    onSelectLanguage = { settingsManager.setLanguage(it) },
                    onNavigate = ::navigateTo,
                    onOpenLanguage = { navigateTo(SettingsPage.GENERAL) },
                    onOpenFontPicker = { navigateTo(SettingsPage.GENERAL) },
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
                    },
                    agyInstallState = agyInstallState,
                    agyHubStatus = agyHubStatus,
                    agyAuthProfile = agyAuthProfile,
                    isAgyAuthBusy = isAgyAuthBusy,
                    agyActionMessage = agyActionMessage,
                    onInstallAgy = onInstallAgy,
                    onStartAgyHub = onStartAgyHub,
                    onStopAgyHub = onStopAgyHub,
                    onLoginAgyGoogle = onLoginAgyGoogle,
                    onLogoutAgy = onLogoutAgy
                )

                SettingsPage.CUSTOMIZE -> CustomizeContent(
                    settings = settings,
                    isRtl = isRtl,
                    activeProvidersCount = settingsManager.getTotalActiveProvidersCount(),
                    totalKeysCount = settingsManager.getTotalConfiguredKeysCount(),
                    activeFontLabel = activeFontLabel,
                    onOpenProviders = { navigateTo(SettingsPage.PROVIDERS) },
                    onOpenMemory = { showMemoryDialog = true },
                    onSelectPersona = { settingsManager.setPersona(it) },
                    onSelectAgentMode = { settingsManager.setAgentMode(it) },
                    onSelectFontStyle = { settingsManager.setFontStyle(it) },
                    onPickCustomFont = {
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
                    onToggleOled = { settingsManager.setOledPureBlack(!settings.oledPureBlack) },
                    onOpenUpdates = { navigateTo(SettingsPage.UPDATES) }
                )

                SettingsPage.USAGE -> UsageLimitsContent(
                    settings = settings,
                    activeProvidersCount = settingsManager.getTotalActiveProvidersCount(),
                    resetDateText = settingsManager.getFormattedResetDate(settings.language),
                    onOpenProviders = { navigateTo(SettingsPage.PROVIDERS) }
                )

                SettingsPage.GENERAL -> GeneralSettingsContent(
                    settings = settings,
                    isRtl = isRtl,
                    activeFontLabel = activeFontLabel,
                    settingsManager = settingsManager,
                    onOpenProfile = { navigateTo(SettingsPage.PROFILE) },
                    onPickCustomFont = {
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
                    onPickCustomSound = {
                        soundPickerLauncher.launch(arrayOf("audio/*"))
                    },
                    onToggleNotifications = { enabled ->
                        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED
                            if (!granted) {
                                notifyPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                settingsManager.setCompletionNotifyEnabled(true)
                            }
                        } else {
                            settingsManager.setCompletionNotifyEnabled(enabled)
                        }
                    },
                    onPreviewSound = {
                        CompletionNotifier.playCompletionSound(context, settings, settingsManager)
                    }
                )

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
                    val keyProviders = AiProvider.entries.filter { it != AiProvider.ANTIGRAVITY }
                    GroupedGlassCard {
                        keyProviders.forEachIndexed { index, provider ->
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
                            if (index < keyProviders.lastIndex) CardDivider()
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
                    .liquidGlassSurface(CircleShape, tintColor = MidoColors.CapsuleSurface)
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
            containerColor = MidoColors.GlassPopoverBg,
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
    onSelectLanguage: (AppLanguage) -> Unit,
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
    var showLangPopover by remember { mutableStateOf(false) }

    if (q.isEmpty()) {
        // Profile Header Card (taps straight to Claude-style Profile Screen)
        GroupedGlassCard {
            val customAvatarFile = settings.profileAvatarPath
                .takeIf { !settings.profileAvatarCleared && it.isNotBlank() }
                ?.let(::File)
                ?.takeIf { it.isFile }
            val cloudPhoto = cloudUser?.photoUrl
                ?.takeIf { !settings.profileAvatarCleared && it.isNotBlank() }
            val displayTitle = settings.profileNickname.ifBlank {
                settings.profileFullName.ifBlank { cloudUser?.displayName.orEmpty() }
            }.ifBlank { strings.profilePageTitle }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassClickable(RoundedCornerShape(24.dp)) { onNavigate(SettingsPage.PROFILE) }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(MidoColors.CapsuleSurface),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        customAvatarFile != null -> AsyncImage(
                            model = customAvatarFile,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        cloudPhoto != null -> AsyncImage(
                            model = cloudPhoto,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        else -> {
                            val initials = displayTitle.take(2)
                            Text(initials, color = MidoColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayTitle,
                        color = MidoColors.TextPrimary,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = strings.profilePageTitle,
                        color = MidoColors.TextSecondary,
                        fontSize = 12.5.sp
                    )
                }
                MidoChevronStartIcon(tint = MidoColors.TextSecondary, iconSize = 17.dp, isRtl = isRtl)
            }
        }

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
            Box(modifier = Modifier.fillMaxWidth()) {
                MinimalActionRow(
                    icon = { MidoLanguageIcon(iconSize = 21.dp) },
                    title = strings.languageTitle,
                    valueText = settings.language.nativeName,
                    valueColor = MidoColors.PurpleAccent,
                    isRtl = isRtl,
                    onClick = { showLangPopover = true }
                )
                GlassDropdownPopover(
                    expanded = showLangPopover,
                    options = AppLanguage.entries.map { lang ->
                        GlassPopoverOption(value = lang, label = lang.nativeName)
                    },
                    selectedValue = settings.language,
                    onSelect = onSelectLanguage,
                    onDismiss = { showLangPopover = false },
                    alignment = Alignment.TopEnd
                )
            }
            CardDivider()
            MinimalActionRow(
                icon = { MidoGearIcon(iconSize = 21.dp) },
                title = strings.navGeneral,
                valueText = strings.accentColorLabels[settings.accentColor.id] ?: "",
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
        Triple(strings.profilePageTitle, "profile name nickname avatar photo بروفيل اسم صورة شخصي") { onNavigate(SettingsPage.PROFILE) },
        Triple(strings.navAccount, "account google email cloud sync حساب جوجل تسجيل دخول مزامنة") { onNavigate(SettingsPage.ACCOUNT) },
        Triple(strings.accentColorTitle, "accent color theme purple blue لون التمييز الوان") { onNavigate(SettingsPage.GENERAL) },
        Triple(strings.colorModeTitle, "color mode light dark system مظهر فاتح داكن") { onNavigate(SettingsPage.GENERAL) },
        Triple(strings.hapticFeedbackLabel, "haptic vibration اهتزاز لمسي") { onNavigate(SettingsPage.GENERAL) },
        Triple(strings.completionNotifyTitle, "notification sound summary اشعار صوت انتهاء") { onNavigate(SettingsPage.GENERAL) },
        Triple(strings.languageTitle, "language arabic english لغة عربي انجليزي") { onOpenLanguage() },
        Triple(strings.navCustomize, "customize persona memory تخصيص شخصية ذاكرة") { onNavigate(SettingsPage.CUSTOMIZE) },
        Triple(strings.agentModeDialogTitle, "agent deep search analysis بحث عميق تحليل") { onOpenAgentMode() },
        Triple("${strings.appFontTitle} ($activeFontLabel)", "font ttf otf خط") { onOpenFontPicker() },
        Triple(strings.memoryDialogTitle, "memory system prompt ذاكرة تعليمات") { onOpenMemory() },
        Triple("${strings.personaDialogTitle} ($personaTitle)", "persona شخصية احترافي مبرمج") { onOpenPersona() },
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
private fun GeneralSettingsContent(
    settings: AppSettings,
    isRtl: Boolean,
    activeFontLabel: String,
    settingsManager: SettingsManager,
    onOpenProfile: () -> Unit,
    onPickCustomFont: () -> Unit,
    onPickCustomSound: () -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onPreviewSound: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    var showAccentPopover by remember { mutableStateOf(false) }
    var showLangPopover by remember { mutableStateOf(false) }
    var showFontPopover by remember { mutableStateOf(false) }
    var showSoundPopover by remember { mutableStateOf(false) }

    // 1. Visual Appearance Card (Light / Dark / System mini-cards + Font style)
    Text(
        text = strings.colorModeTitle,
        color = MidoColors.TextSecondary,
        fontSize = 13.5.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(horizontal = 6.dp)
    )

    GroupedGlassCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.DarkMode,
                    contentDescription = null,
                    tint = MidoColors.TextPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = strings.colorModeTitle,
                    color = MidoColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ColorModePreviewCard(
                    mode = AppColorMode.LIGHT,
                    label = strings.colorModeLight,
                    selected = settings.colorMode == AppColorMode.LIGHT,
                    onClick = { settingsManager.setColorMode(AppColorMode.LIGHT) },
                    modifier = Modifier.weight(1f)
                )
                ColorModePreviewCard(
                    mode = AppColorMode.DARK,
                    label = strings.colorModeDark,
                    selected = settings.colorMode == AppColorMode.DARK,
                    onClick = { settingsManager.setColorMode(AppColorMode.DARK) },
                    modifier = Modifier.weight(1f)
                )
                ColorModePreviewCard(
                    mode = AppColorMode.SYSTEM,
                    label = strings.colorModeSystem,
                    selected = settings.colorMode == AppColorMode.SYSTEM,
                    onClick = { settingsManager.setColorMode(AppColorMode.SYSTEM) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        CardDivider()

        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassClickable(RoundedCornerShape(14.dp)) { showFontPopover = true }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.TextFields,
                    contentDescription = null,
                    tint = MidoColors.TextPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(strings.fontStyleRowTitle, color = MidoColors.TextPrimary, fontSize = 15.sp)
                    Text(activeFontLabel, color = MidoColors.TextSecondary, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Icon(
                    imageVector = if (showFontPopover) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MidoColors.TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }

            GlassDropdownPopover(
                expanded = showFontPopover,
                options = listOf(
                    GlassPopoverOption(AppFontStyle.IBM_PLEX_ARABIC, strings.fontStyleLabels["ibm_plex"] ?: "IBM Plex"),
                    GlassPopoverOption(AppFontStyle.SYSTEM_DEFAULT, strings.fontStyleLabels["system"] ?: "System"),
                    GlassPopoverOption(AppFontStyle.CUSTOM_FILE, strings.fontImportBtn)
                ),
                selectedValue = settings.fontStyle,
                onSelect = { style ->
                    if (style == AppFontStyle.CUSTOM_FILE && settings.customFontPath.isBlank()) {
                        onPickCustomFont()
                    } else if (style == AppFontStyle.CUSTOM_FILE) {
                        onPickCustomFont()
                    } else {
                        settingsManager.setFontStyle(style)
                    }
                },
                onDismiss = { showFontPopover = false },
                alignment = Alignment.TopEnd,
                minWidth = 236.dp
            )
        }

        if (settings.colorMode != AppColorMode.LIGHT) {
            CardDivider()
            SettingsToggleRow(
                icon = { BadgeOledThemeDark(iconSize = 20.dp) },
                title = strings.oledBlackTitle,
                checked = settings.oledPureBlack,
                onCheckedChange = { settingsManager.setOledPureBlack(it) }
            )
        }
    }

    // 2. Calm Icon-Less Settings Capsule (Accent Color 10-dot popover + Nickname + Language popover)
    GroupedGlassCard {
        // Accent Color row with colored dot & inline 10-color Frosted Popover
        Box(modifier = Modifier.fillMaxWidth()) {
            val activeAccentLabel = strings.accentColorLabels[settings.accentColor.id] ?: settings.accentColor.id
            CalmPopoverRow(
                title = strings.accentColorTitle,
                valueText = activeAccentLabel,
                dotColor = settings.accentColor.swatchColor,
                expanded = showAccentPopover,
                onClick = { showAccentPopover = true }
            )

            GlassDropdownPopover(
                expanded = showAccentPopover,
                options = AppAccentColor.entries.map { accent ->
                    GlassPopoverOption(
                        value = accent,
                        label = strings.accentColorLabels[accent.id] ?: accent.id,
                        dotColor = accent.swatchColor
                    )
                },
                selectedValue = settings.accentColor,
                onSelect = { settingsManager.setAccentColor(it) },
                onDismiss = { showAccentPopover = false },
                alignment = Alignment.TopEnd,
                minWidth = 210.dp
            )
        }

        CardDivider()

        // Preferred Nickname shortcut -> Profile
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassClickable(RoundedCornerShape(14.dp), onClick = onOpenProfile)
                .padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = strings.profileNicknameLabel,
                color = MidoColors.TextPrimary,
                fontSize = 15.sp
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = settings.profileNickname.ifBlank { strings.profileNicknamePlaceholder },
                    color = MidoColors.TextSecondary,
                    fontSize = 13.5.sp
                )
                MidoChevronStartIcon(tint = MidoColors.TextSecondary, iconSize = 16.dp, isRtl = isRtl)
            }
        }

        CardDivider()

        // App Language row with inline Frosted Popover
        Box(modifier = Modifier.fillMaxWidth()) {
            CalmPopoverRow(
                title = strings.languageTitle,
                valueText = settings.language.nativeName,
                dotColor = null,
                expanded = showLangPopover,
                onClick = { showLangPopover = true }
            )

            GlassDropdownPopover(
                expanded = showLangPopover,
                options = AppLanguage.entries.map { lang ->
                    GlassPopoverOption(value = lang, label = lang.nativeName)
                },
                selectedValue = settings.language,
                onSelect = { settingsManager.setLanguage(it) },
                onDismiss = { showLangPopover = false },
                alignment = Alignment.TopEnd
            )
        }
    }

    // 3. Haptic Feedback Card (Vibrating phone icon matching reference)
    GroupedGlassCard {
        SettingsToggleRow(
            icon = { MidoHapticPhoneIcon(tint = MidoColors.TextPrimary, iconSize = 21.dp) },
            title = strings.hapticFeedbackLabel,
            subtitle = strings.hapticFeedbackSub,
            checked = settings.hapticGlassEnabled,
            onCheckedChange = { settingsManager.setHapticGlassEnabled(it) }
        )
    }

    // 4. Completion Notification & Alternating Sound (#3 & #4) Card
    Text(
        text = strings.completionSectionTitle,
        color = MidoColors.TextSecondary,
        fontSize = 13.5.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(horizontal = 6.dp)
    )

    GroupedGlassCard {
        SettingsToggleRow(
            icon = { MidoBellIcon(tint = MidoColors.TextPrimary, iconSize = 21.dp) },
            title = strings.completionNotifyTitle,
            subtitle = strings.completionNotifySub,
            checked = settings.completionNotifyEnabled,
            onCheckedChange = onToggleNotifications
        )

        CardDivider()

        Box(modifier = Modifier.fillMaxWidth()) {
            val activeSoundLabel = if (settings.completionSoundMode == CompletionSoundMode.CUSTOM && settings.customSoundName.isNotBlank()) {
                settings.customSoundName
            } else {
                strings.completionSoundLabels[settings.completionSoundMode.id] ?: settings.completionSoundMode.id
            }

            MinimalActionRow(
                icon = { Icon(Icons.Rounded.AudioFile, contentDescription = null, tint = MidoColors.TextPrimary, modifier = Modifier.size(21.dp)) },
                title = strings.completionSoundTitle,
                valueText = activeSoundLabel,
                valueColor = MidoColors.PurpleAccent,
                isRtl = isRtl,
                onClick = { showSoundPopover = true }
            )

            GlassDropdownPopover(
                expanded = showSoundPopover,
                options = listOf(
                    GlassPopoverOption(CompletionSoundMode.ALTERNATING, strings.completionSoundLabels["alternating"] ?: "Alternating"),
                    GlassPopoverOption(CompletionSoundMode.MARIMBA, strings.completionSoundLabels["marimba"] ?: "Marimba #3"),
                    GlassPopoverOption(CompletionSoundMode.VELVET, strings.completionSoundLabels["velvet"] ?: "Velvet #4"),
                    GlassPopoverOption(CompletionSoundMode.CUSTOM, strings.completionPickSoundBtn),
                    GlassPopoverOption(CompletionSoundMode.OFF, strings.completionSoundLabels["off"] ?: "Silent")
                ),
                selectedValue = settings.completionSoundMode,
                onSelect = { chosen ->
                    if (chosen == CompletionSoundMode.CUSTOM) {
                        onPickCustomSound()
                    } else {
                        settingsManager.setCompletionSoundMode(chosen)
                        if (chosen != CompletionSoundMode.OFF) {
                            CompletionNotifier.playCompletionSound(
                                context = context,
                                settings = settings.copy(completionSoundMode = chosen),
                                settingsManager = settingsManager,
                                previewSpecificMode = chosen
                            )
                        }
                    }
                },
                onDismiss = { showSoundPopover = false },
                alignment = Alignment.TopEnd,
                minWidth = 240.dp
            )
        }

        CardDivider()

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .liquidGlassSurface(CircleShape, tintColor = MidoColors.CapsuleSurface)
                    .liquidGlassClickable(CircleShape, onClick = onPreviewSound)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Rounded.PlayArrow, null, tint = MidoColors.PurpleAccent, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(strings.completionTestSoundBtn, color = MidoColors.TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .liquidGlassSurface(CircleShape, tintColor = MidoColors.CapsuleSurface)
                    .liquidGlassClickable(CircleShape, onClick = onPickCustomSound)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Rounded.AudioFile, null, tint = MidoColors.TextSecondary, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(strings.completionPickSoundBtn, color = MidoColors.TextPrimary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }

    // 5. Intelligent Features
    GroupedGlassCard {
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
    }
}

@Composable
private fun ColorModePreviewCard(
    mode: AppColorMode,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = MidoColors.PurpleAccent
    val borderColor = if (selected) accent else MidoColors.BorderSubtle
    val borderWidth = if (selected) 2.dp else 1.dp

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(borderWidth, borderColor, RoundedCornerShape(14.dp))
                .liquidGlassClickable(RoundedCornerShape(14.dp), onClick = onClick)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                when (mode) {
                    AppColorMode.LIGHT -> {
                        drawRect(Color(0xFFF6F6F9))
                        drawRoundRect(
                            color = Color.White,
                            topLeft = Offset(w * 0.1f, h * 0.14f),
                            size = Size(w * 0.8f, h * 0.72f)
                        )
                    }
                    AppColorMode.DARK -> {
                        drawRect(Color(0xFF141418))
                        drawRoundRect(
                            color = Color(0xFF1E1E24),
                            topLeft = Offset(w * 0.1f, h * 0.14f),
                            size = Size(w * 0.8f, h * 0.72f)
                        )
                    }
                    AppColorMode.SYSTEM -> {
                        val lightTri = Path().apply {
                            moveTo(0f, 0f)
                            lineTo(w, 0f)
                            lineTo(0f, h)
                            close()
                        }
                        val darkTri = Path().apply {
                            moveTo(w, 0f)
                            lineTo(w, h)
                            lineTo(0f, h)
                            close()
                        }
                        drawPath(lightTri, color = Color(0xFFF6F6F9))
                        drawPath(darkTri, color = Color(0xFF141418))
                    }
                }

                // Miniature skeleton lines (top start) & live Accent color dot (bottom end)
                val lineColor = if (mode == AppColorMode.DARK) Color(0xFF5C5C68) else Color(0xFFA0A0AC)
                drawLine(lineColor, Offset(w * 0.18f, h * 0.30f), Offset(w * 0.56f, h * 0.30f), strokeWidth = 4.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                drawLine(lineColor.copy(alpha = 0.7f), Offset(w * 0.18f, h * 0.44f), Offset(w * 0.42f, h * 0.44f), strokeWidth = 3.5.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                drawCircle(
                    color = if (accent == Color(0xFFF5F5F7) && mode == AppColorMode.LIGHT) Color(0xFF1C1C24) else accent,
                    radius = 5.dp.toPx(),
                    center = Offset(w * 0.78f, h * 0.72f)
                )
            }
        }

        Text(
            text = label,
            color = if (selected) accent else MidoColors.TextSecondary,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1
        )
    }
}

@Composable
private fun CalmPopoverRow(
    title: String,
    valueText: String,
    dotColor: Color?,
    expanded: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassClickable(RoundedCornerShape(14.dp), onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            color = MidoColors.TextPrimary,
            fontSize = 15.sp
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(11.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                        .border(0.7.dp, MidoColors.BorderSubtle, CircleShape)
                )
            }
            Text(
                text = valueText,
                color = MidoColors.TextSecondary,
                fontSize = 13.5.sp
            )
            Icon(
                imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = MidoColors.TextSecondary,
                modifier = Modifier.size(17.dp)
            )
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
    onSelectPersona: (AiPersona) -> Unit,
    onSelectAgentMode: (AiAgentMode) -> Unit,
    onSelectFontStyle: (AppFontStyle) -> Unit,
    onPickCustomFont: () -> Unit,
    onToggleOled: () -> Unit,
    onOpenUpdates: () -> Unit
) {
    val strings = LocalAppStrings.current
    val personaTitle = strings.personaLabels[settings.persona.id] ?: settings.persona.labelAr
    val agentTitle = strings.agentModeLabels[settings.agentMode.id] ?: settings.agentMode.id
    var showPersonaPopover by remember { mutableStateOf(false) }
    var showAgentPopover by remember { mutableStateOf(false) }
    var showFontPopover by remember { mutableStateOf(false) }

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
        Box(modifier = Modifier.fillMaxWidth()) {
            MinimalActionRow(
                icon = { BadgePersonaBlue(iconSize = 25.dp) },
                title = strings.customizePersonaTitle,
                valueText = personaTitle,
                isRtl = isRtl,
                onClick = { showPersonaPopover = true }
            )
            GlassDropdownPopover(
                expanded = showPersonaPopover,
                options = AiPersona.entries.map { p ->
                    GlassPopoverOption(p, strings.personaLabels[p.id] ?: p.labelAr)
                },
                selectedValue = settings.persona,
                onSelect = onSelectPersona,
                onDismiss = { showPersonaPopover = false },
                alignment = Alignment.TopEnd,
                minWidth = 224.dp
            )
        }
        CardDivider()
        Box(modifier = Modifier.fillMaxWidth()) {
            MinimalActionRow(
                icon = { MidoSparkAnalyzeIcon(tint = MidoColors.PurpleAccent, iconSize = 23.dp) },
                title = strings.customizeAgentModeTitle,
                valueText = agentTitle.substringBefore("(").trim(),
                valueColor = MidoColors.PurpleAccent,
                isRtl = isRtl,
                onClick = { showAgentPopover = true }
            )
            GlassDropdownPopover(
                expanded = showAgentPopover,
                options = AiAgentMode.entries.map { mode ->
                    GlassPopoverOption(mode, (strings.agentModeLabels[mode.id] ?: mode.id).substringBefore("(").trim())
                },
                selectedValue = settings.agentMode,
                onSelect = onSelectAgentMode,
                onDismiss = { showAgentPopover = false },
                alignment = Alignment.TopEnd,
                minWidth = 238.dp
            )
        }
    }

    GroupedGlassCard {
        Box(modifier = Modifier.fillMaxWidth()) {
            MinimalActionRow(
                icon = { BadgeFontPurple(iconSize = 25.dp) },
                title = strings.appFontTitle,
                valueText = activeFontLabel,
                valueColor = MidoColors.PurpleAccent,
                isRtl = isRtl,
                onClick = { showFontPopover = true }
            )
            GlassDropdownPopover(
                expanded = showFontPopover,
                options = listOf(
                    GlassPopoverOption(AppFontStyle.IBM_PLEX_ARABIC, strings.fontStyleLabels["ibm_plex"] ?: "IBM Plex"),
                    GlassPopoverOption(AppFontStyle.SYSTEM_DEFAULT, strings.fontStyleLabels["system"] ?: "System"),
                    GlassPopoverOption(AppFontStyle.CUSTOM_FILE, strings.fontImportBtn)
                ),
                selectedValue = settings.fontStyle,
                onSelect = { style ->
                    if (style == AppFontStyle.CUSTOM_FILE) onPickCustomFont() else onSelectFontStyle(style)
                },
                onDismiss = { showFontPopover = false },
                alignment = Alignment.TopEnd,
                minWidth = 236.dp
            )
        }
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
                    .background(MidoColors.CapsuleSurface)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(remainingFraction.coerceAtLeast(0.02f))
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(MidoColors.PurpleAccent)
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
    onSignOut: () -> Unit,
    agyInstallState: AgyInstallState,
    agyHubStatus: AgyHubStatus,
    agyAuthProfile: AgyAuthProfile,
    isAgyAuthBusy: Boolean,
    agyActionMessage: String?,
    onInstallAgy: () -> Unit,
    onStartAgyHub: () -> Unit,
    onStopAgyHub: () -> Unit,
    onLoginAgyGoogle: () -> Unit,
    onLogoutAgy: () -> Unit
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
                                tintColor = MidoColors.SurfaceCard,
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
                    Text(strings.cloudGoogleBtn, color = MidoColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .liquidGlassSurface(CircleShape, tintColor = MidoColors.CapsuleSurface)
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

    // Antigravity Engine (agy --hub + Google OAuth)
    GroupedGlassCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = strings.agySectionTitle,
                color = MidoColors.TextPrimary,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = strings.agySectionDesc,
                color = MidoColors.TextSecondary,
                fontSize = 12.5.sp,
                lineHeight = 19.sp
            )

            val installStatusText = when (agyInstallState) {
                is AgyInstallState.NotInstalled -> strings.agyStatusNotInstalled
                is AgyInstallState.Downloading -> strings.agyStatusDownloading(agyInstallState.progressPct)
                is AgyInstallState.Extracting -> strings.agyStatusExtracting
                is AgyInstallState.Installed -> strings.agyStatusInstalled(agyInstallState.version)
                is AgyInstallState.Error -> agyInstallState.message
            }
            val installStatusColor = when (agyInstallState) {
                is AgyInstallState.Installed -> MidoColors.SuccessGreen
                is AgyInstallState.Error -> MidoColors.ErrorRed
                is AgyInstallState.Downloading, is AgyInstallState.Extracting -> MidoColors.PurpleAccent
                else -> MidoColors.TextSecondary
            }

            Text(
                text = installStatusText,
                color = installStatusColor,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium
            )

            if (agyInstallState is AgyInstallState.Downloading) {
                LinearProgressIndicator(
                    progress = { (agyInstallState.progressPct / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape),
                    color = MidoColors.PurpleAccent,
                    trackColor = MidoColors.CapsuleSurface
                )
            } else if (agyInstallState is AgyInstallState.Extracting) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape),
                    color = MidoColors.PurpleAccent,
                    trackColor = MidoColors.CapsuleSurface
                )
            }

            if (agyInstallState is AgyInstallState.Installed) {
                val hubText = when (agyHubStatus) {
                    AgyHubStatus.ONLINE -> strings.agyHubOnlineLabel
                    AgyHubStatus.STARTING -> strings.agyHubStartingLabel
                    AgyHubStatus.STOPPED, AgyHubStatus.ERROR -> strings.agyHubStoppedLabel
                }
                val hubColor = when (agyHubStatus) {
                    AgyHubStatus.ONLINE -> MidoColors.SuccessGreen
                    AgyHubStatus.STARTING -> MidoColors.PurpleAccent
                    AgyHubStatus.ERROR -> MidoColors.ErrorRed
                    AgyHubStatus.STOPPED -> MidoColors.TextSecondary
                }
                Text(
                    text = hubText,
                    color = hubColor,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            if (agyAuthProfile.isLoggedIn) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassSurface(
                            shape = RoundedCornerShape(14.dp),
                            tintColor = MidoColors.SurfaceCard,
                            accentColor = MidoColors.SuccessGreen,
                            selected = true
                        )
                        .padding(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = agyAuthProfile.fullName.ifBlank { agyAuthProfile.email.ifBlank { "Google Account" } },
                            color = MidoColors.TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (agyAuthProfile.email.isNotBlank()) {
                            Text(
                                text = agyAuthProfile.email,
                                color = MidoColors.TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        if (agyAuthProfile.planName.isNotBlank()) {
                            Text(
                                text = agyAuthProfile.planName,
                                color = MidoColors.SuccessGreen,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            if (!agyActionMessage.isNullOrBlank()) {
                Text(
                    text = agyActionMessage,
                    color = MidoColors.TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            }

            val isInstallingNow = agyInstallState is AgyInstallState.Downloading || agyInstallState is AgyInstallState.Extracting

            if (agyInstallState !is AgyInstallState.Installed) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .liquidGlassSurface(CircleShape, tintColor = MidoColors.PurpleAccent, selected = true)
                        .liquidGlassClickable(CircleShape, enabled = !isInstallingNow, onClick = onInstallAgy),
                    contentAlignment = Alignment.Center
                ) {
                    Text(strings.agyInstallBtn, color = MidoColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .liquidGlassSurface(CircleShape, tintColor = MidoColors.PurpleAccent, selected = true)
                        .liquidGlassClickable(CircleShape, enabled = !isAgyAuthBusy && !isInstallingNow) {
                            if (agyAuthProfile.isLoggedIn) onLogoutAgy() else onLoginAgyGoogle()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (isAgyAuthBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MidoColors.TextPrimary)
                    } else {
                        Text(
                            text = if (agyAuthProfile.isLoggedIn) strings.agyLogoutBtn else strings.agyLinkGoogleBtn,
                            color = MidoColors.TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .liquidGlassSurface(CircleShape, tintColor = MidoColors.CapsuleSurface)
                            .liquidGlassClickable(CircleShape, enabled = agyHubStatus != AgyHubStatus.STARTING) {
                                if (agyHubStatus == AgyHubStatus.ONLINE) onStopAgyHub() else onStartAgyHub()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (agyHubStatus == AgyHubStatus.ONLINE) strings.agyStopHubBtn else strings.agyStartHubBtn,
                            color = MidoColors.TextPrimary,
                            fontSize = 13.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .liquidGlassSurface(CircleShape, tintColor = MidoColors.CapsuleSurface)
                            .liquidGlassClickable(CircleShape, enabled = !isInstallingNow, onClick = onInstallAgy),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(strings.agyUpdateBtn, color = MidoColors.TextPrimary, fontSize = 13.sp)
                    }
                }
            }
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
            .liquidGlassSurface(CircleShape, tintColor = MidoColors.CapsuleSurface)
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
                tintColor = MidoColors.SurfaceCard,
                baseAlpha = 0.86f
            )
    ) {
        content()
    }
}

@Composable
private fun CardDivider() {
    HorizontalDivider(
        color = MidoColors.DividerSubtle,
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
                checkedThumbColor = MidoColors.OnAccent,
                checkedTrackColor = MidoColors.PurpleAccent,
                uncheckedThumbColor = MidoColors.TextSecondary,
                uncheckedTrackColor = MidoColors.CapsuleSurface
            )
        )
    }
}
