package com.mido.ai.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.mido.ai.BuildConfig
import com.mido.ai.data.remote.DefaultModelCatalog
import com.mido.ai.ui.ChatViewModel
import com.mido.ai.ui.components.DrawerContent
import com.mido.ai.ui.components.FloatingInputBar
import com.mido.ai.ui.components.ImageEditorDialog
import com.mido.ai.ui.components.MessageBubble
import com.mido.ai.ui.components.ModelPickerSheet
import com.mido.ai.ui.components.ProjectPreviewDialog
import com.mido.ai.ui.components.TopCapsuleBar
import com.mido.ai.ui.components.UpdateDialog
import com.mido.ai.ui.components.WhatsNewDialog
import com.mido.ai.ui.theme.LocalAppStrings
import com.mido.ai.ui.theme.MidoColors
import com.mido.ai.ui.theme.liquidGlassClickable
import com.mido.ai.ui.theme.liquidGlassSurface
import com.mido.ai.ui.theme.performMidoHapticConfirm
import com.mido.ai.ui.theme.performMidoHapticStreamTick
import com.mido.ai.update.UpdateState
import com.mido.ai.util.AttachmentHelper
import com.mido.ai.util.ImagePinComment
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatRootScreen(viewModel: ChatViewModel) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()

    val settings by viewModel.settings.collectAsState()
    val conversations by viewModel.conversations.collectAsState()
    val currentConvId by viewModel.currentConversationId.collectAsState()
    val messages by viewModel.currentMessages.collectAsState()
    val inputText by viewModel.inputText.collectAsState()
    val pendingAttachment by viewModel.pendingAttachment.collectAsState()
    val queuedMessages by viewModel.queuedMessages.collectAsState()
    val isProcessingAttachment by viewModel.isProcessingAttachment.collectAsState()
    val isStreaming by viewModel.isStreaming.collectAsState()
    val isSearchingWeb by viewModel.isSearchingWeb.collectAsState()
    val isRecordingVoice by viewModel.isRecordingVoice.collectAsState()
    val isTranscribing by viewModel.isTranscribing.collectAsState()
    val statusBanner by viewModel.statusBanner.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val isRefreshingModels by viewModel.isRefreshingModels.collectAsState()
    val speakingMsgId by viewModel.ttsManager.speakingMessageId.collectAsState()
    val cloudUser by viewModel.cloudUser.collectAsState()
    val cloudSyncState by viewModel.cloudSyncState.collectAsState()
    val updateState by viewModel.updateState.collectAsState()
    val postUpdateChangelog by viewModel.postUpdateChangelog.collectAsState()
    val showGoogleSignInGate by viewModel.showGoogleSignInGate.collectAsState()
    val isGoogleGateLoading by viewModel.isGoogleGateLoading.collectAsState()
    val googleGateError by viewModel.googleGateError.collectAsState()
    val agyInstallState by viewModel.agyInstallState.collectAsState()
    val agyHubStatus by viewModel.agyHubStatus.collectAsState()
    val agyAuthProfile by viewModel.agyAuthProfile.collectAsState()
    val isAgyAuthBusy by viewModel.isAgyAuthBusy.collectAsState()
    val agyActionMessage by viewModel.agyActionMessage.collectAsState()
    val shouldDisplaySignInGate = showGoogleSignInGate && cloudUser == null

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.retryPendingInstallIfPermitted()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    var showSettings by remember { mutableStateOf(false) }
    var settingsInitialPage by remember { mutableStateOf(SettingsPage.MAIN) }
    var showModelPicker by remember { mutableStateOf(false) }
    var showAttachSheet by remember { mutableStateOf(false) }
    var showPromptLibrarySheet by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var activeSandboxProject by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    var imageEditorRequest by remember { mutableStateOf<Triple<String, List<ImagePinComment>, Boolean>?>(null) }
    var isQueueWindowOpen by remember { mutableStateOf(true) }
    val view = LocalView.current

    LaunchedEffect(Unit) {
        viewModel.trySilentGoogleRestoreIfNeeded(context)
    }

    LaunchedEffect(viewModel, view) {
        viewModel.streamingHapticEvent.collect { isConfirm ->
            val enabled = viewModel.settings.value.hapticGlassEnabled
            if (isConfirm) {
                performMidoHapticConfirm(view, enabled)
            } else {
                performMidoHapticStreamTick(view, enabled)
            }
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.attachImageUri(uri)
    }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.attachAnyUri(uri)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            viewModel.attachImageUri(uri)
        }
        pendingCameraUri = null
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.attachAnyUri(uri)
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startVoiceRecording()
        } else {
            Toast.makeText(context, strings.micPermissionNeeded, Toast.LENGTH_SHORT).show()
        }
    }

    BackHandler(enabled = !showSettings && drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    if (showSettings) {
        SettingsScreen(
            settings = settings,
            settingsManager = viewModel.settingsManager,
            cloudSyncManager = viewModel.cloudSyncManager,
            cloudUser = cloudUser,
            cloudSyncState = cloudSyncState,
            updateState = updateState,
            initialPage = settingsInitialPage,
            onCheckUpdates = { viewModel.checkForUpdates(manual = true) },
            onResetUpdateNotice = { viewModel.resetUpdateBannerState() },
            onTestProvider = { provider -> viewModel.testProvider(provider) },
            onClearAllHistory = { viewModel.clearAllHistory() },
            agyInstallState = agyInstallState,
            agyHubStatus = agyHubStatus,
            agyAuthProfile = agyAuthProfile,
            isAgyAuthBusy = isAgyAuthBusy,
            agyActionMessage = agyActionMessage,
            onInstallAgy = { viewModel.installOrUpdateAntigravity() },
            onStartAgyHub = { viewModel.startAgyHubAndSyncModels() },
            onStopAgyHub = { viewModel.stopAgyHub() },
            onLoginAgyGoogle = { viewModel.loginAntigravityWithGoogle(context) },
            onLogoutAgy = { viewModel.logoutAntigravity() },
            onBack = { showSettings = false }
        )
        UpdateDialog(
            state = updateState,
            onStartDownload = viewModel::startUpdateDownload,
            onGrantInstallPermission = viewModel::openInstallPermissionSettings,
            onRetryInstall = viewModel::retryPendingInstallIfPermitted,
            onDismiss = viewModel::dismissUpdateDialog
        )
        return
    }

    val listState = rememberLazyListState()
    LaunchedEffect(messages.size, messages.lastOrNull()?.content?.length) {
        if (messages.isNotEmpty()) {
            listState.scrollToItem(messages.lastIndex)
        }
    }

    val bgColor = MidoColors.ScaffoldBg
    val activeModelInfo = remember(settings.selectedProvider, settings.selectedModelId, settings.liveModels) {
        val list = viewModel.getModelsFor(settings.selectedProvider)
        list.firstOrNull { it.id == settings.selectedModelId }
            ?: DefaultModelCatalog.findModel(settings.selectedProvider, settings.selectedModelId)
    }
    val reasoningText = when (settings.reasoningEffort) {
        com.mido.ai.data.local.ReasoningEffort.LOW -> strings.reasoningLow
        com.mido.ai.data.local.ReasoningEffort.MEDIUM -> strings.reasoningMedium
        com.mido.ai.data.local.ReasoningEffort.HIGH -> strings.reasoningHigh
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            DrawerContent(
                conversations = conversations,
                currentConversationId = currentConvId,
                searchQuery = searchQuery,
                activeProvidersCount = viewModel.settingsManager.getTotalActiveProvidersCount(),
                settings = settings,
                cloudUser = cloudUser,
                onSearchChange = viewModel::setSearchQuery,
                onNewChat = {
                    viewModel.startNewChat()
                    scope.launch { drawerState.close() }
                },
                onSelectConversation = { id ->
                    viewModel.openConversation(id)
                    scope.launch { drawerState.close() }
                },
                onDeleteConversation = viewModel::deleteConversation,
                onOpenSettings = {
                    scope.launch { drawerState.close() }
                    settingsInitialPage = SettingsPage.MAIN
                    showSettings = true
                },
                onOpenProfile = {
                    scope.launch { drawerState.close() }
                    settingsInitialPage = SettingsPage.PROFILE
                    showSettings = true
                },
                onOpenCustomize = {
                    scope.launch { drawerState.close() }
                    settingsInitialPage = SettingsPage.CUSTOMIZE
                    showSettings = true
                },
                onOpenUsage = {
                    scope.launch { drawerState.close() }
                    settingsInitialPage = SettingsPage.USAGE
                    showSettings = true
                },
                onOpenModels = {
                    scope.launch { drawerState.close() }
                    showModelPicker = true
                },
                onPickImagePrompt = {
                    scope.launch { drawerState.close() }
                    imagePickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onOpenPromptLibrary = {
                    scope.launch { drawerState.close() }
                    showPromptLibrarySheet = true
                }
            )
        }
    ) {
        Scaffold(
            containerColor = bgColor,
            contentWindowInsets = WindowInsets(0)
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(bgColor)
                    .padding(innerPadding)
            ) {
                TopCapsuleBar(
                    modelLabel = activeModelInfo.localizedLabel(settings.language, strings),
                    reasoningLabel = reasoningText,
                    isStreaming = isStreaming,
                    hasMessages = messages.isNotEmpty(),
                    onMenuClick = { scope.launch { drawerState.open() } },
                    onModelClick = { showModelPicker = true },
                    onNewChatClick = { viewModel.startNewChat() },
                    onOpenSettings = {
                        settingsInitialPage = SettingsPage.MAIN
                        showSettings = true
                    },
                    onExportChat = {
                        scope.launch {
                            val intent = viewModel.exportCurrentChatIntent()
                            if (intent != null) {
                                context.startActivity(Intent.createChooser(intent, strings.exportTitle))
                            } else {
                                Toast.makeText(context, strings.toastNoMessagesExport, Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    onClearChat = { viewModel.startNewChat() },
                    onOpenAbout = { showAboutDialog = true }
                )

                // Messages Area or Minimal Welcome Greeting ("مرحباً" / "Welcome" only)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    if (messages.isEmpty()) {
                        EmptyWelcomeView(
                            welcomeText = strings.welcomeTitle,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    } else {
                        val lastAssistantId = messages.lastOrNull { it.role == "assistant" }?.id
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            itemsIndexed(messages, key = { _, item -> item.id }) { idx, msg ->
                                MessageBubble(
                                    message = msg,
                                    isLastAssistant = msg.id == lastAssistantId,
                                    isStreamingThis = isStreaming && idx == messages.lastIndex && msg.role == "assistant",
                                    isSpeakingThis = speakingMsgId == msg.id,
                                    onToggleSpeak = { viewModel.ttsManager.speakOrToggle(msg.id, msg.content) },
                                    onRegenerate = { viewModel.regenerateLastResponse() },
                                    onImageClick = { imgPath ->
                                        imageEditorRequest = Triple(imgPath, emptyList(), true)
                                    },
                                    onRunCode = { lang, code, title ->
                                        activeSandboxProject = Triple(lang, code, title)
                                    }
                                )
                            }
                        }
                    }
                }

                // Subtle Liquid Glass Status / Search / Fallback Banner
                if (!statusBanner.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 2.dp)
                            .liquidGlassSurface(
                                shape = RoundedCornerShape(14.dp),
                                tintColor = MidoColors.SurfaceCard,
                                selected = isSearchingWeb
                            )
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = statusBanner.orEmpty(),
                            color = if (isSearchingWeb) MidoColors.PurpleAccent else MidoColors.TextSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .liquidGlassClickable(CircleShape) { viewModel.clearStatusBanner() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = strings.closeDesc,
                                tint = MidoColors.TextSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }

                // Collapsible Floating Pending Queue Tray (open/close toggle keeps UI pure & calm)
                if (queuedMessages.isNotEmpty()) {
                    QueuedMessagesDock(
                        queued = queuedMessages,
                        isWindowOpen = isQueueWindowOpen,
                        onToggleOpen = { isQueueWindowOpen = !isQueueWindowOpen },
                        onRemoveItem = viewModel::removeQueuedMessage,
                        onClearAll = viewModel::clearQueuedMessages
                    )
                }

                // 2026 Clutter-Free Liquid Glass Composer Bar
                FloatingInputBar(
                    text = inputText,
                    pendingAttachment = pendingAttachment,
                    isProcessingAttachment = isProcessingAttachment,
                    isStreaming = isStreaming,
                    isSearchingWeb = isSearchingWeb,
                    isRecordingVoice = isRecordingVoice,
                    isTranscribing = isTranscribing,
                    onTextChange = viewModel::updateInputText,
                    onPasteImageUri = viewModel::attachImageUri,
                    onAttachClick = { showAttachSheet = true },
                    onEditAttachmentClick = {
                        pendingAttachment?.let { att ->
                            val src = att.originalImagePath ?: att.localImagePath
                            if (src != null) {
                                imageEditorRequest = Triple(src, att.imagePins, false)
                            }
                        }
                    },
                    onRemoveAttachment = viewModel::clearAttachment,
                    onMicClick = {
                        if (isRecordingVoice) {
                            viewModel.stopVoiceRecordingAndTranscribe()
                        } else {
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) {
                                viewModel.startVoiceRecording()
                            } else {
                                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    onCancelVoice = viewModel::cancelVoiceRecording,
                    onSendOrStopClick = { viewModel.sendMessage() },
                    onStopClick = { viewModel.stopGeneration() }
                )
            }
        }
    }

    if (showModelPicker) {
        ModelPickerSheet(
            settings = settings,
            isRefreshingModels = isRefreshingModels,
            hasKeyForProvider = { provider ->
                if (provider == com.mido.ai.data.remote.AiProvider.ANTIGRAVITY) {
                    agyAuthProfile.isLoggedIn
                } else {
                    viewModel.settingsManager.getEffectiveKeys(provider).isNotEmpty()
                }
            },
            getModelsForProvider = { viewModel.getModelsFor(it) },
            onSelectModel = viewModel::selectModel,
            onSelectReasoning = viewModel::setReasoningEffort,
            onToggleAutoFallback = { viewModel.settingsManager.setAutoFallback(it) },
            onRefreshModels = viewModel::refreshLiveModels,
            onOpenAgySetup = {
                settingsInitialPage = SettingsPage.ACCOUNT
                showSettings = true
            },
            onDismiss = { showModelPicker = false }
        )
    }

    // 2026 Liquid Glass File & Media Upload Sheet
    if (showAttachSheet) {
        val attachSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAttachSheet = false },
            sheetState = attachSheetState,
            containerColor = MidoColors.SheetBg,
            contentColor = MidoColors.TextPrimary,
            dragHandle = {
                Box(
                    modifier = Modifier
                        .padding(top = 10.dp, bottom = 6.dp)
                        .width(36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(MidoColors.TextSecondary.copy(alpha = 0.25f))
                )
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = strings.attachSheetTitle,
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MidoColors.TextPrimary
                )

                // Top 3 Liquid Glass Media Tiles (Camera / Photos / Video)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassAttachTile(
                        icon = Icons.Outlined.CameraAlt,
                        label = strings.attachCamera,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            showAttachSheet = false
                            val dir = File(context.cacheDir, "images").apply { mkdirs() }
                            val photoFile = File(dir, "cam_${System.currentTimeMillis()}.jpg")
                            val uri = FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.fileprovider",
                                photoFile
                            )
                            pendingCameraUri = uri
                            cameraLauncher.launch(uri)
                        }
                    )
                    GlassAttachTile(
                        icon = Icons.Outlined.Image,
                        label = strings.attachGallery,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            showAttachSheet = false
                            imagePickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )
                    GlassAttachTile(
                        icon = Icons.Outlined.Videocam,
                        label = strings.attachVideo,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            showAttachSheet = false
                            videoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        }
                    )
                }

                // Liquid Glass Clipboard & Documents Cards
                GlassAttachmentRow(
                    icon = Icons.Outlined.ContentPaste,
                    title = strings.attachPasteTitle,
                    subtitle = strings.attachPasteSub,
                    onClick = {
                        showAttachSheet = false
                        val clipUri = AttachmentHelper.readImageUriFromClipboard(context)
                        if (clipUri != null) {
                            viewModel.attachImageUri(clipUri)
                        } else {
                            Toast.makeText(context, strings.toastNoClipboardImage, Toast.LENGTH_LONG).show()
                        }
                    }
                )

                GlassAttachmentRow(
                    icon = Icons.Outlined.AttachFile,
                    title = strings.attachAnyFileTitle,
                    subtitle = strings.attachAnyFileSub,
                    onClick = {
                        showAttachSheet = false
                        filePickerLauncher.launch(arrayOf("*/*"))
                    }
                )
            }
        }
    }

    if (showPromptLibrarySheet) {
        ModalBottomSheet(
            onDismissRequest = { showPromptLibrarySheet = false },
            containerColor = MidoColors.SheetBg,
            contentColor = MidoColors.TextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = strings.promptLibraryTitle,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MidoColors.TextPrimary,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                strings.promptLibraryItems.forEach { (title, promptBody) ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassSurface(RoundedCornerShape(16.dp), tintColor = MidoColors.SurfaceCard)
                            .liquidGlassClickable(RoundedCornerShape(16.dp)) {
                                viewModel.updateInputText(promptBody)
                                showPromptLibrarySheet = false
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = title,
                            color = MidoColors.TextPrimary,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = promptBody.trim(),
                            color = MidoColors.TextSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    imageEditorRequest?.let { (path, pins, startInViewOnly) ->
        ImageEditorDialog(
            imagePath = path,
            initialPins = pins,
            startInViewOnly = startInViewOnly,
            onApplyEditedImage = { editedPath, newPins ->
                viewModel.updateEditedImageAttachment(editedPath, newPins, path)
                imageEditorRequest = null
            },
            onDismiss = { imageEditorRequest = null }
        )
    }

    activeSandboxProject?.let { (lang, code, title) ->
        ProjectPreviewDialog(
            language = lang,
            code = code,
            title = title,
            onDismiss = { activeSandboxProject = null }
        )
    }

    if (showAboutDialog) {
        AboutDeveloperDialog(onDismiss = { showAboutDialog = false })
    }

    UpdateDialog(
        state = updateState,
        onStartDownload = viewModel::startUpdateDownload,
        onGrantInstallPermission = viewModel::openInstallPermissionSettings,
        onRetryInstall = viewModel::retryPendingInstallIfPermitted,
        onDismiss = viewModel::dismissUpdateDialog
    )

    postUpdateChangelog?.let { changelog ->
        if (updateState is UpdateState.Idle && !shouldDisplaySignInGate) {
            WhatsNewDialog(
                versionName = BuildConfig.VERSION_NAME,
                changelog = changelog,
                isAfterUpdate = true,
                onDismiss = viewModel::dismissPostUpdateChangelog
            )
        }
    }

    AnimatedVisibility(
        visible = shouldDisplaySignInGate,
        enter = fadeIn(tween(260)),
        exit = fadeOut(tween(240))
    ) {
        GoogleSignInScreen(
            isLoading = isGoogleGateLoading,
            errorMessage = googleGateError,
            onGoogleSignInClick = { viewModel.signInWithGoogleFromGate(context) },
            onSkipClick = { viewModel.dismissGoogleSignInGate() }
        )
    }
}

@Composable
private fun EmptyWelcomeView(
    welcomeText: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = welcomeText,
            color = MidoColors.TextPrimary,
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun GlassAttachTile(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .liquidGlassSurface(RoundedCornerShape(20.dp), tintColor = MidoColors.SurfaceCard, baseAlpha = 0.85f)
            .liquidGlassClickable(RoundedCornerShape(20.dp), onClick = onClick)
            .padding(vertical = 16.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .liquidGlassSurface(CircleShape, tintColor = MidoColors.CapsuleSurface, selected = true),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = MidoColors.TextPrimary, modifier = Modifier.size(21.dp))
        }
        Text(
            text = label,
            color = MidoColors.TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun GlassAttachmentRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassSurface(RoundedCornerShape(18.dp), tintColor = MidoColors.SurfaceCard, baseAlpha = 0.85f)
            .liquidGlassClickable(RoundedCornerShape(18.dp), onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .liquidGlassSurface(CircleShape, tintColor = MidoColors.CapsuleSurface, selected = true),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = MidoColors.TextPrimary, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = MidoColors.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                color = MidoColors.TextSecondary,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun QueuedMessagesDock(
    queued: List<ChatViewModel.QueuedChatMessage>,
    isWindowOpen: Boolean,
    onToggleOpen: () -> Unit,
    onRemoveItem: (Long) -> Unit,
    onClearAll: () -> Unit
) {
    val strings = LocalAppStrings.current
    val accent = MidoColors.PurpleAccent

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 3.dp)
            .animateContentSize()
    ) {
        AnimatedContent(targetState = isWindowOpen, label = "queueWindow") { open ->
            if (!open) {
                Row(
                    modifier = Modifier
                        .liquidGlassSurface(CircleShape, tintColor = MidoColors.SurfaceCard, baseAlpha = 0.88f)
                        .liquidGlassClickable(CircleShape, onClick = onToggleOpen)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                    Text(
                        text = strings.queueOpenPillLabel(queued.size),
                        color = MidoColors.TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = null, tint = MidoColors.TextSecondary, modifier = Modifier.size(16.dp))
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassSurface(
                            shape = RoundedCornerShape(18.dp),
                            tintColor = MidoColors.SurfaceCard,
                            baseAlpha = 0.90f
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
                            Text(
                                text = strings.queueWindowTitle(queued.size),
                                color = MidoColors.TextPrimary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = strings.queueClearAll,
                                color = MidoColors.ErrorRed,
                                fontSize = 11.5.sp,
                                modifier = Modifier
                                    .liquidGlassClickable(CircleShape, onClick = onClearAll)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .liquidGlassClickable(CircleShape, onClick = onToggleOpen),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = strings.queueHideWindowDesc,
                                    tint = MidoColors.TextSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 120.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        queued.forEachIndexed { idx, item ->
                            val preview = item.content.ifBlank { item.attachment?.displayName.orEmpty() }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MidoColors.CapsuleSurface.copy(alpha = 0.7f))
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "${idx + 1}.",
                                    color = accent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = preview,
                                    color = MidoColors.TextPrimary,
                                    fontSize = 12.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .liquidGlassClickable(CircleShape) { onRemoveItem(item.id) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = null,
                                        tint = MidoColors.TextSecondary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
