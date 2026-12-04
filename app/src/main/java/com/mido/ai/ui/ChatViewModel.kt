package com.mido.ai.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mido.ai.MidoAiApp
import com.mido.ai.audio.AudioRecorderHelper
import com.mido.ai.audio.TtsManager
import com.mido.ai.data.local.AiAgentMode
import com.mido.ai.data.local.AppSettings
import com.mido.ai.data.local.CompletionSoundMode
import com.mido.ai.data.local.ConversationEntity
import com.mido.ai.data.local.MessageEntity
import com.mido.ai.data.local.ReasoningEffort
import com.mido.ai.data.remote.AiModelInfo
import com.mido.ai.data.remote.AiProvider
import com.mido.ai.data.remote.CloudSyncState
import com.mido.ai.data.remote.CloudUserProfile
import com.mido.ai.data.remote.StreamEvent
import com.mido.ai.data.remote.WebSearchBundle
import com.mido.ai.data.remote.WebSearchHelper
import com.mido.ai.ui.theme.AppLanguage
import com.mido.ai.ui.theme.AppStrings
import com.mido.ai.ui.theme.stringsFor
import com.mido.ai.update.AppUpdater
import com.mido.ai.update.UpdateState
import com.mido.ai.util.AttachmentHelper
import com.mido.ai.util.CompletionNotifier
import com.mido.ai.util.ImagePinComment
import com.mido.ai.util.PendingAttachment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as MidoAiApp
    private val dao = app.database.chatDao()
    val settingsManager = app.settingsManager
    val cloudSyncManager = app.cloudSyncManager
    private val aiClient = app.aiClient
    val agyInstaller = app.agyInstaller
    val agyHubManager = app.agyHubManager
    val agyGrpcClient = app.agyGrpcClient

    val cloudUser: StateFlow<CloudUserProfile?> = cloudSyncManager.currentUser
    val cloudSyncState: StateFlow<CloudSyncState> = cloudSyncManager.syncState
    val agyInstallState: StateFlow<com.mido.ai.data.agy.AgyInstallState> = agyInstaller.state
    val agyHubStatus: StateFlow<com.mido.ai.data.agy.AgyHubStatus> = agyHubManager.status
    val agyAuthProfile: StateFlow<com.mido.ai.data.agy.AgyAuthProfile> = agyGrpcClient.authProfile
    val agyHubLogs: StateFlow<List<String>> = agyHubManager.recentLogs

    private val _agyActionMessage = MutableStateFlow<String?>(null)
    val agyActionMessage: StateFlow<String?> = _agyActionMessage.asStateFlow()

    private val _isAgyAuthBusy = MutableStateFlow(false)
    val isAgyAuthBusy: StateFlow<Boolean> = _isAgyAuthBusy.asStateFlow()

    val audioRecorder = AudioRecorderHelper(application)
    val ttsManager = TtsManager(application)
    private val appUpdater = AppUpdater(application)

    val settings: StateFlow<AppSettings> = settingsManager.settings

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val conversations: StateFlow<List<ConversationEntity>> = _searchQuery
        .flatMapLatest { q ->
            if (q.isBlank()) dao.observeConversations() else dao.searchConversations(q.trim())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _currentConversationId = MutableStateFlow<Long?>(null)
    val currentConversationId: StateFlow<Long?> = _currentConversationId.asStateFlow()

    val currentMessages: StateFlow<List<MessageEntity>> = _currentConversationId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else dao.observeMessages(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _inputText = MutableStateFlow("")
    val inputText: StateFlow<String> = _inputText.asStateFlow()

    private val _pendingAttachment = MutableStateFlow<PendingAttachment?>(null)
    val pendingAttachment: StateFlow<PendingAttachment?> = _pendingAttachment.asStateFlow()

    private val _isProcessingAttachment = MutableStateFlow(false)
    val isProcessingAttachment: StateFlow<Boolean> = _isProcessingAttachment.asStateFlow()

    private val _isStreaming = MutableStateFlow(false)
    val isStreaming: StateFlow<Boolean> = _isStreaming.asStateFlow()

    private val _isSearchingWeb = MutableStateFlow(false)
    val isSearchingWeb: StateFlow<Boolean> = _isSearchingWeb.asStateFlow()

    private val _isRecordingVoice = MutableStateFlow(false)
    val isRecordingVoice: StateFlow<Boolean> = _isRecordingVoice.asStateFlow()

    private val _isTranscribing = MutableStateFlow(false)
    val isTranscribing: StateFlow<Boolean> = _isTranscribing.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _isRefreshingModels = MutableStateFlow(false)
    val isRefreshingModels: StateFlow<Boolean> = _isRefreshingModels.asStateFlow()

    private val _updateState = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val updateState: StateFlow<UpdateState> = _updateState.asStateFlow()

    private val _postUpdateChangelog = MutableStateFlow<String?>(null)
    val postUpdateChangelog: StateFlow<String?> = _postUpdateChangelog.asStateFlow()

    private val _showGoogleSignInGate = MutableStateFlow(false)
    val showGoogleSignInGate: StateFlow<Boolean> = _showGoogleSignInGate.asStateFlow()

    private val _isGoogleGateLoading = MutableStateFlow(false)
    val isGoogleGateLoading: StateFlow<Boolean> = _isGoogleGateLoading.asStateFlow()

    private val _googleGateError = MutableStateFlow<String?>(null)
    val googleGateError: StateFlow<String?> = _googleGateError.asStateFlow()

    /** Emits `false` for soft streaming micro-ticks and `true` for completion confirm haptic. */
    private val _streamingHapticEvent = MutableSharedFlow<Boolean>(extraBufferCapacity = 8)
    val streamingHapticEvent: SharedFlow<Boolean> = _streamingHapticEvent.asSharedFlow()

    data class QueuedChatMessage(
        val id: Long,
        val content: String,
        val attachment: PendingAttachment? = null
    )

    private val _queuedMessages = MutableStateFlow<List<QueuedChatMessage>>(emptyList())
    val queuedMessages: StateFlow<List<QueuedChatMessage>> = _queuedMessages.asStateFlow()

    private var nextQueueSeqId = 1L
    private var streamJob: Job? = null
    private var ephemeralConversationId: Long? = null

    init {
        runCatching {
            _postUpdateChangelog.value = settingsManager.checkPostUpdateChangelog()
        }
        runCatching {
            if (settings.value.autoCheckUpdates) {
                checkForUpdates(manual = false)
            }
        }
        runCatching {
            cloudSyncManager.scheduleAutoSync()
        }
        viewModelScope.launch {
            runCatching {
                val installed = agyInstaller.refreshInstalledState()
                if (installed is com.mido.ai.data.agy.AgyInstallState.Installed) {
                    agyGrpcClient.refreshAuthStatus()
                }
            }
        }
    }

    private fun currentStrings(): AppStrings = stringsFor(settings.value.language)

    fun dismissPostUpdateChangelog() {
        _postUpdateChangelog.value = null
    }

    fun checkForUpdates(manual: Boolean = false) {
        val current = _updateState.value
        if (current is UpdateState.Checking || current is UpdateState.Downloading) return
        val s = currentStrings()
        val repo = settings.value.updateRepo
        if (repo.isBlank()) {
            if (manual) _updateState.value = UpdateState.Error(s.bannerRepoEmpty)
            return
        }

        viewModelScope.launch {
            if (manual) _updateState.value = UpdateState.Checking
            val res = appUpdater.checkForUpdate(repo)
            res.onSuccess { info ->
                if (info != null) {
                    _updateState.value = UpdateState.Available(info)
                } else {
                    _updateState.value = if (manual) UpdateState.UpToDate else UpdateState.Idle
                }
            }.onFailure { err ->
                _updateState.value = if (manual) {
                    UpdateState.Error(err.localizedMessage ?: s.bannerGithubError)
                } else {
                    UpdateState.Idle
                }
            }
        }
    }

    fun startUpdateDownload() {
        val info = (_updateState.value as? UpdateState.Available)?.info ?: return
        val s = currentStrings()
        viewModelScope.launch {
            _updateState.value = UpdateState.Downloading(info, 0)
            val res = appUpdater.downloadApk(info) { pct ->
                _updateState.value = UpdateState.Downloading(info, pct)
            }
            res.onSuccess { file ->
                if (appUpdater.canInstallPackages()) {
                    _updateState.value = if (info.force) UpdateState.Available(info) else UpdateState.Idle
                    appUpdater.launchApkInstaller(file)
                } else {
                    _updateState.value = UpdateState.NeedInstallPermission(info, file)
                }
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: s.bannerDownloadError
                _updateState.value = UpdateState.Available(info)
            }
        }
    }

    fun openInstallPermissionSettings() {
        appUpdater.openInstallPermissionSettings()
    }

    fun retryPendingInstallIfPermitted() {
        val state = _updateState.value as? UpdateState.NeedInstallPermission ?: return
        if (appUpdater.canInstallPackages() && state.apkFile.exists()) {
            _updateState.value = if (state.info.force) UpdateState.Available(state.info) else UpdateState.Idle
            appUpdater.launchApkInstaller(state.apkFile)
        }
    }

    fun dismissUpdateDialog() {
        val state = _updateState.value
        val isForced = when (state) {
            is UpdateState.Available -> state.info.force
            is UpdateState.Downloading -> true
            is UpdateState.NeedInstallPermission -> state.info.force
            else -> false
        }
        if (!isForced) {
            _updateState.value = UpdateState.Idle
        }
    }

    fun resetUpdateBannerState() {
        if (_updateState.value is UpdateState.UpToDate || _updateState.value is UpdateState.Error) {
            _updateState.value = UpdateState.Idle
        }
    }

    private fun cleanupEphemeralIfNeeded() {
        val tempId = ephemeralConversationId ?: return
        ephemeralConversationId = null
        viewModelScope.launch {
            dao.deleteConversation(tempId)
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateInputText(text: String) {
        _inputText.value = text
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun trySilentGoogleRestoreIfNeeded(activityContext: android.content.Context) {
        viewModelScope.launch {
            runCatching {
                cloudSyncManager.trySilentGoogleSignIn(activityContext)
            }
            val shouldShowGate = cloudSyncManager.isCloudConfigured &&
                cloudSyncManager.currentUser.value == null &&
                !settingsManager.isExplicitSignedOut() &&
                !settingsManager.isSignInGateDismissed()
            _showGoogleSignInGate.value = shouldShowGate
        }
    }

    fun signInWithGoogleFromGate(activityContext: android.content.Context) {
        if (_isGoogleGateLoading.value) return
        viewModelScope.launch {
            _isGoogleGateLoading.value = true
            _googleGateError.value = null
            val res = cloudSyncManager.signInWithGoogle(activityContext)
            _isGoogleGateLoading.value = false
            res.onSuccess { user ->
                settingsManager.setSignInGateDismissed(true)
                _showGoogleSignInGate.value = false
                val displayName = user.displayName.ifBlank { user.email }
                if (displayName.isNotBlank()) {
                    _statusBanner.value = currentStrings().cloudWelcomeToast(displayName)
                }
            }.onFailure { err ->
                _googleGateError.value = err.localizedMessage ?: currentStrings().emailAuthGenericError
            }
        }
    }

    fun dismissGoogleSignInGate() {
        settingsManager.setSignInGateDismissed(true)
        _googleGateError.value = null
        _showGoogleSignInGate.value = false
    }

    fun setLanguage(language: AppLanguage) {
        settingsManager.setLanguage(language)
    }

    fun setAgentMode(mode: AiAgentMode) {
        settingsManager.setAgentMode(mode)
    }

    fun cycleAgentMode() {
        val next = when (settings.value.agentMode) {
            AiAgentMode.SMART -> AiAgentMode.DEEP_SEARCH
            AiAgentMode.DEEP_SEARCH -> AiAgentMode.DEEP_ANALYSIS
            AiAgentMode.DEEP_ANALYSIS -> AiAgentMode.SMART
        }
        settingsManager.setAgentMode(next)
    }

    fun startNewChat() {
        stopGeneration()
        ttsManager.stop()
        cleanupEphemeralIfNeeded()
        _currentConversationId.value = null
        _pendingAttachment.value = null
        _queuedMessages.value = emptyList()
        _statusBanner.value = null
    }

    fun openConversation(conversationId: Long) {
        stopGeneration()
        ttsManager.stop()
        if (conversationId != ephemeralConversationId) {
            cleanupEphemeralIfNeeded()
        }
        _currentConversationId.value = conversationId
        _queuedMessages.value = emptyList()
        _statusBanner.value = null
    }

    fun deleteConversation(conversationId: Long) {
        viewModelScope.launch {
            val targetCreatedAt = dao.getConversationById(conversationId)?.createdAt
            if (_currentConversationId.value == conversationId) {
                startNewChat()
            }
            dao.deleteConversation(conversationId)
            if (targetCreatedAt != null && conversationId != ephemeralConversationId) {
                cloudSyncManager.scheduleConversationDelete(targetCreatedAt)
            }
        }
    }

    fun clearAllHistory() {
        val s = currentStrings()
        viewModelScope.launch {
            startNewChat()
            dao.deleteAllConversations()
            cloudSyncManager.scheduleDeleteAllConversations()
            _statusBanner.value = s.bannerChatsCleared
        }
    }

    fun attachImageUri(uri: Uri) {
        val s = currentStrings()
        viewModelScope.launch(Dispatchers.IO) {
            _isProcessingAttachment.value = true
            val att = AttachmentHelper.saveImageFromUri(getApplication(), uri)
            _isProcessingAttachment.value = false
            if (att != null) {
                _pendingAttachment.value = att
            } else {
                _statusBanner.value = s.bannerAttachImageError
            }
        }
    }

    fun attachAnyUri(uri: Uri) {
        val s = currentStrings()
        viewModelScope.launch(Dispatchers.IO) {
            _isProcessingAttachment.value = true
            val att = AttachmentHelper.processAnyAttachment(getApplication(), uri) { audioFile ->
                aiClient.transcribeAudioWithGroq(audioFile)
            }
            _isProcessingAttachment.value = false
            if (att != null) {
                _pendingAttachment.value = att
            } else {
                _statusBanner.value = s.bannerAttachFileError
            }
        }
    }

    fun clearAttachment() {
        _pendingAttachment.value = null
    }

    fun updateEditedImageAttachment(
        editedPath: String,
        pins: List<ImagePinComment>,
        originalSourcePath: String? = null
    ) {
        val current = _pendingAttachment.value
        val displayName = current?.takeIf { it.type == PendingAttachment.Type.IMAGE }?.displayName ?: "Edited_Image.jpg"
        val orig = originalSourcePath ?: current?.originalImagePath ?: current?.localImagePath ?: editedPath
        _pendingAttachment.value = PendingAttachment(
            type = PendingAttachment.Type.IMAGE,
            displayName = displayName,
            localImagePath = editedPath,
            originalImagePath = orig,
            imagePins = pins
        )
    }

    fun startVoiceRecording() {
        val s = currentStrings()
        ttsManager.stop()
        val file = audioRecorder.startRecording()
        if (file != null) {
            _isRecordingVoice.value = true
            _statusBanner.value = s.bannerRecordingStarted
        } else {
            _statusBanner.value = s.bannerMicStartError
        }
    }

    fun stopVoiceRecordingAndTranscribe() {
        if (!_isRecordingVoice.value) return
        val s = currentStrings()
        _isRecordingVoice.value = false
        val file = audioRecorder.stopRecording()
        if (file == null) {
            _statusBanner.value = s.bannerRecordingShort
            return
        }

        _isTranscribing.value = true
        _statusBanner.value = s.bannerTranscribing
        viewModelScope.launch {
            val res = aiClient.transcribeAudioWithGroq(file)
            file.delete()
            _isTranscribing.value = false
            res.onSuccess { text ->
                _statusBanner.value = null
                val merged = if (_inputText.value.isBlank()) text else "${_inputText.value.trim()} $text"
                if (settings.value.autoSendVoice) {
                    _inputText.value = merged
                    sendMessage()
                } else {
                    _inputText.value = merged
                }
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: s.bannerTranscribeFailed
            }
        }
    }

    fun cancelVoiceRecording() {
        _isRecordingVoice.value = false
        audioRecorder.stopAndDiscard()
        _statusBanner.value = null
    }

    fun removeQueuedMessage(queueId: Long) {
        _queuedMessages.value = _queuedMessages.value.filterNot { it.id == queueId }
    }

    fun clearQueuedMessages() {
        _queuedMessages.value = emptyList()
    }

    fun sendMessage(overridePrompt: String? = null) {
        val s = currentStrings()
        val typedText = (overridePrompt ?: _inputText.value).trim()
        val attachment = _pendingAttachment.value
        val pinNotes = attachment?.imagePins
            ?.filter { it.comment.isNotBlank() }
            ?.takeIf { it.isNotEmpty() }
            ?.joinToString("\n") { pin ->
                if (settings.value.language == AppLanguage.ARABIC) {
                    "النقطة رقم (${pin.number}): ${pin.comment.trim()}"
                } else {
                    "Pin #${pin.number}: ${pin.comment.trim()}"
                }
            }
        val textToSend = when {
            typedText.isNotBlank() && pinNotes != null -> "$typedText\n\n$pinNotes"
            pinNotes != null -> pinNotes
            else -> typedText
        }
        if (textToSend.isBlank() && attachment == null) return

        if (overridePrompt == null) {
            _inputText.value = ""
            _pendingAttachment.value = null
        }
        _statusBanner.value = null
        ttsManager.stop()

        if (_isStreaming.value) {
            _queuedMessages.value = _queuedMessages.value + QueuedChatMessage(
                id = nextQueueSeqId++,
                content = textToSend,
                attachment = attachment
            )
            return
        }

        val currentSettings = settings.value

        viewModelScope.launch {
            val now = System.currentTimeMillis()
            var convId = _currentConversationId.value
            if (convId == null) {
                val titleSeed = textToSend.ifBlank { attachment?.displayName ?: s.newChatPill }
                val cleanTitle = titleSeed.replace('\n', ' ').take(42)
                convId = dao.insertConversation(
                    ConversationEntity(
                        title = cleanTitle,
                        createdAt = now,
                        updatedAt = now,
                        lastProvider = currentSettings.selectedProvider.id,
                        lastModel = currentSettings.selectedModelId
                    )
                )
                _currentConversationId.value = convId
                if (!currentSettings.saveChatHistory) {
                    ephemeralConversationId = convId
                }
            }

            dao.insertMessage(
                MessageEntity(
                    conversationId = convId,
                    role = "user",
                    content = textToSend,
                    imagePath = attachment?.localImagePath,
                    attachmentName = attachment?.takeIf { !it.extractedText.isNullOrBlank() }?.displayName,
                    attachmentText = attachment?.extractedText,
                    timestamp = now
                )
            )

            launchAssistantStream(convId)
        }
    }

    fun regenerateLastResponse() {
        if (_isStreaming.value) return
        val convId = _currentConversationId.value ?: return
        viewModelScope.launch {
            val msgs = dao.getMessagesSync(convId)
            val lastMsg = msgs.lastOrNull() ?: return@launch
            if (lastMsg.role == "assistant") {
                dao.deleteMessage(lastMsg.id)
            }
            launchAssistantStream(convId)
        }
    }

    private fun launchAssistantStream(conversationId: Long) {
        streamJob?.cancel()
        _isStreaming.value = true
        _isSearchingWeb.value = false

        streamJob = viewModelScope.launch {
            val history = dao.getMessagesSync(conversationId)
            val currentSettings = settings.value
            val s = stringsFor(currentSettings.language)

            val initialModelInfo = getModelsFor(currentSettings.selectedProvider)
                .firstOrNull { it.id == currentSettings.selectedModelId }
                ?: com.mido.ai.data.remote.DefaultModelCatalog.findModel(
                    currentSettings.selectedProvider,
                    currentSettings.selectedModelId
                )
            var activeModelLabel = initialModelInfo.localizedLabel(currentSettings.language, s)

            val assistantMsgId = dao.insertMessage(
                MessageEntity(
                    conversationId = conversationId,
                    role = "assistant",
                    content = "",
                    thinking = "",
                    modelUsed = activeModelLabel,
                    timestamp = System.currentTimeMillis()
                )
            )

            val contentBuilder = StringBuilder()
            val thinkingBuilder = StringBuilder()
            var lastDbSyncTime = 0L
            var lastStreamHapticTime = 0L

            fun emitStreamTickIfDue() {
                if (!settings.value.hapticGlassEnabled) return
                val now = System.currentTimeMillis()
                if (now - lastStreamHapticTime >= 115L) {
                    lastStreamHapticTime = now
                    _streamingHapticEvent.tryEmit(false)
                }
            }

            suspend fun flushToDb(force: Boolean = false, isError: Boolean = false) {
                val now = System.currentTimeMillis()
                if (!force && now - lastDbSyncTime < 65L) return
                lastDbSyncTime = now
                dao.updateMessage(
                    MessageEntity(
                        id = assistantMsgId,
                        conversationId = conversationId,
                        role = "assistant",
                        content = contentBuilder.toString(),
                        thinking = thinkingBuilder.toString(),
                        modelUsed = activeModelLabel,
                        timestamp = now,
                        isError = isError
                    )
                )
            }

            try {
                val latestUserPrompt = history.lastOrNull { it.role == "user" }?.content.orEmpty()
                val geminiKeys = settingsManager.getEffectiveKeys(AiProvider.GEMINI)
                var webBundle: WebSearchBundle? = null

                val shouldPreSearch = latestUserPrompt.isNotBlank() && (
                    currentSettings.agentMode == AiAgentMode.DEEP_SEARCH ||
                        (currentSettings.autoDeepSearch && WebSearchHelper.shouldAutoSearch(latestUserPrompt))
                    )

                if (shouldPreSearch) {
                    _isSearchingWeb.value = true
                    _statusBanner.value = s.deepSearchSearching
                    webBundle = WebSearchHelper.deepSearch(latestUserPrompt, geminiKeys)
                    _isSearchingWeb.value = false
                    if (webBundle.citations.isNotEmpty()) {
                        _statusBanner.value = s.deepSearchAutoBanner(webBundle.citations.size)
                    } else {
                        _statusBanner.value = null
                    }
                }

                var pendingSelfSearchQuery: String? = null
                val prefixCheckBuffer = StringBuilder()
                var prefixReleased = webBundle != null || !currentSettings.autoDeepSearch
                var finishedCleanly = false

                suspend fun runStreamPass(activeBundle: WebSearchBundle?): String? {
                    contentBuilder.clear()
                    thinkingBuilder.clear()
                    prefixCheckBuffer.clear()
                    prefixReleased = activeBundle != null || !currentSettings.autoDeepSearch
                    var foundSearchTrigger: String? = null

                    val eventStream = if (currentSettings.selectedProvider == AiProvider.ANTIGRAVITY) {
                        agyGrpcClient.streamChat(history, currentSettings, activeBundle)
                    } else {
                        aiClient.streamChatWithFallback(history, currentSettings, activeBundle)
                    }
                    eventStream.collect { event ->
                        when (event) {
                            is StreamEvent.ProviderSelected -> {
                                val modelInfo = getModelsFor(event.provider).firstOrNull { it.id == event.modelId }
                                    ?: com.mido.ai.data.remote.DefaultModelCatalog.findModel(event.provider, event.modelId)
                                activeModelLabel = modelInfo.localizedLabel(currentSettings.language, s)
                                if (event.fallbackNotice != null) {
                                    _statusBanner.value = event.fallbackNotice
                                }
                                flushToDb(force = true)
                            }

                            is StreamEvent.ThinkingDelta -> {
                                thinkingBuilder.append(event.text)
                                emitStreamTickIfDue()
                                flushToDb(force = false)
                            }

                            is StreamEvent.ContentDelta -> {
                                if (!prefixReleased) {
                                    prefixCheckBuffer.append(event.text)
                                    val candidate = prefixCheckBuffer.toString().trimStart()
                                    val searchMatch = SEARCH_TAG_REGEX.find(candidate)
                                    if (searchMatch != null) {
                                        foundSearchTrigger = searchMatch.groupValues[1].trim()
                                        aiClient.cancelActiveRequest()
                                        return@collect
                                    }
                                    val stillCouldBeSearchTag =
                                        candidate.isEmpty() ||
                                            "[SEARCH:".startsWith(candidate, ignoreCase = true) ||
                                            (candidate.startsWith("[SEARCH:", ignoreCase = true) && !candidate.contains(']') && candidate.length < 160)

                                    if (!stillCouldBeSearchTag) {
                                        prefixReleased = true
                                        contentBuilder.append(prefixCheckBuffer)
                                        prefixCheckBuffer.clear()
                                        emitStreamTickIfDue()
                                        flushToDb(force = false)
                                    }
                                } else {
                                    contentBuilder.append(event.text)
                                    emitStreamTickIfDue()
                                    flushToDb(force = false)
                                }
                            }

                            is StreamEvent.Finished -> {
                                if (!prefixReleased && prefixCheckBuffer.isNotEmpty()) {
                                    val buffered = prefixCheckBuffer.toString().trim()
                                    val lateMatch = SEARCH_TAG_REGEX.find(buffered)
                                    if (lateMatch != null && activeBundle == null) {
                                        foundSearchTrigger = lateMatch.groupValues[1].trim()
                                        return@collect
                                    } else {
                                        contentBuilder.append(prefixCheckBuffer)
                                        prefixCheckBuffer.clear()
                                    }
                                }

                                val modelInfo = getModelsFor(event.provider).firstOrNull { it.id == event.modelId }
                                    ?: com.mido.ai.data.remote.DefaultModelCatalog.findModel(event.provider, event.modelId)
                                activeModelLabel = modelInfo.localizedLabel(currentSettings.language, s)

                                // Extract and persist [MEMORY: ...] silently
                                val rawText = contentBuilder.toString()
                                val memMatches = MEMORY_TAG_REGEX.findAll(rawText).toList()
                                if (memMatches.isNotEmpty()) {
                                    val cleaned = MEMORY_TAG_REGEX.replace(rawText, "").trimEnd()
                                    contentBuilder.clear()
                                    contentBuilder.append(cleaned)
                                    var lastSaved: String? = null
                                    for (m in memMatches) {
                                        val fact = m.groupValues[1].trim()
                                        if (settingsManager.appendAutoMemoryFact(fact)) {
                                            lastSaved = fact
                                        }
                                    }
                                    if (!lastSaved.isNullOrBlank()) {
                                        _statusBanner.value = s.memorySavedBanner(lastSaved)
                                    }
                                }

                                // Append verified web citations section if web search ran and links aren't already listed
                                if (activeBundle != null && activeBundle.citations.isNotEmpty()) {
                                    val bodyNow = contentBuilder.toString()
                                    val hasLinksAlready = activeBundle.citations.any { bodyNow.contains(it.url) }
                                    if (!hasLinksAlready && bodyNow.isNotBlank()) {
                                        contentBuilder.append("\n\n---\n### ${s.verifiedSourcesTitle}\n")
                                        activeBundle.citations.take(5).forEach { cite ->
                                            val safeTitle = cite.title.replace("[", "(").replace("]", ")")
                                            contentBuilder.append("- [$safeTitle](${cite.url})\n")
                                        }
                                    }
                                }

                                settingsManager.recordAiRequestCompleted()
                                flushToDb(force = true)
                                dao.touchConversation(
                                    id = conversationId,
                                    updatedAt = System.currentTimeMillis(),
                                    provider = event.provider.id,
                                    model = event.modelId
                                )
                                if (currentSettings.saveChatHistory && conversationId != ephemeralConversationId) {
                                    cloudSyncManager.scheduleConversationPush(conversationId)
                                }
                                if (currentSettings.autoSpeakReplies && contentBuilder.isNotEmpty()) {
                                    ttsManager.speakOrToggle(assistantMsgId, contentBuilder.toString())
                                }
                                val finalReply = contentBuilder.toString()
                                finishedCleanly = true
                                if (finalReply.isNotBlank()) {
                                    _streamingHapticEvent.tryEmit(true)
                                    val queueHasMore = _queuedMessages.value.isNotEmpty()
                                    if (!queueHasMore && currentSettings.completionSoundMode != CompletionSoundMode.OFF) {
                                        CompletionNotifier.playCompletionSound(
                                            context = app,
                                            settings = currentSettings,
                                            settingsManager = settingsManager
                                        )
                                    }
                                    if (currentSettings.completionNotifyEnabled) {
                                        viewModelScope.launch {
                                            val shortSummary = aiClient.generateUltraShortSummary(
                                                userPrompt = latestUserPrompt,
                                                reply = finalReply,
                                                settings = currentSettings
                                            )
                                            CompletionNotifier.showCompletionNotification(
                                                context = app,
                                                title = s.completionNotifyReadyTitle,
                                                shortSummary = shortSummary
                                            )
                                        }
                                    }
                                }
                            }

                            is StreamEvent.Failed -> {
                                if (!prefixReleased && prefixCheckBuffer.isNotEmpty()) {
                                    contentBuilder.append(prefixCheckBuffer)
                                    prefixCheckBuffer.clear()
                                }
                                if (contentBuilder.isEmpty()) {
                                    contentBuilder.append(event.errorMessage)
                                    flushToDb(force = true, isError = true)
                                } else {
                                    flushToDb(force = true)
                                }
                            }
                        }
                    }
                    return foundSearchTrigger
                }

                pendingSelfSearchQuery = runStreamPass(webBundle)

                if (!pendingSelfSearchQuery.isNullOrBlank()) {
                    _isSearchingWeb.value = true
                    _statusBanner.value = s.deepSearchSearching
                    val fallbackBundle = WebSearchHelper.deepSearch(pendingSelfSearchQuery!!, geminiKeys)
                    _isSearchingWeb.value = false
                    if (fallbackBundle.citations.isNotEmpty()) {
                        _statusBanner.value = s.deepSearchAutoBanner(fallbackBundle.citations.size)
                    } else {
                        _statusBanner.value = null
                    }
                    runStreamPass(fallbackBundle)
                }

                if (finishedCleanly && _queuedMessages.value.isNotEmpty()) {
                    val nextQueued = _queuedMessages.value.first()
                    _queuedMessages.value = _queuedMessages.value.drop(1)
                    _isSearchingWeb.value = false
                    _isStreaming.value = false
                    streamJob = null

                    dao.insertMessage(
                        MessageEntity(
                            conversationId = conversationId,
                            role = "user",
                            content = nextQueued.content,
                            imagePath = nextQueued.attachment?.localImagePath,
                            attachmentName = nextQueued.attachment?.takeIf { !it.extractedText.isNullOrBlank() }?.displayName,
                            attachmentText = nextQueued.attachment?.extractedText,
                            timestamp = System.currentTimeMillis()
                        )
                    )
                    launchAssistantStream(conversationId)
                }
            } finally {
                if (streamJob === kotlin.coroutines.coroutineContext[Job]) {
                    _isSearchingWeb.value = false
                    _isStreaming.value = false
                    streamJob = null
                }
            }
        }
    }

    fun stopGeneration() {
        aiClient.cancelActiveRequest()
        agyGrpcClient.cancelActiveRequest()
        streamJob?.cancel()
        streamJob = null
        _isSearchingWeb.value = false
        _isStreaming.value = false
    }

    fun selectModel(provider: AiProvider, modelId: String) {
        settingsManager.selectModel(provider, modelId)
    }

    fun setReasoningEffort(effort: ReasoningEffort) {
        settingsManager.setReasoningEffort(effort)
    }

    fun getModelsFor(provider: AiProvider): List<AiModelInfo> =
        settingsManager.getModelsFor(provider)

    fun refreshLiveModels(provider: AiProvider) {
        val s = currentStrings()
        viewModelScope.launch {
            _isRefreshingModels.value = true
            val res = if (provider == AiProvider.ANTIGRAVITY) {
                agyGrpcClient.fetchAvailableModels(forceRefresh = true).onSuccess { list ->
                    if (list.isNotEmpty()) {
                        settingsManager.saveLiveModels(AiProvider.ANTIGRAVITY, list)
                    }
                }
            } else {
                aiClient.fetchLiveModels(provider)
            }
            _isRefreshingModels.value = false
            res.onSuccess { list ->
                _statusBanner.value = s.bannerModelsRefreshed(list.size, provider.localizedName(s))
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: s.bannerModelsRefreshFailed
            }
        }
    }

    fun installOrUpdateAntigravity() {
        viewModelScope.launch {
            _agyActionMessage.value = null
            val res = agyInstaller.installOrUpdate()
            res.onSuccess {
                _agyActionMessage.value = currentStrings().agyInstallSuccess
                startAgyHubAndSyncModels()
            }.onFailure { err ->
                _agyActionMessage.value = err.localizedMessage ?: currentStrings().agyInstallFailed
            }
        }
    }

    fun startAgyHubAndSyncModels() {
        viewModelScope.launch {
            _agyActionMessage.value = null
            val res = agyHubManager.ensureOnline()
            res.onSuccess {
                agyGrpcClient.refreshAuthStatus().onSuccess { auth ->
                    if (auth.isLoggedIn) {
                        agyGrpcClient.fetchAvailableModels(forceRefresh = true).onSuccess { models ->
                            if (models.isNotEmpty()) {
                                settingsManager.saveLiveModels(AiProvider.ANTIGRAVITY, models)
                            }
                        }
                    }
                }
            }.onFailure { err ->
                _agyActionMessage.value = err.localizedMessage ?: currentStrings().agyHubStartFailed
            }
        }
    }

    fun stopAgyHub() {
        viewModelScope.launch {
            agyHubManager.stop()
        }
    }

    fun loginAntigravityWithGoogle(context: android.content.Context) {
        if (_isAgyAuthBusy.value) return
        viewModelScope.launch {
            _isAgyAuthBusy.value = true
            _agyActionMessage.value = null
            if (!agyInstaller.isInstalled()) {
                val inst = agyInstaller.installOrUpdate()
                if (inst.isFailure) {
                    _isAgyAuthBusy.value = false
                    _agyActionMessage.value = inst.exceptionOrNull()?.localizedMessage ?: currentStrings().agyInstallFailed
                    return@launch
                }
            }
            val res = agyGrpcClient.loginWithGoogle(context)
            _isAgyAuthBusy.value = false
            res.onSuccess { auth ->
                _agyActionMessage.value = currentStrings().agyLoginSuccess(auth.email.ifBlank { auth.fullName })
                agyGrpcClient.fetchAvailableModels(forceRefresh = true).onSuccess { models ->
                    if (models.isNotEmpty()) {
                        settingsManager.saveLiveModels(AiProvider.ANTIGRAVITY, models)
                        val firstId = models.firstOrNull { !it.id.equals("MODEL_UNSPECIFIED", true) }?.id ?: models.first().id
                        settingsManager.selectModel(AiProvider.ANTIGRAVITY, firstId)
                    }
                }
            }.onFailure { err ->
                _agyActionMessage.value = err.localizedMessage ?: currentStrings().agyLoginFailed
            }
        }
    }

    fun logoutAntigravity() {
        viewModelScope.launch {
            _isAgyAuthBusy.value = true
            agyGrpcClient.logout()
            _isAgyAuthBusy.value = false
            _agyActionMessage.value = currentStrings().cloudSignedOutToast
        }
    }

    suspend fun testProvider(provider: AiProvider): Result<String> {
        return aiClient.testProviderConnection(provider)
    }

    suspend fun exportCurrentChatIntent(): Intent? = withContext(Dispatchers.IO) {
        val s = currentStrings()
        val convId = _currentConversationId.value ?: return@withContext null
        val conv = dao.getConversationById(convId) ?: return@withContext null
        val msgs = dao.getMessagesSync(convId)
        if (msgs.isEmpty()) return@withContext null

        val md = buildString {
            append("# ${conv.title}\n")
            append("_${s.appDisplayName}_\n\n---\n\n")
            for (m in msgs) {
                val sender = if (m.role == "user") "**You**" else "**${s.appDisplayName}**"
                append("### $sender\n\n")
                if (m.thinking.isNotBlank()) {
                    append("> ${s.modelThinkingHeader}:\n> ${m.thinking.replace("\n", "\n> ")}\n\n")
                }
                append(m.content)
                append("\n\n---\n\n")
            }
        }

        val exportDir = File(getApplication<Application>().filesDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "MidoAi_Chat_${convId}.md")
        file.writeText(md, Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(
            getApplication(),
            "${getApplication<Application>().packageName}.fileprovider",
            file
        )
        Intent(Intent.ACTION_SEND).apply {
            type = "text/markdown"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopGeneration()
        audioRecorder.stopAndDiscard()
        ttsManager.release()
    }

    companion object {
        private val SEARCH_TAG_REGEX = Regex("""^\s*\[SEARCH:\s*(.+?)\]\s*$""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        private val MEMORY_TAG_REGEX = Regex("""\s*\[MEMORY:\s*(.+?)\]\s*""", RegexOption.IGNORE_CASE)
    }
}
