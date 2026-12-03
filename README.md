# Mido-Ai

تطبيق أندرويد أصلي (**Kotlin + Jetpack Compose**) بواجهة OLED داكنة، يدعم التبديل التلقائي بين مزودي الذكاء الاصطناعي المجانيين (Groq وOpenRouter وGoogle Gemini وNVIDIA NIM) مع دعم الصور والملفات والصوت ونظام تحديث تلقائي من GitHub Releases.

- **المطور:** Eng/AhmedMido
- **رقم التواصل:** 01098909914

## إعداد مفاتيح الـ API عبر GitHub Secrets (لبناء APK شغال تلقائيا)

أضف المفاتيح من:
`Settings -> Secrets and variables -> Actions -> New repository secret`

| Secret Name | الوصف |
| :--- | :--- |
| `GROQ_API_KEY` | مفتاح Groq المجاني (أو عدة مفاتيح مفصولة بفاصلة) |
| `OPENROUTER_API_KEY` | مفتاح OpenRouter المجاني |
| `GEMINI_API_KEY` | مفتاح Google AI Studio (اختياري) |
| `NVIDIA_API_KEY` | مفتاح NVIDIA NIM (اختياري) |
| `GOOGLE_SERVICES_JSON_BASE64` | محتوى ملف `google-services.json` مشفّر Base64 لتفعيل Firebase مجانا |
| `GOOGLE_WEB_CLIENT_ID` | Web Client ID من Google Cloud / Firebase لتسجيل الدخول بجوجل (اختياري إذا كان مدمجا داخل google-services.json) |
| `SIGNING_KEYSTORE_BASE64` | ملف Keystore مشفر Base64 (مطلوب لثبات بصمة SHA-1 لتسجيل جوجل والتحديثات) |
| `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` | بيانات فك وتوقيع ملف Keystore |

## تفعيل المزامنة السحابية وتسجيل الدخول بجوجل مجانا (بدون فيزا)

1. أنشئ مشروعا مجانيا في [Firebase Console](https://console.firebase.google.com) (خطة Spark المجانية بدون بطاقة بنكية).
2. فعّل **Authentication** ← شغّل **Google** و**Email/Password**.
3. أضف تطبيق Android بـ Package Name: `com.mido.ai`، وأضف بصمة **SHA-1** الخاصة بالـ Release Keystore.
4. حمّل ملف `google-services.json` وحوّله لـ Base64 وضعه في GitHub Secret باسم `GOOGLE_SERVICES_JSON_BASE64`.
5. فعّل **Cloud Firestore Database** وضع قواعد الأمان التالية لحماية بيانات كل مستخدم:
```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /users/{userId}/{document=**} {
      allow read, write: if request.auth != null && request.auth.uid == userId;
    }
  }
}
```

## نظام التحديث التلقائي وعرض "ما الجديد" للمستخدمين

1. بمجرد ما تعمل `git push` على `main` (أو Tag جديد `v*`)، ملف [build-apk.yml](.github/workflows/build-apk.yml) يرفع رقم الإصدار تلقائيا، ويبني `Mido-Ai.apk` و`version.json`، وينشر **GitHub Release** جديد تلقائيا.
2. **ملاحظات ما الجديد (`changelog`):**
   - لو عدّلت ملف [RELEASE_NOTES.md](RELEASE_NOTES.md) أو كتبت ملاحظات عند التشغيل اليدوي، تظهر للمستخدمين زي ما كتبتها.
   - لو ما عدلتوش، النظام يجمع تلقائيا كل الـ Commits اللي تمت من آخر إصدار في نقاط واضحة.
   - الملاحظات بتظهر للمستخدم **قبل التحديث** في نافذة التحديث، وكمان **بعد التثبيت** أول ما يفتح الإصدار الجديد (وفي الإعدادات ← **ما الجديد في هذا الإصدار**).
3. **لجعل التحديث إجباريا للكل:** اكتب `[force]` داخل رسالة الـ Commit أو اختر `force_update = true` عند تشغيل الـ Workflow يدويا.
4. **ملاحظة مهمة للتوقيع الثابت:** عشان التحديث يركب فوق النسخة القديمة بدون تعارض، يُنصح بإضافة Keystore ثابت في GitHub Secrets (`SIGNING_KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`).
5. **لو المستودع الرئيسي Private:** أنشئ مستودع صغير Public للـ Releases فقط وضع اسمه في Repository Variable باسم `UPDATE_REPO` (ومعه `RELEASE_TOKEN` في Secrets)، وكودك يفضل Private بينما التحديثات توصل لكل الناس تلقائيا.
