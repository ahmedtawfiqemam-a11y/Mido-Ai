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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.mido.ai.data.remote.DefaultModelCatalog
import com.mido.ai.ui.ChatViewModel
import com.mido.ai.ui.components.DrawerContent
import com.mido.ai.ui.components.FloatingInputBar
import com.mido.ai.ui.components.MessageBubble
import com.mido.ai.ui.components.ModelPickerSheet
import com.mido.ai.ui.components.TopCapsuleBar
import com.mido.ai.ui.components.UpdateDialog
import com.mido.ai.ui.components.WhatsNewDialog
import com.mido.ai.ui.theme.MidoColors
import com.mido.ai.update.UpdateState
import com.mido.ai.util.AttachmentHelper
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatRootScreen(viewModel: ChatViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val settings by viewModel.settings.collectAsState()
    val conversations by viewModel.conversations.collectAsState()
    val currentConvId by viewModel.currentConversationId.collectAsState()
    val messages by viewModel.currentMessages.collectAsState()
    val inputText by viewModel.inputText.collectAsState()
    val pendingAttachment by viewModel.pendingAttachment.collectAsState()
    val isProcessingAttachment by viewModel.isProcessingAttachment.collectAsState()
    val isStreaming by viewModel.isStreaming.collectAsState()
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
            Toast.makeText(context, "تحتاج لمنح إذن الميكروفون للتسجيل الصوتي", Toast.LENGTH_SHORT).show()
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

    val bgColor = if (settings.oledPureBlack) MidoColors.OledBlack else MidoColors.SoftBlack
    val activeModelInfo = remember(settings.selectedProvider, settings.selectedModelId, settings.liveModels) {
        val list = viewModel.getModelsFor(settings.selectedProvider)
        list.firstOrNull { it.id == settings.selectedModelId }
            ?: DefaultModelCatalog.findModel(settings.selectedProvider, settings.selectedModelId)
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            DrawerContent(
                conversations = conversations,
                currentConversationId = currentConvId,
                searchQuery = searchQuery,
                activeProvidersCount = viewModel.settingsManager.getTotalActiveProvidersCount(),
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
                    modelLabel = activeModelInfo.label,
                    reasoningLabel = settings.reasoningEffort.labelAr,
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
                                context.startActivity(Intent.createChooser(intent, "تصدير المحادثة"))
                            } else {
                                Toast.makeText(context, "لا توجد رسائل للتصدير", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    onClearChat = { viewModel.startNewChat() },
                    onOpenAbout = { showAboutDialog = true }
                )

                // Messages Area or Empty Welcome View
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    if (messages.isEmpty()) {
                        EmptyWelcomeView(
                            onSuggestionClick = { prompt -> viewModel.sendMessage(prompt) },
                            modifier = Modifier.align(Alignment.Center)
                        )
                    } else {
                        val lastAssistantId = messages.lastOrNull { it.role == "assistant" }?.id
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(top = 6.dp, bottom = 14.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            itemsIndexed(messages, key = { _, item -> item.id }) { idx, msg ->
                                MessageBubble(
                                    message = msg,
                                    isLastAssistant = msg.id == lastAssistantId,
                                    isStreamingThis = isStreaming && idx == messages.lastIndex && msg.role == "assistant",
                                    isSpeakingThis = speakingMsgId == msg.id,
                                    onToggleSpeak = { viewModel.ttsManager.speakOrToggle(msg.id, msg.content) },
                                    onRegenerate = { viewModel.regenerateLastResponse() }
                                )
                            }
                        }
                    }
                }

                // Subtle Status / Fallback Banner
                if (!statusBanner.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MidoColors.SurfaceCard,
                        border = BorderStroke(1.dp, MidoColors.BorderSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = statusBanner.orEmpty(),
                                color = MidoColors.TextSecondary,
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "إغلاق",
                                tint = MidoColors.TextSecondary,
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable { viewModel.clearStatusBanner() }
                            )
                        }
                    }
                }

                // Floating Input Bar matching reference screenshots 1 & 2
                FloatingInputBar(
                    text = inputText,
                    pendingAttachment = pendingAttachment,
                    isProcessingAttachment = isProcessingAttachment,
                    isStreaming = isStreaming,
                    isRecordingVoice = isRecordingVoice,
                    isTranscribing = isTranscribing,
                    onTextChange = viewModel::updateInputText,
                    onPasteImageUri = viewModel::attachImageUri,
                    onAttachClick = { showAttachSheet = true },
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
                    onSendOrStopClick = {
                        if (isStreaming) viewModel.stopGeneration() else viewModel.sendMessage()
                    }
                )
            }
        }
    }

    // Model & Provider Picker BottomSheet
    if (showModelPicker) {
        ModelPickerSheet(
            settings = settings,
            isRefreshingModels = isRefreshingModels,
            hasKeyForProvider = { viewModel.settingsManager.getEffectiveKeys(it).isNotEmpty() },
            getModelsForProvider = { viewModel.getModelsFor(it) },
            onSelectModel = viewModel::selectModel,
            onSelectReasoning = viewModel::setReasoningEffort,
            onToggleAutoFallback = { viewModel.settingsManager.setAutoFallback(it) },
            onRefreshModels = viewModel::refreshLiveModels,
            onDismiss = { showModelPicker = false }
        )
    }

    // Attachment Picker BottomSheet (+ Button)
    if (showAttachSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAttachSheet = false },
            containerColor = MidoColors.SoftBlack,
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
                    text = "إرفاق في المحادثة",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MidoColors.TextPrimary,
                    modifier = Modifier.padding(bottom = 4.dp)
                )

                AttachmentOptionCard(
                    icon = Icons.Outlined.ContentPaste,
                    title = "لصق صورة من الحافظة",
                    subtitle = "استيراد فوري للصورة المنسوخة بدون Upload",
                    onClick = {
                        showAttachSheet = false
                        val clipUri = AttachmentHelper.readImageUriFromClipboard(context)
                        if (clipUri != null) {
                            viewModel.attachImageUri(clipUri)
                        } else {
                            Toast.makeText(
                                context,
                                "لا توجد صورة منسوخة في الحافظة (أو الصقها من الكيبورد في خانة الكتابة)",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                )

                AttachmentOptionCard(
                    icon = Icons.Outlined.Image,
                    title = "صورة من المعرض",
                    subtitle = "تحليل الصور وقراءة النصوص تلقائيا",
                    onClick = {
                        showAttachSheet = false
                        imagePickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )

                AttachmentOptionCard(
                    icon = Icons.Outlined.Videocam,
                    title = "فيديو للتحليل (صوت وصورة)",
                    subtitle = "استخراج اللقطات وتفريغ الصوت من الفيديو تلقائيا",
                    onClick = {
                        showAttachSheet = false
                        videoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    }
                )

                AttachmentOptionCard(
                    icon = Icons.Outlined.CameraAlt,
                    title = "التقاط صورة بالكاميرا",
                    subtitle = "تصوير مستند أو شاشة وتحليلها فورا",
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

                AttachmentOptionCard(
                    icon = Icons.Outlined.AttachFile,
                    title = "إرفاق أي ملف (PDF, Word, Excel, صوت, كود)",
                    subtitle = "يدعم PDF وDOCX وXLSX وPPTX وMP3/WAV وملفات البرمجة والـ ZIP",
                    onClick = {
                        showAttachSheet = false
                        filePickerLauncher.launch(arrayOf("*/*"))
                    }
                )
            }
        }
    }

    // Smart Prompt Library BottomSheet
    if (showPromptLibrarySheet) {
        ModalBottomSheet(
            onDismissRequest = { showPromptLibrarySheet = false },
            containerColor = MidoColors.SoftBlack,
            contentColor = MidoColors.TextPrimary
        ) {
            val libraryPrompts = listOf(
                "مراجعة وتحسين الكود" to "راجع الكود التالي، واكتشف أي أخطاء منطقية أو ثغرات، واكتب نسخة محسّنة:\n",
                "تلخيص سريع ومرتب" to "لخّص النص التالي في نقاط قصيرة وواضحة جداً باللغة العربية:\n",
                "ترجمة احترافية" to "ترجم النص التالي ترجمة احترافية طبيعية واحتفظ بالمعنى الدقيق:\n",
                "حل مشكلة برمجية خطوة بخطوة" to "ساعدني في حل المشكلة البرمجية دي خطوة بخطوة مع مثال عملي:\n"
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "مكتبة الأوامر السريعة",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MidoColors.TextPrimary,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                libraryPrompts.forEach { (title, promptBody) ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MidoColors.SurfaceCard,
                        border = BorderStroke(1.dp, MidoColors.BorderSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                viewModel.updateInputText(promptBody)
                                showPromptLibrarySheet = false
                            }
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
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
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }

    // About Mido-Ai & Developer Dialog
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
        if (updateState is UpdateState.Idle) {
            WhatsNewDialog(
                versionName = com.mido.ai.BuildConfig.VERSION_NAME,
                changelog = changelog,
                isAfterUpdate = true,
                onDismiss = viewModel::dismissPostUpdateChangelog
            )
        }
    }
}

@Composable
private fun EmptyWelcomeView(
    onSuggestionClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val suggestions = listOf(
        "اشرح لي فكرة معقدة ببساطة",
        "اكتب لي سكريبت Python احترافي",
        "لخص لي مقال أو نص بسرعة",
        "ترجم وحسن صياغة رسالة بالإنجليزية"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(CircleShape)
                .background(MidoColors.PurpleAccent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = MidoColors.PurpleAccent,
                modifier = Modifier.size(30.dp)
            )
        }

        Text(
            text = "Mido-Ai",
            color = MidoColors.TextPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "تطوير: Eng/AhmedMido",
            color = MidoColors.TextSecondary,
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            suggestions.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { suggestion ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MidoColors.SurfaceCard,
                            border = BorderStroke(1.dp, MidoColors.BorderSubtle),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onSuggestionClick(suggestion) }
                        ) {
                            Text(
                                text = suggestion,
                                color = MidoColors.TextSecondary,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AttachmentOptionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MidoColors.SurfaceCard,
        border = BorderStroke(1.dp, MidoColors.BorderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MidoColors.PurpleAccent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = MidoColors.PurpleAccent, modifier = Modifier.size(21.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    color = MidoColors.TextPrimary,
                    fontSize = 14.5.sp,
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
}
