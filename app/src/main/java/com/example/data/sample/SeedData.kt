package com.example.data.sample

data class SeedConversation(
    val id: String,
    val title: String,
    val subtitle: String,
    val lastMessage: String,
    val lastTimeLabel: String,
    val unreadCount: Long,
    val avatarInitials: String,
    val avatarTone: String,
    val kind: String,
    val online: Boolean = false,
    val pinned: Boolean = false,
    val archived: Boolean = false,
    val hidden: Boolean = false,
    val muted: Boolean = false,
    val memberCount: Long = 2L,
    val draftText: String = "",
    val messages: List<SeedMessage> = emptyList()
)

data class SeedMessage(
    val id: String,
    val senderName: String,
    val text: String,
    val timeLabel: String,
    val outgoing: Boolean,
    val status: String = "read",
    val kind: String = "text",
    val durationLabel: String = "",
    val starred: Boolean = false,
    val reaction: String = "",
    val replyToText: String = ""
)

object SeedData {
    val conversations: List<SeedConversation> = listOf(
        SeedConversation(
            id = "conv_mujhe",
            title = "mujhe",
            subtitle = "Online · End-to-end sealed",
            lastMessage = "Hi there! How can I help you today?",
            lastTimeLabel = "11:05",
            unreadCount = 0L,
            avatarInitials = "M",
            avatarTone = "teal",
            kind = "direct",
            online = true,
            pinned = false,
            messages = listOf(
                SeedMessage("m1", "mujhe", "Hey! Welcome to the calm new Talqent glass workspace.", "10:58", false, "read"),
                SeedMessage("m2", "You", "Looks super crisp — love the clean monochrome glass UI.", "11:00", true, "read", reaction = "✨"),
                SeedMessage("m3", "mujhe", "Audio note attached with the sprint check-in.", "11:02", false, "read", kind = "voice", durationLabel = "0:42", starred = true),
                SeedMessage("m4", "mujhe", "Hi there! How can I help you today?", "11:05", false, "read")
            )
        ),
        SeedConversation(
            id = "conv_saved",
            title = "Saved Messages",
            subtitle = "Private cloud notes",
            lastMessage = "No messages yet",
            lastTimeLabel = "",
            unreadCount = 0L,
            avatarInitials = "S",
            avatarTone = "sage",
            kind = "saved",
            pinned = false,
            messages = emptyList()
        ),
        SeedConversation(
            id = "conv_muse",
            title = "muse",
            subtitle = "Last seen recently",
            lastMessage = "hi",
            lastTimeLabel = "10:42",
            unreadCount = 0L,
            avatarInitials = "M",
            avatarTone = "terracotta",
            kind = "direct",
            online = false,
            draftText = "",
            messages = listOf(
                SeedMessage("mu1", "muse", "Sent over the calm photography selects.", "10:40", false, "read"),
                SeedMessage("mu2", "You", "hi", "10:42", true, "delivered")
            )
        ),
        SeedConversation(
            id = "conv_gdg",
            title = "Gdg",
            subtitle = "42 members · 6 online",
            lastMessage = "hi",
            lastTimeLabel = "9:54",
            unreadCount = 0L,
            avatarInitials = "G",
            avatarTone = "teal",
            kind = "group",
            online = false,
            memberCount = 42L,
            messages = listOf(
                SeedMessage("g1", "Aarav Mehta", "Shared the updated tokens and asked to review Contact Info.", "9:48", false, "read", starred = true),
                SeedMessage("g2", "You", "hi", "9:54", true, "delivered")
            )
        ),
        SeedConversation(
            id = "conv_babu",
            title = "babu",
            subtitle = "Last seen yesterday",
            lastMessage = "hi",
            lastTimeLabel = "Yesterday",
            unreadCount = 0L,
            avatarInitials = "B",
            avatarTone = "error",
            kind = "direct",
            online = false,
            messages = listOf(
                SeedMessage("b1", "You", "hi", "Yesterday", true, "delivered")
            )
        ),
        SeedConversation(
            id = "conv_free",
            title = "free",
            subtitle = "Channel · 1.2K subscribers",
            lastMessage = "hi",
            lastTimeLabel = "Yesterday",
            unreadCount = 0L,
            avatarInitials = "F",
            avatarTone = "sage",
            kind = "channel",
            online = false,
            memberCount = 1248L,
            messages = listOf(
                SeedMessage("f1", "You", "hi", "Yesterday", true, "delivered", starred = true)
            )
        ),
        SeedConversation(
            id = "conv_aarav",
            title = "Aarav Mehta",
            subtitle = "Product Designer",
            lastMessage = "Sent a photo",
            lastTimeLabel = "9:41",
            unreadCount = 2L,
            avatarInitials = "AM",
            avatarTone = "teal",
            kind = "direct",
            online = false,
            draftText = "",
            messages = listOf(
                SeedMessage("a1", "Aarav Mehta", "Reviewing the liquid-glass dock spacing now.", "9:38", false, "read"),
                SeedMessage("a2", "Aarav Mehta", "Sent a photo", "9:41", false, "read", kind = "image")
            )
        ),
        SeedConversation(
            id = "conv_archived_design",
            title = "Design Archive 2025",
            subtitle = "Archived group · 18 members",
            lastMessage = "Wrapped final v1 release checklist.",
            lastTimeLabel = "Mar 12",
            unreadCount = 0L,
            avatarInitials = "DA",
            avatarTone = "slate",
            kind = "group",
            archived = true,
            memberCount = 18L,
            messages = listOf(
                SeedMessage("da1", "Priya Sen", "Wrapped final v1 release checklist.", "Mar 12", false, "read")
            )
        ),
        SeedConversation(
            id = "conv_hidden_vault",
            title = "Private Vault",
            subtitle = "Protected thread",
            lastMessage = "Recovery hash rotated safely.",
            lastTimeLabel = "Mar 08",
            unreadCount = 0L,
            avatarInitials = "PV",
            avatarTone = "terracotta",
            kind = "direct",
            hidden = true,
            messages = listOf(
                SeedMessage("hv1", "You", "Recovery hash rotated safely.", "Mar 08", true, "read")
            )
        ),
        SeedConversation(
            id = "conv_ch_calm",
            title = "Calm UI Notes",
            subtitle = "Channel · 840 subscribers",
            lastMessage = "Weekly study on generous touch targets and warm neutrals.",
            lastTimeLabel = "Tue",
            unreadCount = 0L,
            avatarInitials = "CU",
            avatarTone = "terracotta",
            kind = "channel",
            archived = true,
            memberCount = 840L,
            messages = listOf(
                SeedMessage("cu1", "Calm UI Notes", "Weekly study on generous touch targets and warm neutrals.", "Tue", false, "read")
            )
        )
    )

    val callLogs = listOf(
        Triple("call_1", "mujhe", Triple("incoming", "voice", "Today, 10:12 · 4m 18s")),
        Triple("call_2", "Gdg", Triple("outgoing", "video", "Today, 09:05 · 22m 40s")),
        Triple("call_3", "babu", Triple("missed", "voice", "Yesterday, 21:30 · Missed")),
        Triple("call_4", "Aarav Mehta", Triple("outgoing", "voice", "Yesterday, 16:45 · 8m 12s")),
        Triple("call_5", "muse", Triple("incoming", "video", "Tue, 18:10 · 14m 03s"))
    )

    val meetings = listOf(
        listOf("meet_1", "Gdg Evening Sync", "Priya Sen", "Today · 5:30 PM", "tq-gdg-530", "upcoming", "12"),
        listOf("meet_2", "Liquid-Glass Critique", "Aarav Mehta", "Live now", "tq-ux-live", "live", "6"),
        listOf("meet_3", "Release Readiness", "You", "Tomorrow · 10:00 AM", "tq-rel-100", "upcoming", "8")
    )

    val statuses = listOf(
        listOf("st_1", "mujhe", "M", "teal", "Sketching serene chat bubbles over morning chai.", "teal", "18m ago", "false", "false"),
        listOf("st_2", "Priya Sen", "PS", "terracotta", "5:30 PM sync link is ready inside Gdg.", "terracotta", "1h ago", "false", "false"),
        listOf("st_3", "Aarav Mehta", "AM", "sage", "Testing Inter tabular numerals on timestamps.", "sage", "3h ago", "true", "false"),
        listOf("st_4", "babu", "B", "slate", "Quiet weekend walk by the lake.", "slate", "6h ago", "true", "false")
    )

    val broadcasts = listOf(
        Triple("bc_1", "Close Friends", 14L to "Dinner plan confirmed for Saturday 8 PM"),
        Triple("bc_2", "Design Reviewers", 28L to "New token preview link posted")
    )

    val blockedUsers = listOf(
        listOf("blk_1", "Unknown Promo", "@promo_bot_88", "Unsolicited links", "Mar 02"),
        listOf("blk_2", "Spam Relay", "@relay_912", "Repeated invites", "Feb 19")
    )

    val devices = listOf(
        listOf("dev_1", "Pixel 9 Pro", "Android 16 · Talqent 2.4", "Bengaluru, IN", "Active now", "true"),
        listOf("dev_2", "MacBook Air M3", "Talqent Desktop", "Bengaluru, IN", "2h ago", "false"),
        listOf("dev_3", "iPad Mini", "Talqent Web Glass", "Mumbai, IN", "Yesterday", "false")
    )

    val joinRequests = listOf(
        listOf("jr_1", "Gdg", "Rohan Kulkarni", "@rohan_k", "Android dev working on Compose animations", "pending"),
        listOf("jr_2", "Calm UI Notes", "Meera Nair", "@meera_n", "Researching accessible color contrast", "pending"),
        listOf("jr_3", "Gdg", "Kabir Das", "@kabir_d", "Speaker from last month's meetup", "approved")
    )

    val adminLogs = listOf(
        listOf("log_1", "Priya Sen", "Updated slow-mode timer to 15s", "Gdg", "10m ago", "info"),
        listOf("log_2", "You", "Rotated recovery hash signature", "Account", "2h ago", "security"),
        listOf("log_3", "Auto-Guard", "Filtered suspicious invite link", "free", "Yesterday", "warning"),
        listOf("log_4", "Aarav Mehta", "Pinned Figma token spec message", "Gdg", "Tue", "info")
    )

    val scheduledSeed = listOf(
        listOf("sch_1", "conv_aarav", "Aarav Mehta", "Good morning! Sharing the updated screen checklist.", "Tomorrow · 9:00 AM", "pending"),
        listOf("sch_2", "conv_gdg", "Gdg", "Reminder: Video room opens in 15 minutes.", "Today · 5:15 PM", "pending")
    )
}
