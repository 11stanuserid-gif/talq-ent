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
import com.example.data.remote.CallConfig
import com.example.data.remote.CallParticipant
import com.example.data.remote.FeatureFlags
import com.example.data.remote.IceConfig
import com.example.data.remote.IncomingCall
import com.example.data.remote.LoginApiResult
import com.example.data.remote.RemoteSearchChat
import com.example.data.remote.RemoteSearchResponse
import com.example.data.remote.TalqentApiClient
import com.example.data.remote.TalqentSocketEvent
import com.example.data.remote.TalqentWebSocketManager
import com.example.data.remote.TwoFactorSetup
import com.example.data.remote.WaitlistEntry
import com.example.data.repository.TalqentAiRepository
import com.example.util.BackupCryptoHelper
import com.example.util.timerLabelToMillis
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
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

object TalqentValidation {
    private val usernameRegex = Regex("^[a-z0-9][a-z0-9_]{2,23}$")
    private val reservedUsernames = setOf("admin", "support", "system", "talqent", "root", "help", "moderator")

    fun normalizeUsername(raw: String): String =
        raw.trim().removePrefix("@").trim().lowercase(Locale.US)

    fun validateUsernameFormat(raw: String, allowEmpty: Boolean = true): String? {
        val clean = normalizeUsername(raw)
        if (clean.isEmpty()) {
            return if (allowEmpty) null else "Enter a username (3–24 chars)."
        }
        if (clean.length < 3) return "Username must be at least 3 characters."
        if (clean.length > 24) return "Username can be at most 24 characters."
        if (clean.contains("__")) return "Avoid double underscores (__) in username."
        if (!usernameRegex.matches(clean)) {
            return "Use letters, numbers, or _ (must start with a letter or number)."
        }
        if (clean in reservedUsernames) return "\"@$clean\" is a reserved username."
        return null
    }

    fun validateDisplayName(raw: String): String? {
        val clean = raw.trim()
        if (clean.isEmpty()) return "Enter your display name."
        if (clean.length < 2) return "Name must be at least 2 characters."
        if (clean.length > 60) return "Name is too long (max 60 characters)."
        return null
    }

    fun validateConnectCode(raw: String): String? {
        return validateUsernameFormat(raw, allowEmpty = false)
    }

    /**
     * Extracts a group/channel invite token strictly from a URL/link
     * (e.g. https://chat.coinivo.bond/join/<code> or talqent://join/<code>).
     */
    fun extractInviteCodeFromUrl(raw: String): String? {
        val clean = raw.trim()
        if (clean.isEmpty()) return null
        val lower = clean.lowercase(Locale.US)
        val isUrl = lower.startsWith("https://") || lower.startsWith("http://") || lower.startsWith("talqent://")
        if (!isUrl) return null
        val uri = runCatching { android.net.Uri.parse(clean) }.getOrNull() ?: return null
        val segments = uri.pathSegments.filter { it.isNotBlank() }
        val joinIdx = segments.indexOfFirst { it.equals("join", ignoreCase = true) || it.equals("j", ignoreCase = true) }
        val token = when {
            joinIdx >= 0 && joinIdx + 1 < segments.size -> segments[joinIdx + 1]
            segments.isNotEmpty() -> segments.last()
            else -> uri.getQueryParameter("code").orEmpty()
        }.trim()
        return token.takeIf { it.length >= 3 }
    }

    /**
     * Extracts a meeting room identifier from a meeting link/URL
     * (e.g. https://chat.coinivo.bond/meet/<code> or talqent://meet/<code>).
     */
    fun extractMeetingCodeFromUrl(raw: String): String? {
        val clean = raw.trim()
        if (clean.isEmpty()) return null
        val lower = clean.lowercase(Locale.US)
        val isUrl = lower.startsWith("https://") || lower.startsWith("http://") || lower.startsWith("talqent://")
        if (!isUrl) return null
        val uri = runCatching { android.net.Uri.parse(clean) }.getOrNull() ?: return null
        val segments = uri.pathSegments.filter { it.isNotBlank() }
        val meetIdx = segments.indexOfFirst {
            it.equals("meet", ignoreCase = true) || it.equals("room", ignoreCase = true) || it.equals("join", ignoreCase = true)
        }
        val token = when {
            meetIdx >= 0 && meetIdx + 1 < segments.size -> segments[meetIdx + 1]
            segments.isNotEmpty() -> segments.last()
            else -> uri.getQueryParameter("room").orEmpty().ifBlank { uri.getQueryParameter("code").orEmpty() }
        }.trim()
        return token.takeIf { it.length >= 3 }
    }
}

data class ActiveCallSession(
    val callId: String = "",
    val chatId: String = "",
    val peerName: String = "",
    val mediaType: String = "voice",
    val status: String = "idle",
    val detail: String = "",
    val error: String? = null,
    val muted: Boolean = false,
    val video: Boolean = false,
    val handRaised: Boolean = false,
    val isHost: Boolean = false,
    val locked: Boolean = false,
    val waitroom: Boolean = false,
    val waitingInRoom: Boolean = false,
    val recordingActive: Boolean = false,
    val turnAvailable: Boolean = false,
    val sfuConfigured: Boolean = false,
    val sfuSessionId: String = "",
    val acceptedAtMs: Long = 0L,
    val participants: List<CallParticipant> = emptyList(),
    val waitlist: List<WaitlistEntry> = emptyList()
)

sealed class UsernameCheckState {
    data object Idle : UsernameCheckState()
    data class Checking(val username: String) : UsernameCheckState()
    data class Available(val username: String, val verifiedRemote: Boolean = true) : UsernameCheckState()
    data class Taken(val username: String, val reason: String) : UsernameCheckState()
    data class Invalid(val reason: String) : UsernameCheckState()
}

data class LiveSearchUiState(
    val query: String = "",
    val isSearching: Boolean = false,
    val error: String? = null,
    val results: RemoteSearchResponse = RemoteSearchResponse()
)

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

    private val _isRefreshingChats = MutableStateFlow(false)
    val isRefreshingChats: StateFlow<Boolean> = _isRefreshingChats.asStateFlow()

    private val _isRefreshingCalls = MutableStateFlow(false)
    val isRefreshingCalls: StateFlow<Boolean> = _isRefreshingCalls.asStateFlow()

    private val _isRefreshingMeetings = MutableStateFlow(false)
    val isRefreshingMeetings: StateFlow<Boolean> = _isRefreshingMeetings.asStateFlow()

    private val _usernameCheckState = MutableStateFlow<UsernameCheckState>(UsernameCheckState.Idle)
    val usernameCheckState: StateFlow<UsernameCheckState> = _usernameCheckState.asStateFlow()

    private val _liveSearchState = MutableStateFlow(LiveSearchUiState())
    val liveSearchState: StateFlow<LiveSearchUiState> = _liveSearchState.asStateFlow()

    private val _discoveredChannels = MutableStateFlow<UiState<List<RemoteSearchChat>>>(UiState.Success(emptyList()))
    val discoveredChannels: StateFlow<UiState<List<RemoteSearchChat>>> = _discoveredChannels.asStateFlow()

    private val _typingChats = MutableStateFlow<Map<String, String>>(emptyMap())
    val typingChats: StateFlow<Map<String, String>> = _typingChats.asStateFlow()

    private val _activeCallSession = MutableStateFlow(ActiveCallSession())
    val activeCallSession: StateFlow<ActiveCallSession> = _activeCallSession.asStateFlow()

    private val _incomingCall = MutableStateFlow<IncomingCall?>(null)
    val incomingCall: StateFlow<IncomingCall?> = _incomingCall.asStateFlow()

    private val _callConfig = MutableStateFlow(CallConfig())
    val callConfig: StateFlow<CallConfig> = _callConfig.asStateFlow()

    private val _iceConfig = MutableStateFlow(IceConfig())
    val iceConfig: StateFlow<IceConfig> = _iceConfig.asStateFlow()

    private var callHeartbeatJob: Job? = null
    private var incomingPollJob: Job? = null
    private var usernameCheckJob: Job? = null
    private var liveSearchJob: Job? = null
    private val typingClearJobs = mutableMapOf<String, Job>()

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

    /** Uploads any previous-session uncaught crash trace (scrubbed of login hash) to POST /api/errors/report. */
    fun flushPendingCrashReport(report: com.example.util.PendingCrashReport) {
        viewModelScope.launch {
            when (
                val res = apiClient.reportClientError(
                    message = report.message,
                    path = report.path,
                    stack = report.stack,
                    level = "fatal"
                )
            ) {
                is ApiResult.Ok -> Log.d(TAG, "Uploaded pending crash report to backend.")
                is ApiResult.Err -> Log.w(TAG, "Crash report upload skipped: ${res.message}")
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
        syncRemoteCallHistory(hash)
        syncRemoteMeetings(hash)
        syncRemoteStatuses(hash)
        syncRemoteScheduled(hash)
        loadCallInfrastructure(hash)
        pollIncomingCalls(hash)
        syncDeviceAndSecurityState(hash)
        fetchFeatureFlags(hash)
        fetchTwoFactorStatus(hash)
    }

    /** Loads TURN/SFU availability (`GET /api/call/config`) and ICE servers (`GET /api/ice`). */
    fun loadCallInfrastructure(hashOverride: String? = null) {
        val hash = hashOverride ?: _activeHashId.value ?: return
        viewModelScope.launch {
            when (val cfg = apiClient.getCallConfig(hash)) {
                is ApiResult.Ok -> {
                    _callConfig.value = cfg.value
                    _activeCallSession.value = _activeCallSession.value.copy(
                        sfuConfigured = cfg.value.sfuConfigured
                    )
                }
                is ApiResult.Err -> Log.d(TAG, "GET /api/call/config failed: ${cfg.message}")
            }
            when (val ice = apiClient.getIceConfig(hash)) {
                is ApiResult.Ok -> {
                    _iceConfig.value = ice.value
                    _activeCallSession.value = _activeCallSession.value.copy(
                        turnAvailable = ice.value.turnAvailable
                    )
                }
                is ApiResult.Err -> Log.d(TAG, "GET /api/ice failed: ${ice.message}")
            }
        }
    }

    /** Polls `GET /api/call/incoming` in case a WS call invite was missed. */
    fun pollIncomingCalls(hashOverride: String? = null) {
        val hash = hashOverride ?: _activeHashId.value ?: return
        incomingPollJob?.cancel()
        incomingPollJob = viewModelScope.launch {
            when (val res = apiClient.getIncomingCalls(hash)) {
                is ApiResult.Ok -> {
                    val latest = res.value.firstOrNull()
                    if (latest != null && _activeCallSession.value.status == "idle") {
                        _incomingCall.value = latest
                    }
                }
                is ApiResult.Err -> Log.d(TAG, "GET /api/call/incoming skipped: ${res.message}")
            }
        }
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

    fun syncRemoteChats(hashOverride: String? = null, manual: Boolean = false) {
        val hash = hashOverride ?: _activeHashId.value ?: return
        _isRefreshingChats.value = true
        viewModelScope.launch {
            try {
                when (val loginRes = apiClient.login(hash)) {
                    is ApiResult.Ok -> {
                        _remoteAgentCode.value = loginRes.value.code
                        if (loginRes.value.username.isNotBlank()) {
                            val remoteHandle = "@${loginRes.value.username.removePrefix("@")}"
                            if (_snapshot.value?.profile?.handle.isNullOrBlank()) {
                                mutate { snap -> snap.copy(profile = snap.profile.copy(handle = remoteHandle)) }
                            }
                        }
                    }
                    is ApiResult.Err -> Log.d(TAG, "Remote login skipped/failed: ${loginRes.message}")
                }
                when (val res = apiClient.listChats(hash)) {
                    is ApiResult.Ok -> {
                        mutate { snap ->
                            val existingById = snap.conversations.associateBy { it.id }
                            val merged = snap.conversations.map { local ->
                                val remote = res.value.firstOrNull { it.id == local.id }
                                if (remote == null) {
                                    local
                                } else {
                                    local.copy(
                                        title = remote.title.ifBlank { local.title },
                                        kind = remote.kind.ifBlank { local.kind },
                                        lastMessage = remote.lastMessage.ifBlank { local.lastMessage },
                                        lastTimeLabel = remote.lastTime.ifBlank { local.lastTimeLabel },
                                        unreadCount = remote.unreadCount,
                                        pinned = remote.pinned,
                                        muted = remote.muted,
                                        archived = remote.archived,
                                        memberCount = remote.memberCount.toLong().coerceAtLeast(local.memberCount),
                                        subtitle = remote.description.ifBlank { local.subtitle }
                                    )
                                }
                            }.toMutableList()
                            res.value.forEach { rc ->
                                if (!existingById.containsKey(rc.id)) {
                                    merged.add(
                                        Conversation(
                                            id = rc.id,
                                            title = rc.title,
                                            kind = rc.kind,
                                            subtitle = rc.description,
                                            lastMessage = rc.lastMessage.ifBlank { "No messages yet" },
                                            lastTimeLabel = rc.lastTime,
                                            unreadCount = rc.unreadCount,
                                            pinned = rc.pinned,
                                            muted = rc.muted,
                                            archived = rc.archived,
                                            memberCount = rc.memberCount.toLong(),
                                            avatarInitials = rc.title.take(2).uppercase(Locale.US),
                                            updatedAtMs = System.currentTimeMillis()
                                        )
                                    )
                                }
                            }
                            snap.copy(conversations = merged)
                        }
                    }
                    is ApiResult.Err -> {
                        Log.d(TAG, "Remote chats sync skipped: ${res.message}")
                        if (manual) _toastMessage.value = "Could not refresh chats (${res.message})"
                    }
                }
            } finally {
                _isRefreshingChats.value = false
            }
        }
    }

    fun syncRemoteCallHistory(hashOverride: String? = null, manual: Boolean = false) {
        val hash = hashOverride ?: _activeHashId.value ?: return
        _isRefreshingCalls.value = true
        viewModelScope.launch {
            try {
                when (val res = apiClient.getCallHistory(hash)) {
                    is ApiResult.Ok -> {
                        val arr = res.value.optJSONArray("calls")
                            ?: res.value.optJSONArray("history")
                            ?: res.value.optJSONArray("items")
                        if (arr != null) {
                            val remoteCalls = buildList {
                                for (i in 0 until arr.length()) {
                                    val obj = arr.optJSONObject(i) ?: continue
                                    val id = obj.optString("id").ifBlank { "rcall_$i" }
                                    val peer = obj.optString("peerName")
                                        .ifBlank { obj.optString("peer") }
                                        .ifBlank { obj.optString("title") }
                                        .ifBlank { "Contact" }
                                    val dir = obj.optString("direction", "outgoing").lowercase(Locale.US)
                                    val media = obj.optString("mediaType", obj.optString("type", "voice")).lowercase(Locale.US)
                                    add(
                                        CallLog(
                                            id = id,
                                            peerName = peer,
                                            avatarInitials = peer.take(2).uppercase(Locale.US),
                                            avatarTone = if (dir == "missed") "terracotta" else "teal",
                                            direction = dir,
                                            mediaType = if (media == "video") "video" else "voice",
                                            timeLabel = obj.optString("time", obj.optString("createdAt", "Synced")),
                                            durationLabel = obj.optString("duration", "0:00")
                                        )
                                    )
                                }
                            }
                            mutate { snap ->
                                val existingIds = snap.calls.map { it.id }.toSet()
                                val additions = remoteCalls.filterNot { it.id in existingIds }
                                if (additions.isEmpty() && snap.calls.isNotEmpty()) snap
                                else snap.copy(calls = (remoteCalls + snap.calls.filterNot { c -> remoteCalls.any { it.id == c.id } }))
                            }
                        }
                    }
                    is ApiResult.Err -> {
                        Log.d(TAG, "Remote calls sync skipped: ${res.message}")
                        if (manual) _toastMessage.value = "Could not refresh calls (${res.message})"
                    }
                }
            } finally {
                _isRefreshingCalls.value = false
            }
        }
    }

    fun syncRemoteMeetings(hashOverride: String? = null, manual: Boolean = false) {
        val hash = hashOverride ?: _activeHashId.value ?: return
        _isRefreshingMeetings.value = true
        viewModelScope.launch {
            try {
                when (val mtgRes = apiClient.getMeetings(hash)) {
                    is ApiResult.Ok -> {
                        val remoteMeetings = mtgRes.value.map { rm ->
                            Meeting(
                                id = rm.id,
                                title = rm.title,
                                hostName = rm.hostName.ifBlank { _snapshot.value?.profile?.displayName ?: "Host" },
                                scheduleLabel = rm.meetAt.ifBlank { "Instant meeting" },
                                code = rm.code,
                                participantsCount = rm.callCount.coerceAtLeast(1).toLong(),
                                status = rm.status,
                                notes = ""
                            )
                        }
                        mutate { snap ->
                            val merged = (remoteMeetings + snap.meetings.filterNot { lm ->
                                remoteMeetings.any { it.id == lm.id }
                            })
                            snap.copy(meetings = merged)
                        }
                    }
                    is ApiResult.Err -> {
                        Log.d(TAG, "Remote meetings sync skipped: ${mtgRes.message}")
                        if (manual) _toastMessage.value = "Could not refresh rooms (${mtgRes.message})"
                    }
                }
            } finally {
                _isRefreshingMeetings.value = false
            }
        }
    }

    fun syncRemoteStatuses(hashOverride: String? = null) {
        val hash = hashOverride ?: _activeHashId.value ?: return
        viewModelScope.launch {
            when (val res = apiClient.getStatuses(hash)) {
                is ApiResult.Ok -> {
                    val arr = res.value.optJSONArray("statuses") ?: res.value.optJSONArray("items") ?: return@launch
                    val remote = buildList {
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            val id = obj.optString("id").ifBlank { "rst_$i" }
                            val author = obj.optString("authorName").ifBlank { obj.optString("name") }.ifBlank { "Member" }
                            val caption = obj.optString("text", obj.optString("caption", ""))
                            if (caption.isBlank()) continue
                            add(
                                StatusPost(
                                    id = id,
                                    authorName = author,
                                    avatarInitials = author.take(2).uppercase(Locale.US),
                                    caption = caption,
                                    timeLabel = obj.optString("time", obj.optString("createdAt", "Live")),
                                    accentTone = obj.optString("tone", "teal"),
                                    viewed = obj.optBoolean("viewed", false)
                                )
                            )
                        }
                    }
                    if (remote.isNotEmpty()) {
                        mutate { snap ->
                            val existingIds = snap.statuses.map { it.id }.toSet()
                            snap.copy(statuses = remote + snap.statuses.filterNot { it.id in existingIds })
                        }
                    }
                }
                is ApiResult.Err -> Log.d(TAG, "Remote statuses sync skipped: ${res.message}")
            }
        }
    }

    fun syncRemoteScheduled(hashOverride: String? = null) {
        val hash = hashOverride ?: _activeHashId.value ?: return
        viewModelScope.launch {
            when (val res = apiClient.getScheduled(hash)) {
                is ApiResult.Ok -> {
                    val arr = res.value.optJSONArray("scheduled") ?: res.value.optJSONArray("items") ?: return@launch
                    val remote = buildList {
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            val id = obj.optString("id").ifBlank { "rsch_$i" }
                            val text = obj.optString("text")
                            if (text.isBlank()) continue
                            add(
                                ScheduledMessage(
                                    id = id,
                                    conversationId = obj.optString("chatId"),
                                    recipientName = obj.optString("recipientName", "Chat"),
                                    text = text,
                                    scheduledLabel = obj.optString("sendAt", "Pending"),
                                    status = obj.optString("status", "pending")
                                )
                            )
                        }
                    }
                    if (remote.isNotEmpty()) {
                        mutate { snap ->
                            val existingIds = snap.scheduled.map { it.id }.toSet()
                            snap.copy(scheduled = remote + snap.scheduled.filterNot { it.id in existingIds })
                        }
                    }
                }
                is ApiResult.Err -> Log.d(TAG, "Remote scheduled sync skipped: ${res.message}")
            }
        }
    }

    fun loadDiscoveredChannels() {
        val hash = _activeHashId.value ?: return
        _discoveredChannels.value = UiState.Loading
        viewModelScope.launch {
            when (val res = apiClient.discoverChannels(hash)) {
                is ApiResult.Ok -> {
                    val arr = res.value.optJSONArray("channels")
                        ?: res.value.optJSONArray("chats")
                        ?: res.value.optJSONArray("items")
                    val list = buildList {
                        if (arr != null) {
                            for (i in 0 until arr.length()) {
                                val obj = arr.optJSONObject(i) ?: continue
                                val id = obj.optString("id").ifBlank { obj.optString("chatId") }
                                val code = obj.optString("code").ifBlank { obj.optString("chatCode") }
                                val title = obj.optString("title").ifBlank { obj.optString("name") }.ifBlank { "Channel" }
                                if (id.isNotBlank() || code.isNotBlank()) {
                                    add(
                                        RemoteSearchChat(
                                            id = id,
                                            code = code,
                                            title = title,
                                            kind = "channel",
                                            memberCount = obj.optInt("memberCount", obj.optInt("members", 0)),
                                            about = obj.optString("about", obj.optString("description", ""))
                                        )
                                    )
                                }
                            }
                        }
                    }
                    _discoveredChannels.value = UiState.Success(list)
                }
                is ApiResult.Err -> _discoveredChannels.value = UiState.Error(res.message)
            }
        }
    }

    fun syncJoinRequests(chatId: String? = null) {
        val hash = _activeHashId.value ?: return
        viewModelScope.launch {
            when (val res = apiClient.getJoinRequests(hash, chatId)) {
                is ApiResult.Ok -> {
                    val arr = res.value.optJSONArray("requests") ?: res.value.optJSONArray("items") ?: return@launch
                    val list = buildList {
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            val id = obj.optString("id").ifBlank { obj.optString("agentCode", "req_$i") }
                            val name = obj.optString("name").ifBlank { obj.optString("agentName", id) }
                            add(
                                JoinRequest(
                                    id = id,
                                    channelName = obj.optString("chatTitle", "Group"),
                                    applicantName = name,
                                    handle = obj.optString("username", "").let { if (it.isNotBlank()) "@${it.removePrefix("@")}" else "" },
                                    note = obj.optString("note", obj.optString("agentCode", "")),
                                    status = obj.optString("status", "pending")
                                )
                            )
                        }
                    }
                    if (list.isNotEmpty()) {
                        mutate { snap -> snap.copy(joinRequests = list) }
                    }
                }
                is ApiResult.Err -> Log.d(TAG, "Join requests sync skipped: ${res.message}")
            }
        }
    }

    fun syncAdminLogs(chatId: String) {
        val hash = _activeHashId.value ?: return
        if (chatId.isBlank()) return
        viewModelScope.launch {
            when (val res = apiClient.getAdminLogs(hash, chatId)) {
                is ApiResult.Ok -> {
                    val arr = res.value.optJSONArray("logs") ?: res.value.optJSONArray("items") ?: return@launch
                    val entries = buildList {
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            add(
                                AdminLogEntry(
                                    id = obj.optString("id").ifBlank { "alog_$i" },
                                    actor = obj.optString("actor", "Admin"),
                                    action = obj.optString("action", "Updated"),
                                    target = obj.optString("target", ""),
                                    timeLabel = obj.optString("time", obj.optString("createdAt", ""))
                                )
                            )
                        }
                    }
                    if (entries.isNotEmpty()) {
                        mutate { snap -> snap.copy(adminLogs = entries) }
                    }
                }
                is ApiResult.Err -> Log.d(TAG, "Admin logs sync skipped: ${res.message}")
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
                        val remoteHandle = "@${res.agent.username.removePrefix("@")}"
                        mutate { snap -> snap.copy(profile = snap.profile.copy(handle = remoteHandle)) }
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
        username: String = "",
        fallbackHash: String,
        onComplete: (Boolean, String?) -> Unit
    ) {
        val cleanName = displayName.trim().ifBlank { "Talqent User" }
        val cleanHandle = TalqentValidation.normalizeUsername(username)
        viewModelScope.launch {
            when (val res = apiClient.register(cleanName)) {
                is ApiResult.Ok -> {
                    val liveHash = res.value.hash.ifBlank { fallbackHash }
                    _remoteAgentCode.value = res.value.agent.code
                    createHashAccount(res.value.agent.name.ifBlank { cleanName }, liveHash)
                    var usernameNotice: String? = null
                    if (cleanHandle.isNotBlank()) {
                        when (val uRes = apiClient.setUsername(liveHash, cleanHandle)) {
                            is ApiResult.Ok -> {
                                mutate { snap -> snap.copy(profile = snap.profile.copy(handle = "@$cleanHandle")) }
                            }
                            is ApiResult.Err -> {
                                usernameNotice = "Account created, but @$cleanHandle couldn't be set (${uRes.message})."
                            }
                        }
                    }
                    _toastMessage.value = usernameNotice ?: if (cleanHandle.isNotBlank()) {
                        "Account live · @$cleanHandle"
                    } else {
                        "Account live"
                    }
                    onComplete(true, null)
                }
                is ApiResult.Err -> {
                    Log.w(TAG, "Live register unavailable, using local hash: ${res.message}")
                    createHashAccount(cleanName, fallbackHash)
                    if (cleanHandle.isNotBlank()) {
                        mutate { snap -> snap.copy(profile = snap.profile.copy(handle = "@$cleanHandle")) }
                    }
                    onComplete(true, null)
                }
            }
        }
    }

    /** Checks username format locally and queries backend directory for conflicts. */
    fun checkUsernameAvailability(rawHandle: String, currentHandle: String) {
        usernameCheckJob?.cancel()
        val clean = TalqentValidation.normalizeUsername(rawHandle)
        val currentClean = TalqentValidation.normalizeUsername(currentHandle)
        if (clean.isEmpty() || clean == currentClean) {
            _usernameCheckState.value = UsernameCheckState.Idle
            return
        }
        val formatError = TalqentValidation.validateUsernameFormat(clean, allowEmpty = true)
        if (formatError != null) {
            _usernameCheckState.value = UsernameCheckState.Invalid(formatError)
            return
        }
        val hash = _activeHashId.value.orEmpty()
        _usernameCheckState.value = UsernameCheckState.Checking(clean)
        usernameCheckJob = viewModelScope.launch {
            delay(340L)
            when (val res = apiClient.searchRemote(hash, "@$clean")) {
                is ApiResult.Ok -> {
                    val exactTaken = res.value.agents.any {
                        TalqentValidation.normalizeUsername(it.username) == clean
                    }
                    _usernameCheckState.value = if (exactTaken) {
                        UsernameCheckState.Taken(clean, "@$clean is already taken.")
                    } else {
                        UsernameCheckState.Available(clean, verifiedRemote = true)
                    }
                }
                is ApiResult.Err -> {
                    // Fallback gracefully to format-valid when directory search returns 401/offline
                    _usernameCheckState.value = UsernameCheckState.Available(clean, verifiedRemote = false)
                }
            }
        }
    }

    fun resetUsernameCheckState() {
        usernameCheckJob?.cancel()
        _usernameCheckState.value = UsernameCheckState.Idle
    }

    /** Validates and persists profile + @username on the live backend before returning success. */
    fun saveProfileWithUsernameAsync(
        displayName: String,
        rawHandle: String,
        bio: String,
        statusText: String,
        phone: String,
        onResult: (ok: Boolean, error: String?) -> Unit
    ) {
        val nameErr = TalqentValidation.validateDisplayName(displayName)
        if (nameErr != null) {
            onResult(false, nameErr)
            return
        }
        val cleanHandle = TalqentValidation.normalizeUsername(rawHandle)
        val handleErr = TalqentValidation.validateUsernameFormat(cleanHandle, allowEmpty = true)
        if (handleErr != null) {
            _usernameCheckState.value = UsernameCheckState.Invalid(handleErr)
            onResult(false, handleErr)
            return
        }
        val currentHandle = TalqentValidation.normalizeUsername(_snapshot.value?.profile?.handle.orEmpty())
        val activeHash = _activeHashId.value
        val handleChanged = cleanHandle != currentHandle

        viewModelScope.launch {
            if (handleChanged && !activeHash.isNullOrBlank()) {
                when (val res = apiClient.setUsername(activeHash, cleanHandle)) {
                    is ApiResult.Ok -> {
                        _usernameCheckState.value = if (cleanHandle.isNotEmpty()) {
                            UsernameCheckState.Available(cleanHandle)
                        } else {
                            UsernameCheckState.Idle
                        }
                    }
                    is ApiResult.Err -> {
                        _usernameCheckState.value = UsernameCheckState.Taken(cleanHandle, res.message)
                        onResult(false, res.message)
                        return@launch
                    }
                }
            }

            val cleanName = displayName.trim().take(80)
            val initials = cleanName.split(" ")
                .mapNotNull { it.firstOrNull()?.uppercaseChar() }
                .take(2)
                .joinToString("")
                .ifBlank { "TQ" }
            val formattedHandle = if (cleanHandle.isBlank()) "" else "@$cleanHandle"

            mutate(toast = if (handleChanged && cleanHandle.isNotBlank()) "Saved · $formattedHandle" else "Profile updated") { snap ->
                snap.copy(
                    profile = snap.profile.copy(
                        displayName = cleanName,
                        avatarInitials = initials,
                        handle = formattedHandle,
                        bio = bio.trim().take(300),
                        statusText = statusText.trim().take(120),
                        phone = phone.trim().take(40)
                    )
                )
            }
            onResult(true, null)
        }
    }

    /** Executes fast real-time backend search (`GET /api/search?q=`). */
    fun performLiveSearch(query: String) {
        liveSearchJob?.cancel()
        val clean = query.trim()
        if (clean.isEmpty()) {
            _liveSearchState.value = LiveSearchUiState()
            return
        }
        val hash = _activeHashId.value
        if (hash.isNullOrBlank()) {
            _liveSearchState.value = LiveSearchUiState(query = clean)
            return
        }
        _liveSearchState.value = _liveSearchState.value.copy(
            query = clean,
            isSearching = true,
            error = null
        )
        liveSearchJob = viewModelScope.launch {
            delay(85L)
            when (val res = apiClient.searchRemote(hash, clean)) {
                is ApiResult.Ok -> {
                    _liveSearchState.value = LiveSearchUiState(
                        query = clean,
                        isSearching = false,
                        error = null,
                        results = res.value
                    )
                }
                is ApiResult.Err -> {
                    _liveSearchState.value = _liveSearchState.value.copy(
                        query = clean,
                        isSearching = false,
                        error = res.message
                    )
                }
            }
        }
    }

    fun sendTypingIndicator() {
        wsManager.sendTyping()
    }

    fun connectDirectByCode(agentCode: String) {
        connectDirectByCodeAsync(agentCode) { _, _, _ -> }
    }

    fun connectDirectByCodeAsync(
        agentCode: String,
        onResult: (ok: Boolean, chatId: String?, error: String?) -> Unit
    ) {
        val hash = _activeHashId.value ?: run {
            onResult(false, null, "Sign in required.")
            return
        }
        val cleanUsername = TalqentValidation.normalizeUsername(agentCode)
        val err = TalqentValidation.validateUsernameFormat(cleanUsername, allowEmpty = false)
        if (err != null) {
            onResult(false, null, err)
            return
        }
        val targetHandle = "@$cleanUsername"
        viewModelScope.launch {
            when (val res = apiClient.connectDirect(hash, targetHandle)) {
                is ApiResult.Ok -> {
                    val chatId = res.value.optJSONObject("chat")?.optString("id")
                        ?: res.value.optString("chatId").ifBlank { res.value.optString("id") }
                    _toastMessage.value = "Connected to $targetHandle"
                    syncRemoteChats(hash)
                    onResult(true, chatId.takeIf { it.isNotBlank() }, null)
                }
                is ApiResult.Err -> {
                    _toastMessage.value = res.message
                    onResult(false, null, res.message)
                }
            }
        }
    }

    fun joinGroupByCode(chatUrlOrCode: String) {
        joinGroupByCodeAsync(chatUrlOrCode) { _, _, _ -> }
    }

    /** Joins a group/channel strictly via an invite URL/link (e.g. https://chat.coinivo.bond/join/...). */
    fun joinGroupByCodeAsync(
        inviteUrl: String,
        onResult: (ok: Boolean, chatId: String?, error: String?) -> Unit
    ) {
        val token = TalqentValidation.extractInviteCodeFromUrl(inviteUrl)
        if (token == null) {
            onResult(false, null, "Paste a valid invite link (https://chat.coinivo.bond/join/...).")
            return
        }
        joinChatByInternalToken(token, onResult)
    }

    /** Internal helper used when tapping a channel/group directly from live search or Discover Directory. */
    fun joinDiscoveredChannelAsync(
        tokenOrId: String,
        onResult: (ok: Boolean, chatId: String?, error: String?) -> Unit
    ) {
        val clean = tokenOrId.trim()
        if (clean.length < 3) {
            onResult(false, null, "Channel link unavailable.")
            return
        }
        joinChatByInternalToken(clean, onResult)
    }

    private fun joinChatByInternalToken(
        token: String,
        onResult: (ok: Boolean, chatId: String?, error: String?) -> Unit
    ) {
        val hash = _activeHashId.value ?: run {
            onResult(false, null, "Sign in required.")
            return
        }
        viewModelScope.launch {
            when (val res = apiClient.joinChat(hash, token)) {
                is ApiResult.Ok -> {
                    val chatId = res.value.optJSONObject("chat")?.optString("id")
                        ?: res.value.optString("chatId").ifBlank { res.value.optString("id") }
                    _toastMessage.value = "Joined successfully"
                    syncRemoteChats(hash)
                    onResult(true, chatId.takeIf { it.isNotBlank() }, null)
                }
                is ApiResult.Err -> {
                    _toastMessage.value = res.message
                    onResult(false, null, res.message)
                }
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
                    if (event.chatId.isNotBlank()) {
                        val label = event.senderName.trim().ifBlank { "Someone" }
                        _typingChats.value = _typingChats.value + (event.chatId to label)
                        typingClearJobs[event.chatId]?.cancel()
                        typingClearJobs[event.chatId] = viewModelScope.launch {
                            delay(3500L)
                            _typingChats.value = _typingChats.value - event.chatId
                        }
                    }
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
                is TalqentSocketEvent.CallIncoming -> {
                    val incoming = IncomingCall(
                        callId = event.callId,
                        chatId = event.chatId,
                        from = event.from,
                        fromName = event.fromName,
                        at = System.currentTimeMillis(),
                        video = event.mediaType == "video"
                    )
                    _incomingCall.value = incoming
                    triggerInAppBanner(
                        event.chatId.ifBlank { "calls" },
                        "Incoming ${event.mediaType} call",
                        "From ${event.fromName}"
                    )
                }
                is TalqentSocketEvent.CallSignal -> {
                    val current = _activeCallSession.value
                    if (current.callId == event.callId || current.chatId == event.chatId || current.callId.isBlank()) {
                        val nextAccepted = if (event.kind == "accept" || event.kind == "accepted") {
                            current.acceptedAtMs.takeIf { it > 0L } ?: System.currentTimeMillis()
                        } else current.acceptedAtMs
                        val nextStatus = when (event.kind) {
                            "accept", "accepted" -> "live"
                            "offer", "answer", "ice" -> if (current.status == "ringing") "signaled" else current.status
                            "ringing" -> "ringing"
                            else -> current.status
                        }
                        val nextDetail = when (event.kind) {
                            "accept", "accepted" -> "Connected · Peer accepted"
                            "offer", "answer", "ice" -> "WebRTC signal exchanged (${event.kind})"
                            "ringing" -> "Ringing…"
                            else -> current.detail
                        }
                        _activeCallSession.value = current.copy(
                            callId = event.callId.ifBlank { current.callId },
                            chatId = event.chatId.ifBlank { current.chatId },
                            status = nextStatus,
                            detail = nextDetail,
                            acceptedAtMs = nextAccepted,
                            error = null
                        )
                    }
                }
                is TalqentSocketEvent.CallEnded -> {
                    if (_incomingCall.value?.callId == event.callId) {
                        _incomingCall.value = null
                    }
                    val current = _activeCallSession.value
                    if (current.callId == event.callId || current.chatId == event.chatId) {
                        stopCallHeartbeat()
                        val msg = when (event.kind) {
                            "busy" -> "User is busy"
                            "decline" -> "Call declined"
                            else -> "Call ended"
                        }
                        _activeCallSession.value = current.copy(
                            status = "ended",
                            detail = msg
                        )
                    }
                }
                is TalqentSocketEvent.GroupCallEvent -> {
                    val current = _activeCallSession.value
                    if (current.chatId == event.chatId) {
                        if (event.kind == "gend") {
                            stopCallHeartbeat()
                            _activeCallSession.value = current.copy(
                                status = "ended",
                                detail = "Meeting ended by host"
                            )
                        } else {
                            refreshCallParticipants(event.chatId)
                        }
                    }
                    syncRemoteMeetings()
                }
                is TalqentSocketEvent.HostControlEvent -> {
                    val current = _activeCallSession.value
                    if (current.chatId == event.chatId) {
                        when (event.kind) {
                            "mute-request" -> {
                                _activeCallSession.value = current.copy(muted = true, detail = "Muted by host")
                                _toastMessage.value = "Host muted your microphone"
                            }
                            "unmute-request" -> {
                                _toastMessage.value = "Host asked you to unmute"
                            }
                            "kicked", "banned" -> {
                                stopCallHeartbeat()
                                _activeCallSession.value = current.copy(
                                    status = "ended",
                                    detail = if (event.kind == "banned") "Removed & banned by host" else "Removed by host"
                                )
                                _toastMessage.value = if (event.kind == "banned") "Banned from meeting" else "Removed from meeting"
                            }
                        }
                    }
                }
                is TalqentSocketEvent.WaitlistRequest -> {
                    val current = _activeCallSession.value
                    if (current.chatId == event.chatId) {
                        refreshWaitlist(event.chatId)
                        _toastMessage.value = "${event.fromName} is waiting to join"
                    }
                }
                is TalqentSocketEvent.WaitlistAdmitted -> {
                    val current = _activeCallSession.value
                    if (current.chatId == event.chatId && current.waitingInRoom) {
                        _toastMessage.value = "Admitted! Joining meeting…"
                        joinMeetingRoom(event.chatId, isCode = false)
                    }
                }
                is TalqentSocketEvent.JoinRequestEvent -> {
                    syncJoinRequests(event.chatId)
                    _toastMessage.value = "${event.fromName} requested to join"
                }
                is TalqentSocketEvent.RecordingStateChanged -> {
                    val current = _activeCallSession.value
                    if (current.chatId == event.chatId) {
                        val active = event.kind == "started"
                        _activeCallSession.value = current.copy(recordingActive = active)
                        _toastMessage.value = if (active) "Recording started (metadata notice)" else "Recording stopped"
                    }
                }
                is TalqentSocketEvent.MeetingUpdated -> {
                    syncRemoteMeetings()
                    if (event.kind == "cancelled") {
                        _toastMessage.value = "Meeting cancelled: ${event.title}"
                    }
                }
                is TalqentSocketEvent.Message -> {
                    val myCode = _remoteAgentCode.value.orEmpty()
                    val outgoing = myCode.isNotBlank() && event.senderCode.equals(myCode, ignoreCase = true)
                    if (!outgoing && event.chatId.isNotBlank()) {
                        typingClearJobs[event.chatId]?.cancel()
                        _typingChats.value = _typingChats.value - event.chatId
                    }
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
        typingClearJobs.values.forEach { it.cancel() }
        typingClearJobs.clear()
        _typingChats.value = emptyMap()
        _liveSearchState.value = LiveSearchUiState()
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

    fun startOutgoingCall(peerName: String, mediaType: String) {
        val cleanPeer = peerName.trim().ifBlank { "Contact" }
        val normalizedMedia = if (mediaType.equals("video", ignoreCase = true)) "video" else "voice"
        val isVideo = normalizedMedia == "video"
        if (!_featureFlags.value.calls) {
            _activeCallSession.value = ActiveCallSession(
                peerName = cleanPeer,
                mediaType = normalizedMedia,
                status = "error",
                detail = "Calls are temporarily disabled on the server.",
                error = "Calls disabled"
            )
            _toastMessage.value = "Calls are temporarily unavailable."
            return
        }
        val existingConv = _snapshot.value?.conversations?.firstOrNull {
            it.title.equals(cleanPeer, ignoreCase = true) || it.id == cleanPeer
        }
        val initialChatId = existingConv?.id.orEmpty()

        _activeCallSession.value = ActiveCallSession(
            callId = "",
            chatId = initialChatId,
            peerName = cleanPeer,
            mediaType = normalizedMedia,
            status = "starting",
            detail = "Calling via chat.coinivo.bond…",
            video = isVideo,
            turnAvailable = _iceConfig.value.turnAvailable,
            sfuConfigured = _callConfig.value.sfuConfigured
        )
        val hash = _activeHashId.value
        if (hash.isNullOrBlank()) {
            _activeCallSession.value = _activeCallSession.value.copy(
                status = "error",
                detail = "Sign in required to place calls.",
                error = "Sign in required"
            )
            return
        }
        viewModelScope.launch {
            loadCallInfrastructure(hash)
            // Resolve a real server chatId if calling a peer by @username with no existing DM thread.
            var resolvedChatId = initialChatId
            if (resolvedChatId.isBlank()) {
                when (val connected = apiClient.connectDirect(hash, cleanPeer)) {
                    is ApiResult.Ok -> {
                        resolvedChatId = connected.value.optJSONObject("chat")?.optString("id")
                            ?: connected.value.optString("chatId").orEmpty()
                        if (resolvedChatId.isNotBlank()) {
                            _activeCallSession.value = _activeCallSession.value.copy(chatId = resolvedChatId)
                            syncRemoteChats(hash)
                        }
                    }
                    is ApiResult.Err -> {
                        _activeCallSession.value = _activeCallSession.value.copy(
                            status = "error",
                            detail = "Could not open chat with $cleanPeer: ${connected.message}",
                            error = connected.message
                        )
                        return@launch
                    }
                }
            }
            if (resolvedChatId.isBlank()) {
                _activeCallSession.value = _activeCallSession.value.copy(
                    status = "error",
                    detail = "No chat found for $cleanPeer. Start a chat via @username first.",
                    error = "Missing chatId"
                )
                return@launch
            }
            when (val res = apiClient.inviteCall(hash, resolvedChatId, isVideo)) {
                is ApiResult.Ok -> {
                    if (res.value.busy) {
                        _activeCallSession.value = _activeCallSession.value.copy(
                            status = "ended",
                            detail = "User is busy",
                            error = "Busy"
                        )
                        apiClient.logCallResult(hash, res.value.callId, resolvedChatId, normalizedMedia, "busy", 0)
                        logCall(cleanPeer, normalizedMedia, "outgoing", "Busy")
                        return@launch
                    }
                    val callId = res.value.callId
                    _activeCallSession.value = _activeCallSession.value.copy(
                        callId = callId,
                        status = "ringing",
                        detail = if (_iceConfig.value.turnAvailable) {
                            "Ringing · TURN relay ready"
                        } else {
                            "Ringing · STUN only"
                        }
                    )
                    wsManager.connectChat(hash, resolvedChatId)
                    startCallHeartbeat(hash, resolvedChatId, callId)
                }
                is ApiResult.Err -> {
                    Log.w(TAG, "POST /api/call/invite failed: ${res.message}")
                    _activeCallSession.value = _activeCallSession.value.copy(
                        status = "error",
                        detail = res.message,
                        error = res.message
                    )
                }
            }
        }
    }

    fun acceptIncomingCall(onAccepted: (peerName: String, mediaType: String) -> Unit = { _, _ -> }) {
        val inc = _incomingCall.value ?: return
        val hash = _activeHashId.value ?: return
        _incomingCall.value = null
        val mediaType = if (inc.video) "video" else "voice"
        _activeCallSession.value = ActiveCallSession(
            callId = inc.callId,
            chatId = inc.chatId,
            peerName = inc.fromName,
            mediaType = mediaType,
            status = "live",
            detail = "Accepted · Signaling live",
            video = inc.video,
            acceptedAtMs = System.currentTimeMillis(),
            turnAvailable = _iceConfig.value.turnAvailable,
            sfuConfigured = _callConfig.value.sfuConfigured
        )
        viewModelScope.launch {
            loadCallInfrastructure(hash)
            wsManager.connectChat(hash, inc.chatId)
            apiClient.sendCallSignal(hash, inc.chatId, inc.callId, "accept")
            startCallHeartbeat(hash, inc.chatId, inc.callId)
        }
        onAccepted(inc.fromName, mediaType)
    }

    fun declineIncomingCall() {
        val inc = _incomingCall.value ?: return
        val hash = _activeHashId.value
        _incomingCall.value = null
        if (!hash.isNullOrBlank()) {
            viewModelScope.launch {
                apiClient.sendCallSignal(hash, inc.chatId, inc.callId, "decline")
                apiClient.logCallResult(
                    hash = hash,
                    callId = inc.callId,
                    chatId = inc.chatId,
                    kind = if (inc.video) "video" else "voice",
                    result = "declined",
                    durSeconds = 0
                )
            }
        }
    }

    fun toggleCallMute(muted: Boolean) {
        val current = _activeCallSession.value
        _activeCallSession.value = current.copy(muted = muted)
        val hash = _activeHashId.value ?: return
        if (current.chatId.isBlank()) return
        val data = org.json.JSONObject().put("muted", muted)
        wsManager.sendCallSignal(current.chatId, current.callId, "mute", data)
        viewModelScope.launch {
            apiClient.sendCallSignal(hash, current.chatId, current.callId, "mute", data)
        }
    }

    fun toggleCallVideo(videoOn: Boolean) {
        val current = _activeCallSession.value
        _activeCallSession.value = current.copy(video = videoOn)
        val hash = _activeHashId.value ?: return
        if (current.chatId.isBlank()) return
        val data = org.json.JSONObject().put("video", videoOn)
        wsManager.sendCallSignal(current.chatId, current.callId, "video", data)
        viewModelScope.launch {
            apiClient.sendCallSignal(hash, current.chatId, current.callId, "video", data)
        }
    }

    fun toggleCallHand(raised: Boolean) {
        val current = _activeCallSession.value
        _activeCallSession.value = current.copy(handRaised = raised)
        val hash = _activeHashId.value ?: return
        if (current.chatId.isBlank()) return
        val data = org.json.JSONObject().put("hand", raised)
        wsManager.sendCallSignal(current.chatId, current.callId, "hand", data)
        viewModelScope.launch {
            apiClient.sendCallSignal(hash, current.chatId, current.callId, "hand", data)
        }
    }

    fun endActiveCall(duration: String) {
        val current = _activeCallSession.value
        val hash = _activeHashId.value
        stopCallHeartbeat()
        val wasAccepted = current.acceptedAtMs > 0L
        val durSec = if (wasAccepted) ((System.currentTimeMillis() - current.acceptedAtMs) / 1000L).toInt().coerceAtLeast(1) else 0
        val resultKind = if (wasAccepted) "done" else "cancelled"

        if (!hash.isNullOrBlank() && current.chatId.isNotBlank()) {
            val endData = org.json.JSONObject().put("duration", duration)
            wsManager.sendCallSignal(current.chatId, current.callId, "end", endData)
            viewModelScope.launch {
                if (current.sfuSessionId.isNotBlank()) {
                    apiClient.closeSfuSession(hash, current.sfuSessionId)
                }
                apiClient.sendCallSignal(hash, current.chatId, current.callId, "end", endData)
                apiClient.logCallResult(
                    hash = hash,
                    callId = current.callId,
                    chatId = current.chatId,
                    kind = current.mediaType,
                    result = resultKind,
                    durSeconds = durSec
                )
                syncRemoteCallHistory(hash)
            }
        }
        if (current.peerName.isNotBlank()) {
            logCall(
                peerName = current.peerName,
                mediaType = current.mediaType,
                direction = "outgoing",
                duration = if (wasAccepted) duration else "Cancelled"
            )
        }
        _activeCallSession.value = ActiveCallSession()
        _toastMessage.value = if (wasAccepted) "Call ended · $duration" else "Call cancelled"
    }

    /** Joins a meeting via `POST /api/meeting/join` + opens SFU session + starts heartbeat. */
    fun joinMeetingRoom(
        idOrCode: String,
        isCode: Boolean,
        onResult: ((ok: Boolean, roomTitle: String, error: String?) -> Unit)? = null
    ) {
        val clean = idOrCode.trim()
        if (!_featureFlags.value.meetings) {
            _toastMessage.value = "Meetings are temporarily unavailable."
            onResult?.invoke(false, clean, "Meetings are temporarily disabled on the server.")
            return
        }
        val hash = _activeHashId.value
        if (clean.isEmpty() || hash.isNullOrBlank()) {
            onResult?.invoke(false, clean, "Sign in required to join meetings.")
            return
        }
        viewModelScope.launch {
            loadCallInfrastructure(hash)
            val res = apiClient.joinMeeting(
                hash = hash,
                chatId = if (!isCode) clean else null,
                code = if (isCode) clean else null,
                muted = false,
                video = true
            )
            when (res) {
                is ApiResult.Ok -> {
                    val jr = res.value
                    if (!jr.ok) {
                        val err = when {
                            jr.locked -> "This meeting is locked by the host."
                            jr.gone -> "This meeting has ended or been cancelled."
                            else -> jr.errorMessage ?: "Could not join meeting."
                        }
                        _toastMessage.value = err
                        onResult?.invoke(false, clean, err)
                        return@launch
                    }
                    val detail = jr.meeting
                    val chatId = detail?.id?.ifBlank { clean } ?: clean
                    val roomTitle = detail?.title?.ifBlank { "Meeting" } ?: "Meeting"
                    if (jr.requested) {
                        _toastMessage.value = "Join request sent for host approval."
                        onResult?.invoke(false, roomTitle, "Waiting for host approval.")
                        return@launch
                    }
                    _activeCallSession.value = ActiveCallSession(
                        chatId = chatId,
                        peerName = roomTitle,
                        mediaType = "group",
                        status = if (jr.waiting) "waiting" else "live",
                        detail = if (jr.waiting) "In waiting room — host will admit you" else "Joined meeting",
                        isHost = detail?.isHost ?: false,
                        locked = detail?.locked ?: false,
                        waitroom = detail?.waitroom ?: false,
                        waitingInRoom = jr.waiting,
                        turnAvailable = _iceConfig.value.turnAvailable,
                        sfuConfigured = _callConfig.value.sfuConfigured,
                        acceptedAtMs = if (jr.waiting) 0L else System.currentTimeMillis(),
                        participants = jr.participants
                    )
                    wsManager.connectChat(hash, chatId)
                    if (!jr.waiting) {
                        when (val sfu = apiClient.createSfuSession(hash, chatId)) {
                            is ApiResult.Ok -> {
                                _activeCallSession.value = _activeCallSession.value.copy(
                                    sfuSessionId = sfu.value,
                                    detail = "SFU session ready (${jr.count.coerceAtLeast(1)} in room)"
                                )
                            }
                            is ApiResult.Err -> {
                                _activeCallSession.value = _activeCallSession.value.copy(
                                    detail = "Joined room · SFU unavailable (${sfu.message})"
                                )
                            }
                        }
                        startCallHeartbeat(hash, chatId, "")
                        if (detail?.isHost == true) refreshWaitlist(chatId)
                    }
                    onResult?.invoke(true, roomTitle, null)
                }
                is ApiResult.Err -> {
                    _toastMessage.value = res.message
                    onResult?.invoke(false, clean, res.message)
                }
            }
        }
    }

    fun leaveMeetingRoom() {
        val current = _activeCallSession.value
        val hash = _activeHashId.value
        stopCallHeartbeat()
        if (!hash.isNullOrBlank() && current.chatId.isNotBlank()) {
            viewModelScope.launch {
                if (current.sfuSessionId.isNotBlank()) apiClient.closeSfuSession(hash, current.sfuSessionId)
                apiClient.leaveMeeting(hash, current.chatId)
                syncRemoteMeetings(hash)
            }
        }
        _activeCallSession.value = ActiveCallSession()
    }

    fun endMeetingForAll() {
        val current = _activeCallSession.value
        val hash = _activeHashId.value
        stopCallHeartbeat()
        if (!hash.isNullOrBlank() && current.chatId.isNotBlank()) {
            viewModelScope.launch {
                if (current.sfuSessionId.isNotBlank()) apiClient.closeSfuSession(hash, current.sfuSessionId)
                when (val res = apiClient.endMeeting(hash, current.chatId)) {
                    is ApiResult.Ok -> _toastMessage.value = "Meeting ended for everyone"
                    is ApiResult.Err -> _toastMessage.value = res.message
                }
                syncRemoteMeetings(hash)
            }
        }
        _activeCallSession.value = ActiveCallSession()
    }

    fun sendHostControl(action: String, targetCode: String? = null, flag: Boolean? = null) {
        val current = _activeCallSession.value
        val hash = _activeHashId.value ?: return
        if (current.chatId.isBlank()) return
        viewModelScope.launch {
            when (val res = apiClient.sendMeetingControl(hash, current.chatId, action, targetCode, flag)) {
                is ApiResult.Ok -> {
                    when (action) {
                        "lock" -> _activeCallSession.value = _activeCallSession.value.copy(locked = true)
                        "unlock" -> _activeCallSession.value = _activeCallSession.value.copy(locked = false)
                        "waitroom" -> _activeCallSession.value = _activeCallSession.value.copy(waitroom = flag == true)
                    }
                    _toastMessage.value = "Action applied: $action"
                    refreshCallParticipants(current.chatId)
                }
                is ApiResult.Err -> _toastMessage.value = res.message
            }
        }
    }

    fun decideWaitlist(targetCode: String, admit: Boolean) {
        val current = _activeCallSession.value
        val hash = _activeHashId.value ?: return
        if (current.chatId.isBlank()) return
        viewModelScope.launch {
            when (val res = apiClient.decideWaitlist(hash, current.chatId, targetCode, admit)) {
                is ApiResult.Ok -> {
                    _toastMessage.value = if (admit) "Admitted participant" else "Rejected request"
                    refreshWaitlist(current.chatId)
                }
                is ApiResult.Err -> _toastMessage.value = res.message
            }
        }
    }

    fun toggleRecordingMetadata(start: Boolean) {
        val current = _activeCallSession.value
        val hash = _activeHashId.value ?: return
        if (current.chatId.isBlank()) return
        viewModelScope.launch {
            when (val res = apiClient.toggleMeetingRecording(hash, current.chatId, start)) {
                is ApiResult.Ok -> {
                    _activeCallSession.value = _activeCallSession.value.copy(recordingActive = start)
                    _toastMessage.value = if (start) {
                        "Recording notice sent (metadata only)"
                    } else {
                        "Recording notice stopped"
                    }
                }
                is ApiResult.Err -> _toastMessage.value = res.message
            }
        }
    }

    private fun refreshCallParticipants(chatId: String) {
        val hash = _activeHashId.value ?: return
        viewModelScope.launch {
            when (val res = apiClient.getCallParticipants(hash, chatId)) {
                is ApiResult.Ok -> {
                    val p = res.value
                    _activeCallSession.value = _activeCallSession.value.copy(
                        locked = p.locked,
                        waitroom = p.waitroom,
                        participants = p.participants
                    )
                }
                is ApiResult.Err -> Unit
            }
        }
    }

    private fun refreshWaitlist(chatId: String) {
        val hash = _activeHashId.value ?: return
        viewModelScope.launch {
            when (val res = apiClient.getWaitlist(hash, chatId)) {
                is ApiResult.Ok -> {
                    _activeCallSession.value = _activeCallSession.value.copy(waitlist = res.value)
                }
                is ApiResult.Err -> Unit
            }
        }
    }

    private fun startCallHeartbeat(hash: String, chatId: String, callId: String) {
        callHeartbeatJob?.cancel()
        callHeartbeatJob = viewModelScope.launch {
            while (true) {
                val cur = _activeCallSession.value
                if (cur.status == "idle" || cur.status == "ended" || cur.status == "error") break
                when (val hb = apiClient.sendCallHeartbeat(hash, chatId, cur.muted, cur.video, cur.handRaised)) {
                    is ApiResult.Ok -> {
                        _activeCallSession.value = _activeCallSession.value.copy(
                            locked = hb.value.locked,
                            waitroom = hb.value.waitroom,
                            participants = hb.value.participants
                        )
                    }
                    is ApiResult.Err -> Log.d(TAG, "Heartbeat skipped: ${hb.message}")
                }
                if (callId.isNotBlank() && cur.status == "ringing") {
                    when (val st = apiClient.getCallState(hash, callId)) {
                        is ApiResult.Ok -> {
                            when {
                                st.value.ended -> {
                                    _activeCallSession.value = _activeCallSession.value.copy(
                                        status = "ended",
                                        detail = "Call ended"
                                    )
                                    break
                                }
                                st.value.accepted -> {
                                    _activeCallSession.value = _activeCallSession.value.copy(
                                        status = "live",
                                        detail = "Connected · Peer accepted",
                                        acceptedAtMs = System.currentTimeMillis()
                                    )
                                }
                            }
                        }
                        is ApiResult.Err -> Unit
                    }
                }
                if (cur.waitingInRoom) {
                    when (val ws = apiClient.getWaitingStatus(hash, chatId)) {
                        is ApiResult.Ok -> {
                            if (ws.value.second) {
                                joinMeetingRoom(chatId, isCode = false)
                                break
                            }
                        }
                        is ApiResult.Err -> Unit
                    }
                }
                delay(15_000L)
            }
        }
    }

    private fun stopCallHeartbeat() {
        callHeartbeatJob?.cancel()
        callHeartbeatJob = null
    }

    fun createMeeting(title: String, scheduleLabel: String, notes: String) {
        createMeetingAsync(title, scheduleLabel, notes) { _, _, _ -> }
    }

    fun createMeetingAsync(
        title: String,
        scheduleLabel: String,
        notes: String,
        onDone: (ok: Boolean, meeting: Meeting?, error: String?) -> Unit
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            onDone(false, null, "Enter a meeting title.")
            return
        }
        val hash = _activeHashId.value
        if (hash.isNullOrBlank()) {
            onDone(false, null, "Sign in required to create a meeting.")
            return
        }
        val trimmedSchedule = scheduleLabel.trim()
        val meetAtEpochMs: Long? = when {
            trimmedSchedule.isEmpty() || trimmedSchedule.equals("now", ignoreCase = true) || trimmedSchedule.equals("instant", ignoreCase = true) -> null
            else -> trimmedSchedule.toLongOrNull() ?: (System.currentTimeMillis() + 3_600_000L)
        }
        viewModelScope.launch {
            when (val res = apiClient.createMeeting(hash, cleanTitle, meetAtEpochMs)) {
                is ApiResult.Ok -> {
                    val obj = res.value.optJSONObject("chat") ?: res.value.optJSONObject("meeting") ?: res.value
                    val remoteId = obj.optString("id").ifBlank { LocalTalqentStore.newId("mtg") }
                    val remoteCode = obj.optString("code").ifBlank { remoteId }
                    val item = Meeting(
                        id = remoteId,
                        title = obj.optString("title", cleanTitle).ifBlank { cleanTitle },
                        hostName = _snapshot.value?.profile?.displayName ?: "You",
                        scheduleLabel = trimmedSchedule.ifBlank { "Instant meeting" },
                        code = remoteCode,
                        participantsCount = 1L,
                        status = if (meetAtEpochMs == null) "live" else "upcoming",
                        notes = notes
                    )
                    mutate(toast = "Meeting created") { snap ->
                        snap.copy(meetings = listOf(item) + snap.meetings.filterNot { it.id == item.id })
                    }
                    syncRemoteMeetings(hash)
                    onDone(true, item, null)
                }
                is ApiResult.Err -> {
                    Log.w(TAG, "POST /api/meetings failed: ${res.message}")
                    _toastMessage.value = "Could not create meeting: ${res.message}"
                    onDone(false, null, res.message)
                }
            }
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
