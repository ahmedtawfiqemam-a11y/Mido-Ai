package com.mido.ai.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import com.mido.ai.BuildConfig
import com.mido.ai.data.remote.AiModelInfo
import com.mido.ai.data.remote.AiProvider
import com.mido.ai.data.remote.DefaultModelCatalog
import com.mido.ai.ui.theme.AppAccentColor
import com.mido.ai.ui.theme.AppColorMode
import com.mido.ai.ui.theme.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class AiPersona(
    val id: String,
    val labelAr: String,
    val promptInstruction: String
) {
    DEFAULT(
        id = "default",
        labelAr = "ذكي ومختصر",
        promptInstruction = "أجب بإيجاز ذكي ووضوح مباشر على قد السؤال بدون مقدمات طويلة أو حشو، وزِد التفاصيل فقط عند الطلب."
    ),
    PROFESSIONAL(
        id = "professional",
        labelAr = "احترافي دقيق",
        promptInstruction = "التزم بأسلوب احترافي دقيق ومنظم جداً ومباشر بدون حشو، وقدّم خلاصات وجداول مقارنة عند الحاجة."
    ),
    PROGRAMMER(
        id = "programmer",
        labelAr = "مهندس برمجيات ووكيل",
        promptInstruction = "فكّر كمهندس برمجيات ووكيل مستقل: حلّل المتطلبات، اكتشف الحالات الحرجة والأخطاء المحتملة، وقدّم كوداً نظيفاً كاملاً جاهزاً للتنفيذ."
    ),
    CONCISE(
        id = "concise",
        labelAr = "مختصر وسريع",
        promptInstruction = "أجب بأقصى اختصار ووضوح في نقاط مباشرة مركّزة دون إطالة."
    );

    companion object {
        fun fromId(id: String?): AiPersona =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: DEFAULT
    }
}

enum class AiAgentMode(val id: String) {
    SMART("smart"),
    DEEP_ANALYSIS("deep_analysis"),
    DEEP_SEARCH("deep_search");

    companion object {
        fun fromId(id: String?): AiAgentMode =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: SMART
    }
}

enum class AppFontStyle(val id: String, val labelAr: String) {
    IBM_PLEX_ARABIC("ibm_plex", "الخط العربي الأنيق"),
    SYSTEM_DEFAULT("system", "خط النظام الافتراضي"),
    CUSTOM_FILE("custom", "خط مخصص من الجهاز");

    companion object {
        fun fromId(id: String?): AppFontStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: IBM_PLEX_ARABIC
    }
}

enum class ReasoningEffort(val apiValue: String, val labelAr: String) {
    LOW("low", "منخفض"),
    MEDIUM("medium", "متوسط"),
    HIGH("high", "مرتفع");

    companion object {
        fun fromValue(value: String?): ReasoningEffort =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: HIGH
    }
}

enum class CompletionSoundMode(val id: String) {
    ALTERNATING("alternating"),
    MARIMBA("marimba"),
    VELVET("velvet"),
    CUSTOM("custom"),
    OFF("off");

    companion object {
        fun fromId(id: String?): CompletionSoundMode =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: ALTERNATING
    }
}

data class AppSettings(
    val selectedProvider: AiProvider = AiProvider.GROQ,
    val selectedModelId: String = AiProvider.GROQ.defaultModel,
    val reasoningEffort: ReasoningEffort = ReasoningEffort.HIGH,
    val autoFallback: Boolean = true,
    val colorMode: AppColorMode = AppColorMode.DARK,
    val oledPureBlack: Boolean = true,
    val accentColor: AppAccentColor = AppAccentColor.PURPLE,
    val language: AppLanguage = AppLanguage.ARABIC,
    val fontStyle: AppFontStyle = AppFontStyle.IBM_PLEX_ARABIC,
    val customFontPath: String = "",
    val customFontName: String = "",
    val hapticGlassEnabled: Boolean = true,
    val completionNotifyEnabled: Boolean = true,
    val completionSoundMode: CompletionSoundMode = CompletionSoundMode.ALTERNATING,
    val customSoundPath: String = "",
    val customSoundName: String = "",
    val profileFullName: String = "",
    val profileNickname: String = "",
    val profileAvatarPath: String = "",
    val profileAvatarCleared: Boolean = false,
    val autoSpeakReplies: Boolean = false,
    val autoSendVoice: Boolean = false,
    val saveChatHistory: Boolean = true,
    val autoDeepSearch: Boolean = true,
    val autoMemory: Boolean = true,
    val agentMode: AiAgentMode = AiAgentMode.SMART,
    val customMemory: String = "",
    val systemPrompt: String = DEFAULT_SYSTEM_PROMPT,
    val persona: AiPersona = AiPersona.DEFAULT,
    val todayRequests: Int = 0,
    val dailySoftLimit: Int = 100,
    val totalRequests: Int = 0,
    val autoCheckUpdates: Boolean = true,
    val updateRepo: String = BuildConfig.UPDATE_REPO,
    val userKeys: Map<AiProvider, String> = emptyMap(),
    val liveModels: Map<AiProvider, List<AiModelInfo>> = emptyMap()
) {
    companion object {
        const val PROMPT_REVISION = 2
        const val DEFAULT_SYSTEM_PROMPT =
            """أنت مساعد ذكي سريع ومختصر ومباشر:
1. أجب على قد السؤال بالظبط بأقل عدد كلمات واضح ومفيد — بدون مقدمات طويلة أو حشو أو كلام مكرر.
2. لا تكتب جداول أو مقالات طويلة للأسئلة العادية؛ قدّم فقط النتيجة أو الفكرة المباشرة بإيجاز أنيق.
3. قدّم الشرح المفصل أو الأكواد الكاملة فقط عندما يطلب المستخدم تفصيلاً أو بناء مشروع (وعند بناء صفحة أو أداة ويب اكتبها داخل كتلة ```html واحدة قابلة للتشغيل).
4. إذا احتجت معلومة حديثة من الويب ولم تُرفق نتائج بعد، ابدأ بـ [SEARCH: استعلام البحث الدقيق] فقط بدون نص إضافي.
5. أجب بنفس لغة رسالة المستخدم."""
    }
}

class SettingsManager(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val crypto = KeyStoreCrypto(appContext)
    var onSyncedSettingsChanged: (() -> Unit)? = null

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun loadSettings(): AppSettings {
        val provider = AiProvider.fromId(prefs.getString(KEY_PROVIDER, AiProvider.GROQ.id))
        val rawModelId = prefs.getString(KEY_MODEL, provider.defaultModel) ?: provider.defaultModel
        val modelId = when (rawModelId) {
            "meta-llama/llama-4-scout-17b-16e-instruct",
            "meta-llama/llama-4-maverick-17b-128e-instruct" -> {
                prefs.edit().putString(KEY_MODEL, "qwen/qwen3.8-27b").apply()
                "qwen/qwen3.8-27b"
            }
            "qwen/qwen3.8-27b:free" -> {
                prefs.edit().putString(KEY_MODEL, "openrouter/free").apply()
                "openrouter/free"
            }
            else -> rawModelId
        }
        val effort = ReasoningEffort.fromValue(prefs.getString(KEY_EFFORT, ReasoningEffort.HIGH.apiValue))
        val language = AppLanguage.fromId(prefs.getString(KEY_LANGUAGE, AppLanguage.ARABIC.id))
        val customFontPath = prefs.getString(KEY_CUSTOM_FONT_PATH, "") ?: ""
        val customFontExists = customFontPath.isNotBlank() && File(customFontPath).isFile
        var fontStyle = AppFontStyle.fromId(prefs.getString(KEY_FONT_STYLE, AppFontStyle.IBM_PLEX_ARABIC.id))
        if (fontStyle == AppFontStyle.CUSTOM_FILE && !customFontExists) {
            fontStyle = AppFontStyle.IBM_PLEX_ARABIC
        }
        val customSoundPath = prefs.getString(KEY_CUSTOM_SOUND_PATH, "") ?: ""
        val customSoundExists = customSoundPath.isNotBlank() && File(customSoundPath).isFile
        var soundMode = CompletionSoundMode.fromId(prefs.getString(KEY_COMPLETION_SOUND_MODE, CompletionSoundMode.ALTERNATING.id))
        if (soundMode == CompletionSoundMode.CUSTOM && !customSoundExists) {
            soundMode = CompletionSoundMode.ALTERNATING
        }
        val avatarPath = prefs.getString(KEY_PROFILE_AVATAR_PATH, "") ?: ""
        val avatarExists = avatarPath.isNotBlank() && File(avatarPath).isFile

        val keys = AiProvider.entries.associateWith { p ->
            crypto.getDecryptedString("api_keys_${p.id}")
        }
        val cachedModels = loadCachedModels()
        val todayStr = LocalDate.now().toString()
        val storedDate = prefs.getString(KEY_USAGE_DATE, "") ?: ""
        val todayRequests = if (storedDate == todayStr) {
            prefs.getInt(KEY_TODAY_REQUESTS, 0)
        } else {
            prefs.edit()
                .putString(KEY_USAGE_DATE, todayStr)
                .putInt(KEY_TODAY_REQUESTS, 0)
                .apply()
            0
        }

        val storedPromptRevision = prefs.getInt(KEY_PROMPT_REVISION, 0)
        val rawPrompt = prefs.getString(KEY_SYSTEM_PROMPT, null)
        val resolvedPrompt = if (storedPromptRevision < AppSettings.PROMPT_REVISION) {
            prefs.edit()
                .putString(KEY_SYSTEM_PROMPT, AppSettings.DEFAULT_SYSTEM_PROMPT)
                .putInt(KEY_PROMPT_REVISION, AppSettings.PROMPT_REVISION)
                .apply()
            AppSettings.DEFAULT_SYSTEM_PROMPT
        } else {
            rawPrompt?.takeIf { it.isNotBlank() } ?: AppSettings.DEFAULT_SYSTEM_PROMPT
        }

        return AppSettings(
            selectedProvider = provider,
            selectedModelId = modelId,
            reasoningEffort = effort,
            autoFallback = prefs.getBoolean(KEY_AUTO_FALLBACK, true),
            colorMode = AppColorMode.fromId(prefs.getString(KEY_COLOR_MODE, AppColorMode.DARK.id)),
            oledPureBlack = prefs.getBoolean(KEY_OLED_BLACK, true),
            accentColor = AppAccentColor.fromId(prefs.getString(KEY_ACCENT_COLOR, AppAccentColor.PURPLE.id)),
            language = language,
            fontStyle = fontStyle,
            customFontPath = if (customFontExists) customFontPath else "",
            customFontName = if (customFontExists) (prefs.getString(KEY_CUSTOM_FONT_NAME, "") ?: "") else "",
            hapticGlassEnabled = prefs.getBoolean(KEY_HAPTIC_GLASS, true),
            completionNotifyEnabled = prefs.getBoolean(KEY_COMPLETION_NOTIFY, true),
            completionSoundMode = soundMode,
            customSoundPath = if (customSoundExists) customSoundPath else "",
            customSoundName = if (customSoundExists) (prefs.getString(KEY_CUSTOM_SOUND_NAME, "") ?: "") else "",
            profileFullName = prefs.getString(KEY_PROFILE_FULL_NAME, "") ?: "",
            profileNickname = prefs.getString(KEY_PROFILE_NICKNAME, "") ?: "",
            profileAvatarPath = if (avatarExists) avatarPath else "",
            profileAvatarCleared = prefs.getBoolean(KEY_PROFILE_AVATAR_CLEARED, false),
            autoSpeakReplies = prefs.getBoolean(KEY_AUTO_SPEAK, false),
            autoSendVoice = prefs.getBoolean(KEY_AUTO_SEND_VOICE, false),
            saveChatHistory = prefs.getBoolean(KEY_SAVE_HISTORY, true),
            autoDeepSearch = prefs.getBoolean(KEY_AUTO_DEEP_SEARCH, true),
            autoMemory = prefs.getBoolean(KEY_AUTO_MEMORY, true),
            agentMode = AiAgentMode.fromId(prefs.getString(KEY_AGENT_MODE, AiAgentMode.SMART.id)),
            customMemory = prefs.getString(KEY_MEMORY, "") ?: "",
            systemPrompt = resolvedPrompt,
            persona = AiPersona.fromId(prefs.getString(KEY_PERSONA, AiPersona.DEFAULT.id)),
            todayRequests = todayRequests,
            dailySoftLimit = DAILY_SOFT_LIMIT,
            totalRequests = prefs.getInt(KEY_TOTAL_REQUESTS, 0),
            autoCheckUpdates = prefs.getBoolean(KEY_AUTO_CHECK_UPDATES, true),
            updateRepo = prefs.getString(KEY_UPDATE_REPO, BuildConfig.UPDATE_REPO)
                ?.takeIf { it.isNotBlank() } ?: BuildConfig.UPDATE_REPO,
            userKeys = keys,
            liveModels = cachedModels
        )
    }

    fun selectModel(provider: AiProvider, modelId: String) {
        prefs.edit()
            .putString(KEY_PROVIDER, provider.id)
            .putString(KEY_MODEL, modelId)
            .apply()
        _settings.value = _settings.value.copy(
            selectedProvider = provider,
            selectedModelId = modelId
        )
    }

    fun setReasoningEffort(effort: ReasoningEffort) {
        prefs.edit().putString(KEY_EFFORT, effort.apiValue).apply()
        _settings.value = _settings.value.copy(reasoningEffort = effort)
    }

    fun setLanguage(language: AppLanguage) {
        prefs.edit()
            .putString(KEY_LANGUAGE, language.id)
            .putLong(KEY_SETTINGS_UPDATED_AT, System.currentTimeMillis())
            .apply()
        _settings.value = _settings.value.copy(language = language)
        onSyncedSettingsChanged?.invoke()
    }

    fun setAgentMode(mode: AiAgentMode) {
        prefs.edit()
            .putString(KEY_AGENT_MODE, mode.id)
            .putLong(KEY_SETTINGS_UPDATED_AT, System.currentTimeMillis())
            .apply()
        _settings.value = _settings.value.copy(agentMode = mode)
        onSyncedSettingsChanged?.invoke()
    }

    fun setAutoDeepSearch(enabled: Boolean) {
        prefs.edit()
            .putBoolean(KEY_AUTO_DEEP_SEARCH, enabled)
            .putLong(KEY_SETTINGS_UPDATED_AT, System.currentTimeMillis())
            .apply()
        _settings.value = _settings.value.copy(autoDeepSearch = enabled)
        onSyncedSettingsChanged?.invoke()
    }

    fun setAutoMemory(enabled: Boolean) {
        prefs.edit()
            .putBoolean(KEY_AUTO_MEMORY, enabled)
            .putLong(KEY_SETTINGS_UPDATED_AT, System.currentTimeMillis())
            .apply()
        _settings.value = _settings.value.copy(autoMemory = enabled)
        onSyncedSettingsChanged?.invoke()
    }

    fun setHapticGlassEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HAPTIC_GLASS, enabled).apply()
        _settings.value = _settings.value.copy(hapticGlassEnabled = enabled)
    }

    fun setAutoFallback(enabled: Boolean) {
        prefs.edit()
            .putBoolean(KEY_AUTO_FALLBACK, enabled)
            .putLong(KEY_SETTINGS_UPDATED_AT, System.currentTimeMillis())
            .apply()
        _settings.value = _settings.value.copy(autoFallback = enabled)
        onSyncedSettingsChanged?.invoke()
    }

    fun setOledPureBlack(enabled: Boolean) {
        prefs.edit()
            .putBoolean(KEY_OLED_BLACK, enabled)
            .putLong(KEY_SETTINGS_UPDATED_AT, System.currentTimeMillis())
            .apply()
        _settings.value = _settings.value.copy(oledPureBlack = enabled)
        onSyncedSettingsChanged?.invoke()
    }

    fun setColorMode(mode: AppColorMode) {
        prefs.edit()
            .putString(KEY_COLOR_MODE, mode.id)
            .putLong(KEY_SETTINGS_UPDATED_AT, System.currentTimeMillis())
            .apply()
        _settings.value = _settings.value.copy(colorMode = mode)
        onSyncedSettingsChanged?.invoke()
    }

    fun setAccentColor(accent: AppAccentColor) {
        prefs.edit()
            .putString(KEY_ACCENT_COLOR, accent.id)
            .putLong(KEY_SETTINGS_UPDATED_AT, System.currentTimeMillis())
            .apply()
        _settings.value = _settings.value.copy(accentColor = accent)
        onSyncedSettingsChanged?.invoke()
    }

    fun setCompletionNotifyEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_COMPLETION_NOTIFY, enabled).apply()
        _settings.value = _settings.value.copy(completionNotifyEnabled = enabled)
    }

    fun setCompletionSoundMode(mode: CompletionSoundMode) {
        val resolved = if (mode == CompletionSoundMode.CUSTOM &&
            (_settings.value.customSoundPath.isBlank() || !File(_settings.value.customSoundPath).isFile)
        ) {
            CompletionSoundMode.ALTERNATING
        } else {
            mode
        }
        prefs.edit().putString(KEY_COMPLETION_SOUND_MODE, resolved.id).apply()
        _settings.value = _settings.value.copy(completionSoundMode = resolved)
    }

    fun consumeNextAlternatingSoundIndex(): Int {
        val current = prefs.getInt(KEY_ALT_SOUND_CURSOR, 0)
        prefs.edit().putInt(KEY_ALT_SOUND_CURSOR, (current + 1) % 2).apply()
        return current
    }

    fun importCustomSoundFromUri(uri: Uri): Result<String> {
        return runCatching {
            val resolver = appContext.contentResolver
            val displayName = resolveDisplayName(uri) ?: "notification_tone.mp3"
            val ext = displayName.substringAfterLast('.', "mp3").lowercase(Locale.US)
                .takeIf { it.length in 1..6 && it.all(Char::isLetterOrDigit) } ?: "mp3"
            val soundsDir = File(appContext.filesDir, "sounds").apply { mkdirs() }
            val targetFile = File(soundsDir, "custom_completion_${System.currentTimeMillis()}.$ext")

            resolver.openInputStream(uri)?.use { input ->
                targetFile.outputStream().use { output ->
                    val buffer = ByteArray(8192)
                    var total = 0L
                    while (true) {
                        val r = input.read(buffer)
                        if (r <= 0) break
                        total += r
                        require(total <= MAX_CUSTOM_SOUND_BYTES) { "Audio file is too large (max 8 MB)" }
                        output.write(buffer, 0, r)
                    }
                }
            } ?: error("Unable to open selected audio file")

            soundsDir.listFiles()?.forEach { f ->
                if (f.name.startsWith("custom_completion_") && f.absolutePath != targetFile.absolutePath) {
                    f.delete()
                }
            }

            prefs.edit()
                .putString(KEY_CUSTOM_SOUND_PATH, targetFile.absolutePath)
                .putString(KEY_CUSTOM_SOUND_NAME, displayName)
                .putString(KEY_COMPLETION_SOUND_MODE, CompletionSoundMode.CUSTOM.id)
                .apply()

            _settings.value = _settings.value.copy(
                completionSoundMode = CompletionSoundMode.CUSTOM,
                customSoundPath = targetFile.absolutePath,
                customSoundName = displayName
            )
            displayName
        }
    }

    fun saveProfile(
        fullName: String,
        nickname: String,
        instructions: String
    ) {
        val cleanFull = fullName.trim().take(80)
        val cleanNick = nickname.trim().take(48)
        val cleanInst = instructions.trim().take(2000)
        prefs.edit()
            .putString(KEY_PROFILE_FULL_NAME, cleanFull)
            .putString(KEY_PROFILE_NICKNAME, cleanNick)
            .putString(KEY_MEMORY, cleanInst)
            .putLong(KEY_SETTINGS_UPDATED_AT, System.currentTimeMillis())
            .apply()
        _settings.value = _settings.value.copy(
            profileFullName = cleanFull,
            profileNickname = cleanNick,
            customMemory = cleanInst
        )
        onSyncedSettingsChanged?.invoke()
    }

    fun setProfileAvatarFromUri(uri: Uri): Result<String> {
        return runCatching {
            val bitmap = appContext.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it)
            } ?: error("Unable to decode image")
            try {
                saveProfileAvatarBitmap(bitmap)
            } finally {
                bitmap.recycle()
            }
        }
    }

    fun saveProfileAvatarBitmap(source: Bitmap): String {
        val maxSide = 360
        val scale = minOf(maxSide.toFloat() / source.width.coerceAtLeast(1), maxSide.toFloat() / source.height.coerceAtLeast(1), 1f)
        val w = (source.width * scale).toInt().coerceAtLeast(1)
        val h = (source.height * scale).toInt().coerceAtLeast(1)
        val scaled = if (scale < 1f) Bitmap.createScaledBitmap(source, w, h, true) else source

        val avatarsDir = File(appContext.filesDir, "avatars").apply { mkdirs() }
        val targetFile = File(avatarsDir, "profile_${System.currentTimeMillis()}.jpg")
        targetFile.outputStream().use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)
        }
        if (scaled !== source) scaled.recycle()

        avatarsDir.listFiles()?.forEach { f ->
            if (f.name.startsWith("profile_") && f.absolutePath != targetFile.absolutePath) {
                f.delete()
            }
        }

        prefs.edit()
            .putString(KEY_PROFILE_AVATAR_PATH, targetFile.absolutePath)
            .putBoolean(KEY_PROFILE_AVATAR_CLEARED, false)
            .putLong(KEY_SETTINGS_UPDATED_AT, System.currentTimeMillis())
            .apply()
        _settings.value = _settings.value.copy(
            profileAvatarPath = targetFile.absolutePath,
            profileAvatarCleared = false
        )
        onSyncedSettingsChanged?.invoke()
        return targetFile.absolutePath
    }

    fun clearProfileAvatar() {
        File(appContext.filesDir, "avatars").listFiles()?.forEach { it.delete() }
        prefs.edit()
            .remove(KEY_PROFILE_AVATAR_PATH)
            .putBoolean(KEY_PROFILE_AVATAR_CLEARED, true)
            .putLong(KEY_SETTINGS_UPDATED_AT, System.currentTimeMillis())
            .apply()
        _settings.value = _settings.value.copy(
            profileAvatarPath = "",
            profileAvatarCleared = true
        )
        onSyncedSettingsChanged?.invoke()
    }

    fun exportProfileAvatarBase64(): String {
        val path = _settings.value.profileAvatarPath
        if (path.isBlank()) return ""
        val file = File(path)
        if (!file.isFile || file.length() > 80_000L) return ""
        return runCatching {
            Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
        }.getOrDefault("")
    }

    fun restoreProfileAvatarFromBase64(b64: String) {
        if (b64.isBlank()) return
        runCatching {
            val bytes = Base64.decode(b64, Base64.DEFAULT)
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return
            try {
                saveProfileAvatarBitmap(bmp)
            } finally {
                bmp.recycle()
            }
        }
    }

    fun clearLocalProfileOnAccountDeletion() {
        File(appContext.filesDir, "avatars").listFiles()?.forEach { it.delete() }
        prefs.edit()
            .remove(KEY_PROFILE_FULL_NAME)
            .remove(KEY_PROFILE_NICKNAME)
            .remove(KEY_PROFILE_AVATAR_PATH)
            .remove(KEY_PROFILE_AVATAR_CLEARED)
            .remove(KEY_MEMORY)
            .putBoolean(KEY_EXPLICIT_SIGNED_OUT, true)
            .putBoolean(KEY_SIGN_IN_GATE_DISMISSED, true)
            .apply()
        _settings.value = _settings.value.copy(
            profileFullName = "",
            profileNickname = "",
            profileAvatarPath = "",
            profileAvatarCleared = false,
            customMemory = ""
        )
    }

    fun isExplicitSignedOut(): Boolean = prefs.getBoolean(KEY_EXPLICIT_SIGNED_OUT, false)

    fun setExplicitSignedOut(signedOut: Boolean) {
        prefs.edit().putBoolean(KEY_EXPLICIT_SIGNED_OUT, signedOut).apply()
    }

    fun isSignInGateDismissed(): Boolean = prefs.getBoolean(KEY_SIGN_IN_GATE_DISMISSED, false)

    fun setSignInGateDismissed(dismissed: Boolean) {
        prefs.edit().putBoolean(KEY_SIGN_IN_GATE_DISMISSED, dismissed).apply()
    }

    fun setFontStyle(style: AppFontStyle) {
        val resolvedStyle = if (style == AppFontStyle.CUSTOM_FILE &&
            (_settings.value.customFontPath.isBlank() || !File(_settings.value.customFontPath).isFile)
        ) {
            AppFontStyle.IBM_PLEX_ARABIC
        } else {
            style
        }
        prefs.edit()
            .putString(KEY_FONT_STYLE, resolvedStyle.id)
            .putLong(KEY_SETTINGS_UPDATED_AT, System.currentTimeMillis())
            .apply()
        _settings.value = _settings.value.copy(fontStyle = resolvedStyle)
        onSyncedSettingsChanged?.invoke()
    }

    /** Copies and validates a user-chosen TTF/OTF font into app storage so Compose updates live. */
    fun importCustomFontFromUri(uri: Uri): Result<String> {
        return runCatching {
            val resolver = appContext.contentResolver
            val displayName = resolveDisplayName(uri) ?: "custom_font.ttf"
            val fontsDir = File(appContext.filesDir, "fonts").apply { mkdirs() }
            val tempFile = File(fontsDir, "temp_import_font.ttf")

            resolver.openInputStream(uri)?.use { input ->
                tempFile.outputStream().use { output ->
                    val buffer = ByteArray(8192)
                    var totalBytes = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        totalBytes += read
                        require(totalBytes <= MAX_CUSTOM_FONT_BYTES) {
                            "Font file is too large (max 20 MB)"
                        }
                        output.write(buffer, 0, read)
                    }
                }
            } ?: error("Unable to open selected font file")

            if (!hasValidFontHeader(tempFile)) {
                tempFile.delete()
                error("Invalid TTF or OTF font header")
            }

            try {
                Typeface.createFromFile(tempFile)
            } catch (e: Exception) {
                tempFile.delete()
                throw IllegalArgumentException("Corrupted or unsupported font file", e)
            }

            // Unique timestamped path ensures Compose remember(fontStyle, customFontPath) reloads immediately.
            val targetFile = File(fontsDir, "custom_user_font_${System.currentTimeMillis()}.ttf")
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }

            fontsDir.listFiles()?.forEach { file ->
                if (file.name.startsWith("custom_user_font_") && file.absolutePath != targetFile.absolutePath) {
                    file.delete()
                }
            }

            prefs.edit()
                .putString(KEY_CUSTOM_FONT_PATH, targetFile.absolutePath)
                .putString(KEY_CUSTOM_FONT_NAME, displayName)
                .putString(KEY_FONT_STYLE, AppFontStyle.CUSTOM_FILE.id)
                .apply()

            _settings.value = _settings.value.copy(
                fontStyle = AppFontStyle.CUSTOM_FILE,
                customFontPath = targetFile.absolutePath,
                customFontName = displayName
            )
            displayName
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        appContext.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return cursor.getString(idx)?.takeIf { it.isNotBlank() }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
    }

    private fun hasValidFontHeader(file: File): Boolean {
        if (!file.isFile || file.length() < 12) return false
        val header = ByteArray(4)
        file.inputStream().use { input ->
            if (input.read(header) < 4) return false
        }
        val b0 = header[0].toInt() and 0xFF
        val b1 = header[1].toInt() and 0xFF
        val b2 = header[2].toInt() and 0xFF
        val b3 = header[3].toInt() and 0xFF
        val isTtf = b0 == 0x00 && b1 == 0x01 && b2 == 0x00 && b3 == 0x00
        val tag = String(header, Charsets.US_ASCII)
        return isTtf || tag == "OTTO" || tag == "true" || tag == "ttcf"
    }

    fun setAutoSpeakReplies(enabled: Boolean) {
        prefs.edit()
            .putBoolean(KEY_AUTO_SPEAK, enabled)
            .putLong(KEY_SETTINGS_UPDATED_AT, System.currentTimeMillis())
            .apply()
        _settings.value = _settings.value.copy(autoSpeakReplies = enabled)
        onSyncedSettingsChanged?.invoke()
    }

    fun setAutoSendVoice(enabled: Boolean) {
        prefs.edit()
            .putBoolean(KEY_AUTO_SEND_VOICE, enabled)
            .putLong(KEY_SETTINGS_UPDATED_AT, System.currentTimeMillis())
            .apply()
        _settings.value = _settings.value.copy(autoSendVoice = enabled)
        onSyncedSettingsChanged?.invoke()
    }

    fun setSaveChatHistory(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SAVE_HISTORY, enabled).apply()
        _settings.value = _settings.value.copy(saveChatHistory = enabled)
    }

    fun setAutoCheckUpdates(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_CHECK_UPDATES, enabled).apply()
        _settings.value = _settings.value.copy(autoCheckUpdates = enabled)
    }

    fun setUpdateRepo(repo: String) {
        val clean = repo.trim().trim('/').ifBlank { BuildConfig.UPDATE_REPO }
        prefs.edit().putString(KEY_UPDATE_REPO, clean).apply()
        _settings.value = _settings.value.copy(updateRepo = clean)
    }

    fun updateMemoryAndPrompt(memory: String, systemPrompt: String) {
        val cleanPrompt = systemPrompt.ifBlank { AppSettings.DEFAULT_SYSTEM_PROMPT }
        prefs.edit()
            .putString(KEY_MEMORY, memory.trim())
            .putString(KEY_SYSTEM_PROMPT, cleanPrompt.trim())
            .putInt(KEY_PROMPT_REVISION, AppSettings.PROMPT_REVISION)
            .putLong(KEY_SETTINGS_UPDATED_AT, System.currentTimeMillis())
            .apply()
        _settings.value = _settings.value.copy(
            customMemory = memory.trim(),
            systemPrompt = cleanPrompt.trim()
        )
        onSyncedSettingsChanged?.invoke()
    }

    fun appendAutoMemoryFact(fact: String): Boolean {
        val clean = fact.trim().take(240)
        if (clean.isBlank() || !_settings.value.autoMemory) return false
        val currentLines = _settings.value.customMemory
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toMutableList()
        if (currentLines.any { it.equals(clean, ignoreCase = true) || it.contains(clean, ignoreCase = true) }) {
            return false
        }
        currentLines.add("- $clean")
        val updated = currentLines.takeLast(25).joinToString("\n")
        updateMemoryAndPrompt(updated, _settings.value.systemPrompt)
        return true
    }

    fun saveUserApiKeys(provider: AiProvider, rawKeysInput: String) {
        val normalized = rawKeysInput.trim()
        crypto.putEncryptedString("api_keys_${provider.id}", normalized)
        val updated = _settings.value.userKeys.toMutableMap()
        updated[provider] = normalized
        _settings.value = _settings.value.copy(userKeys = updated)
    }

    fun saveLiveModels(provider: AiProvider, models: List<AiModelInfo>) {
        if (models.isEmpty()) return
        val arr = JSONArray()
        models.forEach { m ->
            arr.put(JSONObject().apply {
                put("id", m.id)
                put("label", m.label)
                put("vision", m.supportsVision)
                put("reasoning", m.supportsReasoningEffort)
                put("badge", m.badge)
            })
        }
        prefs.edit().putString("cached_models_${provider.id}", arr.toString()).apply()
        val updated = _settings.value.liveModels.toMutableMap()
        updated[provider] = models
        _settings.value = _settings.value.copy(liveModels = updated)
    }

    private fun loadCachedModels(): Map<AiProvider, List<AiModelInfo>> {
        val result = mutableMapOf<AiProvider, List<AiModelInfo>>()
        for (provider in AiProvider.entries) {
            val raw = prefs.getString("cached_models_${provider.id}", null) ?: continue
            try {
                val arr = JSONArray(raw)
                val list = mutableListOf<AiModelInfo>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val id = obj.optString("id")
                    if (id.isNotBlank()) {
                        list.add(
                            AiModelInfo(
                                id = id,
                                label = obj.optString("label", id),
                                provider = provider,
                                supportsVision = obj.optBoolean("vision", false),
                                supportsReasoningEffort = obj.optBoolean("reasoning", false),
                                badge = obj.optString("badge", "")
                            )
                        )
                    }
                }
                if (list.isNotEmpty()) result[provider] = list
            } catch (_: Exception) {
                // Ignore corrupted cache
            }
        }
        return result
    }

    fun getModelsFor(provider: AiProvider): List<AiModelInfo> {
        return _settings.value.liveModels[provider]?.takeIf { it.isNotEmpty() }
            ?: DefaultModelCatalog.getModelsFor(provider)
    }

    fun getBuiltInSecretRaw(provider: AiProvider): String = when (provider) {
        AiProvider.GROQ -> BuildConfig.GROQ_API_KEY
        AiProvider.OPENROUTER -> BuildConfig.OPENROUTER_API_KEY
        AiProvider.GEMINI -> BuildConfig.GEMINI_API_KEY
        AiProvider.NVIDIA -> BuildConfig.NVIDIA_API_KEY
        AiProvider.ANTIGRAVITY -> ""
    }

    fun hasBuiltInSecret(provider: AiProvider): Boolean =
        parseKeyList(getBuiltInSecretRaw(provider)).isNotEmpty()

    fun getEffectiveKeys(provider: AiProvider): List<String> {
        val userList = parseKeyList(_settings.value.userKeys[provider].orEmpty())
        val builtInList = parseKeyList(getBuiltInSecretRaw(provider))
        return (userList + builtInList).distinct()
    }

    fun getTotalActiveProvidersCount(): Int =
        AiProvider.entries.count { it != AiProvider.ANTIGRAVITY && getEffectiveKeys(it).isNotEmpty() }

    fun getTotalConfiguredKeysCount(): Int =
        AiProvider.entries.filter { it != AiProvider.ANTIGRAVITY }.sumOf { getEffectiveKeys(it).size }

    fun setPersona(persona: AiPersona) {
        prefs.edit()
            .putString(KEY_PERSONA, persona.id)
            .putLong(KEY_SETTINGS_UPDATED_AT, System.currentTimeMillis())
            .apply()
        _settings.value = _settings.value.copy(persona = persona)
        onSyncedSettingsChanged?.invoke()
    }

    fun getSettingsUpdatedAt(): Long = prefs.getLong(KEY_SETTINGS_UPDATED_AT, 0L)

    fun applyCloudSettings(
        customMemory: String,
        systemPrompt: String,
        personaId: String,
        fontStyleId: String,
        oledPureBlack: Boolean,
        autoFallback: Boolean,
        autoSpeakReplies: Boolean,
        autoSendVoice: Boolean,
        languageId: String = "",
        agentModeId: String = "",
        autoDeepSearch: Boolean = true,
        autoMemory: Boolean = true,
        colorModeId: String = "",
        accentColorId: String = "",
        profileFullName: String = "",
        profileNickname: String = "",
        profileAvatarBase64: String = "",
        profileAvatarCleared: Boolean = false,
        cloudUpdatedAt: Long
    ) {
        val current = _settings.value
        val resolvedPersona = AiPersona.fromId(personaId)
        val resolvedLanguage = if (languageId.isNotBlank()) AppLanguage.fromId(languageId) else current.language
        val resolvedAgentMode = if (agentModeId.isNotBlank()) AiAgentMode.fromId(agentModeId) else current.agentMode
        val resolvedColorMode = if (colorModeId.isNotBlank()) AppColorMode.fromId(colorModeId) else current.colorMode
        val resolvedAccent = if (accentColorId.isNotBlank()) AppAccentColor.fromId(accentColorId) else current.accentColor
        val resolvedFont = AppFontStyle.fromId(fontStyleId).let { style ->
            if (style == AppFontStyle.CUSTOM_FILE && current.customFontPath.isBlank()) {
                AppFontStyle.IBM_PLEX_ARABIC
            } else {
                style
            }
        }
        val cleanPrompt = systemPrompt.ifBlank { AppSettings.DEFAULT_SYSTEM_PROMPT }
        val cleanMem = customMemory.ifBlank { current.customMemory }
        val cleanFull = profileFullName.ifBlank { current.profileFullName }
        val cleanNick = profileNickname.ifBlank { current.profileNickname }

        if (profileAvatarCleared) {
            File(appContext.filesDir, "avatars").listFiles()?.forEach { it.delete() }
        } else if (profileAvatarBase64.isNotBlank() && current.profileAvatarPath.isBlank()) {
            runCatching {
                val bytes = Base64.decode(profileAvatarBase64, Base64.DEFAULT)
                val avatarsDir = File(appContext.filesDir, "avatars").apply { mkdirs() }
                val targetFile = File(avatarsDir, "profile_cloud_${System.currentTimeMillis()}.jpg")
                targetFile.writeBytes(bytes)
                prefs.edit().putString(KEY_PROFILE_AVATAR_PATH, targetFile.absolutePath).apply()
            }
        }

        val resolvedAvatarPath = if (profileAvatarCleared) {
            ""
        } else {
            prefs.getString(KEY_PROFILE_AVATAR_PATH, current.profileAvatarPath) ?: current.profileAvatarPath
        }

        prefs.edit()
            .putString(KEY_MEMORY, cleanMem.trim())
            .putString(KEY_SYSTEM_PROMPT, cleanPrompt.trim())
            .putString(KEY_PERSONA, resolvedPersona.id)
            .putString(KEY_LANGUAGE, resolvedLanguage.id)
            .putString(KEY_AGENT_MODE, resolvedAgentMode.id)
            .putBoolean(KEY_AUTO_DEEP_SEARCH, autoDeepSearch)
            .putBoolean(KEY_AUTO_MEMORY, autoMemory)
            .putString(KEY_FONT_STYLE, resolvedFont.id)
            .putString(KEY_COLOR_MODE, resolvedColorMode.id)
            .putString(KEY_ACCENT_COLOR, resolvedAccent.id)
            .putString(KEY_PROFILE_FULL_NAME, cleanFull.trim())
            .putString(KEY_PROFILE_NICKNAME, cleanNick.trim())
            .putBoolean(KEY_PROFILE_AVATAR_CLEARED, profileAvatarCleared)
            .putBoolean(KEY_OLED_BLACK, oledPureBlack)
            .putBoolean(KEY_AUTO_FALLBACK, autoFallback)
            .putBoolean(KEY_AUTO_SPEAK, autoSpeakReplies)
            .putBoolean(KEY_AUTO_SEND_VOICE, autoSendVoice)
            .putLong(KEY_SETTINGS_UPDATED_AT, cloudUpdatedAt)
            .apply()

        _settings.value = _settings.value.copy(
            customMemory = cleanMem.trim(),
            systemPrompt = cleanPrompt.trim(),
            persona = resolvedPersona,
            language = resolvedLanguage,
            agentMode = resolvedAgentMode,
            autoDeepSearch = autoDeepSearch,
            autoMemory = autoMemory,
            fontStyle = resolvedFont,
            colorMode = resolvedColorMode,
            accentColor = resolvedAccent,
            profileFullName = cleanFull.trim(),
            profileNickname = cleanNick.trim(),
            profileAvatarPath = resolvedAvatarPath,
            profileAvatarCleared = profileAvatarCleared,
            oledPureBlack = oledPureBlack,
            autoFallback = autoFallback,
            autoSpeakReplies = autoSpeakReplies,
            autoSendVoice = autoSendVoice
        )
    }

    fun recordAiRequestCompleted() {
        val todayStr = LocalDate.now().toString()
        val storedDate = prefs.getString(KEY_USAGE_DATE, "") ?: ""
        val currentToday = if (storedDate == todayStr) prefs.getInt(KEY_TODAY_REQUESTS, 0) else 0
        val nextToday = currentToday + 1
        val nextTotal = prefs.getInt(KEY_TOTAL_REQUESTS, 0) + 1
        prefs.edit()
            .putString(KEY_USAGE_DATE, todayStr)
            .putInt(KEY_TODAY_REQUESTS, nextToday)
            .putInt(KEY_TOTAL_REQUESTS, nextTotal)
            .apply()
        _settings.value = _settings.value.copy(
            todayRequests = nextToday,
            totalRequests = nextTotal
        )
    }

    fun getFormattedResetDate(language: AppLanguage = _settings.value.language): String {
        val tomorrow = LocalDate.now().plusDays(1)
        val locale = if (language == AppLanguage.ARABIC) Locale.forLanguageTag("ar") else Locale.ENGLISH
        val formatter = DateTimeFormatter.ofPattern("d MMMM yyyy", locale)
        return tomorrow.format(formatter)
    }

    fun checkPostUpdateChangelog(): String? {
        val lastSeen = prefs.getInt(KEY_LAST_SEEN_VERSION_CODE, 0)
        val current = BuildConfig.VERSION_CODE
        if (lastSeen == current) return null
        prefs.edit().putInt(KEY_LAST_SEEN_VERSION_CODE, current).apply()
        if (lastSeen in 1 until current) {
            return BuildConfig.BUILD_CHANGELOG.trim().ifBlank { null }
        }
        return null
    }

    private fun parseKeyList(raw: String): List<String> =
        raw.split('\n', ',', ';', ' ')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

    companion object {
        private const val PREFS_NAME = "mido_ai_settings"
        private const val KEY_PROVIDER = "selected_provider"
        private const val KEY_MODEL = "selected_model"
        private const val KEY_EFFORT = "reasoning_effort"
        private const val KEY_AUTO_FALLBACK = "auto_fallback"
        private const val KEY_COLOR_MODE = "app_color_mode"
        private const val KEY_OLED_BLACK = "oled_pure_black"
        private const val KEY_ACCENT_COLOR = "app_accent_color"
        private const val KEY_LANGUAGE = "app_language"
        private const val KEY_AGENT_MODE = "ai_agent_mode"
        private const val KEY_AUTO_DEEP_SEARCH = "auto_deep_search"
        private const val KEY_AUTO_MEMORY = "auto_memory"
        private const val KEY_HAPTIC_GLASS = "haptic_glass_enabled"
        private const val KEY_COMPLETION_NOTIFY = "completion_notify_enabled"
        private const val KEY_COMPLETION_SOUND_MODE = "completion_sound_mode"
        private const val KEY_CUSTOM_SOUND_PATH = "custom_sound_path"
        private const val KEY_CUSTOM_SOUND_NAME = "custom_sound_name"
        private const val KEY_ALT_SOUND_CURSOR = "alt_sound_cursor"
        private const val MAX_CUSTOM_SOUND_BYTES = 8L * 1024L * 1024L
        private const val KEY_PROFILE_FULL_NAME = "profile_full_name"
        private const val KEY_PROFILE_NICKNAME = "profile_nickname"
        private const val KEY_PROFILE_AVATAR_PATH = "profile_avatar_path"
        private const val KEY_PROFILE_AVATAR_CLEARED = "profile_avatar_cleared"
        private const val KEY_FONT_STYLE = "app_font_style"
        private const val KEY_CUSTOM_FONT_PATH = "custom_font_path"
        private const val KEY_CUSTOM_FONT_NAME = "custom_font_name"
        private const val KEY_AUTO_SPEAK = "auto_speak_replies"
        private const val MAX_CUSTOM_FONT_BYTES = 20L * 1024L * 1024L
        private const val KEY_AUTO_SEND_VOICE = "auto_send_voice"
        private const val KEY_SAVE_HISTORY = "save_chat_history"
        private const val KEY_MEMORY = "custom_memory"
        private const val KEY_SYSTEM_PROMPT = "system_prompt"
        private const val KEY_PROMPT_REVISION = "system_prompt_revision"
        private const val KEY_PERSONA = "ai_persona"
        private const val KEY_USAGE_DATE = "usage_date"
        private const val KEY_TODAY_REQUESTS = "today_requests"
        private const val KEY_TOTAL_REQUESTS = "total_requests"
        private const val DAILY_SOFT_LIMIT = 100
        private const val KEY_AUTO_CHECK_UPDATES = "auto_check_updates"
        private const val KEY_SETTINGS_UPDATED_AT = "settings_updated_at"
        private const val KEY_UPDATE_REPO = "update_repo"
        private const val KEY_LAST_SEEN_VERSION_CODE = "last_seen_version_code"
        private const val KEY_EXPLICIT_SIGNED_OUT = "explicit_signed_out"
        private const val KEY_SIGN_IN_GATE_DISMISSED = "sign_in_gate_dismissed"
    }
}
