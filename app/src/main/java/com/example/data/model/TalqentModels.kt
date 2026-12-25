package com.example.data.model

data class HashAccount(
    val hashId: String,
    val displayName: String,
    val handle: String,
    val createdAtMs: Long = System.currentTimeMillis()
)

data class UserProfile(
    val id: String = "",
    val displayName: String = "Aarav Mehta",
    val handle: String = "@aarav",
    val bio: String = "Calm conversations powered by Talqent.",
    val statusText: String = "Available · Quiet hours 11 PM",
    val avatarInitials: String = "AM",
    val frameStyle: String = "obsidian_ring",
    val phone: String = "+91 98204 11209",
    val recoveryEmail: String = "",
    val email: String = "",
    val hashCodeId: String = "TQ-8F3A-91C2-E4B7",
    val seeded: Boolean = false
)

data class AppPreferences(
    val id: String = "app",
    val themeMode: String = "light",
    val accentId: String = "obsidian",
    val fontScale: String = "normal",
    val wallpaperId: String = "white",
    val appLockEnabled: Boolean = false,
    val appLockPinHash: String = "",
    val biometricEnabled: Boolean = false,
    val readReceipts: Boolean = true,
    val typingIndicators: Boolean = true,
    val lastSeenVisibility: String = "contacts",
    val disappearingTimer: String = "Off",
    val mediaAutoDownload: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val reduceMotion: Boolean = false
)

data class Conversation(
    val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val lastMessage: String = "",
    val lastTimeLabel: String = "",
    val unreadCount: Long = 0L,
    val avatarInitials: String = "T",
    val avatarTone: String = "teal",
    val kind: String = "direct",
    val online: Boolean = false,
    val pinned: Boolean = false,
    val archived: Boolean = false,
    val hidden: Boolean = false,
    val muted: Boolean = false,
    val memberCount: Long = 2L,
    val draftText: String = "",
    val disappearingTimer: String = "Off",
    val updatedAtMs: Long = System.currentTimeMillis()
)

data class ChatMessage(
    val id: String = "",
    val conversationId: String = "",
    val senderName: String = "",
    val text: String = "",
    val timeLabel: String = "",
    val outgoing: Boolean = true,
    val status: String = "sent",
    val kind: String = "text",
    val durationLabel: String = "",
    val starred: Boolean = false,
    val reaction: String = "",
    val replyToText: String = "",
    val pinned: Boolean = false,
    val edited: Boolean = false,
    val expiresAtMs: Long = 0L,
    val createdAtMs: Long = System.currentTimeMillis()
)

data class ScheduledMessage(
    val id: String = "",
    val conversationId: String = "",
    val recipientName: String = "",
    val text: String = "",
    val scheduledLabel: String = "",
    val status: String = "pending"
)

data class CallLog(
    val id: String = "",
    val peerName: String = "",
    val avatarInitials: String = "T",
    val avatarTone: String = "teal",
    val direction: String = "outgoing",
    val mediaType: String = "voice",
    val timeLabel: String = "",
    val durationLabel: String = ""
)

data class Meeting(
    val id: String = "",
    val title: String = "",
    val hostName: String = "",
    val scheduleLabel: String = "",
    val code: String = "",
    val participantsCount: Long = 0L,
    val status: String = "upcoming",
    val notes: String = ""
)

data class StatusPost(
    val id: String = "",
    val authorName: String = "",
    val avatarInitials: String = "T",
    val avatarTone: String = "teal",
    val caption: String = "",
    val accentTone: String = "teal",
    val timeLabel: String = "",
    val viewed: Boolean = false,
    val ownPost: Boolean = false
)

data class BroadcastList(
    val id: String = "",
    val name: String = "",
    val recipientCount: Long = 0L,
    val lastMessage: String = "",
    val timeLabel: String = ""
)

data class BlockedUser(
    val id: String = "",
    val displayName: String = "",
    val handle: String = "",
    val reason: String = "",
    val blockedAtLabel: String = ""
)

data class LinkedDevice(
    val id: String = "",
    val name: String = "",
    val platform: String = "",
    val location: String = "",
    val lastActiveLabel: String = "",
    val currentDevice: Boolean = false
)

data class JoinRequest(
    val id: String = "",
    val channelName: String = "",
    val applicantName: String = "",
    val handle: String = "",
    val note: String = "",
    val status: String = "pending"
)

data class AdminLogEntry(
    val id: String = "",
    val actor: String = "",
    val action: String = "",
    val target: String = "",
    val timeLabel: String = "",
    val severity: String = "info"
)

data class AiMessage(
    val id: String = "",
    val role: String = "user",
    val text: String = "",
    val timeLabel: String = ""
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
