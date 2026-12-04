package com.mido.ai.data.agy

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import com.mido.ai.data.local.AppSettings
import com.mido.ai.data.local.MessageEntity
import com.mido.ai.data.remote.AiModelInfo
import com.mido.ai.data.remote.AiProvider
import com.mido.ai.data.remote.StreamEvent
import com.mido.ai.data.remote.WebSearchBundle
import com.mido.ai.util.AttachmentHelper
import com.squareup.wire.GrpcClient
import com.squareup.wire.GrpcException
import com.squareup.wire.GrpcStatus
import exa.language_server_pb.AuthLogoutRequest
import exa.language_server_pb.AutoCommandConfig
import exa.language_server_pb.BuiltinAgentConfig
import exa.language_server_pb.CancelCascadeInvocationRequest
import exa.language_server_pb.CascadeCommandsAutoExecution
import exa.language_server_pb.CascadeConfig
import exa.language_server_pb.CascadeExecutorConfig
import exa.language_server_pb.CascadePlannerConfig
import exa.language_server_pb.CascadeRunStatus
import exa.language_server_pb.CascadeToolConfig
import exa.language_server_pb.ClientTrajectoryVerbosity
import exa.language_server_pb.ConversationHistoryConfig
import exa.language_server_pb.CortexStepStatus
import exa.language_server_pb.CortexStepType
import exa.language_server_pb.CortexTrajectorySource
import exa.language_server_pb.CustomAgentSpec
import exa.language_server_pb.DefaultAgentConfig
import exa.language_server_pb.GetAuthStatusRequest
import exa.language_server_pb.GetAvailableModelsRequest
import exa.language_server_pb.GetUserStatusRequest
import exa.language_server_pb.GrpcLanguageServerServiceClient
import exa.language_server_pb.LanguageServerServiceClient
import exa.language_server_pb.LoginRequest
import exa.language_server_pb.Media
import exa.language_server_pb.MessageDeliveryStrategy
import exa.language_server_pb.Metadata
import exa.language_server_pb.Model
import exa.language_server_pb.ModelOrAlias
import exa.language_server_pb.NotifyUserConfig
import exa.language_server_pb.RunCommandToolConfig
import exa.language_server_pb.SendUserCascadeMessageRequest
import exa.language_server_pb.StartCascadeRequest
import exa.language_server_pb.Step
import exa.language_server_pb.StreamAgentStateUpdatesRequest
import exa.language_server_pb.TextOrScopeItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okio.ByteString.Companion.toByteString
import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit

data class AgyAuthProfile(
    val isLoggedIn: Boolean = false,
    val email: String = "",
    val fullName: String = "",
    val planName: String = "",
    val isPro: Boolean = false
)

/**
 * Typed Wire gRPC client talking to the local `agy --hub` instance over HTTP/2 (`127.0.0.1`).
 */
class AgyGrpcClient(
    private val hubManager: AgyHubManager
) {
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _authProfile = MutableStateFlow(AgyAuthProfile())
    val authProfile: StateFlow<AgyAuthProfile> = _authProfile.asStateFlow()

    @Volatile
    private var activeCascadeId: String? = null

    private val okHttpClient: OkHttpClient by lazy {
        val dispatcher = Dispatcher().apply {
            maxRequests = 64
            maxRequestsPerHost = 64
        }
        OkHttpClient.Builder()
            .dispatcher(dispatcher)
            .connectionPool(ConnectionPool(8, 5, TimeUnit.MINUTES))
            .protocols(listOf(Protocol.H2_PRIOR_KNOWLEDGE))
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.MILLISECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .addInterceptor { chain ->
                val token = hubManager.currentToken()
                val req = chain.request().newBuilder()
                    .header("User-Agent", "MidoAi-Android")
                    .header("X-Grpc-Web", "1")
                    .header("x-codeium-csrf-token", token.ifBlank { "true" })
                    .build()
                val resp = chain.proceed(req)
                if (resp.code == 401 || resp.code == 403 || resp.header("grpc-status") == "16") {
                    hubManager.invalidateToken(token)
                }
                resp
            }
            .build()
    }

    private val serviceClient: LanguageServerServiceClient by lazy {
        val grpc = GrpcClient.Builder()
            .client(okHttpClient)
            .baseUrl(hubManager.hubBaseUrl)
            .build()
        GrpcLanguageServerServiceClient(grpc)
    }

    fun cancelActiveRequest() {
        val cid = activeCascadeId ?: return
        activeCascadeId = null
        ioScope.launch {
            runCatching {
                serviceClient.CancelCascadeInvocation().execute(
                    CancelCascadeInvocationRequest(cascade_id = cid, kill_background_tasks = true)
                )
            }
        }
    }

    suspend fun refreshAuthStatus(): Result<AgyAuthProfile> = withContext(Dispatchers.IO) {
        val online = hubManager.ensureOnline()
        if (online.isFailure) {
            val profile = AgyAuthProfile(isLoggedIn = false)
            _authProfile.value = profile
            return@withContext Result.failure(online.exceptionOrNull() ?: IllegalStateException("Hub offline"))
        }

        runCatching {
            val authRes = executeWithCsrfRetry {
                serviceClient.GetAuthStatus().execute(GetAuthStatusRequest())
            }
            val authResult = authRes.auth_result
            if (authResult?.has_valid_auth != true) {
                val signedOut = AgyAuthProfile(isLoggedIn = false)
                _authProfile.value = signedOut
                return@runCatching signedOut
            }

            val userRes = runCatching {
                executeWithCsrfRetry {
                    serviceClient.GetUserStatus().execute(GetUserStatusRequest(metadata = Metadata()))
                }
            }.getOrNull()

            val us = userRes?.user_status
            val plan = (us?.plan_info?.plan_name ?: userRes?.plan_info?.plan_name).orEmpty()
            val profile = AgyAuthProfile(
                isLoggedIn = true,
                email = us?.email.orEmpty(),
                fullName = us?.name.orEmpty(),
                planName = plan,
                isPro = us?.pro == true
            )
            _authProfile.value = profile
            profile
        }
    }

    /**
     * Initiates Google OAuth via `agy --hub`, opens the Google sign-in URL in the system browser,
     * and waits until `agy` reports an authenticated session.
     */
    suspend fun loginWithGoogle(context: Context): Result<AgyAuthProfile> = withContext(Dispatchers.IO) {
        val online = hubManager.ensureOnline()
        if (online.isFailure) {
            return@withContext Result.failure(online.exceptionOrNull() ?: IllegalStateException("Hub offline"))
        }

        runCatching {
            val already = refreshAuthStatus().getOrNull()
            if (already?.isLoggedIn == true) {
                return@runCatching already
            }

            var capturedLogUrl: String? = null
            val watcherJob = ioScope.launch {
                val url = withTimeoutOrNull(8_000L) {
                    hubManager.loginUrls.firstOrNull { it.startsWith("https://accounts.google.com") }
                }
                if (!url.isNullOrBlank()) {
                    capturedLogUrl = url
                }
            }

            val loginResp = executeWithCsrfRetry {
                serviceClient.Login().execute(LoginRequest(is_gcp_tos = false))
            }
            val authResult = loginResp.auth_result
            if (authResult?.has_valid_auth == true) {
                watcherJob.cancel()
                return@runCatching refreshAuthStatus().getOrThrow()
            }

            val authUrl = authResult?.headless_auth_required?.auth_url?.takeIf { it.isNotBlank() }
                ?: run {
                    delay(800)
                    capturedLogUrl
                }
                ?: authResult?.ui_message?.let { extractGoogleUrl(it) }

            watcherJob.cancel()

            if (authUrl.isNullOrBlank()) {
                val errText = authResult?.general_error?.message?.takeIf { it.isNotBlank() }
                    ?: authResult?.ui_message?.takeIf { it.isNotBlank() }
                    ?: "تعذر الحصول على رابط تسجيل الدخول من Antigravity"
                error(errText)
            }

            withContext(Dispatchers.Main) {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(authUrl)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }

            // Poll GetAuthStatus while user finishes Google OAuth in the browser (up to 3 minutes)
            val deadline = System.currentTimeMillis() + 180_000L
            while (System.currentTimeMillis() < deadline) {
                delay(1500)
                val check = runCatching {
                    executeWithCsrfRetry {
                        serviceClient.GetAuthStatus().execute(GetAuthStatusRequest())
                    }
                }.getOrNull()
                if (check?.auth_result?.has_valid_auth == true) {
                    return@runCatching refreshAuthStatus().getOrThrow()
                }
            }
            error("انتهى وقت انتظار إكمال تسجيل الدخول من المتصفح")
        }
    }

    suspend fun logout(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (hubManager.ensureOnline().isSuccess) {
                executeWithCsrfRetry {
                    serviceClient.AuthLogout().execute(AuthLogoutRequest())
                }
            }
            _authProfile.value = AgyAuthProfile(isLoggedIn = false)
        }
    }

    suspend fun fetchAvailableModels(forceRefresh: Boolean = false): Result<List<AiModelInfo>> =
        withContext(Dispatchers.IO) {
            val online = hubManager.ensureOnline()
            if (online.isFailure) {
                return@withContext Result.failure(online.exceptionOrNull() ?: IllegalStateException("Hub offline"))
            }

            runCatching {
                val res = executeWithCsrfRetry {
                    serviceClient.GetAvailableModels().execute(
                        GetAvailableModelsRequest(force_refresh = forceRefresh)
                    )
                }
                val payload = res.response ?: error("لم يرد الخادم بقائمة النماذج")
                val modelsMap = payload.models

                val orderedIds = mutableListOf<String>()
                val sorts = payload.agent_model_sorts.ifEmpty { payload.battle_mode_model_sorts }
                sorts.forEach { sort ->
                    sort.groups.forEach { grp ->
                        grp.model_ids.forEach { mid ->
                            if (mid.isNotBlank() && !orderedIds.contains(mid)) {
                                orderedIds.add(mid)
                            }
                        }
                    }
                }
                val keys = if (orderedIds.isNotEmpty()) orderedIds else modelsMap.keys.toList()

                keys.mapNotNull { key ->
                    val details = modelsMap[key] ?: return@mapNotNull null
                    if (details.disabled || details.is_internal) return@mapNotNull null
                    val enumName = if (details.model != Model.MODEL_UNSPECIFIED) details.model.name else key
                    val label = details.display_name.ifBlank { key }
                    AiModelInfo(
                        id = enumName,
                        label = label,
                        provider = AiProvider.ANTIGRAVITY,
                        supportsVision = details.supports_images,
                        supportsReasoningEffort = details.supports_thinking,
                        badge = if (details.recommended) "موصى به" else if (details.supports_images) "صور" else "Pro"
                    )
                }
            }
        }

    fun streamChat(
        history: List<MessageEntity>,
        settings: AppSettings,
        webSearchBundle: WebSearchBundle?
    ): Flow<StreamEvent> = flow {
        val online = hubManager.ensureOnline()
        if (online.isFailure) {
            emit(StreamEvent.Failed(online.exceptionOrNull()?.localizedMessage ?: "خادم Antigravity غير متصل"))
            return@flow
        }

        val statusCheck = refreshAuthStatus().getOrNull()
        if (statusCheck?.isLoggedIn != true) {
            emit(StreamEvent.Failed("يرجى ربط حساب جوجل في إعدادات Antigravity أولاً"))
            return@flow
        }

        val lastUserMsg = history.lastOrNull { it.role == "user" }
        if (lastUserMsg == null) {
            emit(StreamEvent.Failed("لا توجد رسالة لإرسالها"))
            return@flow
        }

        val modelId = settings.selectedModelId
        val promptText = buildPromptWithContext(history, lastUserMsg, settings, webSearchBundle)
        val mediaItems = buildMediaList(lastUserMsg)
        val modelProto = parseModelEnum(modelId)
        val cascadeId = UUID.randomUUID().toString()
        activeCascadeId = cascadeId

        try {
            val startReq = StartCascadeRequest(
                cascade_id = cascadeId,
                source = CortexTrajectorySource.CORTEX_TRAJECTORY_SOURCE_CASCADE_CLIENT,
                requested_model = modelProto
            )
            executeWithCsrfRetry {
                serviceClient.StartCascade().execute(startReq)
            }

            val sendReq = SendUserCascadeMessageRequest(
                cascade_id = cascadeId,
                items = listOf(TextOrScopeItem(text = promptText)),
                media = mediaItems,
                cascade_config = CascadeConfig(
                    planner_config = CascadePlannerConfig(
                        tool_config = CascadeToolConfig(
                            run_command = RunCommandToolConfig(
                                auto_command_config = AutoCommandConfig(
                                    auto_execution_policy = CascadeCommandsAutoExecution.CASCADE_COMMANDS_AUTO_EXECUTION_OFF
                                )
                            ),
                            notify_user = NotifyUserConfig()
                        ),
                        requested_model = if (modelProto != Model.MODEL_UNSPECIFIED) {
                            ModelOrAlias(model = modelProto)
                        } else null,
                        use_ai_credits = false,
                        supports_latex_rendering = true
                    ),
                    executor_config = CascadeExecutorConfig(use_core_direct = true),
                    conversation_history_config = ConversationHistoryConfig()
                ),
                custom_agent_spec = CustomAgentSpec(
                    builtin_agent = BuiltinAgentConfig(
                        default_agent = DefaultAgentConfig(
                            is_google = false,
                            is_interactive = true
                        )
                    )
                ),
                delivery_strategy = MessageDeliveryStrategy.MESSAGE_DELIVERY_STRATEGY_NEXT_INVOCATION
            )

            executeWithCsrfRetry {
                serviceClient.SendUserCascadeMessage().execute(sendReq)
            }

            emit(StreamEvent.ProviderSelected(AiProvider.ANTIGRAVITY, modelId))

            var emittedContent = ""
            var reportedError: String? = null

            coroutineScope {
                val streamReq = StreamAgentStateUpdatesRequest(
                    conversation_id = cascadeId,
                    subscriber_id = UUID.randomUUID().toString(),
                    trajectory_verbosity = ClientTrajectoryVerbosity.CLIENTTRAJECTORYVERBOSITY_CLIENT_TRAJECTORY_VERBOSITY_PROD_UI
                )
                val (reqChan, respChan) = serviceClient.StreamAgentStateUpdates().executeIn(this)
                reqChan.send(streamReq)
                reqChan.close()

                val stepsByIndex = mutableMapOf<Int, Step>()
                var emittedThinking = ""
                var sawActiveRun = false

                try {
                    for (event in respChan) {
                        val update = event.update ?: continue
                        val traj = update.main_trajectory_update
                        val stepsUpdate = traj?.steps_update
                        if (stepsUpdate != null) {
                            val indices = stepsUpdate.indices
                            val steps = stepsUpdate.steps
                            steps.forEachIndexed { pos, step ->
                                val idx = indices.getOrNull(pos) ?: pos
                                stepsByIndex[idx] = step
                            }

                            val plannerSteps = stepsByIndex.toSortedMap().values
                                .filter { it.type == CortexStepType.CORTEX_STEP_TYPE_PLANNER_RESPONSE }

                            val combinedThinking = buildString {
                                plannerSteps.forEach { st ->
                                    val t = st.planner_response?.let {
                                        it.raw_thinking.ifBlank { it.thinking }
                                    }.orEmpty()
                                    if (t.isNotBlank()) {
                                        if (isNotEmpty()) append("\n")
                                        append(t)
                                    }
                                }
                            }
                            val combinedReply = buildString {
                                plannerSteps.forEach { st ->
                                    val r = st.planner_response?.let {
                                        it.modified_response.ifBlank { it.response }
                                    }.orEmpty()
                                    if (r.isNotBlank()) {
                                        if (isNotEmpty()) append("\n\n")
                                        append(r)
                                    }
                                }
                            }

                            if (combinedThinking.length > emittedThinking.length &&
                                combinedThinking.startsWith(emittedThinking)
                            ) {
                                val delta = combinedThinking.substring(emittedThinking.length)
                                emittedThinking = combinedThinking
                                emit(StreamEvent.ThinkingDelta(delta))
                            }
                            if (combinedReply.length > emittedContent.length &&
                                combinedReply.startsWith(emittedContent)
                            ) {
                                val delta = combinedReply.substring(emittedContent.length)
                                emittedContent = combinedReply
                                emit(StreamEvent.ContentDelta(delta))
                            }

                            val errorStep = stepsByIndex.values.lastOrNull {
                                it.status == CortexStepStatus.CORTEX_STEP_STATUS_ERROR ||
                                    it.type == CortexStepType.CORTEX_STEP_TYPE_ERROR_MESSAGE
                            }
                            val errDetails = errorStep?.error_message?.error ?: errorStep?.error ?: traj.last_step_error
                            if (errDetails != null) {
                                reportedError = errDetails.user_error_message
                                    .ifBlank { errDetails.short_error }
                                    .ifBlank { errDetails.model_error_message }
                                    .ifBlank { errDetails.full_error }
                                    .takeIf { it.isNotBlank() }
                            }
                        }

                        val runStatus = update.status
                        if (runStatus == CascadeRunStatus.CASCADE_RUN_STATUS_RUNNING ||
                            runStatus == CascadeRunStatus.CASCADE_RUN_STATUS_BUSY
                        ) {
                            sawActiveRun = true
                        }
                        val isIdleNow = runStatus == CascadeRunStatus.CASCADE_RUN_STATUS_IDLE &&
                            (sawActiveRun || emittedContent.isNotBlank() || update.fully_idle)
                        if (isIdleNow) break
                    }
                } finally {
                    respChan.cancel()
                    reqChan.close()
                }
            }

            if (emittedContent.isBlank() && !reportedError.isNullOrBlank()) {
                emit(StreamEvent.Failed(reportedError.orEmpty()))
            } else {
                emit(StreamEvent.Finished(AiProvider.ANTIGRAVITY, modelId))
            }
        } catch (ce: CancellationException) {
            ioScope.launch {
                runCatching {
                    serviceClient.CancelCascadeInvocation().execute(
                        CancelCascadeInvocationRequest(cascade_id = cascadeId, kill_background_tasks = true)
                    )
                }
            }
            throw ce
        } catch (e: Throwable) {
            val msg = when (e) {
                is GrpcException -> e.grpcMessage ?: "خطأ Antigravity gRPC (${e.grpcStatus})"
                else -> e.localizedMessage ?: "تعذر الاتصال بـ Antigravity"
            }
            emit(StreamEvent.Failed(msg))
        } finally {
            if (activeCascadeId == cascadeId) {
                activeCascadeId = null
            }
        }
    }.flowOn(Dispatchers.IO)

    private suspend fun <T> executeWithCsrfRetry(block: suspend () -> T): T {
        return try {
            block()
        } catch (e: GrpcException) {
            val isAuth = e.grpcStatus == GrpcStatus.UNAUTHENTICATED ||
                e.grpcMessage?.contains("CSRF", ignoreCase = true) == true
            if (isAuth) {
                hubManager.refreshCsrfToken()
                block()
            } else {
                throw e
            }
        }
    }

    private fun parseModelEnum(rawId: String): Model {
        val candidate = rawId.trim()
        if (candidate.isBlank()) return Model.MODEL_UNSPECIFIED
        return runCatching { Model.valueOf(candidate) }
            .getOrElse {
                Model.entries.firstOrNull { it.name.equals(candidate, ignoreCase = true) }
                    ?: Model.MODEL_UNSPECIFIED
            }
    }

    private fun buildMediaList(msg: MessageEntity): List<Media> {
        val imagePath = msg.imagePath?.takeIf { it.isNotBlank() } ?: return emptyList()
        val dataUrl = AttachmentHelper.encodeImageFileToDataUrl(imagePath) ?: return emptyList()
        val b64 = dataUrl.substringAfter("base64,", "")
        if (b64.isBlank()) return emptyList()
        val raw = runCatching { Base64.decode(b64, Base64.DEFAULT) }.getOrNull() ?: return emptyList()
        return listOf(
            Media(
                mime_type = "image/jpeg",
                inline_data = raw.toByteString(),
                display_name = File(imagePath).name
            )
        )
    }

    private fun buildPromptWithContext(
        history: List<MessageEntity>,
        lastUser: MessageEntity,
        settings: AppSettings,
        webSearchBundle: WebSearchBundle?
    ): String {
        val prior = history
            .dropLast(1)
            .filter { !it.isError && it.content.isNotBlank() }
            .takeLast(12)

        val currentBody = buildString {
            if (lastUser.content.isNotBlank()) append(lastUser.content)
            if (!lastUser.attachmentText.isNullOrBlank()) {
                if (isNotEmpty()) append("\n\n")
                append("[Attached File: ${lastUser.attachmentName ?: "file"}]\n")
                append(lastUser.attachmentText)
            }
        }.ifBlank { "حلل المرفق باختصار ووضوح." }

        val sysNotes = buildString {
            if (settings.customMemory.isNotBlank()) {
                append("[Memory]: ${settings.customMemory.trim()}\n")
            }
            if (webSearchBundle != null &&
                (webSearchBundle.citations.isNotEmpty() || webSearchBundle.geminiGroundingSummary.isNotBlank())
            ) {
                append("[LIVE WEB SEARCH RESULTS]:\n")
                if (webSearchBundle.geminiGroundingSummary.isNotBlank()) {
                    append("${webSearchBundle.geminiGroundingSummary}\n")
                }
                webSearchBundle.citations.forEachIndexed { idx, src ->
                    append("[${idx + 1}] ${src.title} (${src.url})\n")
                }
            }
        }

        if (prior.isEmpty() && sysNotes.isBlank()) return currentBody

        return buildString {
            if (sysNotes.isNotBlank()) {
                append(sysNotes).append("\n")
            }
            if (prior.isNotEmpty()) {
                append("[Previous Conversation Context]\n")
                prior.forEach { m ->
                    val who = if (m.role == "assistant") "Assistant" else "User"
                    append("$who: ${m.content.take(900)}\n")
                }
                append("\n")
            }
            append("[Current Message]\n")
            append(currentBody)
        }
    }

    private fun extractGoogleUrl(text: String): String? =
        Regex("""https://accounts\.google\.com/[^\s"'<>]+""").find(text)?.value
}
