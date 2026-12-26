package com.example.data.remote

import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val TAG = "TalqentApi"

object TalqentBackendConfig {
    const val BASE_URL = "https://chat.coinivo.bond"
    const val WS_BASE_URL = "wss://chat.coinivo.bond"
    const val HEADER_HASH = "x-tq-hash"
    fun inviteUrl(chatCode: String): String = "$BASE_URL/join/${Uri.encode(chatCode)}"
    fun meetingUrl(meetingCode: String): String = "$BASE_URL/join/${Uri.encode(meetingCode)}"
    fun fileUrl(fileId: String, raw: Boolean = false): String =
        "$BASE_URL/file/${Uri.encode(fileId)}" + if (raw) "?raw=1" else ""
    fun groupAvatarUrl(chatId: String): String = "$BASE_URL/gavatar/${Uri.encode(chatId)}"
}

sealed class ApiResult<out T> {
    data class Ok<T>(val value: T, val requestId: String? = null) : ApiResult<T>()
    data class Err(val message: String, val code: Int = -1, val requestId: String? = null) : ApiResult<Nothing>()
}

data class BackendHealth(
    val ok: Boolean,
    val db: String,
    val ms: Long,
    val ts: String
)

data class BackendAppVersion(
    val code: Int,
    val name: String,
    val url: String,
    val notes: String,
    val sha256: String
)

data class RemoteAgent(
    val code: String,
    val name: String,
    val username: String = ""
)

data class RemoteRegisterResult(
    val agent: RemoteAgent,
    val hash: String
)

data class RemoteChatSummary(
    val id: String,
    val code: String,
    val title: String,
    val kind: String,
    val lastMessage: String,
    val lastTime: String,
    val unreadCount: Long,
    val pinned: Boolean,
    val muted: Boolean,
    val archived: Boolean,
    val memberCount: Int,
    val description: String,
    val disappearingSeconds: Int
)

data class RemoteMessage(
    val id: String,
    val seq: Long,
    val text: String,
    val senderName: String,
    val senderCode: String,
    val isMine: Boolean,
    val timeLabel: String,
    val createdAtMs: Long,
    val cid: String = ""
)

data class RemoteReadReceipt(
    val ok: Boolean,
    val read: Long,
    val unread: Long
)

data class UploadedFileResult(
    val fileId: String,
    val url: String,
    val fileName: String,
    val fileSize: Long,
    val mime: String,
    val kind: String
)

data class RemoteBroadcastResult(
    val sent: Int,
    val results: JSONArray
)

data class RemoteMeeting(
    val id: String,
    val title: String,
    val meetAt: String,
    val hostName: String,
    val code: String,
    val status: String,
    val meetAtEpochMs: Long = 0L,
    val durationMin: Int = 60,
    val locked: Boolean = false,
    val cancelled: Boolean = false,
    val ended: Boolean = false,
    val callActive: Boolean = false,
    val callCount: Int = 0,
    val waitroom: Boolean = false
)

data class CallConfig(
    val turnConfigured: Boolean = false,
    val sfuConfigured: Boolean = false,
    val iceEndpoint: String = "/api/ice",
    val metadataOnlyRecording: Boolean = true,
    val serverMediaCapture: Boolean = false
)

data class IceServerEntry(
    val urls: List<String>,
    val username: String = "",
    val credential: String = ""
)

data class IceConfig(
    val iceServers: List<IceServerEntry> = emptyList(),
    val turnConfigured: Boolean = false,
    val turnAvailable: Boolean = false,
    val ttl: Int = 0,
    val expiresAt: Long = 0L
)

data class CallInviteResult(
    val ok: Boolean,
    val callId: String = "",
    val busy: Boolean = false
)

data class IncomingCall(
    val callId: String,
    val chatId: String,
    val from: String,
    val fromName: String,
    val at: Long,
    val video: Boolean = false
)

data class CallStateResult(
    val ended: Boolean,
    val accepted: Boolean,
    val kind: String,
    val at: Long
)

data class CallParticipant(
    val code: String,
    val name: String,
    val role: String = "member",
    val isHost: Boolean = false,
    val joinedAt: Long = 0L,
    val muted: Boolean = false,
    val video: Boolean = false,
    val hand: Boolean = false,
    val sharing: Boolean = false,
    val lastSeen: Long = 0L
)

data class CallParticipantsResult(
    val active: Boolean = false,
    val count: Int = 0,
    val callId: String = "",
    val state: String = "",
    val host: String = "",
    val locked: Boolean = false,
    val waitroom: Boolean = false,
    val participants: List<CallParticipant> = emptyList()
)

data class MeetingDetail(
    val id: String = "",
    val code: String = "",
    val title: String = "Meeting",
    val createdBy: String = "",
    val waitroom: Boolean = false,
    val meetAtEpochMs: Long = 0L,
    val durationMin: Int = 60,
    val locked: Boolean = false,
    val cancelled: Boolean = false,
    val ended: Boolean = false,
    val callActive: Boolean = false,
    val callCount: Int = 0,
    val isHost: Boolean = false,
    val participants: List<CallParticipant> = emptyList()
)

data class MeetingJoinResult(
    val ok: Boolean,
    val waiting: Boolean = false,
    val requested: Boolean = false,
    val locked: Boolean = false,
    val gone: Boolean = false,
    val meeting: MeetingDetail? = null,
    val count: Int = 0,
    val participants: List<CallParticipant> = emptyList(),
    val errorMessage: String? = null
)

data class WaitlistEntry(
    val code: String,
    val name: String,
    val at: Long
)

data class RecordingEntry(
    val id: String,
    val startedBy: String,
    val startedAt: Long,
    val stoppedAt: Long = 0L,
    val active: Boolean = false,
    val metadataOnly: Boolean = true,
    val serverMediaCapture: Boolean = false
)

data class RemoteSearchAgent(
    val code: String,
    val name: String,
    val username: String
)

data class RemoteSearchChat(
    val id: String,
    val code: String,
    val title: String,
    val kind: String,
    val memberCount: Int = 0,
    val about: String = ""
)

data class RemoteSearchMessage(
    val chatId: String,
    val chatTitle: String,
    val text: String,
    val senderName: String,
    val timeLabel: String = ""
)

data class RemoteSearchResponse(
    val agents: List<RemoteSearchAgent> = emptyList(),
    val chats: List<RemoteSearchChat> = emptyList(),
    val messages: List<RemoteSearchMessage> = emptyList()
)

sealed class LoginApiResult {
    data class Ok(val agent: RemoteAgent, val requestId: String? = null) : LoginApiResult()
    data class TwoFactorRequired(val requestId: String? = null) : LoginApiResult()
    data class Err(val message: String, val code: Int = -1, val requestId: String? = null) : LoginApiResult()
}

data class TwoFactorStatus(
    val twoFactorEnabled: Boolean
)

data class TwoFactorSetup(
    val secret: String,
    val otpauthUrl: String
)

data class TwoFactorEnableResult(
    val twoFactorEnabled: Boolean,
    val backupCodes: List<String>
)

data class FeatureFlags(
    val calls: Boolean = true,
    val status: Boolean = true,
    val broadcasts: Boolean = true,
    val meetings: Boolean = true,
    val upload: Boolean = true,
    val twoFactor: Boolean = true,
    val newUi: Boolean = false
)

/**
 * OkHttp REST client for the live Talqent Cloudflare Worker backend (`https://chat.coinivo.bond`).
 * - GET requests send auth via `x-tq-hash` header so hashes never leak into URL logs.
 * - POST requests send `{ "hash": "...", ... }` JSON bodies.
 * - 8s strict timeouts matching backend outbound policy.
 */
class TalqentApiClient(
    val httpClient: OkHttpClient = defaultClient()
) {
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    suspend fun checkHealth(): ApiResult<BackendHealth> = executeGet("/api/health", hash = null) { json ->
        BackendHealth(
            ok = json.optBoolean("ok", false),
            db = json.optString("db", "unknown"),
            ms = json.optLong("ms", 0L),
            ts = json.optString("ts", "")
        )
    }

    suspend fun getAppVersion(): ApiResult<BackendAppVersion> = executeGet("/api/app-version", hash = null) { json ->
        BackendAppVersion(
            code = json.optInt("code", 0),
            name = json.optString("name", ""),
            url = json.optString("url", ""),
            notes = json.optString("notes", ""),
            sha256 = json.optString("sha256", "")
        )
    }

    suspend fun register(name: String): ApiResult<RemoteRegisterResult> {
        val body = JSONObject().put("name", name.trim().ifBlank { "Talqent User" })
        return executePost("/api/register", body) { json ->
            val agentObj = json.optJSONObject("agent") ?: JSONObject()
            val hash = json.optString("hash", "")
            RemoteRegisterResult(
                agent = RemoteAgent(
                    code = agentObj.optString("code", ""),
                    name = agentObj.optString("name", name),
                    username = agentObj.optString("username", "")
                ),
                hash = hash
            )
        }
    }

    suspend fun login(hash: String): ApiResult<RemoteAgent> {
        val body = JSONObject().put("hash", hash.trim())
        return executePost("/api/login", body) { json ->
            val agentObj = json.optJSONObject("agent") ?: json
            RemoteAgent(
                code = agentObj.optString("code", ""),
                name = agentObj.optString("name", "Talqent User"),
                username = agentObj.optString("username", "")
            )
        }
    }

    suspend fun listChats(hash: String): ApiResult<List<RemoteChatSummary>> =
        executeGet("/api/chats", hash = hash) { json ->
            val arr = json.optJSONArray("chats") ?: json.optJSONArray("items") ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").ifBlank { obj.optString("chatId") }
                    if (id.isBlank()) continue
                    val title = obj.optString("title")
                        .ifBlank { obj.optString("name") }
                        .ifBlank { obj.optString("peerName") }
                        .ifBlank { "Chat" }
                    val rawKind = obj.optString("kind", obj.optString("type", "direct")).lowercase()
                    val lastObj = obj.optJSONObject("lastMessage")
                    val lastText = lastObj?.optString("text")
                        ?: obj.optString("lastMessage", obj.optString("lastText", ""))
                    add(
                        RemoteChatSummary(
                            id = id,
                            code = obj.optString("code", obj.optString("chatCode", "")),
                            title = title,
                            kind = rawKind,
                            lastMessage = lastText,
                            lastTime = obj.optString("lastTime", obj.optString("updatedAt", "")),
                            unreadCount = obj.optLong("unread", obj.optLong("unreadCount", 0L)),
                            pinned = obj.optBoolean("pinned", false),
                            muted = obj.optBoolean("muted", false),
                            archived = obj.optBoolean("archived", false),
                            memberCount = obj.optInt("memberCount", obj.optInt("members", 0)),
                            description = obj.optString("about", obj.optString("description", "")),
                            disappearingSeconds = obj.optInt("disappear", 0)
                        )
                    )
                }
            }
        }

    suspend fun getChatMessages(
        hash: String,
        chatId: String,
        myAgentCode: String = "",
        limit: Int? = null,
        beforeSeq: Long? = null
    ): ApiResult<List<RemoteMessage>> {
        val query = buildString {
            append("/api/chat?id=").append(Uri.encode(chatId))
            if (limit != null && limit > 0) append("&limit=").append(limit)
            if (beforeSeq != null && beforeSeq > 0L) append("&before=").append(beforeSeq)
        }
        return executeGet(query, hash = hash) { json ->
            val arr = json.optJSONArray("messages") ?: json.optJSONArray("msgs") ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val seq = obj.optLong("seq", i.toLong())
                    val senderCode = obj.optString("from", obj.optString("senderCode", ""))
                    val isMine = obj.optBoolean("mine", false) ||
                        (myAgentCode.isNotBlank() && senderCode.equals(myAgentCode, ignoreCase = true))
                    val ts = obj.optLong("ts", obj.optLong("createdAt", System.currentTimeMillis()))
                    add(
                        RemoteMessage(
                            id = obj.optString("id").ifBlank { "${chatId}_$seq" },
                            seq = seq,
                            text = obj.optString("text", ""),
                            senderName = obj.optString("fromName", obj.optString("senderName", senderCode.ifBlank { "Member" })),
                            senderCode = senderCode,
                            isMine = isMine,
                            timeLabel = obj.optString("time", ""),
                            createdAtMs = ts,
                            cid = obj.optString("cid", "")
                        )
                    )
                }
            }
        }
    }

    /** `POST /api/chat/read {hash, chatId, seq?}` → unread reset + WS `read` event. */
    suspend fun markChatRead(
        hash: String,
        chatId: String,
        seq: Long? = null
    ): ApiResult<RemoteReadReceipt> {
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("chatId", chatId)
        if (seq != null && seq > 0L) body.put("seq", seq)
        return executePost("/api/chat/read", body) { json ->
            RemoteReadReceipt(
                ok = json.optBoolean("ok", true),
                read = json.optLong("read", 0L),
                unread = json.optLong("unread", 0L)
            )
        }
    }

    /** `POST /api/msg/edit` alias for message editing. */
    suspend fun editMessageRemote(
        hash: String,
        chatId: String,
        seq: Long,
        text: String
    ): ApiResult<JSONObject> {
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("chatId", chatId)
            .put("seq", seq)
            .put("text", text.trim())
        return executePost("/api/msg/edit", body) { it }
    }

    /** `POST /api/msg/delete` alias for message deletion. */
    suspend fun deleteMessageRemote(
        hash: String,
        chatId: String,
        seq: Long
    ): ApiResult<JSONObject> {
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("chatId", chatId)
            .put("seq", seq)
        return executePost("/api/msg/delete", body) { it }
    }

    /** `POST /api/msg/react` alias for message reactions. */
    suspend fun reactMessageRemote(
        hash: String,
        chatId: String,
        seq: Long,
        reaction: String
    ): ApiResult<JSONObject> {
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("chatId", chatId)
            .put("seq", seq)
            .put("reaction", reaction)
        return executePost("/api/msg/react", body) { it }
    }

    suspend fun sendMessage(
        hash: String,
        chatId: String,
        text: String,
        cid: String
    ): ApiResult<JSONObject> {
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("chatId", chatId)
            .put("text", text)
            .put("cid", cid)
        return executePost("/api/send", body) { it }
    }

    suspend fun createChat(
        hash: String,
        title: String,
        memberCodes: List<String> = emptyList(),
        kind: String = "group"
    ): ApiResult<JSONObject> {
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("title", title.trim())
            .put("kind", kind)
            .put("memberCodes", JSONArray(memberCodes))
        return executePost("/api/chats", body) { it }
    }

    suspend fun connectDirect(hash: String, agentCode: String): ApiResult<JSONObject> {
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("agentCode", agentCode.trim())
        return executePost("/api/connect", body) { it }
    }

    suspend fun joinChat(hash: String, chatCode: String): ApiResult<JSONObject> {
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("chatCode", chatCode.trim())
        return executePost("/api/join", body) { it }
    }

    suspend fun setUsername(hash: String, username: String): ApiResult<JSONObject> {
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("username", username.trim())
        return executePost("/api/username", body) { it }
    }

    suspend fun setDisappearing(hash: String, chatId: String, seconds: Int): ApiResult<JSONObject> {
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("chatId", chatId)
            .put("seconds", seconds)
        return executePost("/api/chat/disappear", body) { it }
    }

    suspend fun pinMessage(hash: String, chatId: String, seq: Long): ApiResult<JSONObject> {
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("chatId", chatId)
            .put("seq", seq)
        return executePost("/api/chat/pinmsg", body) { it }
    }

    suspend fun renameChat(hash: String, chatId: String, title: String): ApiResult<JSONObject> {
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("chatId", chatId)
            .put("title", title.trim())
        return executePost("/api/chat/rename", body) { it }
    }

    suspend fun sendFileMessage(
        hash: String,
        chatId: String,
        text: String,
        fileDataUrl: String,
        fileName: String,
        fileSize: Long,
        cid: String
    ): ApiResult<JSONObject> {
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("chatId", chatId)
            .put("text", text)
            .put("file", fileDataUrl)
            .put("fileName", fileName)
            .put("fileSize", fileSize)
            .put("cid", cid)
        return executePost("/api/send", body) { it }
    }

    suspend fun getDevices(hash: String): ApiResult<JSONObject> =
        executeGet("/api/devices", hash = hash) { it }

    suspend fun registerDevice(
        hash: String,
        deviceName: String,
        platform: String = "Android",
        pubkey: String = ""
    ): ApiResult<JSONObject> {
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("name", deviceName)
            .put("platform", platform)
        if (pubkey.isNotBlank()) body.put("pubkey", pubkey)
        return executePost("/api/devices", body) { it }
    }

    suspend fun getBlocks(hash: String): ApiResult<JSONObject> =
        executeGet("/api/blocks", hash = hash) { it }

    suspend fun blockUser(hash: String, targetCode: String, blocked: Boolean): ApiResult<JSONObject> {
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("agentCode", targetCode.trim())
            .put("target", targetCode.trim())
            .put("block", blocked)
        return executePost("/api/block", body) { it }
    }

    suspend fun updatePrivacy(
        hash: String,
        readReceipts: Boolean,
        typingIndicators: Boolean,
        lastSeen: String
    ): ApiResult<JSONObject> {
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("readReceipts", readReceipts)
            .put("typing", typingIndicators)
            .put("lastSeen", lastSeen)
        return executePost("/api/privacy", body) { it }
    }

    suspend fun reportTarget(hash: String, chatId: String, reason: String): ApiResult<JSONObject> {
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("chatId", chatId)
            .put("reason", reason.trim())
        return executePost("/api/report", body) { it }
    }

    suspend fun createPoll(
        hash: String,
        chatId: String,
        question: String,
        options: List<String>
    ): ApiResult<JSONObject> {
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("chatId", chatId)
            .put("question", question.trim())
            .put("options", JSONArray(options))
        return executePost("/api/poll", body) { it }
    }

    suspend fun listPolls(hash: String, chatId: String): ApiResult<JSONObject> =
        executeGet("/api/polls?chatId=${Uri.encode(chatId)}", hash = hash) { it }

    suspend fun votePoll(hash: String, pollId: String, optionIndex: Int): ApiResult<JSONObject> {
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("pollId", pollId)
            .put("option", optionIndex)
        return executePost("/api/poll/vote", body) { it }
    }

    suspend fun postThreadReply(
        hash: String,
        chatId: String,
        seq: Long,
        text: String
    ): ApiResult<JSONObject> {
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("chatId", chatId)
            .put("seq", seq)
            .put("text", text.trim())
        return executePost("/api/thread", body) { it }
    }

    suspend fun addChatMember(hash: String, chatId: String, agentCode: String): ApiResult<JSONObject> {
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("chatId", chatId)
            .put("agentCode", agentCode.trim())
        return executePost("/api/chat/add", body) { it }
    }

    suspend fun updateChatAbout(hash: String, chatId: String, about: String): ApiResult<JSONObject> {
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("chatId", chatId)
            .put("about", about.trim())
        return executePost("/api/chat/about", body) { it }
    }

    suspend fun setSlowMode(hash: String, chatId: String, seconds: Int): ApiResult<JSONObject> {
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("chatId", chatId)
            .put("seconds", seconds)
        return executePost("/api/chat/slow", body) { it }
    }

    suspend fun approveJoin(
        hash: String,
        chatId: String,
        agentCode: String,
        approve: Boolean
    ): ApiResult<JSONObject> {
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("chatId", chatId)
            .put("agentCode", agentCode)
            .put("approve", approve)
        return executePost("/api/chat/approve", body) { it }
    }

    suspend fun updateChatAvatar(hash: String, chatId: String, dataUrl: String): ApiResult<JSONObject> {
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("chatId", chatId)
            .put("avatar", dataUrl)
        return executePost("/api/chat/avatar", body) { it }
    }

    suspend fun registerPubKey(hash: String, pubkeyBase64Url: String): ApiResult<JSONObject> {
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("pubkey", pubkeyBase64Url)
        return executePost("/api/pubkey", body) { it }
    }

    /**
     * `POST /api/upload` multipart (max 8 MB) → `{fileId, url, fileName, fileSize, mime, kind}`.
     * Follow up with [sendUploadedFileMessage] to avoid sending base64 twice.
     */
    suspend fun uploadFile(
        hash: String,
        chatId: String,
        fileBytes: ByteArray,
        fileName: String,
        mimeType: String = "application/octet-stream",
        kind: String? = null,
        durationSec: Int? = null
    ): ApiResult<UploadedFileResult> {
        val mediaType = mimeType.ifBlank { "application/octet-stream" }.toMediaType()
        val multipart = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("hash", hash.trim())
            .addFormDataPart("chatId", chatId)
            .addFormDataPart("file", fileName, fileBytes.toRequestBody(mediaType))
        if (!kind.isNullOrBlank()) multipart.addFormDataPart("kind", kind)
        if (durationSec != null && durationSec > 0) multipart.addFormDataPart("duration", durationSec.toString())
        return executeMultipartPost("/api/upload", multipart.build()) { json ->
            UploadedFileResult(
                fileId = json.optString("fileId", ""),
                url = json.optString("url", ""),
                fileName = json.optString("fileName", fileName),
                fileSize = json.optLong("fileSize", fileBytes.size.toLong()),
                mime = json.optString("mime", mimeType),
                kind = json.optString("kind", kind.orEmpty())
            )
        }
    }

    /** Sends an already-uploaded file via `POST /api/send` using `fileId` (no base64 resend). */
    suspend fun sendUploadedFileMessage(
        hash: String,
        chatId: String,
        fileId: String,
        fileName: String,
        fileSize: Long,
        text: String = "",
        cid: String
    ): ApiResult<JSONObject> {
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("chatId", chatId)
            .put("text", text)
            .put("fileId", fileId)
            .put("fileName", fileName)
            .put("fileSize", fileSize)
            .put("cid", cid)
        return executePost("/api/send", body) { it }
    }

    /** `POST /api/broadcasts {hash, chatIds[≤50], text, cid?}` → `{sent, results[]}`. */
    suspend fun sendBroadcast(
        hash: String,
        chatIds: List<String>,
        text: String,
        cid: String? = null
    ): ApiResult<RemoteBroadcastResult> {
        val limited = chatIds.filter { it.isNotBlank() }.take(50)
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("chatIds", JSONArray(limited))
            .put("text", text.trim())
        if (!cid.isNullOrBlank()) body.put("cid", cid)
        return executePost("/api/broadcasts", body) { json ->
            RemoteBroadcastResult(
                sent = json.optInt("sent", 0),
                results = json.optJSONArray("results") ?: JSONArray()
            )
        }
    }

    /** `GET /api/meetings` (authenticated via `x-tq-hash`). */
    suspend fun getMeetings(hash: String): ApiResult<List<RemoteMeeting>> =
        executeGet("/api/meetings", hash = hash) { json ->
            val arr = json.optJSONArray("meetings") ?: json.optJSONArray("items") ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").ifBlank { obj.optString("chatId").ifBlank { "mtg_$i" } }
                    val meetAtRaw = obj.opt("meetAt")
                    val meetAtMs = when (meetAtRaw) {
                        is Number -> meetAtRaw.toLong()
                        is String -> meetAtRaw.toLongOrNull() ?: 0L
                        else -> 0L
                    }
                    val meetAtLabel = if (meetAtMs > 0L) {
                        java.text.SimpleDateFormat("MMM d · h:mm a", java.util.Locale.getDefault())
                            .format(java.util.Date(meetAtMs))
                    } else {
                        obj.optString("meetAt", obj.optString("schedule", "Instant meeting"))
                    }
                    val cancelledAt = obj.optLong("meetCancelledAt", 0L)
                    val endedFlag = obj.optBoolean("ended", false) || obj.optLong("meetEndedAt", 0L) > 0L
                    val callActive = obj.optBoolean("callActive", false)
                    val status = when {
                        callActive -> "live"
                        cancelledAt > 0L -> "cancelled"
                        endedFlag -> "ended"
                        else -> obj.optString("status", "upcoming")
                    }
                    add(
                        RemoteMeeting(
                            id = id,
                            title = obj.optString("title", "Meeting"),
                            meetAt = meetAtLabel,
                            hostName = obj.optString("hostName", obj.optString("host", obj.optString("createdBy", ""))),
                            code = obj.optString("code", obj.optString("chatCode", "")),
                            status = status,
                            meetAtEpochMs = meetAtMs,
                            durationMin = obj.optInt("meetDurationMin", obj.optInt("durationMin", 60)),
                            locked = obj.optBoolean("meetLocked", obj.optBoolean("locked", false)),
                            cancelled = cancelledAt > 0L,
                            ended = endedFlag,
                            callActive = callActive,
                            callCount = obj.optInt("callCount", 0),
                            waitroom = obj.optBoolean("waitroom", false)
                        )
                    )
                }
            }
        }

    /** `POST /api/meetings {hash, title, meetAt?, memberCodes?}` (meetAt epoch ms; omitted = instant). */
    suspend fun createMeeting(
        hash: String,
        title: String,
        meetAtEpochMs: Long? = null,
        memberCodes: List<String> = emptyList()
    ): ApiResult<JSONObject> {
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("title", title.trim())
        if (meetAtEpochMs != null && meetAtEpochMs > 0L) body.put("meetAt", meetAtEpochMs)
        if (memberCodes.isNotEmpty()) body.put("memberCodes", JSONArray(memberCodes))
        return executePost("/api/meetings", body) { it }
    }

    /** `DELETE /api/devices/<deviceId>` (uses `x-tq-hash`), with fallback `POST /api/devices/delete`. */
    suspend fun deleteDevice(hash: String, deviceId: String): ApiResult<JSONObject> {
        val encoded = Uri.encode(deviceId.trim())
        val deleteRes = executeDelete("/api/devices/$encoded", hash = hash) { it }
        if (deleteRes is ApiResult.Ok) return deleteRes
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("deviceId", deviceId.trim())
        return executePost("/api/devices/delete", body) { it }
    }

    /** `POST /api/logout {hash, deviceId?}` — unlinks this device without rotating the hash. */
    suspend fun logoutDevice(hash: String, deviceId: String? = null): ApiResult<JSONObject> {
        val body = JSONObject().put("hash", hash.trim())
        if (!deviceId.isNullOrBlank()) body.put("deviceId", deviceId.trim())
        return executePost("/api/logout", body) { it }
    }

    /** `POST /api/devices/revoke-all` — signs out every linked device. */
    suspend fun revokeAllDevices(hash: String): ApiResult<JSONObject> {
        val body = JSONObject().put("hash", hash.trim())
        return executePost("/api/devices/revoke-all", body) { it }
    }

    /** `POST /api/hash/rotate` — alias of `/api/rotate-hash`. */
    suspend fun rotateHashRemote(hash: String): ApiResult<JSONObject> {
        val body = JSONObject().put("hash", hash.trim())
        return executePost("/api/hash/rotate", body) { it }
    }

    /** `GET /api/search?q=` (authenticated via `x-tq-hash`). */
    suspend fun searchMessages(hash: String, query: String): ApiResult<JSONObject> =
        executeGet("/api/search?q=${Uri.encode(query.trim())}", hash = hash) { it }

    /** Structured live search parsing users/agents, chats/channels, and matching messages. */
    suspend fun searchRemote(hash: String, query: String): ApiResult<RemoteSearchResponse> =
        executeGet("/api/search?q=${Uri.encode(query.trim())}", hash = hash) { json ->
            val agentsArr = json.optJSONArray("agents")
                ?: json.optJSONArray("users")
                ?: json.optJSONArray("people")
                ?: JSONArray()
            val agents = buildList {
                for (i in 0 until agentsArr.length()) {
                    val obj = agentsArr.optJSONObject(i) ?: continue
                    val code = obj.optString("code").ifBlank { obj.optString("agentCode") }
                    val name = obj.optString("name").ifBlank { obj.optString("displayName") }.ifBlank { code }
                    val username = obj.optString("username").ifBlank { obj.optString("handle") }.removePrefix("@")
                    if (code.isNotBlank() || username.isNotBlank()) {
                        add(RemoteSearchAgent(code = code, name = name.ifBlank { "@$username" }, username = username))
                    }
                }
            }

            val chatsArr = json.optJSONArray("chats")
                ?: json.optJSONArray("channels")
                ?: json.optJSONArray("groups")
                ?: JSONArray()
            val chats = buildList {
                for (i in 0 until chatsArr.length()) {
                    val obj = chatsArr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").ifBlank { obj.optString("chatId") }
                    val code = obj.optString("code").ifBlank { obj.optString("chatCode") }
                    val title = obj.optString("title").ifBlank { obj.optString("name") }.ifBlank { "Chat" }
                    val kind = obj.optString("kind", obj.optString("type", "group")).lowercase()
                    if (id.isNotBlank() || code.isNotBlank()) {
                        add(
                            RemoteSearchChat(
                                id = id,
                                code = code,
                                title = title,
                                kind = kind,
                                memberCount = obj.optInt("memberCount", obj.optInt("members", 0)),
                                about = obj.optString("about", obj.optString("description", ""))
                            )
                        )
                    }
                }
            }

            val msgsArr = json.optJSONArray("messages")
                ?: json.optJSONArray("results")
                ?: json.optJSONArray("items")
                ?: JSONArray()
            val messages = buildList {
                for (i in 0 until msgsArr.length()) {
                    val obj = msgsArr.optJSONObject(i) ?: continue
                    val text = obj.optString("text").ifBlank { obj.optString("snippet") }
                    val chatId = obj.optString("chatId").ifBlank { obj.optString("id") }
                    if (text.isNotBlank() && chatId.isNotBlank()) {
                        add(
                            RemoteSearchMessage(
                                chatId = chatId,
                                chatTitle = obj.optString("chatTitle").ifBlank { obj.optString("title") }.ifBlank { "Chat" },
                                text = text,
                                senderName = obj.optString("senderName").ifBlank { obj.optString("fromName") }.ifBlank { "Member" },
                                timeLabel = obj.optString("time", obj.optString("createdAt", ""))
                            )
                        )
                    }
                }
            }

            RemoteSearchResponse(agents = agents, chats = chats, messages = messages)
        }

    /** `GET /api/status` — alias of `/api/statuses`. */
    suspend fun getStatuses(hash: String): ApiResult<JSONObject> =
        executeGet("/api/status", hash = hash) { it }

    /** `GET /api/scheduled` — alias of `/api/schedule`. */
    suspend fun getScheduled(hash: String): ApiResult<JSONObject> =
        executeGet("/api/scheduled", hash = hash) { it }

    /** `POST /api/scheduled` — schedule a message on the backend. */
    suspend fun scheduleMessageRemote(
        hash: String,
        chatId: String,
        text: String,
        sendAt: String
    ): ApiResult<JSONObject> {
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("chatId", chatId)
            .put("text", text.trim())
            .put("sendAt", sendAt)
        return executePost("/api/scheduled", body) { it }
    }

    /** `GET /api/channels/discover` — alias of `/api/discover`. */
    suspend fun discoverChannels(hash: String): ApiResult<JSONObject> =
        executeGet("/api/channels/discover", hash = hash) { it }

    /** `GET /api/chat/requests` — alias of `/api/join-requests`. */
    suspend fun getJoinRequests(hash: String, chatId: String? = null): ApiResult<JSONObject> {
        val path = if (chatId.isNullOrBlank()) "/api/chat/requests" else "/api/chat/requests?chatId=${Uri.encode(chatId)}"
        return executeGet(path, hash = hash) { it }
    }

    /** `GET /api/chat/logs` — alias of `/api/chat/adminlog`. */
    suspend fun getAdminLogs(hash: String, chatId: String): ApiResult<JSONObject> =
        executeGet("/api/chat/logs?chatId=${Uri.encode(chatId)}", hash = hash) { it }

    /** `GET /api/calls/history` — alias of `/api/calls` (last 50 merged). */
    suspend fun getCallHistory(hash: String): ApiResult<JSONObject> =
        executeGet("/api/calls/history", hash = hash) { it }

    /** `GET /api/call/config` — TURN/SFU availability (never returns secrets). */
    suspend fun getCallConfig(hash: String): ApiResult<CallConfig> =
        executeGet("/api/call/config", hash = hash) { json ->
            val rec = json.optJSONObject("recording")
            CallConfig(
                turnConfigured = json.optBoolean("turnConfigured", false),
                sfuConfigured = json.optBoolean("sfuConfigured", false),
                iceEndpoint = json.optString("iceEndpoint", "/api/ice"),
                metadataOnlyRecording = rec?.optBoolean("metadataOnly", true) ?: true,
                serverMediaCapture = rec?.optBoolean("serverMediaCapture", false) ?: false
            )
        }

    /** `GET /api/ice` — returns STUN + short-lived Cloudflare TURN credentials. */
    suspend fun getIceConfig(hash: String): ApiResult<IceConfig> =
        executeGet("/api/ice", hash = hash) { json ->
            val arr = json.optJSONArray("iceServers") ?: JSONArray()
            val servers = buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val urlsVal = obj.opt("urls")
                    val urlsList = when (urlsVal) {
                        is JSONArray -> (0 until urlsVal.length()).mapNotNull { urlsVal.optString(it).takeIf(String::isNotBlank) }
                        is String -> listOfNotNull(urlsVal.takeIf(String::isNotBlank))
                        else -> emptyList()
                    }
                    if (urlsList.isNotEmpty()) {
                        add(
                            IceServerEntry(
                                urls = urlsList,
                                username = obj.optString("username", ""),
                                credential = obj.optString("credential", "")
                            )
                        )
                    }
                }
            }
            IceConfig(
                iceServers = servers,
                turnConfigured = json.optBoolean("turnConfigured", false),
                turnAvailable = json.optBoolean("turnAvailable", false),
                ttl = json.optInt("ttl", 0),
                expiresAt = json.optLong("expiresAt", 0L)
            )
        }

    /** `POST /api/call/invite {hash, chatId, video}` — rings callee or returns `busy:true`. */
    suspend fun inviteCall(
        hash: String,
        chatId: String,
        video: Boolean
    ): ApiResult<CallInviteResult> {
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("chatId", chatId)
            .put("video", video)
        return executePost("/api/call/invite", body) { json ->
            CallInviteResult(
                ok = json.optBoolean("ok", true),
                callId = json.optString("callId", json.optString("id", "")),
                busy = json.optBoolean("busy", false)
            )
        }
    }

    /** `GET /api/call/incoming` — polls ringing calls (75s window) if WS was missed. */
    suspend fun getIncomingCalls(hash: String): ApiResult<List<IncomingCall>> =
        executeGet("/api/call/incoming", hash = hash) { json ->
            val arr = json.optJSONArray("incoming") ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val callId = obj.optString("callId", "")
                    if (callId.isBlank()) continue
                    val data = obj.optJSONObject("data")
                    add(
                        IncomingCall(
                            callId = callId,
                            chatId = obj.optString("chatId", ""),
                            from = obj.optString("from", ""),
                            fromName = obj.optString("fromName", "Contact"),
                            at = obj.optLong("at", 0L),
                            video = data?.optBoolean("video", false) ?: obj.optBoolean("video", false)
                        )
                    )
                }
            }
        }

    /** `POST /api/call/signal {hash, chatId, callId, kind, data}`. */
    suspend fun sendCallSignal(
        hash: String,
        chatId: String,
        callId: String,
        kind: String,
        data: JSONObject = JSONObject()
    ): ApiResult<JSONObject> {
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("chatId", chatId)
            .put("kind", kind)
            .put("data", data)
        if (callId.isNotBlank()) body.put("callId", callId)
        return executePost("/api/call/signal", body) { it }
    }

    /** `POST /api/call/heartbeat` — updates live call state & quality stats every ~15s. */
    suspend fun sendCallHeartbeat(
        hash: String,
        chatId: String,
        muted: Boolean,
        video: Boolean,
        hand: Boolean,
        sharing: Boolean = false,
        quality: JSONObject? = null
    ): ApiResult<CallParticipantsResult> {
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("chatId", chatId)
            .put("muted", muted)
            .put("video", video)
            .put("hand", hand)
            .put("sharing", sharing)
        if (quality != null) body.put("quality", quality)
        return executePost("/api/call/heartbeat", body) { parseCallParticipants(it) }
    }

    /** `GET /api/call/state?callId=`. */
    suspend fun getCallState(hash: String, callId: String): ApiResult<CallStateResult> =
        executeGet("/api/call/state?callId=${Uri.encode(callId)}", hash = hash) { json ->
            CallStateResult(
                ended = json.optBoolean("ended", false),
                accepted = json.optBoolean("accepted", false),
                kind = json.optString("kind", ""),
                at = json.optLong("at", 0L)
            )
        }

    /** `POST /api/call/log {hash, callId, chatId, kind, result, dur}`. */
    suspend fun logCallResult(
        hash: String,
        callId: String,
        chatId: String,
        kind: String,
        result: String,
        durSeconds: Int
    ): ApiResult<JSONObject> {
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("callId", callId)
            .put("chatId", chatId)
            .put("kind", kind)
            .put("result", result)
            .put("dur", durSeconds.coerceAtLeast(0))
        return executePost("/api/call/log", body) { it }
    }

    /** `GET /api/call/participants?chatId=`. */
    suspend fun getCallParticipants(hash: String, chatId: String): ApiResult<CallParticipantsResult> =
        executeGet("/api/call/participants?chatId=${Uri.encode(chatId)}", hash = hash) {
            parseCallParticipants(it)
        }

    /** `POST /api/call/end-for-all {hash, chatId}` (host/admin). */
    suspend fun endCallForAll(hash: String, chatId: String): ApiResult<JSONObject> {
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("chatId", chatId)
        return executePost("/api/call/end-for-all", body) { it }
    }

    /** `POST /api/sfu/session {hash, chatId}` → `{sessionId}` (Cloudflare Realtime SFU). */
    suspend fun createSfuSession(hash: String, chatId: String): ApiResult<String> {
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("chatId", chatId)
        return executePost("/api/sfu/session", body) { json ->
            json.optString("sessionId", "")
        }
    }

    /** `POST /api/sfu/call {hash, sessionId, op, body}`. */
    suspend fun sfuCall(
        hash: String,
        sessionId: String,
        op: String,
        sfuBody: JSONObject
    ): ApiResult<JSONObject> {
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("sessionId", sessionId)
            .put("op", op)
            .put("body", sfuBody)
        return executePost("/api/sfu/call", body) { it }
    }

    /** `POST /api/sfu/close {hash, sessionId}`. */
    suspend fun closeSfuSession(hash: String, sessionId: String): ApiResult<JSONObject> {
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("sessionId", sessionId)
        return executePost("/api/sfu/close", body) { it }
    }

    /** `GET /api/meeting/peek?code=`. */
    suspend fun peekMeeting(code: String): ApiResult<MeetingDetail> =
        executeGet("/api/meeting/peek?code=${Uri.encode(code.trim())}", hash = null) { json ->
            parseMeetingDetail(json.optJSONObject("meeting") ?: json, json)
        }

    /** `GET /api/meeting?chatId=` or `?code=`. */
    suspend fun getMeetingDetail(hash: String, idOrCode: String, isCode: Boolean = false): ApiResult<MeetingDetail> {
        val param = if (isCode) "code" else "chatId"
        return executeGet("/api/meeting?$param=${Uri.encode(idOrCode.trim())}", hash = hash) { json ->
            parseMeetingDetail(json.optJSONObject("meeting") ?: json, json)
        }
    }

    /** `POST /api/meeting/join` — explicit join handling waitroom, locked (423), cancelled/ended (410), approval. */
    suspend fun joinMeeting(
        hash: String,
        chatId: String? = null,
        code: String? = null,
        muted: Boolean = false,
        video: Boolean = true
    ): ApiResult<MeetingJoinResult> {
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("muted", muted)
            .put("video", video)
        if (!chatId.isNullOrBlank()) body.put("chatId", chatId.trim())
        if (!code.isNullOrBlank()) body.put("code", code.trim())
        return when (val res = executePost("/api/meeting/join", body) { it }) {
            is ApiResult.Ok -> {
                val json = res.value
                val callObj = json.optJSONObject("call")
                val parts = callObj?.let { parseParticipantArray(it.optJSONArray("participants")) }.orEmpty()
                ApiResult.Ok(
                    MeetingJoinResult(
                        ok = true,
                        waiting = json.optBoolean("waiting", false),
                        requested = json.optBoolean("requested", false),
                        meeting = json.optJSONObject("meeting")?.let { parseMeetingDetail(it, json) },
                        count = callObj?.optInt("count", parts.size) ?: parts.size,
                        participants = parts
                    ),
                    res.requestId
                )
            }
            is ApiResult.Err -> {
                ApiResult.Ok(
                    MeetingJoinResult(
                        ok = false,
                        locked = res.code == 423,
                        gone = res.code == 410,
                        errorMessage = res.message
                    ),
                    res.requestId
                )
            }
        }
    }

    /** `POST /api/meeting/leave {hash, chatId}`. */
    suspend fun leaveMeeting(hash: String, chatId: String): ApiResult<JSONObject> {
        val body = JSONObject().put("hash", hash.trim()).put("chatId", chatId)
        return executePost("/api/meeting/leave", body) { it }
    }

    /** `POST /api/meeting/end {hash, chatId}` (host/admin). */
    suspend fun endMeeting(hash: String, chatId: String): ApiResult<JSONObject> {
        val body = JSONObject().put("hash", hash.trim()).put("chatId", chatId)
        return executePost("/api/meeting/end", body) { it }
    }

    /** `POST /api/meeting/update` (host/admin). */
    suspend fun updateMeeting(
        hash: String,
        chatId: String,
        title: String? = null,
        meetAtMs: Long? = null,
        durationMin: Int? = null,
        waitroom: Boolean? = null,
        locked: Boolean? = null
    ): ApiResult<JSONObject> {
        val body = JSONObject().put("hash", hash.trim()).put("chatId", chatId)
        if (!title.isNullOrBlank()) body.put("title", title.trim())
        if (meetAtMs != null && meetAtMs > 0L) body.put("meetAt", meetAtMs)
        if (durationMin != null && durationMin > 0) body.put("durationMin", durationMin)
        if (waitroom != null) body.put("waitroom", waitroom)
        if (locked != null) body.put("locked", locked)
        return executePost("/api/meeting/update", body) { it }
    }

    /** `POST /api/meeting/cancel {hash, chatId}`. */
    suspend fun cancelMeeting(hash: String, chatId: String): ApiResult<JSONObject> {
        val body = JSONObject().put("hash", hash.trim()).put("chatId", chatId)
        return executePost("/api/meeting/cancel", body) { it }
    }

    /** `POST /api/meeting/waitroom {hash, chatId, flag}`. */
    suspend fun setMeetingWaitroom(hash: String, chatId: String, flag: Boolean): ApiResult<JSONObject> {
        val body = JSONObject().put("hash", hash.trim()).put("chatId", chatId).put("flag", flag)
        return executePost("/api/meeting/waitroom", body) { it }
    }

    /** `GET /api/call/waitlist?chatId=` (host/admin). */
    suspend fun getWaitlist(hash: String, chatId: String): ApiResult<List<WaitlistEntry>> =
        executeGet("/api/call/waitlist?chatId=${Uri.encode(chatId)}", hash = hash) { json ->
            val arr = json.optJSONArray("waitlist") ?: json.optJSONArray("waiting") ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val code = obj.optString("code", "")
                    if (code.isNotBlank()) {
                        add(WaitlistEntry(code, obj.optString("name", code), obj.optLong("at", 0L)))
                    }
                }
            }
        }

    /** `POST /api/call/admit` or `/api/call/reject`. */
    suspend fun decideWaitlist(hash: String, chatId: String, targetCode: String, admit: Boolean): ApiResult<JSONObject> {
        val path = if (admit) "/api/call/admit" else "/api/call/reject"
        val body = JSONObject().put("hash", hash.trim()).put("chatId", chatId).put("code", targetCode.trim())
        return executePost(path, body) { it }
    }

    /** `GET /api/call/waiting?chatId=` (guest poll). */
    suspend fun getWaitingStatus(hash: String, chatId: String): ApiResult<Pair<Boolean, Boolean>> =
        executeGet("/api/call/waiting?chatId=${Uri.encode(chatId)}", hash = hash) { json ->
            json.optBoolean("waiting", false) to json.optBoolean("admitted", false)
        }

    /** `POST /api/meeting/control` (`lock`, `unlock`, `waitroom`, `mute`, `mute-all`, `unmute-request`, `kick`, `ban`). */
    suspend fun sendMeetingControl(
        hash: String,
        chatId: String,
        action: String,
        code: String? = null,
        flag: Boolean? = null
    ): ApiResult<JSONObject> {
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("chatId", chatId)
            .put("action", action)
        if (!code.isNullOrBlank()) body.put("code", code.trim())
        if (flag != null) body.put("flag", flag)
        return executePost("/api/meeting/control", body) { it }
    }

    /** `POST /api/meeting/recording {hash, chatId, action:"start|stop"}` (consent metadata only). */
    suspend fun toggleMeetingRecording(hash: String, chatId: String, start: Boolean): ApiResult<JSONObject> {
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("chatId", chatId)
            .put("action", if (start) "start" else "stop")
        return executePost("/api/meeting/recording", body) { it }
    }

    /** `GET /api/meeting/recordings?chatId=`. */
    suspend fun getMeetingRecordings(hash: String, chatId: String): ApiResult<List<RecordingEntry>> =
        executeGet("/api/meeting/recordings?chatId=${Uri.encode(chatId)}", hash = hash) { json ->
            val arr = json.optJSONArray("recordings") ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val stoppedAt = obj.optLong("stoppedAt", 0L)
                    add(
                        RecordingEntry(
                            id = obj.optString("id", "rec_$i"),
                            startedBy = obj.optString("startedBy", obj.optString("by", "")),
                            startedAt = obj.optLong("startedAt", obj.optLong("at", 0L)),
                            stoppedAt = stoppedAt,
                            active = stoppedAt <= 0L,
                            metadataOnly = json.optBoolean("metadataOnly", true),
                            serverMediaCapture = json.optBoolean("serverMediaCapture", false)
                        )
                    )
                }
            }
        }

    private fun parseParticipantArray(arr: JSONArray?): List<CallParticipant> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val p = arr.optJSONObject(i) ?: continue
                val code = p.optString("code", "")
                if (code.isBlank()) continue
                add(
                    CallParticipant(
                        code = code,
                        name = p.optString("name", code),
                        role = p.optString("role", "member"),
                        isHost = p.optBoolean("isHost", false),
                        joinedAt = p.optLong("joinedAt", 0L),
                        muted = p.optBoolean("muted", false),
                        video = p.optBoolean("video", false),
                        hand = p.optBoolean("hand", false),
                        sharing = p.optBoolean("sharing", false),
                        lastSeen = p.optLong("lastSeen", 0L)
                    )
                )
            }
        }
    }

    private fun parseCallParticipants(json: JSONObject): CallParticipantsResult =
        CallParticipantsResult(
            active = json.optBoolean("active", false),
            count = json.optInt("count", 0),
            callId = json.optString("callId", ""),
            state = json.optString("state", ""),
            host = json.optString("host", ""),
            locked = json.optBoolean("locked", false),
            waitroom = json.optBoolean("waitroom", false),
            participants = parseParticipantArray(json.optJSONArray("participants"))
        )

    private fun parseMeetingDetail(m: JSONObject, root: JSONObject): MeetingDetail =
        MeetingDetail(
            id = m.optString("id", m.optString("chatId", "")),
            code = m.optString("code", ""),
            title = m.optString("title", "Meeting"),
            createdBy = m.optString("createdBy", ""),
            waitroom = m.optBoolean("waitroom", false),
            meetAtEpochMs = m.optLong("meetAt", 0L),
            durationMin = m.optInt("durationMin", m.optInt("meetDurationMin", 60)),
            locked = m.optBoolean("locked", m.optBoolean("meetLocked", false)),
            cancelled = m.optBoolean("cancelled", m.optLong("meetCancelledAt", 0L) > 0L),
            ended = m.optBoolean("ended", false),
            callActive = m.optBoolean("callActive", false),
            callCount = m.optInt("callCount", 0),
            isHost = root.optBoolean("isHost", m.optBoolean("isHost", false)),
            participants = parseParticipantArray(root.optJSONArray("participants"))
        )

    /**
     * `POST /api/login` with optional 2FA code (`totpCode` or single-use `backupCode`).
     * Detects HTTP 401 `{ "twoFactorRequired": true }` cleanly so the UI can prompt for a code.
     */
    suspend fun loginWith2fa(
        hash: String,
        totpCode: String? = null,
        backupCode: String? = null
    ): LoginApiResult = withContext(Dispatchers.IO) {
        try {
            val body = JSONObject().put("hash", hash.trim())
            val cleanTotp = totpCode?.trim().orEmpty()
            val cleanBackup = backupCode?.trim().orEmpty()
            if (cleanTotp.isNotEmpty()) body.put("totpCode", cleanTotp)
            else if (cleanBackup.isNotEmpty()) body.put("backupCode", cleanBackup)

            val req = Request.Builder()
                .url("${TalqentBackendConfig.BASE_URL}/api/login")
                .post(body.toString().toRequestBody(jsonMedia))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val reqId = resp.header("x-request-id")
                val raw = resp.body?.string().orEmpty()
                val json = runCatching { if (raw.isBlank()) JSONObject() else JSONObject(raw) }
                    .getOrDefault(JSONObject())
                if (resp.code == 401 && json.optBoolean("twoFactorRequired", false)) {
                    return@withContext LoginApiResult.TwoFactorRequired(reqId)
                }
                if (!resp.isSuccessful) {
                    val errText = json.optString("error").ifBlank { "HTTP ${resp.code}" }
                    return@withContext LoginApiResult.Err(errText, resp.code, reqId)
                }
                val agentObj = json.optJSONObject("agent") ?: json
                LoginApiResult.Ok(
                    agent = RemoteAgent(
                        code = agentObj.optString("code", ""),
                        name = agentObj.optString("name", "Talqent User"),
                        username = agentObj.optString("username", "")
                    ),
                    requestId = reqId
                )
            }
        } catch (t: Throwable) {
            Log.w(TAG, "POST /api/login failed: ${t.message}")
            LoginApiResult.Err(t.message ?: "Network error")
        }
    }

    /** `GET /api/2fa/status` (auth via `x-tq-hash` header). */
    suspend fun getTwoFactorStatus(hash: String): ApiResult<TwoFactorStatus> =
        executeGet("/api/2fa/status", hash = hash) { json ->
            TwoFactorStatus(twoFactorEnabled = json.optBoolean("twoFactorEnabled", false))
        }

    /** `POST /api/2fa/setup` -> returns one-time TOTP secret + otpauthUrl. */
    suspend fun setupTwoFactor(hash: String): ApiResult<TwoFactorSetup> {
        val body = JSONObject().put("hash", hash.trim())
        return executePost("/api/2fa/setup", body) { json ->
            TwoFactorSetup(
                secret = json.optString("secret", ""),
                otpauthUrl = json.optString("otpauthUrl", "")
            )
        }
    }

    /** `POST /api/2fa/enable` -> verifies 6-digit code and returns 8 one-time backup codes. */
    suspend fun enableTwoFactor(hash: String, code: String): ApiResult<TwoFactorEnableResult> {
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("code", code.trim())
        return executePost("/api/2fa/enable", body) { json ->
            val arr = json.optJSONArray("backupCodes") ?: JSONArray()
            val codes = buildList {
                for (i in 0 until arr.length()) {
                    val c = arr.optString(i, "")
                    if (c.isNotBlank()) add(c)
                }
            }
            TwoFactorEnableResult(
                twoFactorEnabled = json.optBoolean("twoFactorEnabled", true),
                backupCodes = codes
            )
        }
    }

    /** `POST /api/2fa/disable` -> verifies code and turns off 2FA. */
    suspend fun disableTwoFactor(hash: String, code: String): ApiResult<JSONObject> {
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("code", code.trim())
        return executePost("/api/2fa/disable", body) { it }
    }

    /** `GET /api/flags` (optional `x-tq-hash` header for per-user rollout). */
    suspend fun getFeatureFlags(hash: String? = null): ApiResult<FeatureFlags> =
        executeGet("/api/flags", hash = hash?.takeIf { it.isNotBlank() }) { json ->
            val f = json.optJSONObject("flags") ?: json
            FeatureFlags(
                calls = f.optBoolean("calls", true),
                status = f.optBoolean("status", true),
                broadcasts = f.optBoolean("broadcasts", true),
                meetings = f.optBoolean("meetings", true),
                upload = f.optBoolean("upload", true),
                twoFactor = f.optBoolean("two_factor", true),
                newUi = f.optBoolean("new_ui", false)
            )
        }

    /**
     * `POST /api/errors/report` — sends client error telemetry.
     * IMPORTANT: NEVER includes the user's login `hash` in this payload.
     */
    suspend fun reportClientError(
        message: String,
        path: String? = null,
        stack: String? = null,
        level: String = "error"
    ): ApiResult<JSONObject> {
        val cleanMsg = message.trim().take(500).ifBlank { "Unknown client error" }
        val body = JSONObject()
            .put("message", cleanMsg)
            .put("level", level.trim().ifBlank { "error" })
        if (!path.isNullOrBlank()) body.put("path", path.trim().take(200))
        if (!stack.isNullOrBlank()) body.put("stack", stack.trim().take(2000))
        return executePost("/api/errors/report", body) { it }
    }

    private suspend fun <T> executeGet(
        path: String,
        hash: String?,
        parser: (JSONObject) -> T
    ): ApiResult<T> = withContext(Dispatchers.IO) {
        try {
            val builder = Request.Builder()
                .url("${TalqentBackendConfig.BASE_URL}$path")
                .get()
            if (!hash.isNullOrBlank()) {
                builder.header(TalqentBackendConfig.HEADER_HASH, hash.trim())
            }
            httpClient.newCall(builder.build()).execute().use { resp ->
                val reqId = resp.header("x-request-id")
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val errText = runCatching { JSONObject(raw).optString("error") }
                        .getOrNull()
                        .orEmpty()
                        .ifBlank { "HTTP ${resp.code}" }
                    return@withContext ApiResult.Err(errText, resp.code, reqId)
                }
                val json = if (raw.isBlank()) JSONObject() else JSONObject(raw)
                ApiResult.Ok(parser(json), reqId)
            }
        } catch (t: Throwable) {
            Log.w(TAG, "GET $path failed: ${t.message}")
            ApiResult.Err(t.message ?: "Network error")
        }
    }

    private suspend fun <T> executePost(
        path: String,
        body: JSONObject,
        parser: (JSONObject) -> T
    ): ApiResult<T> = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder()
                .url("${TalqentBackendConfig.BASE_URL}$path")
                .post(body.toString().toRequestBody(jsonMedia))
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val reqId = resp.header("x-request-id")
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val errText = runCatching { JSONObject(raw).optString("error") }
                        .getOrNull()
                        .orEmpty()
                        .ifBlank { "HTTP ${resp.code}" }
                    return@withContext ApiResult.Err(errText, resp.code, reqId)
                }
                val json = if (raw.isBlank()) JSONObject() else JSONObject(raw)
                ApiResult.Ok(parser(json), reqId)
            }
        } catch (t: Throwable) {
            Log.w(TAG, "POST $path failed: ${t.message}")
            ApiResult.Err(t.message ?: "Network error")
        }
    }

    private suspend fun <T> executeDelete(
        path: String,
        hash: String?,
        parser: (JSONObject) -> T
    ): ApiResult<T> = withContext(Dispatchers.IO) {
        try {
            val builder = Request.Builder()
                .url("${TalqentBackendConfig.BASE_URL}$path")
                .delete()
            if (!hash.isNullOrBlank()) {
                builder.header(TalqentBackendConfig.HEADER_HASH, hash.trim())
            }
            httpClient.newCall(builder.build()).execute().use { resp ->
                val reqId = resp.header("x-request-id")
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val errText = runCatching { JSONObject(raw).optString("error") }
                        .getOrNull()
                        .orEmpty()
                        .ifBlank { "HTTP ${resp.code}" }
                    return@withContext ApiResult.Err(errText, resp.code, reqId)
                }
                val json = if (raw.isBlank()) JSONObject() else JSONObject(raw)
                ApiResult.Ok(parser(json), reqId)
            }
        } catch (t: Throwable) {
            Log.w(TAG, "DELETE $path failed: ${t.message}")
            ApiResult.Err(t.message ?: "Network error")
        }
    }

    private suspend fun <T> executeMultipartPost(
        path: String,
        body: MultipartBody,
        parser: (JSONObject) -> T
    ): ApiResult<T> = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder()
                .url("${TalqentBackendConfig.BASE_URL}$path")
                .post(body)
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val reqId = resp.header("x-request-id")
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val errText = runCatching { JSONObject(raw).optString("error") }
                        .getOrNull()
                        .orEmpty()
                        .ifBlank { "HTTP ${resp.code}" }
                    return@withContext ApiResult.Err(errText, resp.code, reqId)
                }
                val json = if (raw.isBlank()) JSONObject() else JSONObject(raw)
                ApiResult.Ok(parser(json), reqId)
            }
        } catch (t: Throwable) {
            Log.w(TAG, "UPLOAD $path failed: ${t.message}")
            ApiResult.Err(t.message ?: "Upload failed")
        }
    }

    companion object {
        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .writeTimeout(8, TimeUnit.SECONDS)
            .pingInterval(25, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }
}
