package com.example.data.remote

import android.net.Uri
import android.util.Log
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject

private const val WS_TAG = "TalqentWS"

sealed interface TalqentSocketEvent {
    data class Message(val chatId: String, val text: String, val senderName: String, val senderCode: String, val cid: String, val seq: Long) : TalqentSocketEvent
    data class Typing(val chatId: String, val senderName: String) : TalqentSocketEvent
    data class Read(val chatId: String, val seq: Long, val reader: String) : TalqentSocketEvent
    data class Notification(val chatId: String, val title: String, val text: String) : TalqentSocketEvent
    data class CallIncoming(
        val callId: String,
        val chatId: String,
        val from: String,
        val fromName: String,
        val mediaType: String
    ) : TalqentSocketEvent
    data class CallSignal(
        val callId: String,
        val chatId: String,
        val kind: String,
        val from: String,
        val payloadJson: String
    ) : TalqentSocketEvent
    data class CallEnded(
        val callId: String,
        val chatId: String,
        val kind: String,
        val from: String
    ) : TalqentSocketEvent
    data class GroupCallEvent(
        val chatId: String,
        val kind: String,
        val from: String
    ) : TalqentSocketEvent
    data class HostControlEvent(
        val chatId: String,
        val kind: String,
        val from: String
    ) : TalqentSocketEvent
    data class WaitlistRequest(
        val chatId: String,
        val from: String,
        val fromName: String
    ) : TalqentSocketEvent
    data class WaitlistAdmitted(val chatId: String) : TalqentSocketEvent
    data class JoinRequestEvent(
        val chatId: String,
        val from: String,
        val fromName: String
    ) : TalqentSocketEvent
    data class RecordingStateChanged(
        val chatId: String,
        val kind: String,
        val recordingId: String
    ) : TalqentSocketEvent
    data class MeetingUpdated(
        val chatId: String,
        val kind: String,
        val title: String,
        val code: String
    ) : TalqentSocketEvent
    data class StateChanged(val connected: Boolean, val scope: String) : TalqentSocketEvent
}

/**
 * Lightweight WebSocket manager for live Talqent messaging & presence:
 * - User socket: `wss://chat.coinivo.bond/api/wsme?hash=YOUR_HASH`
 * - Chat socket: `wss://chat.coinivo.bond/api/ws?chat=CHAT_ID&hash=YOUR_HASH`
 */
class TalqentWebSocketManager(
    private val httpClient: OkHttpClient,
    private val onEvent: (TalqentSocketEvent) -> Unit
) {
    private var userSocket: WebSocket? = null
    private var chatSocket: WebSocket? = null
    private var activeChatId: String? = null
    private var activeHash: String? = null

    fun connectUser(hash: String) {
        val clean = hash.trim()
        if (clean.isBlank()) return
        if (activeHash == clean && userSocket != null) return
        disconnectUser()
        activeHash = clean
        val url = "${TalqentBackendConfig.WS_BASE_URL}/api/wsme?hash=${Uri.encode(clean)}"
        userSocket = openSocket(url, scope = "wsme") { raw ->
            parseIncoming(raw, defaultChatId = "")
        }
    }

    fun connectChat(hash: String, chatId: String) {
        val cleanHash = hash.trim()
        if (cleanHash.isBlank() || chatId.isBlank()) return
        if (activeChatId == chatId && chatSocket != null) return
        disconnectChat()
        activeChatId = chatId
        val url = "${TalqentBackendConfig.WS_BASE_URL}/api/ws?chat=${Uri.encode(chatId)}&hash=${Uri.encode(cleanHash)}"
        chatSocket = openSocket(url, scope = "ws:$chatId") { raw ->
            parseIncoming(raw, defaultChatId = chatId)
        }
    }

    fun sendChatMessage(text: String, cid: String): Boolean {
        val ws = chatSocket ?: return false
        val payload = JSONObject()
            .put("type", "message")
            .put("text", text)
            .put("cid", cid)
            .toString()
        return ws.send(payload)
    }

    fun sendTyping() {
        val ws = chatSocket ?: return
        ws.send(JSONObject().put("type", "typing").toString())
    }

    fun sendReadReceipt(seq: Long) {
        val ws = chatSocket ?: return
        ws.send(JSONObject().put("type", "read").put("seq", seq).toString())
    }

    fun sendCallSignal(
        chatId: String,
        callId: String,
        kind: String,
        data: JSONObject = JSONObject()
    ): Boolean {
        val ws = userSocket ?: chatSocket ?: return false
        val payload = JSONObject()
            .put("type", "call")
            .put("kind", kind)
            .put("chatId", chatId)
            .put("data", data)
        if (callId.isNotBlank()) payload.put("callId", callId)
        return ws.send(payload.toString())
    }

    fun disconnectChat() {
        chatSocket?.close(1000, "Switching chat")
        chatSocket = null
        activeChatId = null
    }

    fun disconnectUser() {
        userSocket?.close(1000, "Signed out")
        userSocket = null
        activeHash = null
    }

    fun disconnectAll() {
        disconnectChat()
        disconnectUser()
    }

    private fun openSocket(url: String, scope: String, onText: (String) -> Unit): WebSocket {
        val req = Request.Builder().url(url).build()
        return httpClient.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                Log.d(WS_TAG, "Connected $scope")
                onEvent(TalqentSocketEvent.StateChanged(connected = true, scope = scope))
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                onText(text)
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
                onEvent(TalqentSocketEvent.StateChanged(connected = false, scope = scope))
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                Log.w(WS_TAG, "Socket failure ($scope): ${t.message}")
                onEvent(TalqentSocketEvent.StateChanged(connected = false, scope = scope))
            }
        })
    }

    private fun parseIncoming(raw: String, defaultChatId: String) {
        val json = runCatching { JSONObject(raw) }.getOrNull() ?: return
        val type = json.optString("type", "").lowercase()
        when (type) {
            "pong", "ping", "presence" -> Unit
            "typing" -> {
                val chatId = json.optString("chatId", defaultChatId)
                val sender = json.optString("fromName", json.optString("name", "Someone"))
                if (chatId.isNotBlank()) onEvent(TalqentSocketEvent.Typing(chatId, sender))
            }
            "read" -> {
                val chatId = json.optString("chatId", defaultChatId)
                val seq = json.optLong("seq", json.optLong("read", 0L))
                val reader = json.optString("from", json.optString("by", ""))
                if (chatId.isNotBlank()) onEvent(TalqentSocketEvent.Read(chatId, seq, reader))
            }
            "message", "msg", "new_message" -> {
                val msg = json.optJSONObject("message") ?: json
                val chatId = msg.optString("chatId", json.optString("chatId", defaultChatId))
                val text = msg.optString("text", "")
                if (chatId.isNotBlank() && text.isNotBlank()) {
                    onEvent(
                        TalqentSocketEvent.Message(
                            chatId = chatId,
                            text = text,
                            senderName = msg.optString("fromName", msg.optString("senderName", "Contact")),
                            senderCode = msg.optString("from", msg.optString("senderCode", "")),
                            cid = msg.optString("cid", ""),
                            seq = msg.optLong("seq", System.currentTimeMillis())
                        )
                    )
                }
            }
            "notification", "alert" -> {
                val chatId = json.optString("chatId", defaultChatId)
                val title = json.optString("title", "Talqent")
                val text = json.optString("text", "")
                if (chatId.isNotBlank() && text.isNotBlank()) {
                    onEvent(TalqentSocketEvent.Notification(chatId, title, text))
                }
            }
            "call" -> {
                val kind = json.optString("kind", "").lowercase()
                val chatId = json.optString("chatId", defaultChatId)
                val callId = json.optString("callId", json.optString("id", ""))
                val from = json.optString("from", "")
                val fromName = json.optString("fromName", from.ifBlank { "Contact" })
                val data = json.optJSONObject("data") ?: JSONObject()
                when (kind) {
                    "invite", "incoming" -> {
                        val isVideo = data.optBoolean("video", json.optBoolean("video", false))
                        if (callId.isNotBlank() || chatId.isNotBlank()) {
                            onEvent(
                                TalqentSocketEvent.CallIncoming(
                                    callId = callId,
                                    chatId = chatId,
                                    from = from,
                                    fromName = fromName,
                                    mediaType = if (isVideo) "video" else "voice"
                                )
                            )
                        }
                    }
                    "decline", "busy", "end" -> {
                        onEvent(TalqentSocketEvent.CallEnded(callId, chatId, kind, from))
                    }
                    "gjoin", "gleave", "gend" -> {
                        if (chatId.isNotBlank()) {
                            onEvent(TalqentSocketEvent.GroupCallEvent(chatId, kind, from))
                        }
                    }
                    "mute-request", "unmute-request", "kicked", "banned" -> {
                        if (chatId.isNotBlank()) {
                            onEvent(TalqentSocketEvent.HostControlEvent(chatId, kind, from))
                        }
                    }
                    else -> {
                        if (kind.isNotBlank()) {
                            onEvent(TalqentSocketEvent.CallSignal(callId, chatId, kind, from, data.toString()))
                        }
                    }
                }
            }
            "waitreq" -> {
                val chatId = json.optString("chatId", defaultChatId)
                val from = json.optString("from", "")
                val fromName = json.optString("fromName", from.ifBlank { "Guest" })
                if (chatId.isNotBlank()) {
                    onEvent(TalqentSocketEvent.WaitlistRequest(chatId, from, fromName))
                }
            }
            "admitted" -> {
                val chatId = json.optString("chatId", defaultChatId)
                if (chatId.isNotBlank()) {
                    onEvent(TalqentSocketEvent.WaitlistAdmitted(chatId))
                }
            }
            "joinreq" -> {
                val chatId = json.optString("chatId", defaultChatId)
                val from = json.optString("from", "")
                val fromName = json.optString("fromName", from.ifBlank { "Member" })
                if (chatId.isNotBlank()) {
                    onEvent(TalqentSocketEvent.JoinRequestEvent(chatId, from, fromName))
                }
            }
            "recording" -> {
                val chatId = json.optString("chatId", defaultChatId)
                val kind = json.optString("kind", "started").lowercase()
                val recordingId = json.optString("recordingId", "")
                if (chatId.isNotBlank()) {
                    onEvent(TalqentSocketEvent.RecordingStateChanged(chatId, kind, recordingId))
                }
            }
            "meeting", "meeting_created", "meeting_updated" -> {
                val mtg = json.optJSONObject("meeting") ?: json
                val chatId = json.optString("chatId", mtg.optString("id", ""))
                val kind = json.optString("kind", "updated").lowercase()
                val title = mtg.optString("title", "Meeting")
                val code = mtg.optString("code", "")
                onEvent(TalqentSocketEvent.MeetingUpdated(chatId, kind, title, code))
            }
        }
    }
}
