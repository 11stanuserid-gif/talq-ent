package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AccountSnapshot
import com.example.data.local.LocalTalqentStore
import com.example.data.model.AdminLogEntry
import com.example.data.model.AiMessage
import com.example.data.model.AppPreferences
import com.example.data.model.BlockedUser
import com.example.data.model.BroadcastList
import com.example.data.model.CallLog
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.HashAccount
import com.example.data.model.JoinRequest
import com.example.data.model.LinkedDevice
import com.example.data.model.Meeting
import com.example.data.model.ScheduledMessage
import com.example.data.model.StatusPost
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.remote.ApiResult
import com.example.data.remote.BackendAppVersion
import com.example.data.remote.BackendHealth
import com.example.data.remote.FeatureFlags
import com.example.data.remote.LoginApiResult
import com.example.data.remote.TalqentApiClient
import com.example.data.remote.TalqentSocketEvent
import com.example.data.remote.TalqentWebSocketManager
import com.example.data.remote.TwoFactorSetup
import com.example.data.repository.TalqentAiRepository
import com.example.util.BackupCryptoHelper
import com.example.util.timerLabelToMillis
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.security.MessageDigest
import java.util.Locale

private const val TAG = "TalqentVM"
private const val STOP_TIMEOUT = 5000L

class TalqentViewModel(
    private val store: LocalTalqentStore,
    private val aiRepository: TalqentAiRepository,
    private val apiClient: TalqentApiClient = TalqentApiClient()
) : ViewModel() {

    private val wsManager = TalqentWebSocketManager(
        httpClient = apiClient.httpClient,
        onEvent = ::handleSocketEvent
    )

    private val _backendHealth = MutableStateFlow<BackendHealth?>(null)
    val backendHealth: StateFlow<BackendHealth?> = _backendHealth.asStateFlow()

    private val _backendVersion = MutableStateFlow<BackendAppVersion?>(null)
    val backendVersion: StateFlow<BackendAppVersion?> = _backendVersion.asStateFlow()

    private val _checkingUpdate = MutableStateFlow(false)
    val checkingUpdate: StateFlow<Boolean> = _checkingUpdate.asStateFlow()

    private val _autoUpdatePrompt = MutableStateFlow<BackendAppVersion?>(null)
    val autoUpdatePrompt: StateFlow<BackendAppVersion?> = _autoUpdatePrompt.asStateFlow()

    private val _wsConnected = MutableStateFlow(false)
    val wsConnected: StateFlow<Boolean> = _wsConnected.asStateFlow()

    private val _remoteAgentCode = MutableStateFlow<String?>(null)
    val remoteAgentCode: StateFlow<String?> = _remoteAgentCode.asStateFlow()

    private val _featureFlags = MutableStateFlow(FeatureFlags())
    val featureFlags: StateFlow<FeatureFlags> = _featureFlags.asStateFlow()

    private val _twoFactorEnabled = MutableStateFlow(false)
    val twoFactorEnabled: StateFlow<Boolean> = _twoFactorEnabled.asStateFlow()

    private val _twoFactorSetup = MutableStateFlow<TwoFactorSetup?>(null)
    val twoFactorSetup: StateFlow<TwoFactorSetup?> = _twoFactorSetup.asStateFlow()

    private val _twoFactorBackupCodes = MutableStateFlow<List<String>>(emptyList())
    val twoFactorBackupCodes: StateFlow<List<String>> = _twoFactorBackupCodes.asStateFlow()

    private val _twoFactorBusy = MutableStateFlow(false)
    val twoFactorBusy: StateFlow<Boolean> = _twoFactorBusy.asStateFlow()

    private val _twoFactorError = MutableStateFlow<String?>(null)
    val twoFactorError: StateFlow<String?> = _twoFactorError.asStateFlow()

    private val _activeHashId = MutableStateFlow<String?>(null)
    val activeHashId: StateFlow<String?> = _activeHashId.asStateFlow()

    private val _savedAccounts = MutableStateFlow<List<HashAccount>>(emptyList())
    val savedAccounts: StateFlow<List<HashAccount>> = _savedAccounts.asStateFlow()

    private val _snapshot = MutableStateFlow<AccountSnapshot?>(null)

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _aiStreamingText = MutableStateFlow<String?>(null)
    val aiStreamingText: StateFlow<String?> = _aiStreamingText.asStateFlow()

    private val _aiBusy = MutableStateFlow(false)
    val aiBusy: StateFlow<Boolean> = _aiBusy.asStateFlow()

    private val _aiError = MutableStateFlow<String?>(null)
    val aiError: StateFlow<String?> = _aiError.asStateFlow()

    private val _appUnlockedThisSession = MutableStateFlow(false)
    val appUnlockedThisSession: StateFlow<Boolean> = _appUnlockedThisSession.asStateFlow()

    private val _activeCropPhotoLabel = MutableStateFlow("")
    val activeCropPhotoLabel: StateFlow<String> = _activeCropPhotoLabel.asStateFlow()

    private val _activeFilter = MutableStateFlow("all")
    val activeFilter: StateFlow<String> = _activeFilter.asStateFlow()

    private val _lastDeletedMessage = MutableStateFlow<Pair<String, ChatMessage>?>(null)
    val lastDeletedMessage: StateFlow<Pair<String, ChatMessage>?> = _lastDeletedMessage.asStateFlow()

    data class InAppBannerEvent(
        val id: String,
        val conversationId: String,
        val senderTitle: String,
        val preview: String
    )

    private val _inAppBanner = MutableStateFlow<InAppBannerEvent?>(null)
    val inAppBanner: StateFlow<InAppBannerEvent?> = _inAppBanner.asStateFlow()

    private val _chatAiBusy = MutableStateFlow(false)
    val chatAiBusy: StateFlow<Boolean> = _chatAiBusy.asStateFlow()

    private val _chatAiSummary = MutableStateFlow<String?>(null)
    val chatAiSummary: StateFlow<String?> = _chatAiSummary.asStateFlow()

    private val _chatAiSmartReplies = MutableStateFlow<List<String>>(emptyList())
    val chatAiSmartReplies: StateFlow<List<String>> = _chatAiSmartReplies.asStateFlow()

    private val _chatAiTranslation = MutableStateFlow<String?>(null)
    val chatAiTranslation: StateFlow<String?> = _chatAiTranslation.asStateFlow()

    private val _chatAiError = MutableStateFlow<String?>(null)
    val chatAiError: StateFlow<String?> = _chatAiError.asStateFlow()

    val profile: StateFlow<UserProfile> = _snapshot
        .map { it?.profile ?: UserProfile() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), UserProfile())

    val preferences: StateFlow<AppPreferences> = _snapshot
        .map { it?.preferences ?: AppPreferences() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), AppPreferences())

    val conversationsState: StateFlow<UiState<List<Conversation>>> = _snapshot
        .map<AccountSnapshot?, UiState<List<Conversation>>> { snap ->
            if (snap == null) {
                UiState.Loading
            } else {
                val sorted = snap.conversations.sortedWith(
                    compareByDescending<Conversation> { it.pinned }
                        .thenByDescending { it.updatedAtMs }
                )
                UiState.Success(sorted)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), UiState.Loading)

    val scheduledMessages: StateFlow<List<ScheduledMessage>> = _snapshot
        .map { it?.scheduled.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val callLogs: StateFlow<List<CallLog>> = _snapshot
        .map { it?.calls.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val meetings: StateFlow<List<Meeting>> = _snapshot
        .map { it?.meetings.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val statuses: StateFlow<List<StatusPost>> = _snapshot
        .map { it?.statuses.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val broadcasts: StateFlow<List<BroadcastList>> = _snapshot
        .map { it?.broadcasts.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val blockedUsers: StateFlow<List<BlockedUser>> = _snapshot
        .map { it?.blocked.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val devices: StateFlow<List<LinkedDevice>> = _snapshot
        .map { it?.devices.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val joinRequests: StateFlow<List<JoinRequest>> = _snapshot
        .map { it?.joinRequests.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val adminLogs: StateFlow<List<AdminLogEntry>> = _snapshot
        .map { it?.adminLogs.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val aiMessages: StateFlow<List<AiMessage>> = _snapshot
        .map { it?.aiMessages.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val allMessages: StateFlow<List<com.example.data.model.ChatMessage>> = _snapshot
        .map { snap -> snap?.messagesByConv?.values?.flatten().orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    init {
        _savedAccounts.value = store.listAccounts()
        val active = store.getActiveHashId()
        if (active != null && _savedAccounts.value.any { it.hashId.equals(active, true) }) {
            _activeHashId.value = active
            _snapshot.value = store.loadAccountSnapshot(active)
            connectBackendSession(active)
        }
        checkBackendHealth()
        fetchBackendAppVersion()
        fetchFeatureFlags(hash = null)
        // Lightweight sweep loop for disappearing messages
        viewModelScope.launch {
            while (true) {
                delay(2000L)
                purgeExpiredMessages()
            }
        }
    }

    fun checkBackendHealth() {
        viewModelScope.launch {
            when (val res = apiClient.checkHealth()) {
                is ApiResult.Ok -> {
                    _backendHealth.value = res.value
                    Log.d(TAG, "Backend health OK: db=${res.value.db} ms=${res.value.ms}")
                }
                is ApiResult.Err -> {
                    Log.w(TAG, "Backend health check failed: ${res.message}")
                    _backendHealth.value = null
                }
            }
        }
    }

    private fun fetchBackendAppVersion() {
        checkForAppUpdate(manual = false)
    }

    fun checkForAppUpdate(manual: Boolean = false) {
        if (_checkingUpdate.value) return
        _checkingUpdate.value = true
        viewModelScope.launch {
            when (val res = apiClient.getAppVersion()) {
                is ApiResult.Ok -> {
                    _backendVersion.value = res.value
                    val hasPending = res.value.url.isNotBlank() &&
                        res.value.code.toLong() > store.getInstalledVersionCode()
                    if (!hasPending) {
                        _autoUpdatePrompt.value = null
                    } else if (!manual && store.consumeAutoUpdatePrompt(res.value.code)) {
                        _autoUpdatePrompt.value = res.value
                    }
                    if (manual) {
                        val ver = res.value.name.ifBlank { res.value.code.toString() }
                        _toastMessage.value = if (hasPending) {
                            "Update available: v$ver"
                        } else {
                            "You're on the latest version (v$ver)"
                        }
                    }
                }
                is ApiResult.Err -> {
                    if (manual) {
                        _toastMessage.value = "Could not check updates (${res.message})"
                    }
                }
            }
            _checkingUpdate.value = false
        }
    }

    fun dismissAutoUpdatePrompt() {
        _autoUpdatePrompt.value = null
    }

    private fun connectBackendSession(hash: String) {
        if (hash.isBlank()) return
        wsManager.connectUser(hash)
        syncRemoteChats(hash)
        syncDeviceAndSecurityState(hash)
        fetchFeatureFlags(hash)
        fetchTwoFactorStatus(hash)
    }

    fun fetchFeatureFlags(hash: String? = _activeHashId.value) {
        viewModelScope.launch {
            when (val res = apiClient.getFeatureFlags(hash)) {
                is ApiResult.Ok -> _featureFlags.value = res.value
                is ApiResult.Err -> Log.d(TAG, "Feature flags fetch skipped: ${res.message}")
            }
        }
    }

    fun fetchTwoFactorStatus(hash: String? = _activeHashId.value) {
        val clean = hash?.trim().orEmpty()
        if (clean.isBlank()) return
        viewModelScope.launch {
            when (val res = apiClient.getTwoFactorStatus(clean)) {
                is ApiResult.Ok -> _twoFactorEnabled.value = res.value.twoFactorEnabled
                is ApiResult.Err -> Log.d(TAG, "2FA status fetch skipped: ${res.message}")
            }
        }
    }

    fun startTwoFactorSetup() {
        val hash = _activeHashId.value?.trim().orEmpty()
        if (hash.isBlank() || _twoFactorBusy.value) return
        _twoFactorBusy.value = true
        _twoFactorError.value = null
        _twoFactorBackupCodes.value = emptyList()
        viewModelScope.launch {
            when (val res = apiClient.setupTwoFactor(hash)) {
                is ApiResult.Ok -> _twoFactorSetup.value = res.value
                is ApiResult.Err -> _twoFactorError.value = res.message
            }
            _twoFactorBusy.value = false
        }
    }

    fun confirmEnableTwoFactor(code: String) {
        val hash = _activeHashId.value?.trim().orEmpty()
        val cleanCode = code.trim()
        if (hash.isBlank() || _twoFactorBusy.value) return
        if (cleanCode.length < 6) {
            _twoFactorError.value = "Enter the 6-digit code from your authenticator app."
            return
        }
        _twoFactorBusy.value = true
        _twoFactorError.value = null
        viewModelScope.launch {
            when (val res = apiClient.enableTwoFactor(hash, cleanCode)) {
                is ApiResult.Ok -> {
                    _twoFactorEnabled.value = res.value.twoFactorEnabled
                    _twoFactorSetup.value = null
                    _twoFactorBackupCodes.value = res.value.backupCodes
                    _toastMessage.value = "Two-factor authentication enabled"
                }
                is ApiResult.Err -> _twoFactorError.value = res.message
            }
            _twoFactorBusy.value = false
        }
    }

    fun disableTwoFactor(code: String) {
        val hash = _activeHashId.value?.trim().orEmpty()
        val cleanCode = code.trim()
        if (hash.isBlank() || _twoFactorBusy.value) return
        if (cleanCode.length < 6) {
            _twoFactorError.value = "Enter a valid 6-digit or backup code."
            return
        }
        _twoFactorBusy.value = true
        _twoFactorError.value = null
        viewModelScope.launch {
            when (val res = apiClient.disableTwoFactor(hash, cleanCode)) {
                is ApiResult.Ok -> {
                    _twoFactorEnabled.value = false
                    _twoFactorSetup.value = null
                    _twoFactorBackupCodes.value = emptyList()
                    _toastMessage.value = "Two-factor authentication disabled"
                }
                is ApiResult.Err -> _twoFactorError.value = res.message
            }
            _twoFactorBusy.value = false
        }
    }

    fun clearTwoFactorSetupSecrets() {
        _twoFactorSetup.value = null
        _twoFactorBackupCodes.value = emptyList()
        _twoFactorError.value = null
    }

    /** Reports non-sensitive client error telemetry (never sends `hash`). */
    fun reportClientError(
        message: String,
        path: String? = null,
        stack: String? = null,
        level: String = "error"
    ) {
        viewModelScope.launch {
            apiClient.reportClientError(
                message = message,
                path = path,
                stack = stack,
                level = level
            )
        }
    }

    private fun syncDeviceAndSecurityState(hash: String) {
        viewModelScope.launch {
            val pubKeyB64Url = ensureEcdhPublicKeyBase64Url()
            if (pubKeyB64Url.isNotBlank()) {
                apiClient.registerPubKey(hash, pubKeyB64Url)
            }
            val deviceLabel = "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}".trim().ifBlank { "Android Device" }
            apiClient.registerDevice(hash, deviceLabel, "Android", pubKeyB64Url)

            when (val devRes = apiClient.getDevices(hash)) {
                is ApiResult.Ok -> {
                    val arr = devRes.value.optJSONArray("devices") ?: devRes.value.optJSONArray("items")
                    if (arr != null && arr.length() > 0) {
                        val remoteDevices = buildList {
                            for (i in 0 until arr.length()) {
                                val obj = arr.optJSONObject(i) ?: continue
                                val id = obj.optString("id").ifBlank { "dev_$i" }
                                val name = obj.optString("name").ifBlank { deviceLabel }
                                val platform = obj.optString("platform", "Android")
                                val active = obj.optString("lastActive", obj.optString("updatedAt", "Synced"))
                                add(
                                    LinkedDevice(
                                        id = id,
                                        name = name,
                                        platform = platform,
                                        location = obj.optString("location", "Remote"),
                                        lastActiveLabel = active,
                                        currentDevice = name == deviceLabel
                                    )
                                )
                            }
                        }
                        if (remoteDevices.isNotEmpty()) {
                            mutate { snap -> snap.copy(devices = remoteDevices) }
                        }
                    }
                }
                is ApiResult.Err -> Log.d(TAG, "Remote devices sync skipped: ${devRes.message}")
            }

            when (val blkRes = apiClient.getBlocks(hash)) {
                is ApiResult.Ok -> {
                    val arr = blkRes.value.optJSONArray("blocks") ?: blkRes.value.optJSONArray("items")
                    if (arr != null) {
                        val remoteBlocked = buildList {
                            for (i in 0 until arr.length()) {
                                val obj = arr.optJSONObject(i)
                                if (obj != null) {
                                    val code = obj.optString("agentCode", obj.optString("id", "blk_$i"))
                                    val name = obj.optString("name", code)
                                    add(
                                        BlockedUser(
                                            id = code,
                                            displayName = name,
                                            handle = obj.optString("username", "").let { if (it.isNotBlank()) "@${it.removePrefix("@")}" else "" },
                                            blockedAtLabel = obj.optString("createdAt", "Active")
                                        )
                                    )
                                } else {
                                    val code = arr.optString(i)
                                    if (code.isNotBlank()) add(BlockedUser(id = code, displayName = code))
                                }
                            }
                        }
                        mutate { snap -> snap.copy(blocked = remoteBlocked) }
                    }
                }
                is ApiResult.Err -> Log.d(TAG, "Remote blocks sync skipped: ${blkRes.message}")
            }

            when (val mtgRes = apiClient.getMeetings(hash)) {
                is ApiResult.Ok -> {
                    if (mtgRes.value.isNotEmpty()) {
                        val remoteMeetings = mtgRes.value.map { rm ->
                            Meeting(
                                id = rm.id,
                                title = rm.title,
                                hostName = rm.hostName.ifBlank { _snapshot.value?.profile?.displayName ?: "Host" },
                                scheduleLabel = rm.meetAt.ifBlank { "Scheduled" },
                                code = rm.code,
                                participantsCount = 1L,
                                status = rm.status,
                                notes = ""
                            )
                        }
                        mutate { snap -> snap.copy(meetings = remoteMeetings) }
                    }
                }
                is ApiResult.Err -> Log.d(TAG, "Remote meetings sync skipped: ${mtgRes.message}")
            }
        }
    }

    private fun ensureEcdhPublicKeyBase64Url(): String {
        return runCatching {
            val kpg = java.security.KeyPairGenerator.getInstance("EC")
            kpg.initialize(java.security.spec.ECGenParameterSpec("secp256r1"))
            val pub = kpg.generateKeyPair().public as java.security.interfaces.ECPublicKey
            val xBytes = pub.w.affineX.toByteArray()
            val yBytes = pub.w.affineY.toByteArray()
            fun fit32(src: ByteArray): ByteArray {
                val out = ByteArray(32)
                if (src.size >= 32) {
                    System.arraycopy(src, src.size - 32, out, 0, 32)
                } else {
                    System.arraycopy(src, 0, out, 32 - src.size, src.size)
                }
                return out
            }
            val raw = ByteArray(65)
            raw[0] = 0x04
            System.arraycopy(fit32(xBytes), 0, raw, 1, 32)
            System.arraycopy(fit32(yBytes), 0, raw, 33, 32)
            android.util.Base64.encodeToString(raw, android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP or android.util.Base64.NO_PADDING)
        }.getOrDefault("")
    }

    fun syncRemoteChats(hashOverride: String? = null) {
        val hash = hashOverride ?: _activeHashId.value ?: return
        viewModelScope.launch {
            when (val loginRes = apiClient.login(hash)) {
                is ApiResult.Ok -> _remoteAgentCode.value = loginRes.value.code
                is ApiResult.Err -> Log.d(TAG, "Remote login skipped/failed: ${loginRes.message}")
            }
            when (val res = apiClient.listChats(hash)) {
                is ApiResult.Ok -> {
                    if (res.value.isNotEmpty()) {
                        mutate { snap ->
                            val existingById = snap.conversations.associateBy { it.id }
                            val merged = snap.conversations.toMutableList()
                            res.value.forEach { rc ->
                                if (!existingById.containsKey(rc.id)) {
                                    merged.add(
                                        Conversation(
                                            id = rc.id,
                                            title = rc.title,
                                            kind = rc.kind,
                                            lastMessage = rc.lastMessage.ifBlank { "No messages yet" },
                                            lastTimeLabel = rc.lastTime,
                                            unreadCount = rc.unreadCount,
                                            pinned = rc.pinned,
                                            muted = rc.muted,
                                            archived = rc.archived,
                                            avatarInitials = rc.title.take(2).uppercase(Locale.US),
                                            updatedAtMs = System.currentTimeMillis()
                                        )
                                    )
                                }
                            }
                            snap.copy(conversations = merged)
                        }
                    }
                }
                is ApiResult.Err -> Log.d(TAG, "Remote chats sync skipped: ${res.message}")
            }
        }
    }

    fun openRemoteChatSocket(conversationId: String) {
        val hash = _activeHashId.value ?: return
        wsManager.connectChat(hash, conversationId)
        viewModelScope.launch {
            val myCode = _remoteAgentCode.value.orEmpty()
            when (val res = apiClient.getChatMessages(hash, conversationId, myCode)) {
                is ApiResult.Ok -> {
                    if (res.value.isNotEmpty()) {
                        mutate { snap ->
                            val existing = snap.messagesByConv[conversationId].orEmpty()
                            val existingIds = existing.map { it.id }.toSet()
                            val incoming = res.value.filterNot { it.id in existingIds }.map { rm ->
                                ChatMessage(
                                    id = rm.id,
                                    conversationId = conversationId,
                                    senderName = rm.senderName,
                                    text = rm.text,
                                    timeLabel = rm.timeLabel.ifBlank { LocalTalqentStore.nowLabel() },
                                    outgoing = rm.isMine,
                                    status = "read",
                                    createdAtMs = rm.createdAtMs
                                )
                            }
                            if (incoming.isEmpty()) snap
                            else snap.copy(
                                messagesByConv = snap.messagesByConv + (conversationId to (existing + incoming).sortedBy { it.createdAtMs })
                            )
                        }
                    }
                }
                is ApiResult.Err -> Log.d(TAG, "Remote chat history skipped: ${res.message}")
            }
        }
    }

    /** Loads older paginated chat history via `GET /api/chat?id=&limit=&before=SEQ`. */
    fun loadOlderMessages(conversationId: String, beforeSeq: Long, limit: Int = 50) {
        val hash = _activeHashId.value ?: return
        if (beforeSeq <= 0L) return
        viewModelScope.launch {
            val myCode = _remoteAgentCode.value.orEmpty()
            when (val res = apiClient.getChatMessages(hash, conversationId, myCode, limit = limit, beforeSeq = beforeSeq)) {
                is ApiResult.Ok -> {
                    if (res.value.isNotEmpty()) {
                        mutate { snap ->
                            val existing = snap.messagesByConv[conversationId].orEmpty()
                            val existingIds = existing.map { it.id }.toSet()
                            val older = res.value.filterNot { it.id in existingIds }.map { rm ->
                                ChatMessage(
                                    id = rm.id,
                                    conversationId = conversationId,
                                    senderName = rm.senderName,
                                    text = rm.text,
                                    timeLabel = rm.timeLabel.ifBlank { LocalTalqentStore.nowLabel() },
                                    outgoing = rm.isMine,
                                    status = "read",
                                    createdAtMs = rm.createdAtMs
                                )
                            }
                            if (older.isEmpty()) snap
                            else snap.copy(
                                messagesByConv = snap.messagesByConv + (conversationId to (older + existing).sortedBy { it.createdAtMs })
                            )
                        }
                    }
                }
                is ApiResult.Err -> Log.d(TAG, "Pagination load failed: ${res.message}")
            }
        }
    }

    fun registerAccountLive(displayName: String, onComplete: (HashAccount) -> Unit) {
        val cleanName = displayName.trim().ifBlank { "Talqent User" }
        viewModelScope.launch {
            when (val res = apiClient.register(cleanName)) {
                is ApiResult.Ok -> {
                    val liveHash = res.value.hash.ifBlank { store.generateHashId() }
                    _remoteAgentCode.value = res.value.agent.code
                    val acc = createHashAccount(res.value.agent.name.ifBlank { cleanName }, liveHash)
                    onComplete(acc)
                }
                is ApiResult.Err -> {
                    Log.w(TAG, "Live register unavailable, using local hash: ${res.message}")
                    val acc = createHashAccount(cleanName, null)
                    onComplete(acc)
                }
            }
        }
    }

    fun loginWithHashAsync(hashInput: String, onResult: (Boolean, String?) -> Unit) {
        loginWithHashAndCodeAsync(hashInput, null, null) { ok, twoFactorRequired, err ->
            if (twoFactorRequired) {
                onResult(false, "Two-factor authentication code required.")
            } else {
                onResult(ok, err)
            }
        }
    }

    fun loginWithHashAndCodeAsync(
        hashInput: String,
        totpCode: String? = null,
        backupCode: String? = null,
        onResult: (ok: Boolean, twoFactorRequired: Boolean, error: String?) -> Unit
    ) {
        val clean = hashInput.trim()
        val has2faCode = !totpCode.isNullOrBlank() || !backupCode.isNullOrBlank()
        if (!has2faCode) {
            val local = store.loginWithHash(clean)
            if (local != null) {
                _savedAccounts.value = store.listAccounts()
                _activeHashId.value = local.hashId
                _snapshot.value = store.loadAccountSnapshot(local.hashId)
                _appUnlockedThisSession.value = false
                _activeFilter.value = "all"
                _toastMessage.value = "Logged in as ${local.displayName}"
                connectBackendSession(local.hashId)
                onResult(true, false, null)
                return
            }
        }
        if (clean.length < 6) {
            onResult(false, false, "Please enter a valid hash.")
            return
        }
        viewModelScope.launch {
            when (val res = apiClient.loginWith2fa(clean, totpCode, backupCode)) {
                is LoginApiResult.Ok -> {
                    val agentName = res.agent.name.ifBlank { "Talqent User" }
                    val acc = store.createHashAccount(agentName, clean)
                    _remoteAgentCode.value = res.agent.code
                    _savedAccounts.value = store.listAccounts()
                    _activeHashId.value = acc.hashId
                    _snapshot.value = store.loadAccountSnapshot(acc.hashId)
                    if (res.agent.username.isNotBlank()) {
                        updateProfile(mapOf("handle" to "@${res.agent.username.removePrefix("@")}"), successMsg = "")
                    }
                    _appUnlockedThisSession.value = false
                    _activeFilter.value = "all"
                    _toastMessage.value = "Signed in as ${acc.displayName}"
                    connectBackendSession(acc.hashId)
                    onResult(true, false, null)
                }
                is LoginApiResult.TwoFactorRequired -> {
                    onResult(false, true, null)
                }
                is LoginApiResult.Err -> {
                    val msg = when {
                        has2faCode && res.code == 401 -> "Invalid authenticator or backup code."
                        res.code == 401 || res.code == 404 -> "Hash not found on server or this device."
                        else -> "Sign in failed (${res.message})."
                    }
                    if (res.code >= 500) {
                        reportClientError(
                            message = "Login HTTP ${res.code}: ${res.message}",
                            path = "/api/login",
                            level = "error"
                        )
                    }
                    onResult(false, false, msg)
                }
            }
        }
    }

    fun registerWithBackend(
        displayName: String,
        fallbackHash: String,
        onComplete: (Boolean) -> Unit
    ) {
        val cleanName = displayName.trim().ifBlank { "Talqent User" }
        viewModelScope.launch {
            when (val res = apiClient.register(cleanName)) {
                is ApiResult.Ok -> {
                    val liveHash = res.value.hash.ifBlank { fallbackHash }
                    _remoteAgentCode.value = res.value.agent.code
                    val acc = createHashAccount(res.value.agent.name.ifBlank { cleanName }, liveHash)
                    if (res.value.agent.code.isNotBlank()) {
                        mutate { snap ->
                            snap.copy(profile = snap.profile.copy(phone = "Code: ${res.value.agent.code}"))
                        }
                        _toastMessage.value = "Account live · Code ${res.value.agent.code}"
                    }
                    onComplete(true)
                }
                is ApiResult.Err -> {
                    Log.w(TAG, "Live register unavailable, using local hash: ${res.message}")
                    createHashAccount(cleanName, fallbackHash)
                    onComplete(true)
                }
            }
        }
    }

    fun sendTypingIndicator() {
        wsManager.sendTyping()
    }

    fun connectDirectByCode(agentCode: String) {
        val hash = _activeHashId.value ?: return
        val clean = agentCode.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            when (val res = apiClient.connectDirect(hash, clean)) {
                is ApiResult.Ok -> {
                    _toastMessage.value = "Connected to $clean"
                    syncRemoteChats(hash)
                }
                is ApiResult.Err -> _toastMessage.value = res.message
            }
        }
    }

    fun joinGroupByCode(chatCode: String) {
        val hash = _activeHashId.value ?: return
        val clean = chatCode.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            when (val res = apiClient.joinChat(hash, clean)) {
                is ApiResult.Ok -> {
                    _toastMessage.value = "Joined group $clean"
                    syncRemoteChats(hash)
                }
                is ApiResult.Err -> _toastMessage.value = res.message
            }
        }
    }

    private fun handleSocketEvent(event: TalqentSocketEvent) {
        viewModelScope.launch {
            when (event) {
                is TalqentSocketEvent.StateChanged -> {
                    if (event.scope == "wsme") _wsConnected.value = event.connected
                }
                is TalqentSocketEvent.Typing -> {
                    Log.d(TAG, "${event.senderName} typing in ${event.chatId}")
                }
                is TalqentSocketEvent.Read -> {
                    mutate { snap ->
                        val msgs = snap.messagesByConv[event.chatId] ?: return@mutate snap
                        val updated = msgs.map { m ->
                            if (m.outgoing && m.status != "read") m.copy(status = "read") else m
                        }
                        snap.copy(messagesByConv = snap.messagesByConv + (event.chatId to updated))
                    }
                }
                is TalqentSocketEvent.Notification -> {
                    triggerInAppBanner(event.chatId, event.title, event.text)
                }
                is TalqentSocketEvent.Message -> {
                    val myCode = _remoteAgentCode.value.orEmpty()
                    val outgoing = myCode.isNotBlank() && event.senderCode.equals(myCode, ignoreCase = true)
                    val time = LocalTalqentStore.nowLabel()
                    val msgId = event.cid.ifBlank { "ws_${event.chatId}_${event.seq}" }
                    mutate { snap ->
                        val existing = snap.messagesByConv[event.chatId].orEmpty()
                        if (existing.any { it.id == msgId }) return@mutate snap
                        val msg = ChatMessage(
                            id = msgId,
                            conversationId = event.chatId,
                            senderName = event.senderName,
                            text = event.text,
                            timeLabel = time,
                            outgoing = outgoing,
                            status = "read",
                            createdAtMs = System.currentTimeMillis()
                        )
                        val updatedConvs = snap.conversations.map { c ->
                            if (c.id == event.chatId) {
                                c.copy(
                                    lastMessage = event.text,
                                    lastTimeLabel = time,
                                    unreadCount = if (outgoing) c.unreadCount else c.unreadCount + 1L,
                                    updatedAtMs = System.currentTimeMillis()
                                )
                            } else c
                        }
                        snap.copy(
                            conversations = updatedConvs,
                            messagesByConv = snap.messagesByConv + (event.chatId to (existing + msg))
                        )
                    }
                    if (!outgoing) {
                        triggerInAppBanner(event.chatId, event.senderName, event.text)
                    }
                }
            }
        }
    }

    private fun purgeExpiredMessages() {
        val snap = _snapshot.value ?: return
        val now = System.currentTimeMillis()
        val hasExpired = snap.messagesByConv.values.any { list ->
            list.any { it.expiresAtMs in 1L..now }
        }
        if (!hasExpired) return
        mutate { current ->
            val updatedMap = current.messagesByConv.mapValues { (_, list) ->
                list.filterNot { it.expiresAtMs in 1L..now }
            }
            val updatedConvs = current.conversations.map { c ->
                val msgs = updatedMap[c.id].orEmpty()
                val oldSize = current.messagesByConv[c.id]?.size ?: 0
                if (msgs.size != oldSize) {
                    val last = msgs.lastOrNull()
                    c.copy(lastMessage = last?.text ?: "Message expired", lastTimeLabel = last?.timeLabel ?: "")
                } else c
            }
            current.copy(conversations = updatedConvs, messagesByConv = updatedMap)
        }
    }

    fun generateFreshHash(): String = store.generateHashId()

    fun createHashAccount(displayName: String, customHash: String? = null): HashAccount {
        val account = store.createHashAccount(displayName, customHash)
        _savedAccounts.value = store.listAccounts()
        _activeHashId.value = account.hashId
        _snapshot.value = store.loadAccountSnapshot(account.hashId)
        _appUnlockedThisSession.value = false
        _activeFilter.value = "all"
        _toastMessage.value = "Hash account created"
        connectBackendSession(account.hashId)
        return account
    }

    fun loginWithHash(hashInput: String): Boolean {
        val clean = hashInput.trim()
        val local = store.loginWithHash(clean)
        if (local != null) {
            _savedAccounts.value = store.listAccounts()
            _activeHashId.value = local.hashId
            _snapshot.value = store.loadAccountSnapshot(local.hashId)
            _appUnlockedThisSession.value = false
            _activeFilter.value = "all"
            _toastMessage.value = "Logged in as ${local.displayName}"
            connectBackendSession(local.hashId)
            return true
        }
        if (clean.length >= 12) {
            // Try verifying an external live hash against https://chat.coinivo.bond
            viewModelScope.launch {
                when (val res = apiClient.login(clean)) {
                    is ApiResult.Ok -> {
                        val acc = store.createHashAccount(res.value.name.ifBlank { "Talqent User" }, clean)
                        _remoteAgentCode.value = res.value.code
                        _savedAccounts.value = store.listAccounts()
                        _activeHashId.value = acc.hashId
                        _snapshot.value = store.loadAccountSnapshot(acc.hashId)
                        _appUnlockedThisSession.value = false
                        _activeFilter.value = "all"
                        _toastMessage.value = "Signed in as ${acc.displayName}"
                        connectBackendSession(acc.hashId)
                    }
                    is ApiResult.Err -> {
                        _toastMessage.value = res.message
                    }
                }
            }
        }
        return false
    }

    fun switchToAccount(hashId: String) {
        if (!loginWithHash(hashId)) {
            _toastMessage.value = "Could not switch to that hash account"
        }
    }

    fun rotateCurrentHash(newHash: String): Boolean {
        val oldHash = _activeHashId.value ?: return false
        val cleanNew = newHash.trim().uppercase(Locale.US)
        if (!store.rotateAccountHash(oldHash, cleanNew)) {
            _toastMessage.value = "Please generate a unique valid hash"
            return false
        }
        _savedAccounts.value = store.listAccounts()
        _activeHashId.value = cleanNew
        _snapshot.value = store.loadAccountSnapshot(cleanNew)
        _toastMessage.value = "Identity hash rotated"
        return true
    }

    fun logout() {
        val prevHash = _activeHashId.value
        val currentDeviceId = _snapshot.value?.devices?.firstOrNull { it.currentDevice }?.id
        if (!prevHash.isNullOrBlank()) {
            // Unlinks this device server-side without rotating the user's hash
            viewModelScope.launch { apiClient.logoutDevice(prevHash, currentDeviceId) }
        }
        wsManager.disconnectAll()
        _wsConnected.value = false
        _remoteAgentCode.value = null
        store.setActiveHashId(null)
        _activeHashId.value = null
        _snapshot.value = null
        _appUnlockedThisSession.value = false
        _aiStreamingText.value = null
        _aiBusy.value = false
        _aiError.value = null
        _savedAccounts.value = store.listAccounts()
    }

    /** Calls `POST /api/hash/rotate` on the live backend and updates local active hash if returned. */
    fun rotateHashOnBackend() {
        val currentHash = _activeHashId.value ?: return
        viewModelScope.launch {
            when (val res = apiClient.rotateHashRemote(currentHash)) {
                is ApiResult.Ok -> {
                    val newHash = res.value.optString("hash", res.value.optString("newHash", "")).trim()
                    if (newHash.isNotBlank()) {
                        rotateCurrentHash(newHash)
                        wsManager.connectUser(newHash)
                    } else {
                        _toastMessage.value = "Hash rotation requested"
                    }
                }
                is ApiResult.Err -> _toastMessage.value = res.message
            }
        }
    }

    /** Revokes all linked devices via `POST /api/devices/revoke-all`. */
    fun revokeAllDevices() {
        val hash = _activeHashId.value ?: return
        viewModelScope.launch {
            when (val res = apiClient.revokeAllDevices(hash)) {
                is ApiResult.Ok -> {
                    mutate(toast = "All other devices revoked") { snap ->
                        snap.copy(devices = snap.devices.filter { it.currentDevice })
                    }
                }
                is ApiResult.Err -> _toastMessage.value = res.message
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        wsManager.disconnectAll()
    }

    private fun mutate(toast: String? = null, transform: (AccountSnapshot) -> AccountSnapshot) {
        val hashId = _activeHashId.value ?: return
        val current = _snapshot.value ?: return
        val next = transform(current)
        _snapshot.value = next
        store.saveAccountSnapshot(hashId, next)
        _savedAccounts.value = store.listAccounts()
        if (toast != null) {
            _toastMessage.value = toast
        }
    }

    fun observeMessages(conversationId: String): Flow<List<ChatMessage>> =
        _snapshot.map { it?.messagesByConv?.get(conversationId).orEmpty() }

    fun setFilter(filter: String) {
        _activeFilter.value = filter
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showMessage(msg: String) {
        _toastMessage.value = msg
    }

    fun setCropPhotoLabel(label: String) {
        _activeCropPhotoLabel.value = label
    }

    fun unlockAppSession() {
        _appUnlockedThisSession.value = true
    }

    fun hashPin(pin: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest("talqent:$pin".toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun sendMessage(
        conversationId: String,
        text: String,
        kind: String = "text",
        durationLabel: String = "",
        replyToText: String = ""
    ) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val msgId = LocalTalqentStore.newId("msg")
        val time = LocalTalqentStore.nowLabel()
        val nowMs = System.currentTimeMillis()
        // Optimistic UI: insert immediately with "sending" status so the bubble appears with zero lag
        mutate { snap ->
            val convTimer = snap.conversations.firstOrNull { it.id == conversationId }?.disappearingTimer ?: "Off"
            val effectiveTimer = if (convTimer != "Off") convTimer else snap.preferences.disappearingTimer
            val ttlMs = timerLabelToMillis(effectiveTimer)
            val msg = ChatMessage(
                id = msgId,
                conversationId = conversationId,
                senderName = snap.profile.displayName,
                text = clean,
                timeLabel = time,
                outgoing = true,
                status = "sending",
                kind = kind,
                durationLabel = durationLabel,
                replyToText = replyToText,
                expiresAtMs = if (ttlMs > 0L) nowMs + ttlMs else 0L,
                createdAtMs = nowMs
            )
            val existingMsgs = snap.messagesByConv[conversationId].orEmpty()
            val updatedMsgs = snap.messagesByConv + (conversationId to (existingMsgs + msg))
            val preview = when (kind) {
                "voice" -> "Voice message ($durationLabel)"
                "video_note" -> "Video note ($durationLabel)"
                "image" -> clean.ifBlank { "Photo" }
                else -> clean
            }
            val updatedConvs = snap.conversations.map { c ->
                if (c.id == conversationId) {
                    c.copy(
                        lastMessage = preview,
                        lastTimeLabel = time,
                        draftText = "",
                        unreadCount = 0L,
                        updatedAtMs = nowMs
                    )
                } else c
            }
            snap.copy(conversations = updatedConvs, messagesByConv = updatedMsgs)
        }
        viewModelScope.launch {
            val activeHash = _activeHashId.value
            val isLocalSaved = _snapshot.value?.conversations?.firstOrNull { it.id == conversationId }?.kind == "saved"
            if (isLocalSaved || activeHash.isNullOrBlank()) {
                updateMessageStatus(conversationId, msgId, "sent")
                return@launch
            }
            val sentViaWs = wsManager.sendChatMessage(clean, msgId)
            if (sentViaWs) {
                updateMessageStatus(conversationId, msgId, "sent")
                return@launch
            }
            when (val res = apiClient.sendMessage(activeHash, conversationId, clean, msgId)) {
                is ApiResult.Ok -> updateMessageStatus(conversationId, msgId, "sent")
                is ApiResult.Err -> {
                    updateMessageStatus(conversationId, msgId, "failed")
                    Log.w(TAG, "sendMessage failed: ${res.message}")
                }
            }
        }
    }

    fun sendFileAttachment(
        conversationId: String,
        dataUrl: String,
        fileName: String,
        fileSize: Long,
        caption: String,
        kind: String
    ) {
        val msgId = LocalTalqentStore.newId("msg")
        val time = LocalTalqentStore.nowLabel()
        val nowMs = System.currentTimeMillis()
        mutate { snap ->
            val msg = ChatMessage(
                id = msgId,
                conversationId = conversationId,
                senderName = snap.profile.displayName,
                text = caption,
                timeLabel = time,
                outgoing = true,
                status = "sending",
                kind = kind,
                createdAtMs = nowMs
            )
            val existingMsgs = snap.messagesByConv[conversationId].orEmpty()
            val updatedConvs = snap.conversations.map { c ->
                if (c.id == conversationId) c.copy(lastMessage = caption, lastTimeLabel = time, updatedAtMs = nowMs) else c
            }
            snap.copy(conversations = updatedConvs, messagesByConv = snap.messagesByConv + (conversationId to (existingMsgs + msg)))
        }
        viewModelScope.launch {
            val activeHash = _activeHashId.value
            if (activeHash.isNullOrBlank()) {
                updateMessageStatus(conversationId, msgId, "sent")
                return@launch
            }
            when (val res = apiClient.sendFileMessage(activeHash, conversationId, caption, dataUrl, fileName, fileSize, msgId)) {
                is ApiResult.Ok -> updateMessageStatus(conversationId, msgId, "sent")
                is ApiResult.Err -> {
                    updateMessageStatus(conversationId, msgId, "failed")
                    _toastMessage.value = res.message
                }
            }
        }
    }

    /**
     * Multipart upload via `POST /api/upload` (max 8 MB) followed by `POST /api/send` with `fileId`.
     * Avoids sending base64 twice over the wire.
     */
    fun sendUploadedFileAttachment(
        conversationId: String,
        fileBytes: ByteArray,
        fileName: String,
        mimeType: String = "application/octet-stream",
        caption: String = "",
        kind: String = "file",
        durationSec: Int? = null
    ) {
        val msgId = LocalTalqentStore.newId("msg")
        val time = LocalTalqentStore.nowLabel()
        val nowMs = System.currentTimeMillis()
        mutate { snap ->
            val msg = ChatMessage(
                id = msgId,
                conversationId = conversationId,
                senderName = snap.profile.displayName,
                text = caption.ifBlank { fileName },
                timeLabel = time,
                outgoing = true,
                status = "sending",
                kind = kind,
                durationLabel = if (durationSec != null && durationSec > 0) "${durationSec}s" else "",
                createdAtMs = nowMs
            )
            val existingMsgs = snap.messagesByConv[conversationId].orEmpty()
            val updatedConvs = snap.conversations.map { c ->
                if (c.id == conversationId) c.copy(lastMessage = caption.ifBlank { fileName }, lastTimeLabel = time, updatedAtMs = nowMs) else c
            }
            snap.copy(conversations = updatedConvs, messagesByConv = snap.messagesByConv + (conversationId to (existingMsgs + msg)))
        }
        viewModelScope.launch {
            val activeHash = _activeHashId.value
            if (activeHash.isNullOrBlank()) {
                updateMessageStatus(conversationId, msgId, "sent")
                return@launch
            }
            when (val uploadRes = apiClient.uploadFile(activeHash, conversationId, fileBytes, fileName, mimeType, kind, durationSec)) {
                is ApiResult.Ok -> {
                    val info = uploadRes.value
                    when (val sendRes = apiClient.sendUploadedFileMessage(activeHash, conversationId, info.fileId, info.fileName, info.fileSize, caption, msgId)) {
                        is ApiResult.Ok -> updateMessageStatus(conversationId, msgId, "sent")
                        is ApiResult.Err -> {
                            updateMessageStatus(conversationId, msgId, "failed")
                            _toastMessage.value = sendRes.message
                        }
                    }
                }
                is ApiResult.Err -> {
                    updateMessageStatus(conversationId, msgId, "failed")
                    _toastMessage.value = uploadRes.message
                }
            }
        }
    }

    fun createPoll(conversationId: String, question: String, options: List<String>) {
        val cleanQ = question.trim()
        val cleanOpts = options.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleanQ.isEmpty() || cleanOpts.size < 2) return
        val formatted = "Poll: $cleanQ (${cleanOpts.joinToString(" / ")})"
        sendMessage(conversationId, formatted, kind = "poll")
        val activeHash = _activeHashId.value
        if (!activeHash.isNullOrBlank()) {
            viewModelScope.launch {
                when (val res = apiClient.createPoll(activeHash, conversationId, cleanQ, cleanOpts)) {
                    is ApiResult.Ok -> _toastMessage.value = "Poll created"
                    is ApiResult.Err -> Log.d(TAG, "Remote poll skipped: ${res.message}")
                }
            }
        }
    }

    fun reportConversation(conversationId: String, reason: String = "Abuse or spam report") {
        val activeHash = _activeHashId.value ?: return
        viewModelScope.launch {
            when (val res = apiClient.reportTarget(activeHash, conversationId, reason)) {
                is ApiResult.Ok -> _toastMessage.value = "Report submitted"
                is ApiResult.Err -> _toastMessage.value = res.message
            }
        }
    }

    private fun updateMessageStatus(conversationId: String, messageId: String, status: String) {
        mutate { snap ->
            val msgs = snap.messagesByConv[conversationId] ?: return@mutate snap
            if (msgs.none { it.id == messageId }) return@mutate snap
            val updated = msgs.map { m ->
                if (m.id == messageId) m.copy(status = status) else m
            }
            snap.copy(messagesByConv = snap.messagesByConv + (conversationId to updated))
        }
    }

    fun setConversationTimer(conversationId: String, timerLabel: String) {
        mutate(toast = if (timerLabel == "Off") "Disappearing messages off" else "Timer set to $timerLabel") { snap ->
            snap.copy(
                conversations = snap.conversations.map { c ->
                    if (c.id == conversationId) c.copy(disappearingTimer = timerLabel) else c
                }
            )
        }
        val hash = _activeHashId.value
        if (!hash.isNullOrBlank()) {
            val sec = (timerLabelToMillis(timerLabel) / 1000L).toInt()
            viewModelScope.launch { apiClient.setDisappearing(hash, conversationId, sec) }
        }
    }

    fun deleteMessagesBulk(conversationId: String, messageIds: Set<String>) {
        if (messageIds.isEmpty()) return
        mutate(toast = "Deleted ${messageIds.size} message${if (messageIds.size > 1) "s" else ""}") { snap ->
            val msgs = snap.messagesByConv[conversationId].orEmpty().filterNot { it.id in messageIds }
            val latest = msgs.lastOrNull()
            val updatedConvs = snap.conversations.map { c ->
                if (c.id == conversationId) {
                    c.copy(lastMessage = latest?.text ?: "No messages yet", lastTimeLabel = latest?.timeLabel ?: "")
                } else c
            }
            snap.copy(conversations = updatedConvs, messagesByConv = snap.messagesByConv + (conversationId to msgs))
        }
    }

    fun starMessagesBulk(conversationId: String, messageIds: Set<String>, starred: Boolean) {
        if (messageIds.isEmpty()) return
        mutate(toast = if (starred) "Starred ${messageIds.size} messages" else "Removed stars") { snap ->
            val msgs = snap.messagesByConv[conversationId].orEmpty().map { m ->
                if (m.id in messageIds) m.copy(starred = starred) else m
            }
            snap.copy(messagesByConv = snap.messagesByConv + (conversationId to msgs))
        }
    }

    fun forwardMessages(targetConversationId: String, messages: List<ChatMessage>) {
        if (messages.isEmpty()) return
        val nowMs = System.currentTimeMillis()
        val time = LocalTalqentStore.nowLabel()
        val targetTitle = _snapshot.value?.conversations?.firstOrNull { it.id == targetConversationId }?.title ?: "chat"
        mutate(toast = "Forwarded ${messages.size} to $targetTitle") { snap ->
            val forwarded = messages.mapIndexed { idx, m ->
                ChatMessage(
                    id = LocalTalqentStore.newId("fwd"),
                    conversationId = targetConversationId,
                    senderName = snap.profile.displayName,
                    text = m.text,
                    timeLabel = time,
                    outgoing = true,
                    status = "sent",
                    kind = m.kind,
                    durationLabel = m.durationLabel,
                    createdAtMs = nowMs + idx
                )
            }
            val existing = snap.messagesByConv[targetConversationId].orEmpty()
            val preview = forwarded.last().text
            val updatedConvs = snap.conversations.map { c ->
                if (c.id == targetConversationId) {
                    c.copy(lastMessage = preview, lastTimeLabel = time, updatedAtMs = nowMs)
                } else c
            }
            snap.copy(
                conversations = updatedConvs,
                messagesByConv = snap.messagesByConv + (targetConversationId to (existing + forwarded))
            )
        }
    }

    fun triggerInAppBanner(conversationId: String, senderTitle: String, preview: String) {
        if (!preferences.value.notificationsEnabled) return
        _inAppBanner.value = InAppBannerEvent(
            id = LocalTalqentStore.newId("bnr"),
            conversationId = conversationId,
            senderTitle = senderTitle,
            preview = preview
        )
    }

    fun dismissInAppBanner() {
        _inAppBanner.value = null
    }

    fun exportEncryptedBackupJson(): String? {
        val hashId = _activeHashId.value ?: return null
        val snap = _snapshot.value ?: return null
        val plain = store.exportSnapshotJson(snap)
        return BackupCryptoHelper.encrypt(plain, hashId)
    }

    fun importEncryptedBackupJson(envelopeRaw: String): Result<String> {
        val hashId = _activeHashId.value ?: return Result.failure(IllegalStateException("No active account."))
        return BackupCryptoHelper.decrypt(envelopeRaw, hashId).mapCatching { plain ->
            val decoded = store.parseSnapshotJson(plain)
                ?: throw IllegalArgumentException("Backup payload could not be parsed.")
            _snapshot.value = decoded
            store.saveAccountSnapshot(hashId, decoded)
            _savedAccounts.value = store.listAccounts()
            val totalMsgs = decoded.messagesByConv.values.sumOf { it.size }
            "Restored ${decoded.conversations.size} chats & $totalMsgs messages"
        }
    }

    fun summarizeChat(conversationId: String) {
        val msgs = _snapshot.value?.messagesByConv?.get(conversationId).orEmpty().takeLast(20)
        if (msgs.isEmpty() || _chatAiBusy.value) return
        val thread = msgs.joinToString("\n") { m ->
            val who = if (m.outgoing) "Me" else m.senderName.ifBlank { "Contact" }
            "$who: ${m.text}"
        }
        _chatAiBusy.value = true
        _chatAiError.value = null
        _chatAiSummary.value = ""
        viewModelScope.launch {
            try {
                aiRepository.streamThreadSummary(thread).collect { partial ->
                    _chatAiSummary.value = partial
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat summarize timed out", e)
                _chatAiError.value = "Summary timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat summarize failed", e)
                _chatAiError.value = e.localizedMessage ?: "Could not summarize chat."
            } finally {
                _chatAiBusy.value = false
            }
        }
    }

    fun generateChatSmartReplies(conversationId: String) {
        val msgs = _snapshot.value?.messagesByConv?.get(conversationId).orEmpty().takeLast(8)
        if (msgs.isEmpty() || _chatAiBusy.value) return
        val thread = msgs.joinToString("\n") { m ->
            val who = if (m.outgoing) "Me" else m.senderName.ifBlank { "Contact" }
            "$who: ${m.text}"
        }
        _chatAiBusy.value = true
        _chatAiError.value = null
        viewModelScope.launch {
            try {
                _chatAiSmartReplies.value = aiRepository.generateSmartReplies(thread)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Smart replies timed out", e)
                _chatAiError.value = "Smart replies timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Smart replies failed", e)
                _chatAiError.value = e.localizedMessage ?: "Could not generate replies."
            } finally {
                _chatAiBusy.value = false
            }
        }
    }

    fun translateChatText(text: String, targetLanguage: String) {
        val clean = text.trim()
        if (clean.isEmpty() || _chatAiBusy.value) return
        _chatAiBusy.value = true
        _chatAiError.value = null
        _chatAiTranslation.value = ""
        viewModelScope.launch {
            try {
                aiRepository.streamTranslation(clean, targetLanguage).collect { partial ->
                    _chatAiTranslation.value = partial
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Translate timed out", e)
                _chatAiError.value = "Translation timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Translate failed", e)
                _chatAiError.value = e.localizedMessage ?: "Could not translate message."
            } finally {
                _chatAiBusy.value = false
            }
        }
    }

    fun clearChatAiState() {
        _chatAiSummary.value = null
        _chatAiSmartReplies.value = emptyList()
        _chatAiTranslation.value = null
        _chatAiError.value = null
    }

    fun updateDraft(conversationId: String, draft: String) {
        val trimmed = draft.take(1000)
        mutate { snap ->
            snap.copy(
                conversations = snap.conversations.map { c ->
                    if (c.id == conversationId) c.copy(draftText = trimmed) else c
                }
            )
        }
    }

    fun toggleConversationFlag(conversationId: String, field: String, value: Boolean) {
        mutate(toast = "Updated conversation") { snap ->
            snap.copy(
                conversations = snap.conversations.map { c ->
                    if (c.id == conversationId) {
                        when (field) {
                            "pinned" -> c.copy(pinned = value)
                            "archived" -> c.copy(archived = value)
                            "hidden" -> c.copy(hidden = value)
                            "muted" -> c.copy(muted = value)
                            else -> c
                        }
                    } else c
                }
            )
        }
    }

    fun markConversationRead(conversationId: String) {
        val lastSeq = _snapshot.value?.messagesByConv?.get(conversationId)
            ?.lastOrNull()?.id?.substringAfterLast("_")?.toLongOrNull()
        mutate { snap ->
            snap.copy(
                conversations = snap.conversations.map { c ->
                    if (c.id == conversationId) c.copy(unreadCount = 0L) else c
                }
            )
        }
        val hash = _activeHashId.value
        if (!hash.isNullOrBlank()) {
            if (lastSeq != null && lastSeq > 0L) wsManager.sendReadReceipt(lastSeq)
            viewModelScope.launch { apiClient.markChatRead(hash, conversationId, lastSeq) }
        }
    }

    fun markConversationUnread(conversationId: String) {
        mutate(toast = "Marked as unread") { snap ->
            snap.copy(
                conversations = snap.conversations.map { c ->
                    if (c.id == conversationId) c.copy(unreadCount = c.unreadCount.coerceAtLeast(1L)) else c
                }
            )
        }
    }

    fun editMessage(conversationId: String, messageId: String, newText: String) {
        val clean = newText.trim()
        if (clean.isEmpty()) return
        mutate(toast = "Message edited") { snap ->
            val msgs = snap.messagesByConv[conversationId].orEmpty().map { m ->
                if (m.id == messageId) m.copy(text = clean, edited = true) else m
            }
            val latest = msgs.lastOrNull()
            val updatedConvs = if (latest != null && latest.id == messageId) {
                snap.conversations.map { c ->
                    if (c.id == conversationId) c.copy(lastMessage = clean) else c
                }
            } else snap.conversations
            snap.copy(conversations = updatedConvs, messagesByConv = snap.messagesByConv + (conversationId to msgs))
        }
        val hash = _activeHashId.value
        val seq = messageId.substringAfterLast("_").toLongOrNull()
        if (!hash.isNullOrBlank() && seq != null && seq > 0L) {
            viewModelScope.launch { apiClient.editMessageRemote(hash, conversationId, seq, clean) }
        }
    }

    fun deleteMessage(conversationId: String, messageId: String) {
        val target = _snapshot.value?.messagesByConv?.get(conversationId)?.firstOrNull { it.id == messageId } ?: return
        _lastDeletedMessage.value = conversationId to target
        mutate(toast = "Message deleted") { snap ->
            val msgs = snap.messagesByConv[conversationId].orEmpty().filterNot { it.id == messageId }
            val latest = msgs.lastOrNull()
            val updatedConvs = snap.conversations.map { c ->
                if (c.id == conversationId) {
                    c.copy(lastMessage = latest?.text ?: "No messages yet", lastTimeLabel = latest?.timeLabel ?: "")
                } else c
            }
            snap.copy(conversations = updatedConvs, messagesByConv = snap.messagesByConv + (conversationId to msgs))
        }
        val hash = _activeHashId.value
        val seq = messageId.substringAfterLast("_").toLongOrNull()
        if (!hash.isNullOrBlank() && seq != null && seq > 0L) {
            viewModelScope.launch { apiClient.deleteMessageRemote(hash, conversationId, seq) }
        }
    }

    fun undoDeleteMessage() {
        val (convId, msg) = _lastDeletedMessage.value ?: return
        _lastDeletedMessage.value = null
        mutate(toast = "Message restored") { snap ->
            val msgs = (snap.messagesByConv[convId].orEmpty() + msg).sortedBy { it.createdAtMs }
            val latest = msgs.lastOrNull()
            val updatedConvs = snap.conversations.map { c ->
                if (c.id == convId && latest != null) {
                    c.copy(lastMessage = latest.text, lastTimeLabel = latest.timeLabel)
                } else c
            }
            snap.copy(conversations = updatedConvs, messagesByConv = snap.messagesByConv + (convId to msgs))
        }
    }

    fun clearDeletedBuffer() {
        _lastDeletedMessage.value = null
    }

    fun togglePinMessage(conversationId: String, messageId: String) {
        mutate { snap ->
            val current = snap.messagesByConv[conversationId].orEmpty()
            val target = current.firstOrNull { it.id == messageId } ?: return@mutate snap
            val willPin = !target.pinned
            val updated = current.map { m ->
                when {
                    m.id == messageId -> m.copy(pinned = willPin)
                    willPin && m.pinned -> m.copy(pinned = false)
                    else -> m
                }
            }
            snap.copy(messagesByConv = snap.messagesByConv + (conversationId to updated))
        }
        val hash = _activeHashId.value
        if (!hash.isNullOrBlank()) {
            val seq = messageId.substringAfterLast("_").toLongOrNull() ?: 0L
            if (seq > 0L) {
                viewModelScope.launch { apiClient.pinMessage(hash, conversationId, seq) }
            }
        }
    }

    fun openOrCreateSavedConversation(): String {
        val snap = _snapshot.value
        val existing = snap?.conversations?.firstOrNull {
            it.kind == "saved" || it.title.equals("Saved Messages", ignoreCase = true)
        }
        if (existing != null) return existing.id
        val savedId = "conv_saved_${(_activeHashId.value ?: "local").take(8)}"
        mutate { current ->
            if (current.conversations.any { it.id == savedId }) return@mutate current
            val savedConv = Conversation(
                id = savedId,
                title = "Saved Messages",
                subtitle = "Private encrypted notes",
                lastMessage = "No saved notes yet",
                lastTimeLabel = "",
                unreadCount = 0L,
                avatarInitials = "SM",
                avatarTone = "teal",
                kind = "saved",
                online = false,
                memberCount = 1L,
                updatedAtMs = System.currentTimeMillis()
            )
            current.copy(conversations = listOf(savedConv) + current.conversations)
        }
        return savedId
    }

    fun createConversation(title: String, kind: String, subtitle: String, memberCodes: List<String> = emptyList()) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val initials = cleanTitle.split(" ")
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .take(2)
            .joinToString("")
            .ifBlank { "TQ" }
        val tone = when (kind) {
            "channel" -> "sage"
            "group" -> "slate"
            else -> "teal"
        }
        val convId = LocalTalqentStore.newId("conv")
        val time = LocalTalqentStore.nowLabel()
        val nowMs = System.currentTimeMillis()
        mutate(toast = "Created $cleanTitle") { snap ->
            val newConv = Conversation(
                id = convId,
                title = cleanTitle,
                subtitle = subtitle.ifBlank { kind.replaceFirstChar { it.uppercase() } },
                lastMessage = "No messages yet",
                lastTimeLabel = time,
                unreadCount = 0L,
                avatarInitials = initials,
                avatarTone = tone,
                kind = kind,
                online = false,
                memberCount = if (kind == "direct") 2L else (1L + memberCodes.size.toLong()),
                updatedAtMs = nowMs
            )
            snap.copy(conversations = listOf(newConv) + snap.conversations)
        }
        val hash = _activeHashId.value
        if (!hash.isNullOrBlank() && (kind == "group" || kind == "channel")) {
            viewModelScope.launch {
                val res = apiClient.createChat(hash, cleanTitle, memberCodes = memberCodes, kind = kind)
                if (res is ApiResult.Ok) {
                    syncRemoteChats(hash)
                }
            }
        }
    }

    fun toggleStar(conversationId: String, messageId: String, starred: Boolean) {
        mutate { snap ->
            val msgs = snap.messagesByConv[conversationId].orEmpty().map { m ->
                if (m.id == messageId) m.copy(starred = starred) else m
            }
            snap.copy(messagesByConv = snap.messagesByConv + (conversationId to msgs))
        }
    }

    fun reactMessage(conversationId: String, messageId: String, reaction: String) {
        mutate { snap ->
            val msgs = snap.messagesByConv[conversationId].orEmpty().map { m ->
                if (m.id == messageId) m.copy(reaction = reaction) else m
            }
            snap.copy(messagesByConv = snap.messagesByConv + (conversationId to msgs))
        }
        val hash = _activeHashId.value
        val seq = messageId.substringAfterLast("_").toLongOrNull()
        if (!hash.isNullOrBlank() && seq != null && seq > 0L) {
            viewModelScope.launch { apiClient.reactMessageRemote(hash, conversationId, seq, reaction) }
        }
    }

    fun updateProfile(updates: Map<String, Any>, successMsg: String = "Profile saved") {
        val requestedHash = (updates["hashCodeId"] as? String)?.trim()?.uppercase(Locale.US)
        if (!requestedHash.isNullOrBlank() && requestedHash != _activeHashId.value && updates.size == 1) {
            rotateCurrentHash(requestedHash)
            return
        }
        val toastOut = successMsg.ifBlank { null }
        mutate(toast = toastOut) { snap ->
            var p = snap.profile
            updates.forEach { (k, v) ->
                when (k) {
                    "displayName" -> {
                        val name = (v as? String)?.trim().orEmpty()
                        if (name.isNotEmpty()) {
                            val initials = name.split(" ")
                                .mapNotNull { it.firstOrNull()?.uppercaseChar() }
                                .take(2)
                                .joinToString("")
                                .ifBlank { p.avatarInitials }
                            p = p.copy(displayName = name, avatarInitials = initials)
                        }
                    }
                    "handle" -> (v as? String)?.let { p = p.copy(handle = it.trim()) }
                    "bio" -> (v as? String)?.let { p = p.copy(bio = it.trim()) }
                    "statusText" -> (v as? String)?.let { p = p.copy(statusText = it.trim()) }
                    "frameStyle" -> (v as? String)?.let { p = p.copy(frameStyle = it) }
                    "phone" -> (v as? String)?.let { p = p.copy(phone = it.trim()) }
                    "recoveryEmail" -> (v as? String)?.let { p = p.copy(recoveryEmail = it.trim()) }
                    "hashCodeId" -> (v as? String)?.let { p = p.copy(hashCodeId = it.trim().uppercase(Locale.US)) }
                }
            }
            snap.copy(profile = p)
        }
        val activeHash = _activeHashId.value
        val newHandle = (updates["handle"] as? String)?.trim()?.removePrefix("@")
        if (!activeHash.isNullOrBlank() && !newHandle.isNullOrBlank()) {
            viewModelScope.launch {
                apiClient.setUsername(activeHash, newHandle)
            }
        }
    }

    fun updatePreferences(updates: Map<String, Any>, feedback: String? = null) {
        mutate(toast = feedback) { snap ->
            var pr = snap.preferences
            updates.forEach { (k, v) ->
                when (k) {
                    "themeMode" -> (v as? String)?.let { pr = pr.copy(themeMode = it) }
                    "accentId" -> (v as? String)?.let { pr = pr.copy(accentId = it) }
                    "fontScale" -> (v as? String)?.let { pr = pr.copy(fontScale = it) }
                    "wallpaperId" -> (v as? String)?.let { pr = pr.copy(wallpaperId = it) }
                    "appLockEnabled" -> (v as? Boolean)?.let { pr = pr.copy(appLockEnabled = it) }
                    "appLockPinHash" -> (v as? String)?.let { pr = pr.copy(appLockPinHash = it) }
                    "biometricEnabled" -> (v as? Boolean)?.let { pr = pr.copy(biometricEnabled = it) }
                    "readReceipts" -> (v as? Boolean)?.let { pr = pr.copy(readReceipts = it) }
                    "typingIndicators" -> (v as? Boolean)?.let { pr = pr.copy(typingIndicators = it) }
                    "lastSeenVisibility" -> (v as? String)?.let { pr = pr.copy(lastSeenVisibility = it) }
                    "disappearingTimer" -> (v as? String)?.let { pr = pr.copy(disappearingTimer = it) }
                    "mediaAutoDownload" -> (v as? Boolean)?.let { pr = pr.copy(mediaAutoDownload = it) }
                    "notificationsEnabled" -> (v as? Boolean)?.let { pr = pr.copy(notificationsEnabled = it) }
                    "reduceMotion" -> (v as? Boolean)?.let { pr = pr.copy(reduceMotion = it) }
                }
            }
            snap.copy(preferences = pr)
        }
        val activeHash = _activeHashId.value
        val pr = _snapshot.value?.preferences
        if (!activeHash.isNullOrBlank() && pr != null &&
            (updates.containsKey("readReceipts") || updates.containsKey("typingIndicators") || updates.containsKey("lastSeenVisibility"))
        ) {
            viewModelScope.launch {
                apiClient.updatePrivacy(activeHash, pr.readReceipts, pr.typingIndicators, pr.lastSeenVisibility)
            }
        }
    }

    fun getStorageStats(): Triple<Long, Int, Int> {
        val hash = _activeHashId.value ?: return Triple(0L, 0, 0)
        val snap = _snapshot.value ?: return Triple(0L, 0, 0)
        val allMsgs = snap.messagesByConv.values.flatten()
        val mediaItems = allMsgs.count { it.kind in setOf("image", "file", "voice", "video_note") }
        return Triple(store.estimateSnapshotBytes(hash), allMsgs.size, mediaItems)
    }

    fun clearAppCache() {
        val clearedBytes = store.clearAppCacheBytes()
        val kb = (clearedBytes / 1024L).coerceAtLeast(0L)
        _toastMessage.value = if (kb > 0L) "Cleared $kb KB temporary cache" else "Cache is already clean"
    }

    fun scheduleMessage(conversationId: String, recipientName: String, text: String, whenLabel: String) {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) return
        mutate(toast = "Scheduled for $whenLabel") { snap ->
            val item = ScheduledMessage(
                id = LocalTalqentStore.newId("sch"),
                conversationId = conversationId,
                recipientName = recipientName.ifBlank { "Contact" },
                text = cleanText,
                scheduledLabel = whenLabel,
                status = "pending"
            )
            snap.copy(scheduled = listOf(item) + snap.scheduled)
        }
        val hash = _activeHashId.value
        if (!hash.isNullOrBlank()) {
            viewModelScope.launch { apiClient.scheduleMessageRemote(hash, conversationId, cleanText, whenLabel) }
        }
    }

    fun deleteScheduled(id: String) {
        mutate { snap ->
            snap.copy(scheduled = snap.scheduled.filterNot { it.id == id })
        }
    }

    fun logCall(
        peerName: String,
        mediaType: String,
        direction: String = "outgoing",
        duration: String = "Just now"
    ) {
        mutate { snap ->
            val item = CallLog(
                id = LocalTalqentStore.newId("call"),
                peerName = peerName,
                avatarInitials = peerName.take(2).uppercase(Locale.US),
                avatarTone = if (direction == "missed") "terracotta" else "teal",
                direction = direction,
                mediaType = mediaType,
                timeLabel = LocalTalqentStore.nowLabel(),
                durationLabel = duration
            )
            snap.copy(calls = listOf(item) + snap.calls)
        }
    }

    fun createMeeting(title: String, scheduleLabel: String, notes: String) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val meetAt = scheduleLabel.ifBlank { "Today · 6:00 PM" }
        mutate(toast = "Meeting scheduled") { snap ->
            val code = "tq-" + (100..999).random() + "-" + (100..999).random()
            val item = Meeting(
                id = LocalTalqentStore.newId("mtg"),
                title = cleanTitle,
                hostName = snap.profile.displayName,
                scheduleLabel = meetAt,
                code = code,
                participantsCount = 1L,
                status = "upcoming",
                notes = notes
            )
            snap.copy(meetings = listOf(item) + snap.meetings)
        }
        val hash = _activeHashId.value
        if (!hash.isNullOrBlank()) {
            viewModelScope.launch { apiClient.createMeeting(hash, cleanTitle, meetAt) }
        }
    }

    fun postStatus(caption: String, accentTone: String) {
        val clean = caption.trim()
        if (clean.isEmpty()) return
        mutate(toast = "Status published") { snap ->
            val item = StatusPost(
                id = LocalTalqentStore.newId("st"),
                authorName = snap.profile.displayName,
                avatarInitials = snap.profile.avatarInitials,
                avatarTone = accentTone,
                caption = clean,
                accentTone = accentTone,
                timeLabel = "Just now",
                viewed = true,
                ownPost = true
            )
            snap.copy(statuses = listOf(item) + snap.statuses)
        }
    }

    fun markStatusViewed(statusId: String) {
        mutate { snap ->
            snap.copy(
                statuses = snap.statuses.map { st ->
                    if (st.id == statusId) st.copy(viewed = true) else st
                }
            )
        }
    }

    fun addBroadcast(name: String, count: Long) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        mutate(toast = "Broadcast list added") { snap ->
            val item = BroadcastList(
                id = LocalTalqentStore.newId("bc"),
                name = clean,
                recipientCount = count.coerceAtLeast(1L),
                lastMessage = "List ready",
                timeLabel = "Just now"
            )
            snap.copy(broadcasts = listOf(item) + snap.broadcasts)
        }
    }

    /** Sends one message to up to 50 chats via `POST /api/broadcasts`. */
    fun sendBroadcastMessage(chatIds: List<String>, text: String) {
        val hash = _activeHashId.value ?: return
        val clean = text.trim()
        if (clean.isEmpty() || chatIds.isEmpty()) return
        viewModelScope.launch {
            when (val res = apiClient.sendBroadcast(hash, chatIds, clean, cid = LocalTalqentStore.newId("bcmsg"))) {
                is ApiResult.Ok -> _toastMessage.value = "Broadcast sent to ${res.value.sent} chat${if (res.value.sent == 1) "" else "s"}"
                is ApiResult.Err -> _toastMessage.value = res.message
            }
        }
    }

    fun unblockUser(blockedId: String) {
        mutate(toast = "User unblocked") { snap ->
            snap.copy(blocked = snap.blocked.filterNot { it.id == blockedId })
        }
        val activeHash = _activeHashId.value
        if (!activeHash.isNullOrBlank()) {
            viewModelScope.launch { apiClient.blockUser(activeHash, blockedId, blocked = false) }
        }
    }

    fun blockUser(targetCode: String, displayName: String) {
        val cleanCode = targetCode.trim()
        if (cleanCode.isEmpty()) return
        mutate(toast = "Blocked $displayName") { snap ->
            val exists = snap.blocked.any { it.id == cleanCode }
            val next = if (exists) snap.blocked else listOf(
                BlockedUser(id = cleanCode, displayName = displayName.ifBlank { cleanCode }, blockedAtLabel = LocalTalqentStore.nowLabel())
            ) + snap.blocked
            snap.copy(blocked = next)
        }
        val activeHash = _activeHashId.value
        if (!activeHash.isNullOrBlank()) {
            viewModelScope.launch { apiClient.blockUser(activeHash, cleanCode, blocked = true) }
        }
    }

    fun removeDevice(deviceId: String) {
        mutate(toast = "Device unlinked") { snap ->
            snap.copy(devices = snap.devices.filterNot { it.id == deviceId })
        }
        val hash = _activeHashId.value
        if (!hash.isNullOrBlank()) {
            viewModelScope.launch { apiClient.deleteDevice(hash, deviceId) }
        }
    }

    fun handleJoinRequest(requestId: String, name: String, status: String) {
        mutate(toast = "$name $status") { snap ->
            val updatedRequests = snap.joinRequests.map { req ->
                if (req.id == requestId) req.copy(status = status) else req
            }
            val newLog = AdminLogEntry(
                id = LocalTalqentStore.newId("log"),
                actor = snap.profile.displayName,
                action = "${status.replaceFirstChar { it.uppercase() }} join request",
                target = name,
                timeLabel = LocalTalqentStore.nowLabel(),
                severity = "info"
            )
            snap.copy(
                joinRequests = updatedRequests,
                adminLogs = listOf(newLog) + snap.adminLogs
            )
        }
    }

    fun askTalqentAi(prompt: String) {
        val clean = prompt.trim()
        if (clean.isEmpty() || _aiBusy.value) return
        _aiError.value = null
        _aiBusy.value = true
        _aiStreamingText.value = ""

        val contextSummary = when (val state = conversationsState.value) {
            is UiState.Success -> state.data.filter { !it.hidden && !it.archived }
                .take(8)
                .joinToString("\n") {
                    "- ${it.title} (${it.kind}, unread=${it.unreadCount}): \"${it.lastMessage}\" [${it.lastTimeLabel}]"
                }
            else -> ""
        }

        viewModelScope.launch {
            try {
                appendAiMessage("user", clean)
                var latestText = ""
                aiRepository.streamReply(clean, contextSummary).collect { partial ->
                    latestText = partial
                    _aiStreamingText.value = partial
                }
                if (latestText.isNotBlank()) {
                    appendAiMessage("model", latestText)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Talqent AI timed out", e)
                _aiError.value = "Talqent AI timed out. Please try again in a moment."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Talqent AI error", e)
                _aiError.value = e.localizedMessage ?: "Talqent AI encountered an error. Please try again."
            } finally {
                _aiStreamingText.value = null
                _aiBusy.value = false
            }
        }
    }

    private fun appendAiMessage(role: String, text: String) {
        mutate { snap ->
            val msg = AiMessage(
                id = LocalTalqentStore.newId("ai"),
                role = role,
                text = text,
                timeLabel = LocalTalqentStore.nowLabel()
            )
            snap.copy(aiMessages = snap.aiMessages + msg)
        }
    }

    fun clearAiThread() {
        _aiError.value = null
        mutate { snap ->
            snap.copy(aiMessages = emptyList())
        }
    }

    fun clearAiError() {
        _aiError.value = null
    }
}
