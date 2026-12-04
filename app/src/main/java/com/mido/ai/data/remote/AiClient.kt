package com.mido.ai.data.remote

import com.mido.ai.data.local.AiAgentMode
import com.mido.ai.data.local.AppSettings
import com.mido.ai.data.local.MessageEntity
import com.mido.ai.data.local.SettingsManager
import com.mido.ai.ui.theme.AppLanguage
import com.mido.ai.ui.theme.stringsFor
import com.mido.ai.util.AttachmentHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Call
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.time.LocalDate
import java.util.concurrent.TimeUnit

sealed class StreamEvent {
    data class ProviderSelected(val provider: AiProvider, val modelId: String, val fallbackNotice: String? = null) : StreamEvent()
    data class ThinkingDelta(val text: String) : StreamEvent()
    data class ContentDelta(val text: String) : StreamEvent()
    data class Finished(val provider: AiProvider, val modelId: String) : StreamEvent()
    data class Failed(val errorMessage: String) : StreamEvent()
}

private data class CandidateAttempt(
    val provider: AiProvider,
    val apiKey: String,
    val modelId: String,
    val isFallback: Boolean
)

class AiClient(private val settingsManager: SettingsManager) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var activeCall: Call? = null

    fun cancelActiveRequest() {
        activeCall?.cancel()
        activeCall = null
    }

    fun streamChatWithFallback(
        history: List<MessageEntity>,
        settings: AppSettings,
        webSearchBundle: WebSearchBundle? = null
    ): Flow<StreamEvent> = flow {
        val strings = stringsFor(settings.language)
        val lastUserMsg = history.lastOrNull { !it.isError && it.role == "user" }
        val hasImageInCurrentTurn = lastUserMsg != null && !lastUserMsg.imagePath.isNullOrBlank()
        val candidates = buildCandidateChain(settings, hasImageInCurrentTurn)

        if (candidates.isEmpty()) {
            emit(StreamEvent.Failed(strings.bannerNoApiKeys))
            return@flow
        }

        val errors = mutableListOf<String>()

        for ((index, attempt) in candidates.withIndex()) {
            if (!currentCoroutineContext().isActive) return@flow

            val fallbackNotice = if (attempt.isFallback && index > 0) {
                strings.bannerSwitchingProvider(attempt.provider.localizedName(strings))
            } else {
                null
            }

            emit(StreamEvent.ProviderSelected(attempt.provider, attempt.modelId, fallbackNotice))

            var emittedAnyChunk = false
            try {
                val result = executeStreamingRequest(
                    attempt = attempt,
                    history = history,
                    settings = settings,
                    webSearchBundle = webSearchBundle,
                    includeReasoningEffort = DefaultModelCatalog.guessSupportsReasoning(attempt.modelId),
                    onThinking = { delta ->
                        emittedAnyChunk = true
                        emit(StreamEvent.ThinkingDelta(delta))
                    },
                    onContent = { delta ->
                        emittedAnyChunk = true
                        emit(StreamEvent.ContentDelta(delta))
                    }
                )

                if (result.retryWithoutReasoning) {
                    val retryResult = executeStreamingRequest(
                        attempt = attempt,
                        history = history,
                        settings = settings,
                        webSearchBundle = webSearchBundle,
                        includeReasoningEffort = false,
                        onThinking = { delta ->
                            emittedAnyChunk = true
                            emit(StreamEvent.ThinkingDelta(delta))
                        },
                        onContent = { delta ->
                            emittedAnyChunk = true
                            emit(StreamEvent.ContentDelta(delta))
                        }
                    )
                    if (retryResult.success) {
                        emit(StreamEvent.Finished(attempt.provider, attempt.modelId))
                        return@flow
                    } else {
                        errors.add("${attempt.provider.localizedName(strings)}: ${retryResult.errorDetail}")
                        if (emittedAnyChunk) {
                            emit(StreamEvent.Finished(attempt.provider, attempt.modelId))
                            return@flow
                        }
                        continue
                    }
                }

                if (result.success) {
                    emit(StreamEvent.Finished(attempt.provider, attempt.modelId))
                    return@flow
                } else {
                    errors.add("${attempt.provider.localizedName(strings)}: ${result.errorDetail}")
                    if (emittedAnyChunk) {
                        emit(StreamEvent.Finished(attempt.provider, attempt.modelId))
                        return@flow
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                if (!currentCoroutineContext().isActive) throw CancellationException("Cancelled")
                errors.add("${attempt.provider.localizedName(strings)}: ${e.localizedMessage ?: strings.bannerFallbackFailed}")
                if (emittedAnyChunk) {
                    emit(StreamEvent.Finished(attempt.provider, attempt.modelId))
                    return@flow
                }
            }
        }

        val detail = errors.distinct().take(3).joinToString("\n• ")
        emit(StreamEvent.Failed("${strings.bannerFallbackFailed}:\n• $detail"))
    }.flowOn(Dispatchers.IO)

    private data class AttemptOutcome(
        val success: Boolean,
        val retryWithoutReasoning: Boolean = false,
        val errorDetail: String = ""
    )

    private suspend fun executeStreamingRequest(
        attempt: CandidateAttempt,
        history: List<MessageEntity>,
        settings: AppSettings,
        webSearchBundle: WebSearchBundle?,
        includeReasoningEffort: Boolean,
        onThinking: suspend (String) -> Unit,
        onContent: suspend (String) -> Unit
    ): AttemptOutcome {
        val payload = buildChatPayload(
            modelId = attempt.modelId,
            history = history,
            settings = settings,
            webSearchBundle = webSearchBundle,
            includeReasoningEffort = includeReasoningEffort
        )

        val requestBuilder = Request.Builder()
            .url("${attempt.provider.baseUrl}/chat/completions")
            .header("Authorization", "Bearer ${attempt.apiKey}")
            .header("Content-Type", "application/json")
            .header("Accept", "text/event-stream")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))

        if (attempt.provider == AiProvider.OPENROUTER) {
            requestBuilder
                .header("HTTP-Referer", "https://github.com/ahmedtawfiqemam-a11y/Mido-Ai")
                .header("X-Title", "Mido-Ai")
        }

        val call = client.newCall(requestBuilder.build())
        activeCall = call

        return call.execute().use { response ->
            val body = response.body
            if (!response.isSuccessful) {
                val errBody = body?.string().orEmpty()
                val errMsg = extractApiError(response.code, errBody)
                val isReasoningParamError = response.code == 400 &&
                    includeReasoningEffort &&
                    (errBody.contains("reasoning_effort", ignoreCase = true) ||
                        errBody.contains("reasoning", ignoreCase = true))
                return@use AttemptOutcome(
                    success = false,
                    retryWithoutReasoning = isReasoningParamError,
                    errorDetail = errMsg
                )
            }

            if (body == null) {
                return@use AttemptOutcome(success = false, errorDetail = "Empty response")
            }

            val contentType = response.header("Content-Type").orEmpty().lowercase()
            if (contentType.contains("application/json") && !contentType.contains("event-stream")) {
                val rawJson = body.string()
                val parsed = parseNonStreamingResponse(rawJson)
                if (parsed.first.isNotEmpty()) onThinking(parsed.first)
                if (parsed.second.isNotEmpty()) onContent(parsed.second)
                return@use if (parsed.first.isNotEmpty() || parsed.second.isNotEmpty()) {
                    AttemptOutcome(success = true)
                } else {
                    AttemptOutcome(success = false, errorDetail = "No content returned")
                }
            }

            val source = body.source()
            var receivedContent = false
            var insideThinkTag = false

            while (currentCoroutineContext().isActive && !source.exhausted()) {
                val line = source.readUtf8Line() ?: break
                val trimmed = line.trim()
                if (trimmed.isEmpty() || trimmed.startsWith(":")) continue

                if (trimmed.startsWith("data:")) {
                    val dataStr = trimmed.removePrefix("data:").trim()
                    if (dataStr == "[DONE]") break

                    try {
                        val json = JSONObject(dataStr)
                        val errorObj = json.optJSONObject("error")
                        if (errorObj != null) {
                            val msg = errorObj.optString("message", "Stream error")
                            return@use AttemptOutcome(success = false, errorDetail = msg)
                        }

                        val choices = json.optJSONArray("choices") ?: continue
                        if (choices.length() == 0) continue
                        val delta = choices.getJSONObject(0).optJSONObject("delta") ?: continue

                        val reasoningPart = when {
                            !delta.isNull("reasoning_content") -> delta.optString("reasoning_content", "")
                            !delta.isNull("reasoning") -> delta.optString("reasoning", "")
                            else -> ""
                        }
                        if (reasoningPart.isNotEmpty()) {
                            receivedContent = true
                            onThinking(reasoningPart)
                        }

                        val contentPart = if (!delta.isNull("content")) delta.optString("content", "") else ""
                        if (contentPart.isNotEmpty()) {
                            receivedContent = true
                            val split = splitInlineThinkChunk(contentPart, insideThinkTag)
                            insideThinkTag = split.third
                            if (split.first.isNotEmpty()) onThinking(split.first)
                            if (split.second.isNotEmpty()) onContent(split.second)
                        }
                    } catch (_: Exception) {
                        // Skip malformed SSE partial frame
                    }
                } else if (trimmed.startsWith("{")) {
                    val parsed = parseNonStreamingResponse(trimmed)
                    if (parsed.first.isNotEmpty()) {
                        receivedContent = true
                        onThinking(parsed.first)
                    }
                    if (parsed.second.isNotEmpty()) {
                        receivedContent = true
                        onContent(parsed.second)
                    }
                    break
                }
            }

            activeCall = null
            if (receivedContent) {
                AttemptOutcome(success = true)
            } else {
                AttemptOutcome(success = false, errorDetail = "Stream ended without content")
            }
        }
    }

    private fun splitInlineThinkChunk(
        chunk: String,
        currentlyInsideThink: Boolean
    ): Triple<String, String, Boolean> {
        var inside = currentlyInsideThink
        var remaining = chunk
        val thinkOut = StringBuilder()
        val contentOut = StringBuilder()

        while (remaining.isNotEmpty()) {
            if (!inside) {
                val startIdx = remaining.indexOf("<think>")
                if (startIdx == -1) {
                    contentOut.append(remaining)
                    break
                } else {
                    if (startIdx > 0) contentOut.append(remaining.substring(0, startIdx))
                    remaining = remaining.substring(startIdx + 7)
                    inside = true
                }
            } else {
                val endIdx = remaining.indexOf("</think>")
                if (endIdx == -1) {
                    thinkOut.append(remaining)
                    break
                } else {
                    if (endIdx > 0) thinkOut.append(remaining.substring(0, endIdx))
                    remaining = remaining.substring(endIdx + 8)
                    inside = false
                }
            }
        }
        return Triple(thinkOut.toString(), contentOut.toString(), inside)
    }

    private fun parseNonStreamingResponse(rawJson: String): Pair<String, String> {
        return try {
            val obj = JSONObject(rawJson)
            val choices = obj.optJSONArray("choices") ?: return "" to ""
            if (choices.length() == 0) return "" to ""
            val msg = choices.getJSONObject(0).optJSONObject("message") ?: return "" to ""
            val thinking = msg.optString("reasoning_content", msg.optString("reasoning", ""))
            val content = msg.optString("content", "")
            thinking to content
        } catch (_: Exception) {
            "" to ""
        }
    }

    private fun buildChatPayload(
        modelId: String,
        history: List<MessageEntity>,
        settings: AppSettings,
        webSearchBundle: WebSearchBundle?,
        includeReasoningEffort: Boolean
    ): JSONObject {
        val messagesArray = JSONArray()
        val sysBuilder = StringBuilder(settings.systemPrompt.trim())

        sysBuilder.append("\n\n[Current Date]: ${LocalDate.now()}")
        sysBuilder.append(
            if (settings.language == AppLanguage.ARABIC) {
                "\n[Preferred UI Language]: Arabic unless the user explicitly writes in English."
            } else {
                "\n[Preferred UI Language]: English unless the user explicitly writes in Arabic."
            }
        )

        when (settings.agentMode) {
            AiAgentMode.SMART -> Unit
            AiAgentMode.DEEP_ANALYSIS -> sysBuilder.append(
                "\n\n[Agent Mode: Deep Multi-Step Analysis (Claude & Replit Agent style)]:\n" +
                    "Break down the problem systematically: analyze requirements, check edge cases/pitfalls, validate assumptions, and provide a structured executive answer with tables/code when beneficial."
            )
            AiAgentMode.DEEP_SEARCH -> sysBuilder.append(
                "\n\n[Agent Mode: Deep Verified Research]:\n" +
                    "Cross-check claims carefully against provided live web sources, avoid outdated assumptions, and synthesize clearly with citations."
            )
        }

        if (settings.persona.promptInstruction.isNotBlank()) {
            sysBuilder.append("\n\n[Active Persona (${settings.persona.labelAr})]:\n")
            sysBuilder.append(settings.persona.promptInstruction)
        }

        if (settings.profileFullName.isNotBlank() || settings.profileNickname.isNotBlank()) {
            sysBuilder.append("\n\n[User Identity]:")
            if (settings.profileFullName.isNotBlank()) {
                sysBuilder.append(" Full Name: ${settings.profileFullName}.")
            }
            if (settings.profileNickname.isNotBlank()) {
                sysBuilder.append(" Preferred Nickname: ${settings.profileNickname}. Address the user warmly by their nickname when natural.")
            }
        }

        if (settings.customMemory.isNotBlank()) {
            sysBuilder.append("\n\n[User Instructions & Persistent Memory]:\n")
            sysBuilder.append(settings.customMemory.trim())
        }

        if (settings.autoMemory) {
            sysBuilder.append(
                "\n\n[Auto-Memory Rule]: If the user shares an enduring personal fact, name, skill level, tech stack, or preference worth remembering permanently, append a single line at the very end formatted exactly as `[MEMORY: short fact]`. Only emit when truly important."
            )
        }

        if (webSearchBundle != null && (webSearchBundle.citations.isNotEmpty() || webSearchBundle.geminiGroundingSummary.isNotBlank())) {
            sysBuilder.append("\n\n[LIVE WEB SEARCH RESULTS FOR: \"${webSearchBundle.query}\"]\n")
            if (webSearchBundle.geminiGroundingSummary.isNotBlank()) {
                sysBuilder.append("Live Search Grounding Summary:\n${webSearchBundle.geminiGroundingSummary}\n\n")
            }
            if (webSearchBundle.citations.isNotEmpty()) {
                sysBuilder.append("Web Sources:\n")
                webSearchBundle.citations.forEachIndexed { i, src ->
                    sysBuilder.append("[${i + 1}] ${src.title} (${src.url})\n")
                    if (src.snippet.isNotBlank()) {
                        sysBuilder.append("    Snippet: ${src.snippet}\n")
                    }
                }
            }
            sysBuilder.append("Use these fresh real-time results accurately. Do NOT emit [SEARCH: ...] again because live results are already provided.")
        } else if (!settings.autoDeepSearch) {
            sysBuilder.append("\nNever emit [SEARCH: ...] markers because live search trigger is turned off.")
        }

        messagesArray.put(JSONObject().apply {
            put("role", "system")
            put("content", sysBuilder.toString())
        })

        val trimmedHistory = history
            .filter { !it.isError && (it.content.isNotBlank() || !it.imagePath.isNullOrBlank() || !it.attachmentText.isNullOrBlank()) }
            .takeLast(24)

        val lastUserIdx = trimmedHistory.indexOfLast { it.role == "user" }
        val currentTurnHasImage = lastUserIdx >= 0 && !trimmedHistory[lastUserIdx].imagePath.isNullOrBlank()

        trimmedHistory.forEachIndexed { idx, msg ->
            val role = if (msg.role == "assistant") "assistant" else "user"
            val textBody = buildString {
                if (msg.content.isNotBlank()) append(msg.content)
                if (!msg.imagePath.isNullOrBlank() && idx != lastUserIdx) {
                    if (isNotEmpty()) append("\n")
                    append("[صورة سابقة تم تحليلها في المحادثة]")
                }
                if (!msg.attachmentText.isNullOrBlank()) {
                    if (isNotEmpty()) append("\n\n")
                    append("[Attached File: ${msg.attachmentName ?: "file"}]\n")
                    append(msg.attachmentText)
                }
            }

            val imagePath = msg.imagePath
            val shouldAttachImage = role == "user" && currentTurnHasImage && idx == lastUserIdx && !imagePath.isNullOrBlank()
            if (shouldAttachImage && imagePath != null) {
                val dataUrl = AttachmentHelper.encodeImageFileToDataUrl(imagePath)
                if (dataUrl != null) {
                    val parts = JSONArray().apply {
                        put(JSONObject().apply {
                            put("type", "text")
                            put("text", textBody.ifBlank { "حلل هذه الصورة باختصار ووضوح." })
                        })
                        put(JSONObject().apply {
                            put("type", "image_url")
                            put("image_url", JSONObject().put("url", dataUrl))
                        })
                    }
                    messagesArray.put(JSONObject().apply {
                        put("role", role)
                        put("content", parts)
                    })
                    return@forEachIndexed
                }
            }

            messagesArray.put(JSONObject().apply {
                put("role", role)
                put("content", textBody.ifBlank { "..." })
            })
        }

        return JSONObject().apply {
            put("model", modelId)
            put("messages", messagesArray)
            put("stream", true)
            put("temperature", 0.65)
            if (includeReasoningEffort) {
                put("reasoning_effort", settings.reasoningEffort.apiValue)
            }
        }
    }

    private fun buildCandidateChain(settings: AppSettings, hasImage: Boolean): List<CandidateAttempt> {
        val result = mutableListOf<CandidateAttempt>()
        val primaryProvider = settings.selectedProvider

        fun addProviderCandidates(provider: AiProvider, preferredModel: String, isFallback: Boolean) {
            val keys = settingsManager.getEffectiveKeys(provider)
            if (keys.isEmpty()) return

            val modelToUse = if (hasImage && !DefaultModelCatalog.guessSupportsVision(provider, preferredModel)) {
                provider.visionModel
            } else {
                preferredModel
            }

            keys.forEachIndexed { idx, key ->
                result.add(
                    CandidateAttempt(
                        provider = provider,
                        apiKey = key,
                        modelId = modelToUse,
                        isFallback = isFallback || idx > 0
                    )
                )
            }
        }

        addProviderCandidates(primaryProvider, settings.selectedModelId, isFallback = false)

        if (settings.autoFallback) {
            val fallbackOrder = listOf(
                AiProvider.GROQ,
                AiProvider.OPENROUTER,
                AiProvider.GEMINI,
                AiProvider.NVIDIA
            ).filter { it != primaryProvider }

            for (provider in fallbackOrder) {
                val model = if (hasImage) provider.visionModel else provider.defaultModel
                addProviderCandidates(provider, model, isFallback = true)
            }
        }

        return result
    }

    suspend fun transcribeAudioWithGroq(audioFile: File): Result<String> = withContext(Dispatchers.IO) {
        val groqKeys = settingsManager.getEffectiveKeys(AiProvider.GROQ)
        if (groqKeys.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("Groq API key required for voice transcription"))
        }

        var lastError = "Audio transcription failed"
        for (key in groqKeys) {
            try {
                val body = MultipartBody.Builder()
                    .setType(MultipartBody.FORM)
                    .addFormDataPart(
                        "file",
                        audioFile.name,
                        audioFile.asRequestBody("audio/mp4".toMediaType())
                    )
                    .addFormDataPart("model", "whisper-large-v3-turbo")
                    .addFormDataPart("response_format", "json")
                    .build()

                val req = Request.Builder()
                    .url("https://api.groq.com/openai/v1/audio/transcriptions")
                    .header("Authorization", "Bearer $key")
                    .post(body)
                    .build()

                client.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (resp.isSuccessful) {
                        val text = JSONObject(raw).optString("text", "").trim()
                        if (text.isNotEmpty()) {
                            return@withContext Result.success(text)
                        }
                        lastError = "No clear speech detected"
                    } else {
                        lastError = extractApiError(resp.code, raw)
                    }
                }
            } catch (e: Exception) {
                lastError = e.localizedMessage ?: "Connection error"
            }
        }
        Result.failure(IOException(lastError))
    }

    suspend fun fetchLiveModels(provider: AiProvider): Result<List<AiModelInfo>> = withContext(Dispatchers.IO) {
        if (provider == AiProvider.ANTIGRAVITY) {
            return@withContext Result.failure(IllegalStateException("Use Antigravity gRPC client to refresh models"))
        }
        val keys = settingsManager.getEffectiveKeys(provider)
        val key = keys.firstOrNull()
            ?: return@withContext Result.failure(IllegalStateException("API key required for ${provider.displayName}"))

        try {
            val reqBuilder = Request.Builder()
                .url("${provider.baseUrl}/models")
                .header("Authorization", "Bearer $key")
                .get()

            if (provider == AiProvider.OPENROUTER) {
                reqBuilder
                    .header("HTTP-Referer", "https://github.com/ahmedtawfiqemam-a11y/Mido-Ai")
                    .header("X-Title", "Mido-Ai")
            }

            client.newCall(reqBuilder.build()).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IOException(extractApiError(resp.code, raw)))
                }

                val data = JSONObject(raw).optJSONArray("data")
                    ?: return@withContext Result.failure(IOException("Unknown models schema"))

                val parsed = mutableListOf<AiModelInfo>()
                for (i in 0 until data.length()) {
                    val item = data.getJSONObject(i)
                    val id = item.optString("id", "").trim()
                    if (id.isEmpty()) continue

                    val lower = id.lowercase()
                    when (provider) {
                        AiProvider.OPENROUTER -> {
                            val pricing = item.optJSONObject("pricing")
                            val isZeroPrice = pricing != null &&
                                pricing.optString("prompt") == "0" &&
                                pricing.optString("completion") == "0"
                            if (id == "openrouter/free" || lower.endsWith(":free") || isZeroPrice) {
                                val label = item.optString("name", id)
                                    .replace(" (free)", "")
                                    .take(36)
                                parsed.add(
                                    AiModelInfo(
                                        id = id,
                                        label = label,
                                        provider = provider,
                                        supportsVision = DefaultModelCatalog.guessSupportsVision(provider, id),
                                        supportsReasoningEffort = DefaultModelCatalog.guessSupportsReasoning(id),
                                        badge = "مجاني"
                                    )
                                )
                            }
                        }

                        AiProvider.GROQ -> {
                            if (lower.contains("whisper") || lower.contains("guard") || lower.contains("orpheus") || lower.contains("tts")) {
                                continue
                            }
                            parsed.add(
                                AiModelInfo(
                                    id = id,
                                    label = id.substringAfterLast("/"),
                                    provider = provider,
                                    supportsVision = DefaultModelCatalog.guessSupportsVision(provider, id),
                                    supportsReasoningEffort = DefaultModelCatalog.guessSupportsReasoning(id),
                                    badge = when {
                                        lower.contains("compound") -> "بحث ويب"
                                        lower.contains("gpt-oss") -> "ذكي"
                                        else -> ""
                                    }
                                )
                            )
                        }

                        AiProvider.GEMINI -> {
                            val cleanId = id.removePrefix("models/")
                            if (!cleanId.lowercase().contains("gemini") && !cleanId.lowercase().contains("gemma")) continue
                            if (cleanId.lowercase().contains("embedding") || cleanId.lowercase().contains("imagen") || cleanId.lowercase().contains("veo")) continue
                            parsed.add(
                                AiModelInfo(
                                    id = cleanId,
                                    label = cleanId,
                                    provider = provider,
                                    supportsVision = true,
                                    supportsReasoningEffort = false,
                                    badge = if (cleanId.lowercase().contains("flash")) "Flash" else ""
                                )
                            )
                        }

                        AiProvider.NVIDIA -> {
                            if (lower.contains("embed") || lower.contains("rerank") || lower.contains("guard")) continue
                            parsed.add(
                                AiModelInfo(
                                    id = id,
                                    label = id.substringAfterLast("/"),
                                    provider = provider,
                                    supportsVision = DefaultModelCatalog.guessSupportsVision(provider, id),
                                    supportsReasoningEffort = false,
                                    badge = ""
                                )
                            )
                        }

                        AiProvider.ANTIGRAVITY -> Unit
                    }
                }

                val finalModels = parsed.distinctBy { it.id }.take(40)
                if (finalModels.isEmpty()) {
                    Result.failure(IOException("No models found"))
                } else {
                    settingsManager.saveLiveModels(provider, finalModels)
                    Result.success(finalModels)
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun testProviderConnection(provider: AiProvider): Result<String> {
        val result = fetchLiveModels(provider)
        val strings = stringsFor(settingsManager.settings.value.language)
        return result.map { models ->
            strings.bannerModelsRefreshed(models.size, provider.localizedName(strings))
        }
    }

    /**
     * Generates an ultra-short 1-line summary (<= 85 chars) for completion push notifications.
     * Falls back immediately to smart local extraction if offline or beyond the 2.2s latency cap.
     */
    suspend fun generateUltraShortSummary(
        userPrompt: String,
        reply: String,
        settings: AppSettings
    ): String = withContext(Dispatchers.IO) {
        val fallback = buildExtractiveSummary(reply)
        if (reply.length <= 130) return@withContext fallback

        val groqKey = settingsManager.getEffectiveKeys(AiProvider.GROQ).firstOrNull()
            ?: return@withContext fallback

        val aiLine = withTimeoutOrNull(2200L) {
            runCatching {
                val langHint = if (settings.language == AppLanguage.ARABIC) "بالعربية في جملة قصيرة جداً (أقل من 10 كلمات)" else "in English in one ultra-short phrase (under 10 words)"
                val body = JSONObject().apply {
                    put("model", "openai/gpt-oss-20b")
                    put("temperature", 0.2)
                    put("max_tokens", 48)
                    put("stream", false)
                    put("messages", JSONArray().apply {
                        put(JSONObject().apply {
                            put("role", "system")
                            put("content", "Summarize what the assistant just finished $langHint without quotes or markdown.")
                        })
                        put(JSONObject().apply {
                            put("role", "user")
                            put("content", "User: ${userPrompt.take(180)}\nAssistant: ${reply.take(800)}")
                        })
                    })
                }.toString()

                val req = Request.Builder()
                    .url("${AiProvider.GROQ.baseUrl}/chat/completions")
                    .header("Authorization", "Bearer $groqKey")
                    .header("Content-Type", "application/json")
                    .post(body.toRequestBody(JSON_MEDIA_TYPE))
                    .build()

                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val raw = resp.body?.string().orEmpty()
                    val json = JSONObject(raw)
                    val choices = json.optJSONArray("choices") ?: return@use null
                    val text = choices.optJSONObject(0)
                        ?.optJSONObject("message")
                        ?.optString("content", "")
                        .orEmpty()
                        .replace("\n", " ")
                        .trim()
                        .trim('"', '\'', '.', '•')
                    text.takeIf { it.isNotBlank() }?.take(88)
                }
            }.getOrNull()
        }
        aiLine ?: fallback
    }

    private fun buildExtractiveSummary(raw: String): String {
        val cleaned = raw
            .replace(Regex("```[\\s\\S]*?```"), " [كود/ملف جاهز] ")
            .replace(Regex("[#*`_>\\-|]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleaned.isBlank()) return "تم تجهيز الرد"
        val firstSentence = cleaned.split('.', '؟', '!', '\n')
            .firstOrNull { it.trim().length > 6 }
            ?.trim()
            ?: cleaned
        return if (firstSentence.length <= 82) firstSentence else "${firstSentence.take(79)}..."
    }

    private fun extractApiError(code: Int, rawBody: String): String {
        val parsedMsg = try {
            val json = JSONObject(rawBody)
            json.optJSONObject("error")?.optString("message")
                ?: json.optString("message", "")
        } catch (_: Exception) {
            ""
        }
        return when (code) {
            401 -> "Invalid API Key (401)"
            402 -> "Quota exhausted (402)"
            403 -> "Access forbidden (403)"
            404 -> if (parsedMsg.isNotBlank()) "Model not found (404): ${parsedMsg.take(120)}" else "Model not found (404)"
            429 -> "Rate limit reached (429)"
            else -> if (parsedMsg.isNotBlank()) "HTTP $code: ${parsedMsg.take(120)}" else "HTTP $code"
        }
    }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
