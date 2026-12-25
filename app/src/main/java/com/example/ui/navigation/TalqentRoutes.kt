package com.example.ui.navigation

object TalqentRoutes {
    // Primary 4 Tabs (Floating Bottom Dock)
    const val CHATS = "chats"
    const val CALLS = "calls"
    const val VIDEO = "video"
    const val PROFILE = "profile"

    // Auth / Security / Account (1-7)
    const val INTRO = "intro"
    const val HASH_LOGIN = "hash_login"
    const val HASH_SIGNUP = "hash_signup"
    const val APP_LOCK = "app_lock"
    const val LOCK_SETUP = "lock_setup"
    const val ACCOUNTS = "accounts"
    const val SWITCH_ACCOUNT = "switch_account"

    // Messaging & Social (8-23)
    const val SEARCH = "search"
    const val CHAT = "chat/{conversationId}"
    const val CONTACT_INFO = "contact_info/{conversationId}"
    const val ATTACH_SHEET = "attach_sheet/{conversationId}"
    const val ARCHIVED_CHATS = "archived_chats"
    const val HIDDEN_CHATS = "hidden_chats"
    const val DRAFTS = "drafts"
    const val SCHEDULED_MESSAGES = "scheduled_messages"
    const val STARRED_MESSAGES = "starred_messages"
    const val NEW_GROUP = "new_group"
    const val BROADCAST_LISTS = "broadcast_lists"
    const val DISCOVER_CHANNELS = "discover_channels"
    const val CHANNEL_STATS = "channel_stats/{conversationId}"
    const val JOIN_REQUESTS = "join_requests"
    const val ADMIN_LOG = "admin_log"
    const val CONNECT_NEARBY = "connect_nearby"
    const val STATUS = "status"

    // Calls & Video Rooms (24-28)
    const val ACTIVE_CALL = "active_call/{peerName}/{mediaType}"
    const val DIALPAD = "dialpad"
    const val GROUP_CALL = "group_call/{roomTitle}"
    const val MEETINGS = "meetings"
    const val SCHEDULE_MEETING = "schedule_meeting"

    // Media & Memories (29-34)
    const val CAMERA = "camera/{conversationId}"
    const val PHOTO_EDITOR = "photo_editor/{conversationId}"
    const val CROP_ROTATE = "crop_rotate/{conversationId}"
    const val VIDEO_NOTE = "video_note/{conversationId}"
    const val MEDIA_GALLERY = "media_gallery/{conversationId}"
    const val MEMORIES = "memories"

    // AI & Tools (35-36)
    const val AI_ASSISTANT = "ai_assistant"
    const val TOOLS = "tools"

    // Profile & Social Utilities (37-42)
    const val EDIT_PROFILE = "edit_profile"
    const val PROFILE_FRAME = "profile_frame"
    const val QR_CODE = "qr_code"
    const val INVITE_FRIENDS = "invite_friends"
    const val LINKED_DEVICES = "linked_devices"
    const val WRAPPED_STATS = "wrapped_stats"

    // Settings, Privacy & System (43-54)
    const val SETTINGS = "settings"
    const val PRIVACY = "privacy"
    const val PRIVACY_SETTINGS = "privacy_settings"
    const val PRIVACY_POLICY = "privacy_policy"
    const val BLOCKED_USERS = "blocked_users"
    const val THEME_COLOURS = "theme_colours"
    const val FONT_SIZE = "font_size"
    const val WALLPAPER = "wallpaper"
    const val BACKUP_RESTORE = "backup_restore"
    const val STORAGE_USAGE = "storage_usage"
    const val EMAIL_RECOVERY = "email_recovery"
    const val BATTERY_HELP = "battery_help"

    fun chat(conversationId: String) = "chat/$conversationId"
    fun contactInfo(conversationId: String) = "contact_info/$conversationId"
    fun attachSheet(conversationId: String) = "attach_sheet/$conversationId"
    fun channelStats(conversationId: String) = "channel_stats/$conversationId"
    fun activeCall(peerName: String, mediaType: String = "voice") = "active_call/${android.net.Uri.encode(peerName)}/$mediaType"
    fun groupCall(roomTitle: String) = "group_call/${android.net.Uri.encode(roomTitle)}"
    fun camera(conversationId: String = "") = "camera/${android.net.Uri.encode(conversationId)}"
    fun photoEditor(conversationId: String = "") = "photo_editor/${android.net.Uri.encode(conversationId)}"
    fun cropRotate(conversationId: String = "") = "crop_rotate/${android.net.Uri.encode(conversationId)}"
    fun videoNote(conversationId: String = "") = "video_note/${android.net.Uri.encode(conversationId)}"
    fun mediaGallery(conversationId: String = "") = "media_gallery/${android.net.Uri.encode(conversationId)}"
}
