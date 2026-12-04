package com.mido.ai.data.remote

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.mido.ai.BuildConfig
import com.mido.ai.data.local.ChatDao
import com.mido.ai.data.local.ConversationEntity
import com.mido.ai.data.local.MessageEntity
import com.mido.ai.data.local.SettingsManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import java.util.concurrent.atomic.AtomicBoolean

data class CloudUserProfile(
    val uid: String,
    val displayName: String,
    val email: String,
    val photoUrl: String
) {
    val initials: String
        get() {
            val words = displayName.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (words.size >= 2) {
                return "${words[0].first().uppercaseChar()}${words[1].first().uppercaseChar()}"
            }
            val seed = (words.firstOrNull() ?: email.substringBefore('@')).trim()
            return if (seed.length >= 2) {
                seed.take(2).uppercase()
            } else {
                seed.ifEmpty { "M" }.uppercase()
            }
        }
}

sealed interface CloudSyncState {
    data object NotConfigured : CloudSyncState
    data object SignedOut : CloudSyncState
    data object Idle : CloudSyncState
    data object Syncing : CloudSyncState
    data class Synced(val message: String) : CloudSyncState
    data class Error(val message: String) : CloudSyncState
}

/** Handles Firebase Auth (Google Credential Manager + Email) and Cloud Firestore two-way sync. */
class CloudSyncManager(
    context: Context,
    private val dao: ChatDao,
    private val settingsManager: SettingsManager
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val syncMutex = Mutex()
    private val silentRestoreAttempted = AtomicBoolean(false)

    val isCloudConfigured: Boolean = FirebaseApp.getApps(appContext).isNotEmpty()

    private val auth: FirebaseAuth? = if (isCloudConfigured) FirebaseAuth.getInstance() else null
    private val firestore: FirebaseFirestore? = if (isCloudConfigured) FirebaseFirestore.getInstance() else null

    private val _currentUser = MutableStateFlow(auth?.currentUser?.toProfile())
    val currentUser: StateFlow<CloudUserProfile?> = _currentUser.asStateFlow()

    private val _syncState = MutableStateFlow<CloudSyncState>(
        when {
            !isCloudConfigured -> CloudSyncState.NotConfigured
            auth?.currentUser == null -> CloudSyncState.SignedOut
            else -> CloudSyncState.Idle
        }
    )
    val syncState: StateFlow<CloudSyncState> = _syncState.asStateFlow()

    private val authStateListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val profile = firebaseAuth.currentUser?.toProfile()
        _currentUser.value = profile
        _syncState.value = when {
            !isCloudConfigured -> CloudSyncState.NotConfigured
            profile == null -> CloudSyncState.SignedOut
            _syncState.value is CloudSyncState.SignedOut -> CloudSyncState.Idle
            else -> _syncState.value
        }
    }

    init {
        auth?.addAuthStateListener(authStateListener)
    }

    fun resolveWebClientId(): String {
        if (BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()) {
            return BuildConfig.GOOGLE_WEB_CLIENT_ID
        }
        val resId = appContext.resources.getIdentifier(
            "default_web_client_id",
            "string",
            appContext.packageName
        )
        return if (resId != 0) appContext.getString(resId).trim() else ""
    }

    private suspend fun requestGoogleId(
        activityContext: Context,
        webClientId: String,
        filterAuthorized: Boolean
    ): GetCredentialResponse {
        val credentialManager = CredentialManager.create(activityContext)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setServerClientId(webClientId)
            .setFilterByAuthorizedAccounts(filterAuthorized)
            .setAutoSelectEnabled(filterAuthorized)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()
        return credentialManager.getCredential(request = request, context = activityContext)
    }

    private suspend fun authenticateWithGoogleResponse(
        firebaseAuth: FirebaseAuth,
        response: GetCredentialResponse
    ): CloudUserProfile {
        val credential = response.credential
        if (credential !is CustomCredential ||
            credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            error("نوع اعتماد جوجل غير مدعوم على هذا الجهاز")
        }

        val googleToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
        val authResult = firebaseAuth.signInWithCredential(
            GoogleAuthProvider.getCredential(googleToken, null)
        ).await()
        val user = authResult.user ?: error("تعذر إتمام تسجيل الدخول بجوجل")
        val profile = user.toProfile()
        settingsManager.setExplicitSignedOut(false)
        settingsManager.setSignInGateDismissed(true)
        _currentUser.value = profile
        _syncState.value = CloudSyncState.Idle
        syncNow()
        return profile
    }

    private tailrec fun Context.findActivity(): android.app.Activity? = when (this) {
        is android.app.Activity -> this
        is android.content.ContextWrapper -> baseContext.findActivity()
        else -> null
    }

    /**
     * Silently restores a previously authorized Google session on app launch (even after reinstall),
     * skipping cleanly if the user explicitly signed out or no authorized credential exists.
     */
    suspend fun trySilentGoogleSignIn(activityContext: Context) {
        val firebaseAuth = auth ?: return
        if (!isCloudConfigured || firebaseAuth.currentUser != null) return
        if (settingsManager.isExplicitSignedOut()) return
        val hostActivity = activityContext.findActivity() ?: return
        if (!silentRestoreAttempted.compareAndSet(false, true)) return

        val webClientId = resolveWebClientId()
        if (webClientId.isBlank()) return

        runCatching {
            val response = requestGoogleId(
                activityContext = hostActivity,
                webClientId = webClientId,
                filterAuthorized = true
            )
            authenticateWithGoogleResponse(firebaseAuth, response)
        }
    }

    suspend fun signInWithGoogle(activityContext: Context): Result<CloudUserProfile> {
        val firebaseAuth = auth ?: return Result.failure(
            IllegalStateException("لم يتم ربط google-services.json في هذا البناء بعد")
        )
        val webClientId = resolveWebClientId()
        if (webClientId.isBlank()) {
            return Result.failure(
                IllegalStateException("أضف GOOGLE_WEB_CLIENT_ID أو فعّل Google Sign-In في Firebase Console")
            )
        }

        val hostActivity = activityContext.findActivity() ?: activityContext
        return runCatching {
            val response = try {
                requestGoogleId(hostActivity, webClientId, filterAuthorized = true)
            } catch (e: GetCredentialException) {
                if (e is NoCredentialException) {
                    requestGoogleId(hostActivity, webClientId, filterAuthorized = false)
                } else {
                    throw e
                }
            }
            authenticateWithGoogleResponse(firebaseAuth, response)
        }.recoverCatching { err ->
            if (err is GetCredentialCancellationException) {
                throw IllegalStateException("تم إلغاء تسجيل الدخول", err)
            }
            throw err
        }
    }

    suspend fun signInWithEmail(email: String, password: String): Result<CloudUserProfile> {
        val firebaseAuth = auth ?: return Result.failure(
            IllegalStateException("لم يتم ربط google-services.json في هذا البناء بعد")
        )
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank() || password.length < 6) {
            return Result.failure(IllegalArgumentException("أدخل بريدا صحيحا وكلمة مرور 6 أحرف على الأقل"))
        }
        return runCatching {
            val res = firebaseAuth.signInWithEmailAndPassword(cleanEmail, password).await()
            val user = res.user ?: error("فشل تسجيل الدخول")
            val profile = user.toProfile()
            settingsManager.setExplicitSignedOut(false)
            settingsManager.setSignInGateDismissed(true)
            _currentUser.value = profile
            _syncState.value = CloudSyncState.Idle
            syncNow()
            profile
        }
    }

    suspend fun registerWithEmail(name: String, email: String, password: String): Result<CloudUserProfile> {
        val firebaseAuth = auth ?: return Result.failure(
            IllegalStateException("لم يتم ربط google-services.json في هذا البناء بعد")
        )
        val cleanEmail = email.trim()
        val cleanName = name.trim()
        if (cleanEmail.isBlank() || password.length < 6) {
            return Result.failure(IllegalArgumentException("أدخل بريدا صحيحا وكلمة مرور 6 أحرف على الأقل"))
        }
        return runCatching {
            val res = firebaseAuth.createUserWithEmailAndPassword(cleanEmail, password).await()
            val user = res.user ?: error("فشل إنشاء الحساب")
            if (cleanName.isNotEmpty()) {
                val updates = UserProfileChangeRequest.Builder()
                    .setDisplayName(cleanName)
                    .build()
                user.updateProfile(updates).await()
            }
            val profile = user.toProfile()
            settingsManager.setExplicitSignedOut(false)
            settingsManager.setSignInGateDismissed(true)
            _currentUser.value = profile
            _syncState.value = CloudSyncState.Idle
            syncNow()
            profile
        }
    }

    suspend fun signOut() {
        settingsManager.setExplicitSignedOut(true)
        settingsManager.setSignInGateDismissed(true)
        auth?.signOut()
        runCatching {
            CredentialManager.create(appContext).clearCredentialState(ClearCredentialStateRequest())
        }
        _currentUser.value = null
        _syncState.value = if (isCloudConfigured) CloudSyncState.SignedOut else CloudSyncState.NotConfigured
    }

    suspend fun deleteAccountAndCloudData(): Result<Unit> = syncMutex.withLock {
        val db = firestore
        val user = auth?.currentUser
        val s = settingsManager.settings.value
        return@withLock runCatching {
            if (db != null && user != null) {
                val uid = user.uid
                runCatching {
                    val convDocs = db.collection("users").document(uid)
                        .collection("conversations").get().await().documents
                    for (doc in convDocs) {
                        doc.reference.delete().await()
                    }
                    db.collection("users").document(uid).delete().await()
                }
                user.delete().await()
            }
            dao.deleteAllConversations()
            settingsManager.clearLocalProfileOnAccountDeletion()
            runCatching {
                CredentialManager.create(appContext).clearCredentialState(ClearCredentialStateRequest())
            }
            _currentUser.value = null
            _syncState.value = if (isCloudConfigured) CloudSyncState.SignedOut else CloudSyncState.NotConfigured
            Unit
        }.recoverCatching { err ->
            val msg = if (err.message?.contains("RECENT_LOGIN", ignoreCase = true) == true ||
                err.javaClass.simpleName.contains("RecentLogin", ignoreCase = true)
            ) {
                if (s.language == com.mido.ai.ui.theme.AppLanguage.ENGLISH) {
                    "For security, please sign in again before deleting your account."
                } else {
                    "لأسباب أمنية، يرجى تسجيل الخروج والدخول مرة أخرى قبل حذف الحساب نهائياً."
                }
            } else {
                err.localizedMessage ?: "Failed to delete account"
            }
            throw IllegalStateException(msg, err)
        }
    }

    fun scheduleAutoSync() {
        if (!isCloudConfigured || auth?.currentUser == null) return
        scope.launch { syncNow() }
    }

    fun schedulePushSettings() {
        val uid = auth?.currentUser?.uid ?: return
        val db = firestore ?: return
        scope.launch {
            runCatching { pushUserSettings(db, uid) }
        }
    }

    fun scheduleConversationPush(conversationId: Long) {
        val uid = auth?.currentUser?.uid ?: return
        val db = firestore ?: return
        scope.launch {
            runCatching {
                val conv = dao.getConversationById(conversationId) ?: return@runCatching
                val msgs = dao.getMessagesSync(conversationId)
                pushSingleConversation(db, uid, conv, msgs)
            }
        }
    }

    fun scheduleConversationDelete(createdAt: Long) {
        val uid = auth?.currentUser?.uid ?: return
        val db = firestore ?: return
        scope.launch {
            runCatching {
                db.collection("users")
                    .document(uid)
                    .collection("conversations")
                    .document(convDocId(createdAt))
                    .set(
                        mapOf(
                            "deleted" to true,
                            "updatedAt" to System.currentTimeMillis()
                        ),
                        SetOptions.merge()
                    )
                    .await()
            }
        }
    }

    fun scheduleDeleteAllConversations() {
        val uid = auth?.currentUser?.uid ?: return
        val db = firestore ?: return
        scope.launch {
            runCatching {
                val snap = db.collection("users")
                    .document(uid)
                    .collection("conversations")
                    .get()
                    .await()
                val now = System.currentTimeMillis()
                for (doc in snap.documents) {
                    doc.reference.set(
                        mapOf("deleted" to true, "updatedAt" to now),
                        SetOptions.merge()
                    ).await()
                }
            }
        }
    }

    /** Performs full two-way sync between local Room/Settings and user's Firestore space. */
    suspend fun syncNow(): Result<String> = syncMutex.withLock {
        val db = firestore
        val firebaseUser = auth?.currentUser
        if (!isCloudConfigured || db == null) {
            _syncState.value = CloudSyncState.NotConfigured
            return@withLock Result.failure(IllegalStateException("السحابة غير مفعلة بعد"))
        }
        if (firebaseUser == null) {
            _syncState.value = CloudSyncState.SignedOut
            return@withLock Result.failure(IllegalStateException("سجل الدخول أولا للمزامنة"))
        }

        _syncState.value = CloudSyncState.Syncing
        val uid = firebaseUser.uid

        return@withLock runCatching {
            // 1. Two-way Settings & Memory sync
            val userDocRef = db.collection("users").document(uid)
            val userSnap = userDocRef.get().await()
            val localUpdatedAt = settingsManager.getSettingsUpdatedAt()
            val cloudUpdatedAt = userSnap.getLong("settingsUpdatedAt") ?: 0L

            if (userSnap.exists() && cloudUpdatedAt > localUpdatedAt) {
                settingsManager.applyCloudSettings(
                    customMemory = userSnap.getString("customMemory") ?: "",
                    systemPrompt = userSnap.getString("systemPrompt") ?: "",
                    personaId = userSnap.getString("personaId") ?: "",
                    fontStyleId = userSnap.getString("fontStyleId") ?: "",
                    oledPureBlack = userSnap.getBoolean("oledPureBlack") ?: true,
                    autoFallback = userSnap.getBoolean("autoFallback") ?: true,
                    autoSpeakReplies = userSnap.getBoolean("autoSpeakReplies") ?: false,
                    autoSendVoice = userSnap.getBoolean("autoSendVoice") ?: false,
                    languageId = userSnap.getString("languageId") ?: "",
                    agentModeId = userSnap.getString("agentModeId") ?: "",
                    autoDeepSearch = userSnap.getBoolean("autoDeepSearch") ?: true,
                    autoMemory = userSnap.getBoolean("autoMemory") ?: true,
                    colorModeId = userSnap.getString("colorModeId") ?: "",
                    accentColorId = userSnap.getString("accentColorId") ?: "",
                    profileFullName = userSnap.getString("profileFullName") ?: "",
                    profileNickname = userSnap.getString("profileNickname") ?: "",
                    profileAvatarBase64 = userSnap.getString("profileAvatarBase64") ?: "",
                    profileAvatarCleared = userSnap.getBoolean("profileAvatarCleared") ?: false,
                    cloudUpdatedAt = cloudUpdatedAt
                )
            } else {
                pushUserSettings(db, uid, firebaseUser)
            }

            // 2. Pull Cloud conversations & merge with local Room DB
            val cloudDocs = userDocRef.collection("conversations").get().await().documents
            val cloudByCreatedAt = mutableMapOf<Long, Pair<Long, Boolean>>()

            for (doc in cloudDocs) {
                val createdAt = doc.getLong("createdAt") ?: continue
                val deleted = doc.getBoolean("deleted") ?: false
                val cloudConvUpdatedAt = doc.getLong("updatedAt") ?: createdAt
                cloudByCreatedAt[createdAt] = cloudConvUpdatedAt to deleted

                if (deleted) continue

                val localExisting = dao.getConversationByCreatedAt(createdAt)
                val cloudTitle = (doc.getString("title") ?: "محادثة مستعادة").ifBlank { "محادثة مستعادة" }
                val cloudProvider = doc.getString("lastProvider") ?: ""
                val cloudModel = doc.getString("lastModel") ?: ""
                @Suppress("UNCHECKED_CAST")
                val rawMsgs = doc.get("messages") as? List<Map<String, Any?>> ?: emptyList()

                if (localExisting == null) {
                    val insertedId = dao.insertConversation(
                        ConversationEntity(
                            title = cloudTitle,
                            createdAt = createdAt,
                            updatedAt = cloudConvUpdatedAt,
                            lastProvider = cloudProvider,
                            lastModel = cloudModel
                        )
                    )
                    for (mMap in rawMsgs) {
                        dao.insertMessage(mapToMessageEntity(insertedId, mMap))
                    }
                } else if (cloudConvUpdatedAt > localExisting.updatedAt) {
                    dao.updateConversation(
                        localExisting.copy(
                            title = cloudTitle,
                            updatedAt = cloudConvUpdatedAt,
                            lastProvider = cloudProvider,
                            lastModel = cloudModel
                        )
                    )
                    val localMsgs = dao.getMessagesSync(localExisting.id)
                    val existingKeys = localMsgs.map { "${it.timestamp}:${it.role}" }.toHashSet()
                    for (mMap in rawMsgs) {
                        val entity = mapToMessageEntity(localExisting.id, mMap)
                        if ("${entity.timestamp}:${entity.role}" !in existingKeys) {
                            dao.insertMessage(entity)
                        }
                    }
                }
            }

            // 3. Push missing or newer local conversations up to Firestore
            val localConvs = dao.getAllConversationsSync()
            for (conv in localConvs) {
                val cloudMeta = cloudByCreatedAt[conv.createdAt]
                val shouldPush = cloudMeta == null || (!cloudMeta.second && conv.updatedAt > cloudMeta.first)
                if (shouldPush) {
                    val msgs = dao.getMessagesSync(conv.id)
                    pushSingleConversation(db, uid, conv, msgs)
                }
            }

            val totalSynced = dao.getAllConversationsSync().size
            val isEn = settingsManager.settings.value.language == com.mido.ai.ui.theme.AppLanguage.ENGLISH
            val msg = if (isEn) {
                "Cloud synced ($totalSynced chats)"
            } else {
                "تمت المزامنة السحابية ($totalSynced محادثة)"
            }
            _syncState.value = CloudSyncState.Synced(msg)
            msg
        }.onFailure { err ->
            val fallbackErr = if (settingsManager.settings.value.language == com.mido.ai.ui.theme.AppLanguage.ENGLISH) {
                "Sync failed"
            } else {
                "تعذر إتمام المزامنة"
            }
            _syncState.value = CloudSyncState.Error(err.localizedMessage ?: fallbackErr)
        }
    }

    private suspend fun pushUserSettings(
        db: FirebaseFirestore,
        uid: String,
        user: FirebaseUser? = auth?.currentUser
    ) {
        val s = settingsManager.settings.value
        val ts = settingsManager.getSettingsUpdatedAt().takeIf { it > 0L } ?: System.currentTimeMillis()
        val data = hashMapOf<String, Any>(
            "displayName" to (user?.displayName ?: ""),
            "email" to (user?.email ?: ""),
            "photoUrl" to (user?.photoUrl?.toString() ?: ""),
            "customMemory" to s.customMemory,
            "systemPrompt" to s.systemPrompt,
            "personaId" to s.persona.id,
            "languageId" to s.language.id,
            "agentModeId" to s.agentMode.id,
            "autoDeepSearch" to s.autoDeepSearch,
            "autoMemory" to s.autoMemory,
            "fontStyleId" to s.fontStyle.id,
            "colorModeId" to s.colorMode.id,
            "accentColorId" to s.accentColor.id,
            "profileFullName" to s.profileFullName,
            "profileNickname" to s.profileNickname,
            "profileAvatarBase64" to (if (s.profileAvatarCleared) "" else settingsManager.exportProfileAvatarBase64()),
            "profileAvatarCleared" to s.profileAvatarCleared,
            "oledPureBlack" to s.oledPureBlack,
            "autoFallback" to s.autoFallback,
            "autoSpeakReplies" to s.autoSpeakReplies,
            "autoSendVoice" to s.autoSendVoice,
            "settingsUpdatedAt" to ts
        )
        db.collection("users").document(uid).set(data, SetOptions.merge()).await()
    }

    private suspend fun pushSingleConversation(
        db: FirebaseFirestore,
        uid: String,
        conv: ConversationEntity,
        messages: List<MessageEntity>
    ) {
        val cleanMsgs = messages
            .filter { !it.isError && (it.content.isNotBlank() || !it.attachmentText.isNullOrBlank()) }
            .takeLast(MAX_CLOUD_MESSAGES_PER_CONV)
            .map { msg ->
                hashMapOf<String, Any>(
                    "role" to msg.role,
                    "content" to msg.content.take(MAX_MSG_TEXT_CHARS),
                    "thinking" to msg.thinking.take(MAX_THINKING_CHARS),
                    "attachmentName" to (msg.attachmentName ?: ""),
                    "attachmentText" to (msg.attachmentText?.take(MAX_ATTACHMENT_CHARS) ?: ""),
                    "modelUsed" to msg.modelUsed,
                    "timestamp" to msg.timestamp,
                    "isError" to msg.isError
                )
            }

        val payload = hashMapOf<String, Any>(
            "title" to conv.title,
            "createdAt" to conv.createdAt,
            "updatedAt" to conv.updatedAt,
            "lastProvider" to conv.lastProvider,
            "lastModel" to conv.lastModel,
            "deleted" to false,
            "messages" to cleanMsgs
        )

        db.collection("users")
            .document(uid)
            .collection("conversations")
            .document(convDocId(conv.createdAt))
            .set(payload, SetOptions.merge())
            .await()
    }

    private fun mapToMessageEntity(conversationId: Long, raw: Map<String, Any?>): MessageEntity {
        val attName = (raw["attachmentName"] as? String)?.takeIf { it.isNotBlank() }
        val attText = (raw["attachmentText"] as? String)?.takeIf { it.isNotBlank() }
        return MessageEntity(
            conversationId = conversationId,
            role = (raw["role"] as? String) ?: "user",
            content = (raw["content"] as? String) ?: "",
            thinking = (raw["thinking"] as? String) ?: "",
            imagePath = null,
            attachmentName = attName,
            attachmentText = attText,
            modelUsed = (raw["modelUsed"] as? String) ?: "",
            timestamp = (raw["timestamp"] as? Number)?.toLong() ?: System.currentTimeMillis(),
            isError = (raw["isError"] as? Boolean) ?: false
        )
    }

    private fun FirebaseUser.toProfile(): CloudUserProfile = CloudUserProfile(
        uid = uid,
        displayName = displayName.orEmpty(),
        email = email.orEmpty(),
        photoUrl = photoUrl?.toString().orEmpty()
    )

    private fun convDocId(createdAt: Long): String = "c_$createdAt"

    companion object {
        private const val MAX_CLOUD_MESSAGES_PER_CONV = 80
        private const val MAX_MSG_TEXT_CHARS = 12000
        private const val MAX_THINKING_CHARS = 4000
        private const val MAX_ATTACHMENT_CHARS = 6000
    }
}
