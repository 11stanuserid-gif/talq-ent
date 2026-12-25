package com.example.data.remote

import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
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
        myAgentCode: String = ""
    ): ApiResult<List<RemoteMessage>> =
        executeGet("/api/chat?id=${Uri.encode(chatId)}", hash = hash) { json ->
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

    suspend fun getDevices(hash: String): ApiResult<JSONObject> =
        executeGet("/api/devices", hash = hash) { it }

    suspend fun getBlocks(hash: String): ApiResult<JSONObject> =
        executeGet("/api/blocks", hash = hash) { it }

    suspend fun registerPubKey(hash: String, pubkeyBase64Url: String): ApiResult<JSONObject> {
        val body = JSONObject()
            .put("hash", hash.trim())
            .put("pubkey", pubkeyBase64Url)
        return executePost("/api/pubkey", body) { it }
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
