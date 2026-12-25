package com.example.data.local

import android.content.Context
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
import com.example.data.model.UserProfile
import com.example.data.sample.SeedData
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private const val PREFS_NAME = "talqent_local_hash_store"
private const val KEY_ACCOUNTS = "hash_accounts"
private const val KEY_ACTIVE_HASH = "active_hash_id"
private const val KEY_SEED_VERSION = "talqent_seed_version"
private const val CURRENT_SEED_VERSION = 4

data class AccountSnapshot(
    val profile: UserProfile,
    val preferences: AppPreferences,
    val conversations: List<Conversation>,
    val messagesByConv: Map<String, List<ChatMessage>>,
    val scheduled: List<ScheduledMessage>,
    val calls: List<CallLog>,
    val meetings: List<Meeting>,
    val statuses: List<StatusPost>,
    val broadcasts: List<BroadcastList>,
    val blocked: List<BlockedUser>,
    val devices: List<LinkedDevice>,
    val joinRequests: List<JoinRequest>,
    val adminLogs: List<AdminLogEntry>,
    val aiMessages: List<AiMessage>
)

class LocalTalqentStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun generateHashId(): String {
        val chars = "ABCDEF0123456789"
        fun seg() = (1..4).map { chars.random() }.joinToString("")
        return "TQ-${seg()}-${seg()}-${seg()}"
    }

    fun getActiveHashId(): String? = prefs.getString(KEY_ACTIVE_HASH, null)?.takeIf { it.isNotBlank() }

    fun setActiveHashId(hashId: String?) {
        prefs.edit().apply {
            if (hashId.isNullOrBlank()) remove(KEY_ACTIVE_HASH) else putString(KEY_ACTIVE_HASH, hashId.trim().uppercase(Locale.US))
        }.apply()
    }

    fun listAccounts(): List<HashAccount> {
        val raw = prefs.getString(KEY_ACCOUNTS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                HashAccount(
                    hashId = o.optString("hashId"),
                    displayName = o.optString("displayName", "Talqent User"),
                    handle = o.optString("handle", "@talqent"),
                    createdAtMs = o.optLong("createdAtMs", 0L)
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun saveAccounts(list: List<HashAccount>) {
        val arr = JSONArray()
        list.forEach { a ->
            arr.put(JSONObject().apply {
                put("hashId", a.hashId)
                put("displayName", a.displayName)
                put("handle", a.handle)
                put("createdAtMs", a.createdAtMs)
            })
        }
        prefs.edit().putString(KEY_ACCOUNTS, arr.toString()).apply()
    }

    fun createHashAccount(displayName: String, customHash: String? = null): HashAccount {
        val cleanHash = (customHash?.trim()?.uppercase(Locale.US)?.takeIf { it.length >= 6 } ?: generateHashId())
        val existing = listAccounts().firstOrNull { it.hashId.equals(cleanHash, ignoreCase = true) }
        if (existing != null) {
            setActiveHashId(existing.hashId)
            return existing
        }
        val cleanName = displayName.trim().take(60).ifBlank { "Aarav Mehta" }
        val handle = "@" + cleanName.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "").take(20).ifBlank { "talqent" }
        val account = HashAccount(cleanHash, cleanName, handle, System.currentTimeMillis())
        saveAccounts(listAccounts() + account)
        val seeded = buildSeedSnapshot(account)
        saveAccountSnapshot(cleanHash, seeded)
        setActiveHashId(cleanHash)
        return account
    }

    fun loginWithHash(hashInput: String): HashAccount? {
        val normalized = hashInput.trim().uppercase(Locale.US)
        if (normalized.length < 6) return null
        val match = listAccounts().firstOrNull { it.hashId.equals(normalized, ignoreCase = true) }
        return if (match != null) {
            setActiveHashId(match.hashId)
            match
        } else {
            null
        }
    }

    fun ensureDemoAccount(): HashAccount {
        val current = listAccounts()
        if (current.isNotEmpty()) return current.first()
        val demo = HashAccount("TQ-8F3A-91C2-E4B7", "Aarav Mehta", "@aarav", System.currentTimeMillis())
        saveAccounts(listOf(demo))
        saveAccountSnapshot(demo.hashId, buildSeedSnapshot(demo))
        return demo
    }

    fun loadAccountSnapshot(hashId: String): AccountSnapshot {
        val key = "data_${hashId.uppercase(Locale.US)}"
        val raw = prefs.getString(key, null)
        if (raw.isNullOrBlank()) {
            val acc = listAccounts().firstOrNull { it.hashId.equals(hashId, true) }
                ?: HashAccount(hashId, "Aarav Mehta", "@aarav")
            val seeded = buildSeedSnapshot(acc)
            saveAccountSnapshot(hashId, seeded)
            prefs.edit().putInt(KEY_SEED_VERSION, CURRENT_SEED_VERSION).apply()
            return seeded
        }
        val decoded = runCatching { decodeSnapshot(JSONObject(raw)) }.getOrElse {
            val acc = listAccounts().firstOrNull { it.hashId.equals(hashId, true) }
                ?: HashAccount(hashId, "Aarav Mehta", "@aarav")
            val seeded = buildSeedSnapshot(acc)
            saveAccountSnapshot(hashId, seeded)
            prefs.edit().putInt(KEY_SEED_VERSION, CURRENT_SEED_VERSION).apply()
            return seeded
        }
        // One-time refresh of untouched demo seed metadata to exact HTML layout rows
        val storedVersion = prefs.getInt(KEY_SEED_VERSION, 1)
        if (storedVersion < CURRENT_SEED_VERSION) {
            val seedById = SeedData.conversations.associateBy { it.id }
            val refreshedConvs = decoded.conversations.mapIndexed { idx, conv ->
                val s = seedById[conv.id]
                if (s != null) {
                    conv.copy(
                        title = s.title,
                        lastMessage = s.lastMessage,
                        lastTimeLabel = s.lastTimeLabel,
                        unreadCount = s.unreadCount,
                        avatarTone = s.avatarTone,
                        online = s.online,
                        pinned = s.pinned,
                        archived = s.archived,
                        hidden = s.hidden,
                        draftText = s.draftText,
                        updatedAtMs = System.currentTimeMillis() - idx * 60_000L
                    )
                } else conv
            }
            val updated = decoded.copy(conversations = refreshedConvs)
            saveAccountSnapshot(hashId, updated)
            prefs.edit().putInt(KEY_SEED_VERSION, CURRENT_SEED_VERSION).apply()
            return updated
        }
        return decoded
    }

    fun saveAccountSnapshot(hashId: String, snap: AccountSnapshot) {
        val key = "data_${hashId.uppercase(Locale.US)}"
        prefs.edit().putString(key, encodeSnapshot(snap).toString()).apply()

        // Keep account summary synced with edited displayName/handle
        val updated = listAccounts().map { acc ->
            if (acc.hashId.equals(hashId, true)) {
                acc.copy(displayName = snap.profile.displayName, handle = snap.profile.handle)
            } else acc
        }
        saveAccounts(updated)
    }

    fun rotateAccountHash(oldHashId: String, newHashId: String): Boolean {
        val cleanOld = oldHashId.trim().uppercase(Locale.US)
        val cleanNew = newHashId.trim().uppercase(Locale.US)
        if (cleanNew.length < 6 || cleanOld == cleanNew) return false
        val accounts = listAccounts()
        if (accounts.any { it.hashId.equals(cleanNew, true) }) return false
        val currentSnap = loadAccountSnapshot(cleanOld)
        val updatedSnap = currentSnap.copy(
            profile = currentSnap.profile.copy(id = cleanNew, hashCodeId = cleanNew)
        )
        saveAccountSnapshot(cleanNew, updatedSnap)
        val updatedAccounts = accounts.map { acc ->
            if (acc.hashId.equals(cleanOld, true)) acc.copy(hashId = cleanNew) else acc
        }
        saveAccounts(updatedAccounts)
        prefs.edit().remove("data_$cleanOld").apply()
        setActiveHashId(cleanNew)
        return true
    }

    private fun buildSeedSnapshot(account: HashAccount): AccountSnapshot {
        val initials = account.displayName.split(" ")
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .take(2)
            .joinToString("")
            .ifBlank { "TQ" }

        val convs = SeedData.conversations.mapIndexed { idx, c ->
            Conversation(
                id = c.id,
                title = c.title,
                subtitle = c.subtitle,
                lastMessage = c.lastMessage,
                lastTimeLabel = c.lastTimeLabel,
                unreadCount = c.unreadCount,
                avatarInitials = c.avatarInitials,
                avatarTone = c.avatarTone,
                kind = c.kind,
                online = c.online,
                pinned = c.pinned,
                archived = c.archived,
                hidden = c.hidden,
                muted = c.muted,
                memberCount = c.memberCount,
                draftText = c.draftText,
                updatedAtMs = System.currentTimeMillis() - idx * 60_000L
            )
        }
        val msgMap = SeedData.conversations.associate { c ->
            c.id to c.messages.mapIndexed { idx, m ->
                ChatMessage(
                    id = m.id,
                    conversationId = c.id,
                    senderName = m.senderName,
                    text = m.text,
                    timeLabel = m.timeLabel,
                    outgoing = m.outgoing,
                    status = m.status,
                    kind = m.kind,
                    durationLabel = m.durationLabel,
                    starred = m.starred,
                    reaction = m.reaction,
                    replyToText = m.replyToText,
                    createdAtMs = System.currentTimeMillis() - (20 - idx) * 60_000L
                )
            }
        }
        return AccountSnapshot(
            profile = UserProfile(
                id = account.hashId,
                displayName = account.displayName,
                handle = account.handle,
                bio = "Calm native messaging secured by your private Talqent hash.",
                statusText = "Available · Quiet hours active",
                avatarInitials = initials,
                frameStyle = "obsidian_ring",
                phone = "+91 98204 11209",
                recoveryEmail = "",
                email = "",
                hashCodeId = account.hashId,
                seeded = true
            ),
            preferences = AppPreferences(themeMode = "light", accentId = "obsidian", fontScale = "normal", wallpaperId = "white"),
            conversations = convs,
            messagesByConv = msgMap,
            scheduled = SeedData.scheduledSeed.map { ScheduledMessage(it[0], it[1], it[2], it[3], it[4], it[5]) },
            calls = SeedData.callLogs.map { (id, peer, info) ->
                CallLog(
                    id = id,
                    peerName = peer,
                    avatarInitials = peer.take(2).uppercase(Locale.US),
                    avatarTone = if (info.first == "missed") "terracotta" else "teal",
                    direction = info.first,
                    mediaType = info.second,
                    timeLabel = info.third.substringBefore(" · "),
                    durationLabel = info.third.substringAfter(" · ", "")
                )
            },
            meetings = SeedData.meetings.map { Meeting(it[0], it[1], it[2], it[3], it[4], it[6].toLongOrNull() ?: 4L, it[5], "Native Talqent room ready.") },
            statuses = SeedData.statuses.map { StatusPost(it[0], it[1], it[2], it[3], it[4], it[5], it[6], it[7] == "true", it[8] == "true") },
            broadcasts = SeedData.broadcasts.map { (id, name, pair) -> BroadcastList(id, name, pair.first, pair.second, "Today") },
            blocked = SeedData.blockedUsers.map { BlockedUser(it[0], it[1], it[2], it[3], it[4]) },
            devices = SeedData.devices.map { LinkedDevice(it[0], it[1], it[2], it[3], it[4], it[5] == "true") },
            joinRequests = SeedData.joinRequests.map { JoinRequest(it[0], it[1], it[2], it[3], it[4], it[5]) },
            adminLogs = SeedData.adminLogs.map { AdminLogEntry(it[0], it[1], it[2], it[3], it[4], it[5]) },
            aiMessages = listOf(
                AiMessage(
                    id = "ai_welcome",
                    role = "model",
                    text = "Hello! I'm Talqent AI. Ask me to summarize your unread chats, draft a calm reply, or plan a scheduled message.",
                    timeLabel = "Now"
                )
            )
        )
    }

    private fun encodeSnapshot(s: AccountSnapshot): JSONObject = JSONObject().apply {
        put("profile", JSONObject().apply {
            put("id", s.profile.id); put("displayName", s.profile.displayName); put("handle", s.profile.handle)
            put("bio", s.profile.bio); put("statusText", s.profile.statusText); put("avatarInitials", s.profile.avatarInitials)
            put("frameStyle", s.profile.frameStyle); put("phone", s.profile.phone); put("recoveryEmail", s.profile.recoveryEmail)
            put("hashCodeId", s.profile.hashCodeId)
        })
        put("preferences", JSONObject().apply {
            put("themeMode", s.preferences.themeMode); put("accentId", s.preferences.accentId)
            put("fontScale", s.preferences.fontScale); put("wallpaperId", s.preferences.wallpaperId)
            put("appLockEnabled", s.preferences.appLockEnabled); put("appLockPinHash", s.preferences.appLockPinHash)
            put("biometricEnabled", s.preferences.biometricEnabled); put("readReceipts", s.preferences.readReceipts)
            put("typingIndicators", s.preferences.typingIndicators); put("lastSeenVisibility", s.preferences.lastSeenVisibility)
            put("disappearingTimer", s.preferences.disappearingTimer); put("mediaAutoDownload", s.preferences.mediaAutoDownload)
            put("notificationsEnabled", s.preferences.notificationsEnabled); put("reduceMotion", s.preferences.reduceMotion)
        })
        put("conversations", JSONArray().apply {
            s.conversations.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id); put("title", c.title); put("subtitle", c.subtitle)
                    put("lastMessage", c.lastMessage); put("lastTimeLabel", c.lastTimeLabel); put("unreadCount", c.unreadCount)
                    put("avatarInitials", c.avatarInitials); put("avatarTone", c.avatarTone); put("kind", c.kind)
                    put("online", c.online); put("pinned", c.pinned); put("archived", c.archived); put("hidden", c.hidden)
                    put("muted", c.muted); put("memberCount", c.memberCount); put("draftText", c.draftText)
                    put("disappearingTimer", c.disappearingTimer); put("updatedAtMs", c.updatedAtMs)
                })
            }
        })
        put("messages", JSONObject().apply {
            s.messagesByConv.forEach { (convId, list) ->
                put(convId, JSONArray().apply {
                    list.forEach { m ->
                        put(JSONObject().apply {
                            put("id", m.id); put("conversationId", m.conversationId); put("senderName", m.senderName)
                            put("text", m.text); put("timeLabel", m.timeLabel); put("outgoing", m.outgoing)
                            put("status", m.status); put("kind", m.kind); put("durationLabel", m.durationLabel)
                            put("starred", m.starred); put("reaction", m.reaction); put("replyToText", m.replyToText)
                            put("pinned", m.pinned); put("edited", m.edited); put("expiresAtMs", m.expiresAtMs)
                            put("createdAtMs", m.createdAtMs)
                        })
                    }
                })
            }
        })
        put("scheduled", JSONArray().apply { s.scheduled.forEach { x -> put(JSONObject().apply { put("id", x.id); put("conversationId", x.conversationId); put("recipientName", x.recipientName); put("text", x.text); put("scheduledLabel", x.scheduledLabel); put("status", x.status) }) } })
        put("calls", JSONArray().apply { s.calls.forEach { x -> put(JSONObject().apply { put("id", x.id); put("peerName", x.peerName); put("avatarInitials", x.avatarInitials); put("avatarTone", x.avatarTone); put("direction", x.direction); put("mediaType", x.mediaType); put("timeLabel", x.timeLabel); put("durationLabel", x.durationLabel) }) } })
        put("meetings", JSONArray().apply { s.meetings.forEach { x -> put(JSONObject().apply { put("id", x.id); put("title", x.title); put("hostName", x.hostName); put("scheduleLabel", x.scheduleLabel); put("code", x.code); put("participantsCount", x.participantsCount); put("status", x.status); put("notes", x.notes) }) } })
        put("statuses", JSONArray().apply { s.statuses.forEach { x -> put(JSONObject().apply { put("id", x.id); put("authorName", x.authorName); put("avatarInitials", x.avatarInitials); put("avatarTone", x.avatarTone); put("caption", x.caption); put("accentTone", x.accentTone); put("timeLabel", x.timeLabel); put("viewed", x.viewed); put("ownPost", x.ownPost) }) } })
        put("broadcasts", JSONArray().apply { s.broadcasts.forEach { x -> put(JSONObject().apply { put("id", x.id); put("name", x.name); put("recipientCount", x.recipientCount); put("lastMessage", x.lastMessage); put("timeLabel", x.timeLabel) }) } })
        put("blocked", JSONArray().apply { s.blocked.forEach { x -> put(JSONObject().apply { put("id", x.id); put("displayName", x.displayName); put("handle", x.handle); put("reason", x.reason); put("blockedAtLabel", x.blockedAtLabel) }) } })
        put("devices", JSONArray().apply { s.devices.forEach { x -> put(JSONObject().apply { put("id", x.id); put("name", x.name); put("platform", x.platform); put("location", x.location); put("lastActiveLabel", x.lastActiveLabel); put("currentDevice", x.currentDevice) }) } })
        put("joinRequests", JSONArray().apply { s.joinRequests.forEach { x -> put(JSONObject().apply { put("id", x.id); put("channelName", x.channelName); put("applicantName", x.applicantName); put("handle", x.handle); put("note", x.note); put("status", x.status) }) } })
        put("adminLogs", JSONArray().apply { s.adminLogs.forEach { x -> put(JSONObject().apply { put("id", x.id); put("actor", x.actor); put("action", x.action); put("target", x.target); put("timeLabel", x.timeLabel); put("severity", x.severity) }) } })
        put("aiMessages", JSONArray().apply { s.aiMessages.forEach { x -> put(JSONObject().apply { put("id", x.id); put("role", x.role); put("text", x.text); put("timeLabel", x.timeLabel) }) } })
    }

    private fun decodeSnapshot(o: JSONObject): AccountSnapshot {
        val p = o.optJSONObject("profile") ?: JSONObject()
        val pr = o.optJSONObject("preferences") ?: JSONObject()
        val convArr = o.optJSONArray("conversations") ?: JSONArray()
        val msgObj = o.optJSONObject("messages") ?: JSONObject()

        val msgMap = mutableMapOf<String, List<ChatMessage>>()
        msgObj.keys().forEach { k ->
            val a = msgObj.optJSONArray(k) ?: JSONArray()
            msgMap[k] = List(a.length()) { i ->
                val m = a.getJSONObject(i)
                ChatMessage(
                    m.optString("id"), m.optString("conversationId"), m.optString("senderName"),
                    m.optString("text"), m.optString("timeLabel"), m.optBoolean("outgoing", true),
                    m.optString("status", "read"), m.optString("kind", "text"), m.optString("durationLabel"),
                    m.optBoolean("starred"), m.optString("reaction"), m.optString("replyToText"),
                    m.optBoolean("pinned", false), m.optBoolean("edited", false), m.optLong("expiresAtMs", 0L),
                    m.optLong("createdAtMs", 0L)
                )
            }
        }

        fun <T> decodeList(key: String, fn: (JSONObject) -> T): List<T> {
            val a = o.optJSONArray(key) ?: return emptyList()
            return List(a.length()) { i -> fn(a.getJSONObject(i)) }
        }

        return AccountSnapshot(
            profile = UserProfile(
                id = p.optString("id"), displayName = p.optString("displayName", "Aarav Mehta"),
                handle = p.optString("handle", "@aarav"), bio = p.optString("bio"),
                statusText = p.optString("statusText"), avatarInitials = p.optString("avatarInitials", "AM"),
                frameStyle = p.optString("frameStyle", "teal_ring"), phone = p.optString("phone"),
                recoveryEmail = p.optString("recoveryEmail"), hashCodeId = p.optString("hashCodeId"), seeded = true
            ),
            preferences = AppPreferences(
                themeMode = pr.optString("themeMode", "light"), accentId = pr.optString("accentId", "teal"),
                fontScale = pr.optString("fontScale", "normal"), wallpaperId = pr.optString("wallpaperId", "white"),
                appLockEnabled = pr.optBoolean("appLockEnabled"), appLockPinHash = pr.optString("appLockPinHash"),
                biometricEnabled = pr.optBoolean("biometricEnabled"), readReceipts = pr.optBoolean("readReceipts", true),
                typingIndicators = pr.optBoolean("typingIndicators", true), lastSeenVisibility = pr.optString("lastSeenVisibility", "contacts"),
                disappearingTimer = pr.optString("disappearingTimer", "Off"), mediaAutoDownload = pr.optBoolean("mediaAutoDownload", true),
                notificationsEnabled = pr.optBoolean("notificationsEnabled", true), reduceMotion = pr.optBoolean("reduceMotion", false)
            ),
            conversations = List(convArr.length()) { i ->
                val c = convArr.getJSONObject(i)
                Conversation(
                    c.optString("id"), c.optString("title"), c.optString("subtitle"), c.optString("lastMessage"),
                    c.optString("lastTimeLabel"), c.optLong("unreadCount"), c.optString("avatarInitials"), c.optString("avatarTone", "teal"),
                    c.optString("kind", "direct"), c.optBoolean("online"), c.optBoolean("pinned"), c.optBoolean("archived"),
                    c.optBoolean("hidden"), c.optBoolean("muted"), c.optLong("memberCount", 2L), c.optString("draftText"),
                    c.optString("disappearingTimer", "Off"), c.optLong("updatedAtMs")
                )
            },
            messagesByConv = msgMap,
            scheduled = decodeList("scheduled") { ScheduledMessage(it.optString("id"), it.optString("conversationId"), it.optString("recipientName"), it.optString("text"), it.optString("scheduledLabel"), it.optString("status", "pending")) },
            calls = decodeList("calls") { CallLog(it.optString("id"), it.optString("peerName"), it.optString("avatarInitials"), it.optString("avatarTone", "teal"), it.optString("direction", "outgoing"), it.optString("mediaType", "voice"), it.optString("timeLabel"), it.optString("durationLabel")) },
            meetings = decodeList("meetings") { Meeting(it.optString("id"), it.optString("title"), it.optString("hostName"), it.optString("scheduleLabel"), it.optString("code"), it.optLong("participantsCount"), it.optString("status", "upcoming"), it.optString("notes")) },
            statuses = decodeList("statuses") { StatusPost(it.optString("id"), it.optString("authorName"), it.optString("avatarInitials"), it.optString("avatarTone", "teal"), it.optString("caption"), it.optString("accentTone", "teal"), it.optString("timeLabel"), it.optBoolean("viewed"), it.optBoolean("ownPost")) },
            broadcasts = decodeList("broadcasts") { BroadcastList(it.optString("id"), it.optString("name"), it.optLong("recipientCount"), it.optString("lastMessage"), it.optString("timeLabel")) },
            blocked = decodeList("blocked") { BlockedUser(it.optString("id"), it.optString("displayName"), it.optString("handle"), it.optString("reason"), it.optString("blockedAtLabel")) },
            devices = decodeList("devices") { LinkedDevice(it.optString("id"), it.optString("name"), it.optString("platform"), it.optString("location"), it.optString("lastActiveLabel"), it.optBoolean("currentDevice")) },
            joinRequests = decodeList("joinRequests") { JoinRequest(it.optString("id"), it.optString("channelName"), it.optString("applicantName"), it.optString("handle"), it.optString("note"), it.optString("status", "pending")) },
            adminLogs = decodeList("adminLogs") { AdminLogEntry(it.optString("id"), it.optString("actor"), it.optString("action"), it.optString("target"), it.optString("timeLabel"), it.optString("severity", "info")) },
            aiMessages = decodeList("aiMessages") { AiMessage(it.optString("id"), it.optString("role", "model"), it.optString("text"), it.optString("timeLabel")) }
        )
    }

    fun exportSnapshotJson(snap: AccountSnapshot): String = encodeSnapshot(snap).toString()

    fun parseSnapshotJson(rawJson: String): AccountSnapshot? =
        runCatching { decodeSnapshot(JSONObject(rawJson)) }.getOrNull()

    companion object {
        fun nowLabel(): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        fun newId(prefix: String): String = "${prefix}_${UUID.randomUUID().toString().take(8)}"
    }
}
