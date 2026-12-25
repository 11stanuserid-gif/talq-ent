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
        }
    }
}
