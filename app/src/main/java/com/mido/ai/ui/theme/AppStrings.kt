package com.mido.ai.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLanguage(val id: String, val nativeName: String, val isRtl: Boolean) {
    ARABIC("ar", "العربية", true),
    ENGLISH("en", "English", false);

    companion object {
        fun fromId(id: String?): AppLanguage =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: ARABIC
    }
}

interface AppStrings {

    val appDisplayName: String
    val welcomeTitle: String
    val welcomeSuggestions: List<String>
    val askPlaceholder: String
    val menuDesc: String
    val newChatDesc: String
    val moreDesc: String
    val closeDesc: String
    val sendDesc: String
    val stopDesc: String
    val voiceRecordDesc: String
    val attachDesc: String

    // Top Menu
    val menuSettingsKeys: String
    val menuExportChat: String
    val menuNewChat: String
    val menuAboutApp: String
    val toastNoMessagesExport: String
    val exportTitle: String

    // Composer & Search & Agent Modes
    val modeSmart: String
    val modeDeepThink: String
    val modeDeepSearch: String
    val deepSearchChip: String
    val deepSearchSearching: String
    val deepSearchAutoBanner: (Int) -> String
    val memorySavedBanner: (String) -> String
    val preparingAttachment: String
    val recordingHint: String
    val transcribingHint: String
    val cancel: String
    val removeAttachmentDesc: String
    val micPermissionNeeded: String

    // Attachment Sheet (Liquid Glass)
    val attachSheetTitle: String
    val attachCamera: String
    val attachGallery: String
    val attachVideo: String
    val attachPasteTitle: String
    val attachPasteSub: String
    val attachAnyFileTitle: String
    val attachAnyFileSub: String
    val toastNoClipboardImage: String

    // Drawer
    val activeProvidersCount: (Int) -> String
    val searchChatsPlaceholder: String
    val actionAnalyzeImage: String
    val actionPromptLibrary: String
    val actionCustomize: String
    val actionModels: String
    val actionUsageLimits: String
    val actionSettings: String
    val noSearchMatches: String
    val noSavedChats: String
    val showAllChats: String
    val showLessChats: String
    val deleteChatDesc: String
    val newChatPill: String
    val defaultInitials: String

    // Prompt Library
    val promptLibraryTitle: String
    val promptLibraryItems: List<Pair<String, String>>

    // Model Picker Sheet (Compact Liquid Glass, no custom model input)
    val modelPickerTitle: String
    val refreshModels: String
    val thinkingLevelLabel: String
    val autoSwitchLabel: String
    val reasoningLow: String
    val reasoningMedium: String
    val reasoningHigh: String

    // Provider Localized Names & Subtitles
    val providerNames: Map<String, String>
    val providerSubtitles: Map<String, String>
    val modelBadges: Map<String, String>
    val arabicModelNames: Map<String, String>

    // Message Bubble & Markdown & Code Runner
    val thinkingInProgress: String
    val modelThinkingHeader: String
    val writingReply: String
    val copy: String
    val copied: String
    val listen: String
    val stopListen: String
    val regenerate: String
    val runProject: String
    val codeGenericLabel: String
    val verifiedSourcesTitle: String

    // Project Runner Sandbox
    val sandboxTitle: String
    val sandboxMobileView: String
    val sandboxDesktopView: String
    val sandboxRefresh: String
    val sandboxConsole: String
    val sandboxOpenTermux: String
    val sandboxTermuxMissing: String
    val sandboxShareHtml: String

    // Settings Screens
    val pageMain: String
    val pageAccount: String
    val pageCustomize: String
    val pageUsage: String
    val pageGeneral: String
    val pageVoice: String
    val pageProviders: String
    val pageStorage: String
    val pageUpdates: String

    val searchSettingsPlaceholder: String
    val noSettingsFound: (String) -> String
    val accountNotSignedIn: String
    val languageTitle: String
    val currentFontIbm: String
    val currentFontSystem: String
    val currentFontCustom: String
    val navAccount: String
    val navGeneral: String
    val navCustomize: String
    val navUsage: String
    val navUpdates: String
    val navVoice: String
    val navSecurityKeys: String
    val navStorage: String
    val navHistoryData: String

    // General Settings
    val oledBlackTitle: String
    val appFontTitle: String
    val autoSwitchProvidersTitle: String
    val autoDeepSearchTitle: String
    val autoDeepSearchSub: String
    val autoMemoryTitle: String
    val autoMemorySub: String
    val hapticGlassTitle: String

    // Voice Settings
    val autoSpeakTitle: String
    val autoSendVoiceTitle: String

    // Providers Status
    val statusEnabledCount: (Int) -> String
    val statusUserKeyCount: (Int) -> String
    val statusDisabled: String

    // Customize Screen
    val customizePluginsTitle: String
    val customizePluginsValue: (Int) -> String
    val customizeMemoryTitle: String
    val customizeMemoryActive: String
    val customizePersonaTitle: String
    val customizeAgentModeTitle: String
    val customizeThemeOledValueOn: String
    val customizeThemeOledValueOff: String
    val customizeVaultTitle: String
    val customizeVaultCount: (Int) -> String
    val customizeAutoUpdateTitle: String
    val statusOn: String
    val statusOff: String

    // Usage Limits Screen
    val usageAgentHeader: String
    val usageLimitTitle: String
    val usageRemainingPercent: (Int) -> String
    val usageResetInfo: (String, Int, Int) -> String
    val usageFreeProvidersHeader: String
    val usageFreeProvidersDesc: (Int) -> String
    val usageManageKeysTap: String

    // Storage Screen
    val storageSaveHistory: String
    val storageClearAll: String
    val storageClearConfirmTitle: String
    val storageClearConfirmBody: String
    val storageDeleteAllBtn: String

    // Updates Screen & Dialogs
    val updatesAutoCheck: String
    val updatesCheckNow: String
    val updatesChecking: String
    val updatesRepoTitle: String
    val updatesWhatsNew: String
    val updatesUpToDateToast: (String) -> String
    val updatesAvailableTitle: String
    val updatesForcedTitle: String
    val updatesNewVersion: (String) -> String
    val updatesCurrentVersion: (String) -> String
    val updatesWhatsNewHeader: String
    val updatesDownloading: (Int) -> String
    val updatesInstallPermHint: String
    val updatesUpdateNowBtn: String
    val updatesInstallNowBtn: String
    val updatesAllowInstallBtn: String
    val updatesLaterBtn: String
    val updatesDoneTitle: (String) -> String
    val updatesReleaseTitle: (String) -> String
    val updatesAwesomeBtn: String
    val updatesDefaultNotes: String

    // Account Sync Screen
    val cloudUserDefault: String
    val cloudSyncing: String
    val cloudIdleSaved: String
    val cloudBackupTitle: String
    val cloudBackupDesc: String
    val cloudNotConfiguredWarn: String
    val cloudGoogleBtn: String
    val cloudEmailBtn: String
    val cloudSyncNowBtn: String
    val cloudSyncingNowBtn: String
    val cloudSignOutBtn: String
    val cloudWelcomeToast: (String) -> String
    val cloudSignedOutToast: String
    val gateTitle: String
    val gateSubtitle: String
    val gateFeatureBackupTitle: String
    val gateFeatureBackupSub: String
    val gateFeatureRestoreTitle: String
    val gateFeatureRestoreSub: String
    val gateFeatureDevicesTitle: String
    val gateFeatureDevicesSub: String
    val gateSigningInBtn: String
    val gateSkipBtn: String
    val gateFooterNote: String
    val agyInstallSuccess: String
    val agyInstallFailed: String
    val agyHubStartFailed: String
    val agyLoginSuccess: (String) -> String
    val agyLoginFailed: String
    val agySectionTitle: String
    val agySectionDesc: String
    val agyStatusNotInstalled: String
    val agyStatusDownloading: (Int) -> String
    val agyStatusExtracting: String
    val agyStatusInstalled: (String) -> String
    val agyHubOnlineLabel: String
    val agyHubStartingLabel: String
    val agyHubStoppedLabel: String
    val agyInstallBtn: String
    val agyUpdateBtn: String
    val agyStartHubBtn: String
    val agyStopHubBtn: String
    val agyLinkGoogleBtn: String
    val agyLogoutBtn: String
    val agyModelPickerPrompt: String

    // Dialogs & Developer Info
    val devTitle: String
    val devNameLabel: String
    val devNameValue: String
    val devPhoneLabel: String
    val devPhoneValue: String
    val devTelegramLabel: String
    val devTelegramValue: String
    val devCopyPhoneBtn: String
    val devCallBtn: String
    val devOpenTelegramBtn: String
    val devFooterSummary: String
    val devCopiedPhoneToast: String
    val devCopiedTelegramToast: String
    val okBtn: String
    val saveBtn: String
    val closeBtn: String

    // Key Editor, Font, Persona, Memory, Repo, Email Dialogs
    val apiKeyBuiltInSecretBadge: String
    val apiKeyFieldLabel: String
    val apiKeyFieldHint: String
    val apiKeyTestBtn: String
    val apiKeyTesting: String
    val memoryDialogTitle: String
    val memoryFieldLabel: String
    val memoryFieldHint: String
    val systemPromptFieldLabel: String
    val memorySavedToast: String
    val personaDialogTitle: String
    val personaDialogDesc: String
    val personaLabels: Map<String, String>
    val agentModeDialogTitle: String
    val agentModeLabels: Map<String, String>
    val agentModeDescs: Map<String, String>
    val fontDialogTitle: String
    val fontStyleLabels: Map<String, String>
    val fontImportBtn: String
    val fontActivatedToast: (String) -> String
    val fontLoadErrorToast: String
    val repoDialogTitle: String
    val repoFieldLabel: String
    val repoUpdatedToast: String
    val emailAuthSignInTitle: String
    val emailAuthSignUpTitle: String
    val emailAuthLoginTab: String
    val emailAuthCreateTab: String
    val emailAuthNameLabel: String
    val emailAuthEmailLabel: String
    val emailAuthPassLabel: String
    val emailAuthActionLogin: String
    val emailAuthActionCreate: String
    val emailAuthGenericError: String

    // ViewModel Status & Errors
    val bannerChatsCleared: String
    val bannerAttachImageError: String
    val bannerAttachFileError: String
    val bannerRecordingStarted: String
    val bannerMicStartError: String
    val bannerRecordingShort: String
    val bannerTranscribing: String
    val bannerTranscribeFailed: String
    val bannerModelsRefreshed: (Int, String) -> String
    val bannerModelsRefreshFailed: String
    val bannerRepoEmpty: String
    val bannerGithubError: String
    val bannerDownloadError: String
    val bannerSwitchingProvider: (String) -> String
    val bannerFallbackFailed: String
    val bannerNoApiKeys: String

    // v1.0.5 Features: Drawer Recents, Actions, Artifacts, Appearance, Accent, Notifications, Profile, Image Studio
    val drawerRecentsHeader: String
    val drawerViewAll: String
    val drawerShowLess: String
    val drawerDeleteAction: String
    val drawerExportAction: String
    val shareAction: String
    val helpfulAction: String
    val notHelpfulAction: String
    val artifactCodeType: String
    val artifactDocType: String
    val artifactFileType: String
    val artifactLinesCount: (Int) -> String
    val artifactSaveAction: String
    val artifactSavedToast: String
    val colorModeTitle: String
    val colorModeLight: String
    val colorModeDark: String
    val colorModeSystem: String
    val fontStyleRowTitle: String
    val accentColorTitle: String
    val accentColorLabels: Map<String, String>
    val hapticFeedbackLabel: String
    val hapticFeedbackSub: String
    val completionSectionTitle: String
    val completionNotifyTitle: String
    val completionNotifySub: String
    val completionSoundTitle: String
    val completionSoundLabels: Map<String, String>
    val completionPickSoundBtn: String
    val completionTestSoundBtn: String
    val completionCustomSoundPicked: (String) -> String
    val completionNotifyReadyTitle: String
    val profilePageTitle: String
    val profileEditPhotoBtn: String
    val profileChoosePhotoAction: String
    val profileRemovePhotoAction: String
    val profileFullNameLabel: String
    val profileNicknameLabel: String
    val profileNicknamePlaceholder: String
    val profileNicknameHelper: String
    val profileInstructionsTitle: String
    val profileInstructionsPlaceholder: String
    val profileInstructionsHelper: String
    val profileDeleteAccountBtn: String
    val profileDeleteAccountConfirmTitle: String
    val profileDeleteAccountConfirmBody: String
    val profileSavedToast: String
    val profileDeletedToast: String
    val profilePhotoUpdatedToast: String
    val profilePhotoRemovedToast: String
    val imageViewerEditBtn: String
    val imageEditorPinTab: String
    val imageEditorCropTab: String
    val imageEditorRotateBtn: String
    val imageEditorResetCropBtn: String
    val imageEditorPinHint: String
    val imageEditorCommentLabel: (Int) -> String
    val imageEditorCommentPlaceholder: String
    val imageEditorDeletePinDesc: String
    val imageEditorApplyBtn: String
    val imageEditorPinBadgeCount: (Int) -> String
    val imageEditorRatioFree: String
    val queueSendDesc: String
    val queueWindowTitle: (Int) -> String
    val queueOpenPillLabel: (Int) -> String
    val queueHideWindowDesc: String
    val queueClearAll: String
}

val ArStrings: AppStrings = object : AppStrings {

    override val appDisplayName = "ميدو الذكي"

    override val welcomeTitle = "مرحباً"

    override val welcomeSuggestions = listOf(
        "اشرح لي فكرة معقدة ببساطة",
        "صمّم لي أداة ويب تفاعلية",
        "لخّص لي نصاً في نقاط سريعة",
        "ابحث عن أحدث التقنيات اليوم"
    )

    override val askPlaceholder = "اسأل أي شيء..."

    override val menuDesc = "القائمة"

    override val newChatDesc = "محادثة جديدة"

    override val moreDesc = "خيارات إضافية"

    override val closeDesc = "إغلاق"

    override val sendDesc = "إرسال"

    override val stopDesc = "إيقاف"

    override val voiceRecordDesc = "تسجيل صوتي"

    override val attachDesc = "إرفاق ملف أو صورة"


    override val menuSettingsKeys = "الإعدادات والمفاتيح"

    override val menuExportChat = "تصدير المحادثة"

    override val menuNewChat = "محادثة جديدة"

    override val menuAboutApp = "معلومات المطور"

    override val toastNoMessagesExport = "لا توجد رسائل للتصدير بعد"

    override val exportTitle = "مشاركة المحادثة"


    override val modeSmart = "ذكي"

    override val modeDeepThink = "تحليل عميق"

    override val modeDeepSearch = "بحث عميق"

    override val deepSearchChip = "بحث ويب"

    override val deepSearchSearching = "جاري البحث العميق في الويب وتوثيق المصادر..."

    override val deepSearchAutoBanner: (Int) -> String = { count -> "تم البحث التلقائي في $count مصادر حية لتوثيق الإجابة" }

    override val memorySavedBanner: (String) -> String = { fact -> "تم الحفظ في الذاكرة: $fact" }

    override val preparingAttachment = "جاري تجهيز وتحليل المرفق..."

    override val recordingHint = "جاري التسجيل الصوتي... اضغط إرسال أو تم"

    override val transcribingHint = "جاري تحويل الصوت إلى نص بدقة..."

    override val cancel = "إلغاء"

    override val removeAttachmentDesc = "إزالة المرفق"

    override val micPermissionNeeded = "يرجى منح إذن الميكروفون للتسجيل الصوتي"


    override val attachSheetTitle = "إضافة للمحادثة"

    override val attachCamera = "الكاميرا"

    override val attachGallery = "الصور"

    override val attachVideo = "فيديو"

    override val attachPasteTitle = "لصق صورة من الحافظة"

    override val attachPasteSub = "إدراج فوري للصورة المنسوخة مباشرة"

    override val attachAnyFileTitle = "ملف أو مستند أو صوت"

    override val attachAnyFileSub = "يدعم المستندات والملفات المضغوطة والبرمجة والصوتيات"

    override val toastNoClipboardImage = "لا توجد صورة منسوخة في الحافظة حالياً"


    override val activeProvidersCount: (Int) -> String = { n -> "$n مزودين نشطين" }

    override val searchChatsPlaceholder = "بحث في المحادثات..."

    override val actionAnalyzeImage = "تحليل صورة"

    override val actionPromptLibrary = "مكتبة الأوامر"

    override val actionCustomize = "تخصيص الذكاء"

    override val actionModels = "النماذج والمزودين"

    override val actionUsageLimits = "الاستخدام والحدود"

    override val actionSettings = "الإعدادات"

    override val noSearchMatches = "لا توجد محادثات مطابقة"

    override val noSavedChats = "لا توجد محادثات سابقة بعد"

    override val showAllChats = "عرض كل المحادثات..."

    override val showLessChats = "عرض أقل..."

    override val deleteChatDesc = "حذف المحادثة"

    override val newChatPill = "محادثة جديدة"

    override val defaultInitials = "م ذ"


    override val promptLibraryTitle = "مكتبة الأوامر الجاهزة"

    override val promptLibraryItems = listOf(
        "مراجعة وتحسين الكود" to "راجع الكود التالي بدقة، واكتشف أي أخطاء أو ثغرات، وقدّم النسخة المحسنة:\n",
        "بناء مشروع ويب تفاعلي" to "صمّم لي تطبيق ويب تفاعلي متكامل بملف صفحة ويب واحدة يعمل مباشرة:\n",
        "تلخيص شامل ومرتب" to "لخّص الموضوع التالي في جدول مقارنة ونقاط واضحة ومختصرة:\n",
        "تحليل وبحث عميق" to "حلّل الموضوع التالي بعمق مع ذكر أحدث المعلومات والمصادر الموثوقة:\n"
    )


    override val modelPickerTitle = "اختيار النموذج"

    override val refreshModels = "تحديث"

    override val thinkingLevelLabel = "عمق التفكير"

    override val autoSwitchLabel = "تبديل تلقائي عند الامتلاء"

    override val reasoningLow = "سريع"

    override val reasoningMedium = "متوازن"

    override val reasoningHigh = "عميق"


    override val providerNames = mapOf(
        "groq" to "جروك السريع",
        "openrouter" to "أوبن راوتر",
        "gemini" to "جوجل جيميناي",
        "nvidia" to "إنفيديا",
        "antigravity" to "أنتي جرافيتي (جوجل)"
    )

    override val providerSubtitles = mapOf(
        "groq" to "سرعة فائقة واستجابة فورية وتفريغ صوتي دقيق",
        "openrouter" to "تبديل تلقائي بين أقوى النماذج المجانية",
        "gemini" to "تحليل متقدم للصور والملفات وبحث جوجل المباشر",
        "nvidia" to "نماذج تفكير عميق ومعالجة متقدمة مجاناً",
        "antigravity" to "ربط حساب جوجل (Gemini Pro) محلياً عبر agy --hub"
    )

    override val modelBadges = mapOf(
        "الأذكى" to "الأذكى",
        "صور + ذكاء" to "صور + ذكاء",
        "سريع" to "سريع",
        "متوازن" to "متوازن",
        "تلقائي" to "تلقائي",
        "صور" to "صور",
        "ضخم" to "ضخم",
        "متعدد" to "متعدد",
        "بحث ويب" to "بحث ويب",
        "موصى به" to "موصى به",
        "جديد" to "جديد",
        "حد أعلى" to "حد أعلى",
        "مستقر" to "مستقر",
        "تفكير عميق" to "تفكير عميق",
        "مجاني" to "مجاني",
        "ذكي" to "ذكي",
        "Flash" to "فائق السرعة"
    )

    override val arabicModelNames = mapOf(
        "openai/gpt-oss-120b" to "النموذج الذكي ١٢٠ مليار",
        "groq/compound" to "باحث جروك السريع للويب",
        "qwen/qwen3.8-27b" to "كوين ٣.٨ للصور والذكاء",
        "openai/gpt-oss-20b" to "النموذج السريع ٢٠ مليار",
        "llama-3.3-70b-versatile" to "لاما ٣.٣ المتوازن ٧٠ مليار",
        "openrouter/free" to "الموجّه المجاني التلقائي",
        "google/gemma-4-31b-it:free" to "جيما ٤ للصور ٣١ مليار",
        "google/gemma-4-26b-a4b-it:free" to "جيما ٤ السريع للصور",
        "nvidia/nemotron-3.5-super-vl:free" to "نيموترون ٣.٥ للصور والتفكير",
        "nvidia/nemotron-3-ultra-550b-a55b:free" to "نيموترون ٣ العملاق للتفكير",
        "gemini-3.8-flash" to "جيميناي ٣.٨ فائق السرعة",
        "gemini-4-hydrogen" to "جيميناي ٤ المتطور",
        "gemini-3.5-flash-lite" to "جيميناي ٣.٥ الخفيف",
        "meta/llama-3.3-70b-instruct" to "لاما ٣.٣ المستقر",
        "deepseek-ai/deepseek-r1" to "ديب سيك للتفكير العميق",
        "meta/llama-3.2-90b-vision-instruct" to "لاما ٣.٢ للرؤية والصور"
    )


    override val thinkingInProgress = "جاري التحليل والتفكير..."

    override val modelThinkingHeader = "خطوات التحليل والتفكير"

    override val writingReply = "جاري صياغة الرد..."

    override val copy = "نسخ"

    override val copied = "تم النسخ"

    override val listen = "استماع"

    override val stopListen = "إيقاف"

    override val regenerate = "إعادة"

    override val runProject = "تشغيل"

    override val codeGenericLabel = "كود برمجي"

    override val verifiedSourcesTitle = "مصادر البحث الموثقة"


    override val sandboxTitle = "معاينة وتشغيل المشروع"

    override val sandboxMobileView = "موبايل"

    override val sandboxDesktopView = "كمبيوتر"

    override val sandboxRefresh = "تحديث"

    override val sandboxConsole = "سجل الأخطاء والمخرجات"

    override val sandboxOpenTermux = "فتح في تيرموكس"

    override val sandboxTermuxMissing = "تطبيق تيرموكس غير مثبت أو يتطلب صلاحية الأوامر الخارجية"

    override val sandboxShareHtml = "مشاركة الملف"


    override val pageMain = "الإعدادات"

    override val pageAccount = "الحساب والمزامنة السحابية"

    override val pageCustomize = "تخصيص"

    override val pageUsage = "الاستخدام والحدود"

    override val pageGeneral = "عام"

    override val pageVoice = "الصوت"

    override val pageProviders = "المزودين والمفاتيح"

    override val pageStorage = "التخزين والبيانات"

    override val pageUpdates = "التحديثات وما الجديد"


    override val searchSettingsPlaceholder = "البحث في الإعدادات..."

    override val noSettingsFound: (String) -> String = { q -> "لا توجد نتائج مطابقة لـ \"$q\"" }

    override val accountNotSignedIn = "غير مسجل"

    override val languageTitle = "لغة التطبيق"

    override val currentFontIbm = "الخط العربي الأنيق"

    override val currentFontSystem = "خط النظام الافتراضي"

    override val currentFontCustom = "خط مخصص"

    override val navAccount = "الحساب والمزامنة السحابية"

    override val navGeneral = "عام واللغة"

    override val navCustomize = "تخصيص الذكاء والذاكرة"

    override val navUsage = "الاستخدام والحدود"

    override val navUpdates = "التحديثات والإشعارات"

    override val navVoice = "الصوت والنطق"

    override val navSecurityKeys = "الأمان ومفاتيح الربط"

    override val navStorage = "التخزين والسجل"

    override val navHistoryData = "إدارة البيانات والمحادثات"


    override val oledBlackTitle = "مظهر أسود عميق صافي"

    override val appFontTitle = "خط التطبيق"

    override val autoSwitchProvidersTitle = "التبديل التلقائي بين المزودين"

    override val autoDeepSearchTitle = "البحث التلقائي الذكي عند الشك"

    override val autoDeepSearchSub = "يبحث تلقائياً في الويب لو السؤال حديث أو المعلومة قديمة"

    override val autoMemoryTitle = "استنتاج وحفظ الذاكرة تلقائياً"

    override val autoMemorySub = "يتذكر تفاصيلك المهمة وتفضيلاتك عبر المحادثات"

    override val hapticGlassTitle = "ملمس واهتزاز الزجاج السائل"


    override val autoSpeakTitle = "قراءة الردود صوتياً تلقائياً"

    override val autoSendVoiceTitle = "إرسال الرسالة الصوتية فوراً"


    override val statusEnabledCount: (Int) -> String = { n -> "مفعّل ($n)" }

    override val statusUserKeyCount: (Int) -> String = { n -> "مفتاحك ($n)" }

    override val statusDisabled = "غير مفعّل"


    override val customizePluginsTitle = "المزودين المتاحين"

    override val customizePluginsValue: (Int) -> String = { n -> "تم تفعيل $n" }

    override val customizeMemoryTitle = "الذاكرة الدائمة"

    override val customizeMemoryActive = "نشطة"

    override val customizePersonaTitle = "شخصية المساعد"

    override val customizeAgentModeTitle = "نظام التحليل والبحث"

    override val customizeThemeOledValueOn = "مفعّل"

    override val customizeThemeOledValueOff = "ناعم"

    override val customizeVaultTitle = "خزينة المفاتيح"

    override val customizeVaultCount: (Int) -> String = { n -> "$n عناصر" }

    override val customizeAutoUpdateTitle = "التحديث التلقائي"

    override val statusOn = "مفعّل"

    override val statusOff = "متوقف"


    override val usageAgentHeader = "حد الاستخدام الوكيل"

    override val usageLimitTitle = "حد الاستخدام اليومي"

    override val usageRemainingPercent: (Int) -> String = { pct -> "$pct% متبقية" }

    override val usageResetInfo: (String, Int, Int) -> String = { date, today, total -> "يُعاد الضبط $date • ($today طلب اليوم / $total إجمالي)" }

    override val usageFreeProvidersHeader = "توزيع المزودين المجانيين"

    override val usageFreeProvidersDesc: (Int) -> String = { n -> "يعمل التطبيق بالتبديل التلقائي الذكي بين $n مزودين مجانيين عند امتلاء الحد." }

    override val usageManageKeysTap = "اضغط هنا لإدارة أو إضافة مفاتيح إضافية"


    override val storageSaveHistory = "حفظ سجل المحادثات محلياً"

    override val storageClearAll = "مسح جميع المحادثات"

    override val storageClearConfirmTitle = "تأكيد المسح النهائي"

    override val storageClearConfirmBody = "هل أنت متأكد من حذف جميع المحادثات المحفوظة نهائياً؟"

    override val storageDeleteAllBtn = "حذف الكل"


    override val updatesAutoCheck = "فحص التحديثات تلقائياً عند الفتح"

    override val updatesCheckNow = "التحقق من التحديثات الآن"

    override val updatesChecking = "جاري الفحص..."

    override val updatesRepoTitle = "مستودع التحديثات"

    override val updatesWhatsNew = "ما الجديد في هذا الإصدار"

    override val updatesUpToDateToast: (String) -> String = { v -> "أنت على أحدث إصدار حالياً ($v)" }

    override val updatesAvailableTitle = "تحديث جديد متاح"

    override val updatesForcedTitle = "تحديث إلزامي متاح"

    override val updatesNewVersion: (String) -> String = { v -> "الإصدار الجديد: $v" }

    override val updatesCurrentVersion: (String) -> String = { v -> "إصدارك الحالي: $v" }

    override val updatesWhatsNewHeader = "ما الجديد في هذا التحديث:"

    override val updatesDownloading: (Int) -> String = { pct -> "جاري تحميل التحديث... $pct%" }

    override val updatesInstallPermHint = "يرجى السماح بالتثبيت من هذا المصدر لإكمال التحديث."

    override val updatesUpdateNowBtn = "تحديث الآن"

    override val updatesInstallNowBtn = "تثبيت الآن"

    override val updatesAllowInstallBtn = "السماح بالتثبيت"

    override val updatesLaterBtn = "لاحقاً"

    override val updatesDoneTitle: (String) -> String = { v -> "تم التحديث إلى $v" }

    override val updatesReleaseTitle: (String) -> String = { v -> "مميزات الإصدار $v" }

    override val updatesAwesomeBtn = "ممتاز"

    override val updatesDefaultNotes = "تحسينات عامة وأداء أسرع وتصميم محدث"


    override val cloudUserDefault = "مستخدم ميدو الذكي"

    override val cloudSyncing = "جاري المزامنة السحابية..."

    override val cloudIdleSaved = "محادثاتك وذاكرتك محفوظة تلقائياً في السحابة"

    override val cloudBackupTitle = "احفظ محادثاتك وذاكرتك سحابياً"

    override val cloudBackupDesc = "عند مسح التطبيق أو تغيير الهاتف، سجّل دخولك لاستعادة جميع محادثاتك وذاكرتك وإعداداتك فوراً."

    override val cloudNotConfiguredWarn = "المزامنة السحابية غير مربوطة بملف الإعدادات في هذا البناء."

    override val cloudGoogleBtn = "تسجيل الدخول بحساب جوجل"

    override val cloudEmailBtn = "الدخول أو التسجيل بالبريد"

    override val cloudSyncNowBtn = "مزامنة السحابة الآن"

    override val cloudSyncingNowBtn = "جاري المزامنة الآن..."

    override val cloudSignOutBtn = "تسجيل الخروج"

    override val cloudWelcomeToast: (String) -> String = { name -> "أهلاً بك $name" }

    override val cloudSignedOutToast = "تم تسجيل الخروج بنجاح"

    override val gateTitle = "مرحباً بك في Mido AI"

    override val gateSubtitle = "اربط حساب جوجل لحفظ محادثاتك وإعداداتك تلقائياً واسترجاعها مع كل تحديث."

    override val gateFeatureBackupTitle = "مزامنة سحابية فورية"

    override val gateFeatureBackupSub = "احفظ محادثاتك وذاكرتك بأمان في السحابة."

    override val gateFeatureRestoreTitle = "دخول تلقائي بعد التحديث"

    override val gateFeatureRestoreSub = "رجوع فوري لحسابك عند التحديث أو إعادة التثبيت."

    override val gateFeatureDevicesTitle = "ذكاء مجاني وسريع"

    override val gateFeatureDevicesSub = "تجربة متكاملة عبر Groq و OpenRouter و Gemini."

    override val gateSigningInBtn = "جاري تسجيل الدخول..."

    override val gateSkipBtn = "لاحقاً، المتابعة بدون حساب"

    override val gateFooterNote = "يمكنك تسجيل الدخول أو المزامنة في أي وقت من الإعدادات."

    override val agyInstallSuccess = "تم تثبيت محرك Antigravity (agy) بنجاح"

    override val agyInstallFailed = "تعذر تنزيل أو تثبيت Antigravity"

    override val agyHubStartFailed = "تعذر تشغيل خادم Antigravity المحلي"

    override val agyLoginSuccess: (String) -> String = { email ->
        if (email.isBlank()) "تم ربط حساب Antigravity بنجاح" else "تم ربط Antigravity بالحساب: $email"
    }

    override val agyLoginFailed = "تعذر ربط حساب جوجل في Antigravity"

    override val agySectionTitle = "محرك Antigravity (حساب جوجل / Gemini Pro)"

    override val agySectionDesc = "ينزّل أداة Google Antigravity CLI الرسمية (~67 MB) ويشغل agy --hub محلياً لربط حسابك واستخدام نماذجه."

    override val agyStatusNotInstalled = "المحرك غير مثبت بعد"

    override val agyStatusDownloading: (Int) -> String = { pct -> "جاري التنزيل... $pct%" }

    override val agyStatusExtracting = "جاري التحقق والاستخراج..."

    override val agyStatusInstalled: (String) -> String = { ver ->
        if (ver.isBlank()) "مثبت وجاهز" else "مثبت ($ver)"
    }

    override val agyHubOnlineLabel = "الخادم المحلي متصل (13235)"

    override val agyHubStartingLabel = "جاري تشغيل agy --hub..."

    override val agyHubStoppedLabel = "الخادم المحلي متوقف"

    override val agyInstallBtn = "تنزيل وتثبيت محرك Antigravity (~67 MB)"

    override val agyUpdateBtn = "تحديث محرك agy"

    override val agyStartHubBtn = "تشغيل الخادم"

    override val agyStopHubBtn = "إيقاف الخادم"

    override val agyLinkGoogleBtn = "ربط حساب جوجل (Antigravity / Gemini Pro)"

    override val agyLogoutBtn = "فصل حساب Antigravity"

    override val agyModelPickerPrompt = "افتح الإعدادات ← الحساب لتثبيت محرك Antigravity وربط حساب جوجل."


    override val devTitle = "معلومات المطور والتواصل"

    override val devNameLabel = "المطور"

    override val devNameValue = "م. أحمد ميدو"

    override val devPhoneLabel = "الهاتف"

    override val devPhoneValue = "01098909914"

    override val devTelegramLabel = "تليجرام"

    override val devTelegramValue = "@Dev_Mido"

    override val devCopyPhoneBtn = "نسخ الرقم"

    override val devCallBtn = "اتصال"

    override val devOpenTelegramBtn = "فتح تليجرام"

    override val devFooterSummary = "المطور: أحمد ميدو • تليجرام @Dev_Mido"

    override val devCopiedPhoneToast = "تم نسخ رقم الهاتف 01098909914"

    override val devCopiedTelegramToast = "تم نسخ حساب تليجرام @Dev_Mido"

    override val okBtn = "حسناً"

    override val saveBtn = "حفظ"

    override val closeBtn = "إغلاق"


    override val apiKeyBuiltInSecretBadge = "يوجد مفتاح سري مدمج ومفعّل تلقائياً."

    override val apiKeyFieldLabel = "مفاتيحك الإضافية (مفتاح بكل سطر)"

    override val apiKeyFieldHint = "اتركه فارغاً للاعتماد على المفاتيح المدمجة أو أضف مفتاحاً إضافياً..."

    override val apiKeyTestBtn = "اختبار الاتصال"

    override val apiKeyTesting = "جاري الفحص..."

    override val memoryDialogTitle = "الذاكرة والتعليمات الدائمة"

    override val memoryFieldLabel = "الذاكرة المخصصة (تُحفظ لكل المحادثات)"

    override val memoryFieldHint = "مثال: اسمي أحمد، مبرمج أندرويد وبايثون، أفضل الشرح العملي..."

    override val systemPromptFieldLabel = "توجيه النظام الأساسي"

    override val memorySavedToast = "تم حفظ الذاكرة والتعليمات بنجاح"

    override val personaDialogTitle = "شخصية المساعد"

    override val personaDialogDesc = "اختر الأسلوب والشخصية المفضلة للردود."

    override val personaLabels = mapOf(
        "default" to "ذكي متكامل (شامل)",
        "professional" to "احترافي دقيق",
        "programmer" to "مهندس برمجيات ووكيل",
        "concise" to "مختصر ومباشر"
    )

    override val agentModeDialogTitle = "نظام التحليل والبحث"

    override val agentModeLabels = mapOf(
        "smart" to "ذكي تلقائي (يبحث عند الحاجة)",
        "deep_analysis" to "وكيل تحليل عميق (خطوة بخطوة)",
        "deep_search" to "بحث ويب عميق دائم وموثق"
    )

    override val agentModeDescs = mapOf(
        "smart" to "يوازن بين السرعة والتحليل، ويفعّل البحث لو المعلومة حديثة أو فيها أدنى شك.",
        "deep_analysis" to "يحلّل المشكلة مثل الوكلاء المحترفين ويراجع الحلول قبل الرد.",
        "deep_search" to "يبحث في الويب ومصادر متعددة قبل كل رد مع ذكر الروابط."
    )

    override val fontDialogTitle = "خط التطبيق"

    override val fontStyleLabels = mapOf(
        "ibm_plex" to "الخط العربي الأنيق (افتراضي)",
        "system" to "خط النظام الافتراضي",
        "custom" to "خط مخصص من الجهاز"
    )

    override val fontImportBtn = "اختيار ملف خط من الجهاز"

    override val fontActivatedToast: (String) -> String = { name -> "تم تفعيل الخط: $name" }

    override val fontLoadErrorToast = "تعذر قراءة ملف الخط المحدد"

    override val repoDialogTitle = "مستودع التحديثات"

    override val repoFieldLabel = "اسم المستخدم / المستودع"

    override val repoUpdatedToast = "تم تحديث مسار التحديثات"

    override val emailAuthSignInTitle = "تسجيل الدخول بالبريد"

    override val emailAuthSignUpTitle = "إنشاء حساب سحابي جديد"

    override val emailAuthLoginTab = "دخول"

    override val emailAuthCreateTab = "حساب جديد"

    override val emailAuthNameLabel = "الاسم"

    override val emailAuthEmailLabel = "البريد الإلكتروني"

    override val emailAuthPassLabel = "كلمة المرور (٦ أحرف فأكثر)"

    override val emailAuthActionLogin = "دخول"

    override val emailAuthActionCreate = "إنشاء الحساب"

    override val emailAuthGenericError = "تعذر إتمام العملية"


    override val bannerChatsCleared = "تم مسح جميع المحادثات"

    override val bannerAttachImageError = "تعذر قراءة الصورة"

    override val bannerAttachFileError = "تعذر معالجة الملف المرفق"

    override val bannerRecordingStarted = "جاري تسجيل الصوت..."

    override val bannerMicStartError = "تعذر تشغيل الميكروفون"

    override val bannerRecordingShort = "التسجيل قصير جداً"

    override val bannerTranscribing = "جاري تحويل الصوت إلى نص..."

    override val bannerTranscribeFailed = "تعذر تحويل الصوت"

    override val bannerModelsRefreshed: (Int, String) -> String = { n, prov -> "تم تحديث $n نموذج من $prov" }

    override val bannerModelsRefreshFailed = "تعذر تحديث قائمة النماذج"

    override val bannerRepoEmpty = "حدد مسار المستودع أولاً"

    override val bannerGithubError = "تعذر الاتصال بسيرفر التحديثات"

    override val bannerDownloadError = "تعذر تحميل ملف التحديث"

    override val bannerSwitchingProvider: (String) -> String = { prov -> "تم التبديل التلقائي إلى $prov" }

    override val bannerFallbackFailed = "تعذر الحصول على رد من المزودين المتاحين حالياً"

    override val bannerNoApiKeys = "لا توجد مفاتيح مفعلة حالياً، أضف مفتاحاً من الإعدادات ← المزودين والمفاتيح"


    override val drawerRecentsHeader = "الأخيرة"

    override val drawerViewAll = "عرض الكل"

    override val drawerShowLess = "عرض أقل"

    override val drawerDeleteAction = "حذف المحادثة"

    override val drawerExportAction = "مشاركة المحادثة"

    override val shareAction = "مشاركة"

    override val helpfulAction = "رد مفيد"

    override val notHelpfulAction = "غير مفيد"

    override val artifactCodeType = "كود"

    override val artifactDocType = "مستند"

    override val artifactFileType = "ملف"

    override val artifactLinesCount: (Int) -> String = { n -> "$n سطر" }

    override val artifactSaveAction = "حفظ ومشاركة"

    override val artifactSavedToast = "تم تجهيز الملف للحفظ والمشاركة"

    override val colorModeTitle = "وضع الألوان"

    override val colorModeLight = "فاتح"

    override val colorModeDark = "داكن"

    override val colorModeSystem = "النظام"

    override val fontStyleRowTitle = "نوع الخط"

    override val accentColorTitle = "لون التمييز"

    override val accentColorLabels = mapOf(
        "blue" to "أزرق",
        "cyan" to "سماوي",
        "green" to "أخضر",
        "lime" to "أخضر ليموني",
        "yellow" to "أصفر",
        "orange" to "برتقالي",
        "pink" to "وردي",
        "orchid" to "أرجواني ناعم",
        "purple" to "أرجواني",
        "white" to "أبيض"
    )

    override val hapticFeedbackLabel = "الاهتزاز اللمسي"

    override val hapticFeedbackSub = "اهتزاز خفيف أثناء الكتابة والضغطات"

    override val completionSectionTitle = "الإشعارات والأصوات"

    override val completionNotifyTitle = "إشعار انتهاء الرد"

    override val completionNotifySub = "إرسال إشعار بملخص سريع جداً فور انتهاء الذكاء"

    override val completionSoundTitle = "صوت الإشعار"

    override val completionSoundLabels = mapOf(
        "alternating" to "تبديل (3 و 4 مرة ومرة)",
        "marimba" to "ماريمبا دافية (3)",
        "velvet" to "وتر ذكي ناعم (4)",
        "custom" to "صوت مخصص من الجهاز",
        "off" to "صامت"
    )

    override val completionPickSoundBtn = "اختيار نغمة من الجهاز"

    override val completionTestSoundBtn = "تجربة الصوت"

    override val completionCustomSoundPicked: (String) -> String = { name -> "تم تفعيل النغمة: $name" }

    override val completionNotifyReadyTitle = "انتهى ميدو الذكي ✨"

    override val profilePageTitle = "الملف الشخصي"

    override val profileEditPhotoBtn = "تعديل الصورة"

    override val profileChoosePhotoAction = "اختيار صورة جديدة"

    override val profileRemovePhotoAction = "حذف الصورة"

    override val profileFullNameLabel = "الاسم الكامل"

    override val profileNicknameLabel = "الاسم المفضل"

    override val profileNicknamePlaceholder = "اختر اسمك المفضل"

    override val profileNicknameHelper = "سيتحدث معك ميدو الذكي باسمك المفضل."

    override val profileInstructionsTitle = "التعليمات"

    override val profileInstructionsPlaceholder = "كيف تفضل أن يرد عليك ميدو الذكي؟"

    override val profileInstructionsHelper = "ستُطبق تفضيلاتك على جميع المحادثات."

    override val profileDeleteAccountBtn = "حذف الحساب"

    override val profileDeleteAccountConfirmTitle = "تأكيد حذف الحساب؟"

    override val profileDeleteAccountConfirmBody = "سيتم مسح بيانات حسابك السحابي وإعداداتك المحلية نهائياً ولا يمكن التراجع."

    override val profileSavedToast = "تم حفظ الملف الشخصي"

    override val profileDeletedToast = "تم حذف الحساب ومسح البيانات"

    override val profilePhotoUpdatedToast = "تم تحديث الصورة الشخصية"

    override val profilePhotoRemovedToast = "تم حذف الصورة الشخصية"

    override val imageViewerEditBtn = "تعديل ومنشن"

    override val imageEditorPinTab = "منشن على الصورة"

    override val imageEditorCropTab = "قص وتعديل"

    override val imageEditorRotateBtn = "تدوير 90°"

    override val imageEditorResetCropBtn = "استعادة الأصل"

    override val imageEditorPinHint = "اضغط على أي مكان في الصورة لإضافة تعليق"

    override val imageEditorCommentLabel: (Int) -> String = { n -> "تعليق النقطة #$n" }

    override val imageEditorCommentPlaceholder = "اكتب سؤالك أو تعليقك على المكان ده..."

    override val imageEditorDeletePinDesc = "حذف النقطة"

    override val imageEditorApplyBtn = "حفظ وإرفاق"

    override val imageEditorPinBadgeCount: (Int) -> String = { n -> "$n منشن" }

    override val imageEditorRatioFree = "حر"

    override val queueSendDesc = "تعليق للإرسال بعد الرد"

    override val queueWindowTitle: (Int) -> String = { n -> "رسائل معلّقة ($n)" }

    override val queueOpenPillLabel: (Int) -> String = { n -> "$n معلّقة · فتح" }

    override val queueHideWindowDesc = "إغلاق النافذة"

    override val queueClearAll = "مسح الكل"
}

val EnStrings: AppStrings = object : AppStrings {

    override val appDisplayName = "Mido AI"

    override val welcomeTitle = "Welcome"

    override val welcomeSuggestions = listOf(
        "Explain a complex topic simply",
        "Build an interactive web app",
        "Summarize text into clean key points",
        "Search latest updates & news today"
    )

    override val askPlaceholder = "Ask anything..."

    override val menuDesc = "Menu"

    override val newChatDesc = "New chat"

    override val moreDesc = "More options"

    override val closeDesc = "Close"

    override val sendDesc = "Send"

    override val stopDesc = "Stop"

    override val voiceRecordDesc = "Voice input"

    override val attachDesc = "Attach file or photo"


    override val menuSettingsKeys = "Settings & API keys"

    override val menuExportChat = "Export chat"

    override val menuNewChat = "New chat"

    override val menuAboutApp = "About Developer"

    override val toastNoMessagesExport = "No messages to export yet"

    override val exportTitle = "Export Chat"


    override val modeSmart = "Smart"

    override val modeDeepThink = "Deep Analyze"

    override val modeDeepSearch = "Deep Search"

    override val deepSearchChip = "Search"

    override val deepSearchSearching = "Running deep web search & verifying sources..."

    override val deepSearchAutoBanner: (Int) -> String = { count -> "Searched $count live sources to verify answer" }

    override val memorySavedBanner: (String) -> String = { fact -> "Saved to memory: $fact" }

    override val preparingAttachment = "Processing & analyzing attachment..."

    override val recordingHint = "Recording... tap check or send"

    override val transcribingHint = "Transcribing audio with Whisper..."

    override val cancel = "Cancel"

    override val removeAttachmentDesc = "Remove attachment"

    override val micPermissionNeeded = "Microphone permission is required for voice recording"


    override val attachSheetTitle = "Add to Chat"

    override val attachCamera = "Camera"

    override val attachGallery = "Photos"

    override val attachVideo = "Video"

    override val attachPasteTitle = "Paste Image from Clipboard"

    override val attachPasteSub = "Instant import of copied screenshots or photos"

    override val attachAnyFileTitle = "Documents, Code, Audio or ZIP"

    override val attachAnyFileSub = "Supports PDF, Word, Excel, PowerPoint, audio & source code"

    override val toastNoClipboardImage = "No copied image found in clipboard"


    override val activeProvidersCount: (Int) -> String = { n -> "$n active providers" }

    override val searchChatsPlaceholder = "Search chats..."

    override val actionAnalyzeImage = "Analyze Image"

    override val actionPromptLibrary = "Prompt Library"

    override val actionCustomize = "Customize AI"

    override val actionModels = "Models & Providers"

    override val actionUsageLimits = "Usage & Limits"

    override val actionSettings = "Settings"

    override val noSearchMatches = "No matching conversations"

    override val noSavedChats = "No chat history yet"

    override val showAllChats = "See all chats..."

    override val showLessChats = "Show less..."

    override val deleteChatDesc = "Delete chat"

    override val newChatPill = "New Chat"

    override val defaultInitials = "MA"


    override val promptLibraryTitle = "Quick Prompt Library"

    override val promptLibraryItems = listOf(
        "Review & Fix Code" to "Review this code carefully, spot bugs or edge cases, and provide an improved version:\n",
        "Build Live Web App" to "Create a complete, self-contained single-file HTML/CSS/JS interactive web app:\n",
        "Structured Summary" to "Summarize the following clearly using comparison tables and crisp bullet points:\n",
        "Deep Analysis & Search" to "Analyze this topic thoroughly with up-to-date facts and reliable sources:\n"
    )


    override val modelPickerTitle = "Select Model"

    override val refreshModels = "Refresh"

    override val thinkingLevelLabel = "Reasoning"

    override val autoSwitchLabel = "Auto-Fallback on limits"

    override val reasoningLow = "Fast"

    override val reasoningMedium = "Balanced"

    override val reasoningHigh = "Deep"


    override val providerNames = mapOf(
        "groq" to "Groq",
        "openrouter" to "OpenRouter",
        "gemini" to "Google Gemini",
        "nvidia" to "NVIDIA NIM",
        "antigravity" to "Antigravity (Google)"
    )

    override val providerSubtitles = mapOf(
        "groq" to "Ultra-fast inference + Whisper voice transcription",
        "openrouter" to "Automatic routing across free top models",
        "gemini" to "Multimodal vision, PDF & live Google Search grounding",
        "nvidia" to "DeepSeek, Llama & Qwen reasoning models for free",
        "antigravity" to "Local agy --hub with your Google Gemini Pro account"
    )

    override val modelBadges = mapOf(
        "الأذكى" to "Smartest",
        "صور + ذكاء" to "Vision",
        "سريع" to "Fast",
        "متوازن" to "Balanced",
        "تلقائي" to "Auto",
        "صور" to "Vision",
        "ضخم" to "Ultra",
        "متعدد" to "Multi",
        "بحث ويب" to "Web Search",
        "موصى به" to "Recommended",
        "جديد" to "New",
        "حد أعلى" to "High Quota",
        "مستقر" to "Stable",
        "تفكير عميق" to "Reasoning",
        "مجاني" to "Free",
        "ذكي" to "Smart",
        "Flash" to "Flash"
    )

    override val arabicModelNames: Map<String, String> = emptyMap()


    override val thinkingInProgress = "Analyzing & thinking..."

    override val modelThinkingHeader = "Reasoning & Analysis"

    override val writingReply = "Drafting response..."

    override val copy = "Copy"

    override val copied = "Copied"

    override val listen = "Read aloud"

    override val stopListen = "Stop"

    override val regenerate = "Retry"

    override val runProject = "Run"

    override val codeGenericLabel = "code"

    override val verifiedSourcesTitle = "Verified Sources"


    override val sandboxTitle = "Project Live Runner"

    override val sandboxMobileView = "Mobile"

    override val sandboxDesktopView = "Desktop"

    override val sandboxRefresh = "Reload"

    override val sandboxConsole = "Console Output"

    override val sandboxOpenTermux = "Open in Termux"

    override val sandboxTermuxMissing = "Termux is not installed or external command permission is disabled"

    override val sandboxShareHtml = "Share HTML"


    override val pageMain = "Settings"

    override val pageAccount = "Account & Cloud Sync"

    override val pageCustomize = "Customize"

    override val pageUsage = "Usage & Limits"

    override val pageGeneral = "General"

    override val pageVoice = "Voice & Speech"

    override val pageProviders = "Providers & Keys"

    override val pageStorage = "Storage & Data"

    override val pageUpdates = "Updates & Changelog"


    override val searchSettingsPlaceholder = "Search settings..."

    override val noSettingsFound: (String) -> String = { q -> "No matches for \"$q\"" }

    override val accountNotSignedIn = "Not signed in"

    override val languageTitle = "App Language"

    override val currentFontIbm = "IBM Plex Sans"

    override val currentFontSystem = "System Default"

    override val currentFontCustom = "Custom Font"

    override val navAccount = "Account & Cloud Sync"

    override val navGeneral = "General & Language"

    override val navCustomize = "Customize AI & Memory"

    override val navUsage = "Usage & Limits"

    override val navUpdates = "Notifications & Updates"

    override val navVoice = "Voice & Audio"

    override val navSecurityKeys = "Security & API Keys"

    override val navStorage = "Storage & History"

    override val navHistoryData = "Manage Data & Chats"


    override val oledBlackTitle = "Pure OLED Black Theme"

    override val appFontTitle = "App Font"

    override val autoSwitchProvidersTitle = "Auto-Fallback Across Providers"

    override val autoDeepSearchTitle = "Auto Deep Search on Uncertainty"

    override val autoDeepSearchSub = "Automatically searches live web if query is recent or uncertain"

    override val autoMemoryTitle = "Smart Auto-Memory"

    override val autoMemorySub = "Remembers key facts & preferences across chats"

    override val hapticGlassTitle = "Liquid Glass Tactile Haptics"


    override val autoSpeakTitle = "Auto-Read Replies Aloud"

    override val autoSendVoiceTitle = "Auto-Send After Voice Recording"


    override val statusEnabledCount: (Int) -> String = { n -> "Active ($n)" }

    override val statusUserKeyCount: (Int) -> String = { n -> "Added ($n)" }

    override val statusDisabled = "Disabled"


    override val customizePluginsTitle = "Active Providers"

    override val customizePluginsValue: (Int) -> String = { n -> "$n enabled" }

    override val customizeMemoryTitle = "Long-Term Memory"

    override val customizeMemoryActive = "Active"

    override val customizePersonaTitle = "AI Persona"

    override val customizeAgentModeTitle = "Analysis & Search Mode"

    override val customizeThemeOledValueOn = "Pure"

    override val customizeThemeOledValueOff = "Soft"

    override val customizeVaultTitle = "API Keys Vault"

    override val customizeVaultCount: (Int) -> String = { n -> "$n keys" }

    override val customizeAutoUpdateTitle = "Auto Updates"

    override val statusOn = "On"

    override val statusOff = "Off"


    override val usageAgentHeader = "Agent Usage Limit"

    override val usageLimitTitle = "Daily Quota"

    override val usageRemainingPercent: (Int) -> String = { pct -> "$pct% remaining" }

    override val usageResetInfo: (String, Int, Int) -> String = { date, today, total -> "Resets $date • ($today today / $total total)" }

    override val usageFreeProvidersHeader = "Free Provider Pool"

    override val usageFreeProvidersDesc: (Int) -> String = { n -> "Automatically switches across $n free active AI providers if any hits a rate limit." }

    override val usageManageKeysTap = "Tap to manage or add backup API keys"


    override val storageSaveHistory = "Save Chat History Locally"

    override val storageClearAll = "Clear All Conversations"

    override val storageClearConfirmTitle = "Clear All History"

    override val storageClearConfirmBody = "Are you sure you want to permanently delete all saved conversations?"

    override val storageDeleteAllBtn = "Delete All"


    override val updatesAutoCheck = "Check for Updates on Launch"

    override val updatesCheckNow = "Check for Updates Now"

    override val updatesChecking = "Checking..."

    override val updatesRepoTitle = "Update Repository"

    override val updatesWhatsNew = "What's New in This Version"

    override val updatesUpToDateToast: (String) -> String = { v -> "You are on the latest version ($v)" }

    override val updatesAvailableTitle = "Update Available"

    override val updatesForcedTitle = "Required Update Available"

    override val updatesNewVersion: (String) -> String = { v -> "New version: $v" }

    override val updatesCurrentVersion: (String) -> String = { v -> "Current version: $v" }

    override val updatesWhatsNewHeader = "What's new in this update:"

    override val updatesDownloading: (Int) -> String = { pct -> "Downloading update... $pct%" }

    override val updatesInstallPermHint = "Please allow installing from this source to apply the update."

    override val updatesUpdateNowBtn = "Update Now"

    override val updatesInstallNowBtn = "Install Now"

    override val updatesAllowInstallBtn = "Allow Install"

    override val updatesLaterBtn = "Later"

    override val updatesDoneTitle: (String) -> String = { v -> "Updated to $v" }

    override val updatesReleaseTitle: (String) -> String = { v -> "Release $v" }

    override val updatesAwesomeBtn = "Awesome"

    override val updatesDefaultNotes = "General improvements, UI polish, and bug fixes"


    override val cloudUserDefault = "Mido AI User"

    override val cloudSyncing = "Syncing with Cloud..."

    override val cloudIdleSaved = "Chats and memory automatically backed up to Cloud"

    override val cloudBackupTitle = "Keep Chats & Memory Safe Forever"

    override val cloudBackupDesc = "Sign in to automatically restore all conversations, memory, and settings even if you reinstall."

    override val cloudNotConfiguredWarn = "Cloud config is not bundled in this build."

    override val cloudGoogleBtn = "Continue with Google"

    override val cloudEmailBtn = "Sign In or Create with Email"

    override val cloudSyncNowBtn = "Sync Cloud Now"

    override val cloudSyncingNowBtn = "Syncing Now..."

    override val cloudSignOutBtn = "Sign Out"

    override val cloudWelcomeToast: (String) -> String = { name -> "Welcome, $name" }

    override val cloudSignedOutToast = "Signed out successfully"

    override val gateTitle = "Welcome to Mido AI"

    override val gateSubtitle = "Link your Google account to back up chats and settings and restore them automatically across updates."

    override val gateFeatureBackupTitle = "Instant Cloud Sync"

    override val gateFeatureBackupSub = "Keep your conversations and memory safely backed up."

    override val gateFeatureRestoreTitle = "Seamless Update Restore"

    override val gateFeatureRestoreSub = "Reconnect automatically after updates or reinstalls."

    override val gateFeatureDevicesTitle = "Fast & Free Intelligence"

    override val gateFeatureDevicesSub = "Unified access across Groq, OpenRouter, and Gemini."

    override val gateSigningInBtn = "Signing in..."

    override val gateSkipBtn = "Later, continue without account"

    override val gateFooterNote = "You can sign in or sync anytime from Settings."

    override val agyInstallSuccess = "Antigravity CLI (agy) installed successfully"

    override val agyInstallFailed = "Failed to install Antigravity CLI"

    override val agyHubStartFailed = "Failed to start local Antigravity hub"

    override val agyLoginSuccess: (String) -> String = { email ->
        if (email.isBlank()) "Antigravity linked successfully" else "Antigravity linked: $email"
    }

    override val agyLoginFailed = "Failed to sign in with Google for Antigravity"

    override val agySectionTitle = "Antigravity Engine (Google / Gemini Pro)"

    override val agySectionDesc = "Downloads Google's official Antigravity CLI (~67 MB) and runs agy --hub locally to connect your Google account."

    override val agyStatusNotInstalled = "Engine not installed yet"

    override val agyStatusDownloading: (Int) -> String = { pct -> "Downloading... $pct%" }

    override val agyStatusExtracting = "Verifying & extracting..."

    override val agyStatusInstalled: (String) -> String = { ver ->
        if (ver.isBlank()) "Installed & ready" else "Installed ($ver)"
    }

    override val agyHubOnlineLabel = "Local hub online (13235)"

    override val agyHubStartingLabel = "Starting agy --hub..."

    override val agyHubStoppedLabel = "Local hub stopped"

    override val agyInstallBtn = "Download & Install Antigravity (~67 MB)"

    override val agyUpdateBtn = "Update agy CLI"

    override val agyStartHubBtn = "Start Hub"

    override val agyStopHubBtn = "Stop Hub"

    override val agyLinkGoogleBtn = "Connect Google Account (Antigravity / Pro)"

    override val agyLogoutBtn = "Disconnect Antigravity"

    override val agyModelPickerPrompt = "Open Settings → Account to install Antigravity and link your Google account."


    override val devTitle = "About Developer"

    override val devNameLabel = "Developer"

    override val devNameValue = "Eng/AhmedMido"

    override val devPhoneLabel = "Phone"

    override val devPhoneValue = "01098909914"

    override val devTelegramLabel = "Telegram"

    override val devTelegramValue = "@Dev_Mido"

    override val devCopyPhoneBtn = "Copy Phone"

    override val devCallBtn = "Call"

    override val devOpenTelegramBtn = "Open Telegram"

    override val devFooterSummary = "Developer: Eng/AhmedMido • Telegram @Dev_Mido"

    override val devCopiedPhoneToast = "Copied 01098909914"

    override val devCopiedTelegramToast = "Copied @Dev_Mido"

    override val okBtn = "OK"

    override val saveBtn = "Save"

    override val closeBtn = "Close"


    override val apiKeyBuiltInSecretBadge = "Built-in GitHub Secret key is active."

    override val apiKeyFieldLabel = "Backup API Keys (one per line)"

    override val apiKeyFieldHint = "Leave empty to use built-in keys or paste your own..."

    override val apiKeyTestBtn = "Test Connection"

    override val apiKeyTesting = "Testing..."

    override val memoryDialogTitle = "Memory & System Instructions"

    override val memoryFieldLabel = "Custom Memory (persisted across chats)"

    override val memoryFieldHint = "e.g. My name is Ahmed, I build Android/Python apps..."

    override val systemPromptFieldLabel = "System Instructions"

    override val memorySavedToast = "Memory & instructions saved"

    override val personaDialogTitle = "AI Persona"

    override val personaDialogDesc = "Choose the response tone and style."

    override val personaLabels = mapOf(
        "default" to "Smart All-Rounder",
        "professional" to "Executive & Precise",
        "programmer" to "Senior Engineer & Agent",
        "concise" to "Fast & Concise"
    )

    override val agentModeDialogTitle = "Analysis & Search Engine"

    override val agentModeLabels = mapOf(
        "smart" to "Auto Smart (Search on Doubt)",
        "deep_analysis" to "Deep Agent Analysis (Step-by-Step)",
        "deep_search" to "Always Deep Web Search + Citations"
    )

    override val agentModeDescs = mapOf(
        "smart" to "Balances speed with automatic live search whenever recency or uncertainty exists.",
        "deep_analysis" to "Plans, audits edge cases, and synthesizes structured solutions like top coding agents.",
        "deep_search" to "Searches multiple live web sources before every answer with verified citations."
    )

    override val fontDialogTitle = "App Font"

    override val fontStyleLabels = mapOf(
        "ibm_plex" to "IBM Plex Sans (Default)",
        "system" to "System Default",
        "custom" to "Custom Device Font"
    )

    override val fontImportBtn = "Import .ttf / .otf Font File"

    override val fontActivatedToast: (String) -> String = { name -> "Activated font: $name" }

    override val fontLoadErrorToast = "Unable to load selected font file"

    override val repoDialogTitle = "GitHub Update Repository"

    override val repoFieldLabel = "owner/repo"

    override val repoUpdatedToast = "Update repository saved"

    override val emailAuthSignInTitle = "Email Sign In"

    override val emailAuthSignUpTitle = "Create Cloud Account"

    override val emailAuthLoginTab = "Sign In"

    override val emailAuthCreateTab = "Sign Up"

    override val emailAuthNameLabel = "Name"

    override val emailAuthEmailLabel = "Email"

    override val emailAuthPassLabel = "Password (6+ chars)"

    override val emailAuthActionLogin = "Sign In"

    override val emailAuthActionCreate = "Create Account"

    override val emailAuthGenericError = "Unable to complete request"


    override val bannerChatsCleared = "All conversations cleared"

    override val bannerAttachImageError = "Failed to load image"

    override val bannerAttachFileError = "Failed to process attached file"

    override val bannerRecordingStarted = "Recording audio..."

    override val bannerMicStartError = "Failed to start microphone"

    override val bannerRecordingShort = "Recording is too short"

    override val bannerTranscribing = "Transcribing audio..."

    override val bannerTranscribeFailed = "Audio transcription failed"

    override val bannerModelsRefreshed: (Int, String) -> String = { n, prov -> "Updated $n models for $prov" }

    override val bannerModelsRefreshFailed = "Failed to refresh models"

    override val bannerRepoEmpty = "Set repository path first"

    override val bannerGithubError = "Failed to connect to GitHub"

    override val bannerDownloadError = "Failed to download update APK"

    override val bannerSwitchingProvider: (String) -> String = { prov -> "Auto-switched to $prov" }

    override val bannerFallbackFailed = "Unable to get a response from available providers right now"

    override val bannerNoApiKeys = "No active API keys configured. Add a free key in Settings → Providers & Keys."


    override val drawerRecentsHeader = "Recents"

    override val drawerViewAll = "View all"

    override val drawerShowLess = "Show less"

    override val drawerDeleteAction = "Delete chat"

    override val drawerExportAction = "Share chat"

    override val shareAction = "Share"

    override val helpfulAction = "Helpful"

    override val notHelpfulAction = "Not helpful"

    override val artifactCodeType = "Code"

    override val artifactDocType = "Document"

    override val artifactFileType = "File"

    override val artifactLinesCount: (Int) -> String = { n -> "$n lines" }

    override val artifactSaveAction = "Save & Share"

    override val artifactSavedToast = "File ready to share or save"

    override val colorModeTitle = "Color mode"

    override val colorModeLight = "Light"

    override val colorModeDark = "Dark"

    override val colorModeSystem = "System"

    override val fontStyleRowTitle = "Font style"

    override val accentColorTitle = "Accent color"

    override val accentColorLabels = mapOf(
        "blue" to "Blue",
        "cyan" to "Cyan",
        "green" to "Green",
        "lime" to "Lime",
        "yellow" to "Yellow",
        "orange" to "Orange",
        "pink" to "Pink",
        "orchid" to "Orchid",
        "purple" to "Purple",
        "white" to "White"
    )

    override val hapticFeedbackLabel = "Haptic feedback"

    override val hapticFeedbackSub = "Subtle tactile feel on taps and streaming"

    override val completionSectionTitle = "Notifications & Sounds"

    override val completionNotifyTitle = "Completion notification"

    override val completionNotifySub = "Send an ultra-short summary notification when done"

    override val completionSoundTitle = "Completion sound"

    override val completionSoundLabels = mapOf(
        "alternating" to "Alternating (#3 & #4)",
        "marimba" to "Warm Marimba (#3)",
        "velvet" to "Velvet Chime (#4)",
        "custom" to "Custom Audio File",
        "off" to "Silent"
    )

    override val completionPickSoundBtn = "Choose audio from device"

    override val completionTestSoundBtn = "Test Sound"

    override val completionCustomSoundPicked: (String) -> String = { name -> "Selected tone: $name" }

    override val completionNotifyReadyTitle = "Mido AI Finished ✨"

    override val profilePageTitle = "Profile"

    override val profileEditPhotoBtn = "Edit photo"

    override val profileChoosePhotoAction = "Choose new photo"

    override val profileRemovePhotoAction = "Remove photo"

    override val profileFullNameLabel = "Full name"

    override val profileNicknameLabel = "Nickname"

    override val profileNicknamePlaceholder = "Choose your preferred name"

    override val profileNicknameHelper = "Mido AI calls you by your nickname."

    override val profileInstructionsTitle = "Instructions"

    override val profileInstructionsPlaceholder = "How you'd like Mido AI to respond"

    override val profileInstructionsHelper = "Your preferences will apply to all conversations."

    override val profileDeleteAccountBtn = "Delete account"

    override val profileDeleteAccountConfirmTitle = "Delete account?"

    override val profileDeleteAccountConfirmBody = "This removes your cloud backup and resets local profile preferences permanently."

    override val profileSavedToast = "Profile saved"

    override val profileDeletedToast = "Account and local data deleted"

    override val profilePhotoUpdatedToast = "Profile photo updated"

    override val profilePhotoRemovedToast = "Profile photo removed"

    override val imageViewerEditBtn = "Edit & Mention"

    override val imageEditorPinTab = "Pin Mentions"

    override val imageEditorCropTab = "Crop & Rotate"

    override val imageEditorRotateBtn = "Rotate 90°"

    override val imageEditorResetCropBtn = "Reset Crop"

    override val imageEditorPinHint = "Tap anywhere on the image to place a numbered comment"

    override val imageEditorCommentLabel: (Int) -> String = { n -> "Pin #$n comment" }

    override val imageEditorCommentPlaceholder = "Ask or note something about this spot..."

    override val imageEditorDeletePinDesc = "Remove pin"

    override val imageEditorApplyBtn = "Save & Attach"

    override val imageEditorPinBadgeCount: (Int) -> String = { n -> "$n pins" }

    override val imageEditorRatioFree = "Free"

    override val queueSendDesc = "Queue message"

    override val queueWindowTitle: (Int) -> String = { n -> "Queued ($n)" }

    override val queueOpenPillLabel: (Int) -> String = { n -> "$n queued · Open" }

    override val queueHideWindowDesc = "Close queue window"

    override val queueClearAll = "Clear all"
}

fun stringsFor(language: AppLanguage): AppStrings =
    if (language == AppLanguage.ARABIC) ArStrings else EnStrings

val LocalAppStrings = staticCompositionLocalOf { ArStrings }
val LocalHapticGlassEnabled = staticCompositionLocalOf { true }
