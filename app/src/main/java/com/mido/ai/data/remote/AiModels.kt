package com.mido.ai.data.remote

import com.mido.ai.ui.theme.AppLanguage
import com.mido.ai.ui.theme.AppStrings

enum class AiProvider(
    val id: String,
    val displayName: String,
    val displayNameAr: String,
    val baseUrl: String,
    val defaultModel: String,
    val visionModel: String,
    val subtitleAr: String
) {
    GROQ(
        id = "groq",
        displayName = "Groq",
        displayNameAr = "جروك السريع",
        baseUrl = "https://api.groq.com/openai/v1",
        defaultModel = "openai/gpt-oss-120b",
        visionModel = "qwen/qwen3.8-27b",
        subtitleAr = "سرعة فائقة + دعم الصوت الذكي + نماذج متعددة"
    ),
    OPENROUTER(
        id = "openrouter",
        displayName = "OpenRouter",
        displayNameAr = "أوبن راوتر",
        baseUrl = "https://openrouter.ai/api/v1",
        defaultModel = "openrouter/free",
        visionModel = "openrouter/free",
        subtitleAr = "راوتر مجاني يبدل تلقائيا بين أفضل الموديلات المجانية"
    ),
    GEMINI(
        id = "gemini",
        displayName = "Google Gemini",
        displayNameAr = "جوجل جيميناي",
        baseUrl = "https://generativelanguage.googleapis.com/v1beta/openai",
        defaultModel = "gemini-3.8-flash",
        visionModel = "gemini-3.8-flash",
        subtitleAr = "ذكاء عالي وتحليل صور وملفات وبحث جوجل مجاناً"
    ),
    NVIDIA(
        id = "nvidia",
        displayName = "NVIDIA NIM",
        displayNameAr = "إنفيديا",
        baseUrl = "https://integrate.api.nvidia.com/v1",
        defaultModel = "meta/llama-3.3-70b-instruct",
        visionModel = "meta/llama-3.2-90b-vision-instruct",
        subtitleAr = "نماذج ديب سيك ولاما وكوين مجانية بدون انتهاء"
    ),
    ANTIGRAVITY(
        id = "antigravity",
        displayName = "Antigravity (Google)",
        displayNameAr = "أنتي جرافيتي (جوجل)",
        baseUrl = "http://127.0.0.1:13235",
        defaultModel = "MODEL_UNSPECIFIED",
        visionModel = "MODEL_UNSPECIFIED",
        subtitleAr = "ربط حساب جوجل (Gemini Pro / Antigravity) محلياً عبر agy"
    );

    fun localizedName(strings: AppStrings): String =
        strings.providerNames[id] ?: displayName

    fun localizedSubtitle(strings: AppStrings): String =
        strings.providerSubtitles[id] ?: subtitleAr

    companion object {
        fun fromId(id: String?): AiProvider =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: GROQ
    }
}

data class AiModelInfo(
    val id: String,
    val label: String,
    val provider: AiProvider,
    val supportsVision: Boolean = false,
    val supportsReasoningEffort: Boolean = false,
    val badge: String = ""
) {
    fun localizedLabel(language: AppLanguage, strings: AppStrings): String {
        if (language != AppLanguage.ARABIC) return label
        strings.arabicModelNames[id]?.let { return it }
        return label
            .replace("openai/", "", ignoreCase = true)
            .replace("google/", "", ignoreCase = true)
            .replace("meta/", "", ignoreCase = true)
            .replace("nvidia/", "", ignoreCase = true)
            .replace("qwen/", "", ignoreCase = true)
            .replace("deepseek-ai/", "", ignoreCase = true)
            .replace(":free", "", ignoreCase = true)
    }

    fun localizedBadge(strings: AppStrings): String {
        if (badge.isBlank()) return ""
        return strings.modelBadges[badge] ?: badge
    }
}

object DefaultModelCatalog {
    fun getModelsFor(provider: AiProvider): List<AiModelInfo> = when (provider) {
        AiProvider.GROQ -> listOf(
            AiModelInfo(
                id = "openai/gpt-oss-120b",
                label = "GPT-OSS 120B",
                provider = AiProvider.GROQ,
                supportsVision = false,
                supportsReasoningEffort = true,
                badge = "الأذكى"
            ),
            AiModelInfo(
                id = "groq/compound",
                label = "Groq Compound Web",
                provider = AiProvider.GROQ,
                supportsVision = false,
                supportsReasoningEffort = false,
                badge = "بحث ويب"
            ),
            AiModelInfo(
                id = "qwen/qwen3.8-27b",
                label = "Qwen 3.8 27B (Vision)",
                provider = AiProvider.GROQ,
                supportsVision = true,
                supportsReasoningEffort = true,
                badge = "صور + ذكاء"
            ),
            AiModelInfo(
                id = "openai/gpt-oss-20b",
                label = "GPT-OSS 20B",
                provider = AiProvider.GROQ,
                supportsVision = false,
                supportsReasoningEffort = true,
                badge = "سريع"
            ),
            AiModelInfo(
                id = "llama-3.3-70b-versatile",
                label = "Llama 3.3 70B",
                provider = AiProvider.GROQ,
                supportsVision = false,
                supportsReasoningEffort = false,
                badge = "متوازن"
            )
        )

        AiProvider.OPENROUTER -> listOf(
            AiModelInfo(
                id = "openrouter/free",
                label = "OpenRouter Free Auto",
                provider = AiProvider.OPENROUTER,
                supportsVision = true,
                supportsReasoningEffort = false,
                badge = "تلقائي"
            ),
            AiModelInfo(
                id = "google/gemma-4-31b-it:free",
                label = "Gemma 4 31B (:free)",
                provider = AiProvider.OPENROUTER,
                supportsVision = true,
                supportsReasoningEffort = false,
                badge = "صور"
            ),
            AiModelInfo(
                id = "google/gemma-4-26b-a4b-it:free",
                label = "Gemma 4 26B (:free)",
                provider = AiProvider.OPENROUTER,
                supportsVision = true,
                supportsReasoningEffort = false,
                badge = "صور سريع"
            ),
            AiModelInfo(
                id = "nvidia/nemotron-3.5-super-vl:free",
                label = "Nemotron 3.5 Super VL (:free)",
                provider = AiProvider.OPENROUTER,
                supportsVision = true,
                supportsReasoningEffort = true,
                badge = "صور + تفكير"
            ),
            AiModelInfo(
                id = "nvidia/nemotron-3-ultra-550b-a55b:free",
                label = "Nemotron 3 Ultra (:free)",
                provider = AiProvider.OPENROUTER,
                supportsVision = false,
                supportsReasoningEffort = true,
                badge = "ضخم"
            )
        )

        AiProvider.GEMINI -> listOf(
            AiModelInfo(
                id = "gemini-3.8-flash",
                label = "Gemini 3.8 Flash",
                provider = AiProvider.GEMINI,
                supportsVision = true,
                supportsReasoningEffort = false,
                badge = "موصى به"
            ),
            AiModelInfo(
                id = "gemini-4-hydrogen",
                label = "Gemini 4 Hydrogen",
                provider = AiProvider.GEMINI,
                supportsVision = true,
                supportsReasoningEffort = false,
                badge = "جديد"
            ),
            AiModelInfo(
                id = "gemini-3.5-flash-lite",
                label = "Gemini 3.5 Flash-Lite",
                provider = AiProvider.GEMINI,
                supportsVision = true,
                supportsReasoningEffort = false,
                badge = "حد أعلى"
            )
        )

        AiProvider.NVIDIA -> listOf(
            AiModelInfo(
                id = "meta/llama-3.3-70b-instruct",
                label = "Llama 3.3 70B",
                provider = AiProvider.NVIDIA,
                supportsVision = false,
                supportsReasoningEffort = false,
                badge = "مستقر"
            ),
            AiModelInfo(
                id = "deepseek-ai/deepseek-r1",
                label = "DeepSeek R1",
                provider = AiProvider.NVIDIA,
                supportsVision = false,
                supportsReasoningEffort = false,
                badge = "تفكير عميق"
            ),
            AiModelInfo(
                id = "meta/llama-3.2-90b-vision-instruct",
                label = "Llama 3.2 90B Vision",
                provider = AiProvider.NVIDIA,
                supportsVision = true,
                supportsReasoningEffort = false,
                badge = "صور"
            )
        )

        AiProvider.ANTIGRAVITY -> listOf(
            AiModelInfo(
                id = "MODEL_UNSPECIFIED",
                label = "Antigravity Auto (Google)",
                provider = AiProvider.ANTIGRAVITY,
                supportsVision = true,
                supportsReasoningEffort = true,
                badge = "تلقائي"
            ),
            AiModelInfo(
                id = "MODEL_GOOGLE_GEMINI_2_5_PRO",
                label = "Gemini 2.5 Pro",
                provider = AiProvider.ANTIGRAVITY,
                supportsVision = true,
                supportsReasoningEffort = true,
                badge = "Pro"
            ),
            AiModelInfo(
                id = "MODEL_GOOGLE_GEMINI_2_5_FLASH",
                label = "Gemini 2.5 Flash",
                provider = AiProvider.ANTIGRAVITY,
                supportsVision = true,
                supportsReasoningEffort = false,
                badge = "Flash"
            )
        )
    }

    fun findModel(provider: AiProvider, modelId: String): AiModelInfo {
        val all = getModelsFor(provider)
        return all.firstOrNull { it.id == modelId } ?: AiModelInfo(
            id = modelId,
            label = modelId.substringAfterLast("/").replace(":free", ""),
            provider = provider,
            supportsVision = guessSupportsVision(provider, modelId),
            supportsReasoningEffort = guessSupportsReasoning(modelId),
            badge = ""
        )
    }

    fun guessSupportsVision(provider: AiProvider, modelId: String): Boolean {
        val lower = modelId.lowercase()
        return provider == AiProvider.GEMINI ||
            provider == AiProvider.ANTIGRAVITY ||
            lower.contains("vision") ||
            lower.contains("vl") ||
            lower.contains("qwen3.8") ||
            lower.contains("omni") ||
            lower.contains("gemma-4") ||
            lower == "openrouter/free"
    }

    fun guessSupportsReasoning(modelId: String): Boolean {
        val lower = modelId.lowercase()
        return lower.contains("gpt-oss") ||
            lower.contains("qwen3") ||
            lower.startsWith("o1") ||
            lower.startsWith("o3")
    }
}
