package com.example.ui.screens.chats

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.remote.RemoteSearchAgent
import com.example.data.remote.RemoteSearchChat
import com.example.data.remote.RemoteSearchMessage
import com.example.ui.components.GlassCanvas
import com.example.ui.components.GlassDivider
import com.example.ui.components.GlassPanel
import com.example.ui.components.GlassPill
import com.example.ui.components.MascotMood
import com.example.ui.components.ResponsiveGlassContainer
import com.example.ui.components.SeamlessGlassSheet
import com.example.ui.components.TalqentAvatar
import com.example.ui.components.TalqentEmptyState
import com.example.ui.components.TalqentMascotState
import com.example.ui.components.highlightSearchMatch
import com.example.ui.components.liquidTouch
import com.example.ui.theme.LocalTalqentGlass
import com.example.ui.theme.PillShape
import com.example.ui.viewmodel.LiveSearchUiState
import com.example.ui.viewmodel.TalqentValidation
import kotlinx.coroutines.delay

/**
 * Dedicated full-screen Real-Time Search screen opened smoothly from Chats.
 * Filters local chats and local messages immediately (0ms) while streaming
 * live backend `@username`, group, and message matches (`GET /api/search?q=`).
 */
@Composable
fun ChatsSearchScreen(
    conversations: List<Conversation>,
    allMessages: List<ChatMessage> = emptyList(),
    liveSearchState: LiveSearchUiState = LiveSearchUiState(),
    onSearchQueryChanged: (String) -> Unit = {},
    onConnectAgent: (String, (Boolean, String?, String?) -> Unit) -> Unit = { _, cb -> cb(false, null, null) },
    onJoinChat: (String, (Boolean, String?, String?) -> Unit) -> Unit = { _, cb -> cb(false, null, null) },
    onBack: () -> Unit,
    onOpenChat: (String) -> Unit,
    onNavigate: (String) -> Unit = {}
) {
    val g = LocalTalqentGlass.current
    var query by remember { mutableStateOf("") }
    val recentSearches = remember { mutableStateListOf<String>() }
    val focusRequester = remember { FocusRequester() }
    var connectingTarget by remember { mutableStateOf<String?>(null) }
    var actionError by remember { mutableStateOf<String?>(null) }
    var headerRevealed by remember { mutableStateOf(false) }

    val pillReveal by animateFloatAsState(
        targetValue = if (headerRevealed) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (g.reduceMotion) 140 else 260,
            easing = FastOutSlowInEasing
        ),
        label = "search_bar_reveal"
    )

    LaunchedEffect(Unit) {
        headerRevealed = true
        // Let the screen and pill transition finish smoothly before opening the IME
        delay(if (g.reduceMotion) 110L else 280L)
        runCatching { focusRequester.requestFocus() }
    }

    LaunchedEffect(query) {
        actionError = null
        onSearchQueryChanged(query)
    }

    val searchable = remember(conversations) {
        conversations.filter { c ->
            !c.hidden &&
                !c.archived &&
                c.kind != "saved" &&
                !c.title.equals("Saved Messages", ignoreCase = true)
        }
    }
    val conversationMap = remember(searchable) { searchable.associateBy { it.id } }

    // 0ms instant local filtering across conversations and cached messages
    val trimmedQuery = query.trim()
    val filtered = remember(searchable, trimmedQuery) {
        if (trimmedQuery.isBlank()) searchable
        else {
            val bare = trimmedQuery.removePrefix("@")
            searchable.filter { c ->
                c.title.contains(trimmedQuery, ignoreCase = true) ||
                    (bare.isNotBlank() && c.title.contains(bare, ignoreCase = true)) ||
                    c.lastMessage.contains(trimmedQuery, ignoreCase = true) ||
                    c.subtitle.contains(trimmedQuery, ignoreCase = true)
            }
        }
    }

    val localMessageHits = remember(allMessages, conversationMap, trimmedQuery) {
        if (trimmedQuery.length < 2) emptyList()
        else {
            allMessages
                .asSequence()
                .filter { msg ->
                    val conv = conversationMap[msg.conversationId]
                    conv != null && msg.text.contains(trimmedQuery, ignoreCase = true)
                }
                .sortedByDescending { it.createdAtMs }
                .take(15)
                .toList()
        }
    }

    val remoteAgents = remember(liveSearchState.results.agents, trimmedQuery) {
        if (trimmedQuery.isEmpty()) emptyList()
        else liveSearchState.results.agents.filter { it.username.isNotBlank() || it.name.isNotBlank() }
    }
    val remoteChats = remember(liveSearchState.results.chats, trimmedQuery) {
        if (trimmedQuery.isEmpty()) emptyList() else liveSearchState.results.chats
    }
    val remoteMessages = remember(liveSearchState.results.messages, trimmedQuery) {
        if (trimmedQuery.length < 2) emptyList() else liveSearchState.results.messages
    }

    val normalizedLookup = remember(trimmedQuery) {
        TalqentValidation.normalizeUsername(trimmedQuery)
    }

    val showDirectLookupCard = remember(trimmedQuery, normalizedLookup, remoteAgents) {
        val noSpaces = !trimmedQuery.contains(" ")
        val validUsername = noSpaces &&
            TalqentValidation.validateUsernameFormat(normalizedLookup, allowEmpty = false) == null
        val alreadyListed = remoteAgents.any {
            TalqentValidation.normalizeUsername(it.username) == normalizedLookup
        }
        validUsername && !alreadyListed
    }

    val hasAnyResults = filtered.isNotEmpty() ||
        localMessageHits.isNotEmpty() ||
        remoteAgents.isNotEmpty() ||
        remoteChats.isNotEmpty() ||
        remoteMessages.isNotEmpty() ||
        showDirectLookupCard

    fun recordRecent(term: String) {
        val clean = term.trim()
        if (clean.isNotEmpty() && !recentSearches.contains(clean)) {
            recentSearches.add(0, clean)
            if (recentSearches.size > 5) {
                recentSearches.removeAt(recentSearches.lastIndex)
            }
        }
    }

    val pillShadow = if (g.isDark) Color.Black.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.16f)
    val searchBorder = if (g.isDark) {
        Brush.verticalGradient(listOf(Color(0x38FFFFFF), g.glassBorder))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFCBCBD5)))
    }

    GlassCanvas {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Smooth Frosted Search Header (clean bar, no filter tags)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(g.glassHeader)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(start = 6.dp, end = 14.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("search_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .graphicsLayer {
                                alpha = 0.55f + 0.45f * pillReveal
                                val scale = if (g.reduceMotion) 1f else 0.965f + 0.035f * pillReveal
                                scaleX = scale
                                scaleY = scale
                                translationY = if (g.reduceMotion) 0f else (1f - pillReveal) * 10f
                            }
                            .shadow(
                                elevation = 4.dp,
                                shape = PillShape,
                                clip = false,
                                ambientColor = pillShadow,
                                spotColor = pillShadow
                            )
                            .clip(PillShape)
                            .background(g.glassPill)
                            .border(BorderStroke(1.dp, searchBorder), PillShape)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 14.dp, end = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Search,
                                contentDescription = null,
                                tint = if (trimmedQuery.isNotEmpty()) g.brand else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (query.isEmpty()) {
                                    Text(
                                        text = "Search chats, @usernames, messages",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = query,
                                    onValueChange = {
                                        query = it
                                        actionError = null
                                    },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    cursorBrush = SolidColor(g.brand),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(focusRequester)
                                        .testTag("chats_search_input")
                                )
                            }
                            AnimatedVisibility(
                                visible = query.isNotEmpty(),
                                enter = fadeIn(tween(140)),
                                exit = fadeOut(tween(100))
                            ) {
                                IconButton(
                                    onClick = {
                                        query = ""
                                        actionError = null
                                    },
                                    modifier = Modifier.testTag("search_clear_btn")
                                ) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Clear search",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                if (liveSearchState.isSearching || connectingTarget != null) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .testTag("search_loading_indicator"),
                        color = g.brand,
                        trackColor = g.glassDivider
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(g.glassDivider)
                    )
                }
            }

            // Seamless Full-Height Frosted Glass Search Results Sheet (flush to bottom edge)
            ResponsiveGlassContainer(
                maxWidth = 640.dp,
                fillHeight = true,
                modifier = Modifier.weight(1f)
            ) {
                SeamlessGlassSheet(
                    cornerRadius = 26.dp,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 10.dp, end = 10.dp, top = 10.dp)
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 10.dp, bottom = 28.dp)
                    ) {
                        if (!actionError.isNullOrBlank()) {
                            item(key = "search_action_error") {
                                Text(
                                    text = actionError.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = g.danger,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        if (trimmedQuery.isBlank() && recentSearches.isNotEmpty()) {
                            item(key = "search_recent_header") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Recent",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(PillShape)
                                            .clickable { recentSearches.clear() }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Clear",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = g.brand
                                        )
                                    }
                                }
                            }
                            items(
                                items = recentSearches,
                                key = { "recent_$it" }
                            ) { term ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { query = term }
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.History,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = term,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                GlassDivider()
                            }
                        }

                        if (trimmedQuery.isNotBlank() && liveSearchState.error != null && !hasAnyResults) {
                            item(key = "search_live_error") {
                                Box(
                                    modifier = Modifier
                                        .fillParentMaxSize()
                                        .padding(bottom = 36.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    TalqentMascotState(
                                        mood = MascotMood.ERROR,
                                        title = "Couldn't search directory",
                                        subtitle = liveSearchState.error,
                                        actionLabel = "Retry",
                                        onAction = { onSearchQueryChanged(query) },
                                        mascotSize = 88.dp
                                    )
                                }
                            }
                        } else if (!hasAnyResults && !liveSearchState.isSearching) {
                            item(key = "search_empty") {
                                Box(
                                    modifier = Modifier
                                        .fillParentMaxSize()
                                        .padding(bottom = 36.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    TalqentEmptyState(
                                        icon = Icons.Rounded.Search,
                                        title = if (trimmedQuery.isNotBlank()) "No matching results" else "Search Talqent",
                                        subtitle = if (trimmedQuery.isNotBlank()) {
                                            "Nothing found for \"$trimmedQuery\". Try another @username, group, or message."
                                        } else {
                                            "Type to filter chats, @usernames, groups, and messages in real time."
                                        },
                                        actionLabel = if (query.isNotBlank()) "Clear search" else null,
                                        onAction = if (query.isNotBlank()) { { query = "" } } else null
                                    )
                                }
                            }
                        } else {
                            if (filtered.isNotEmpty()) {
                                item(key = "search_local_header") {
                                    Text(
                                        text = if (trimmedQuery.isBlank()) "Chats" else "Your Chats (${filtered.size})",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                                items(
                                    items = filtered,
                                    key = { "local_${it.id}" }
                                ) { conv ->
                                    ConversationRow(
                                        conv = conv,
                                        highlightQuery = trimmedQuery,
                                        onClick = {
                                            recordRecent(query)
                                            onOpenChat(conv.id)
                                        }
                                    )
                                    if (conv.id != filtered.last().id) GlassDivider()
                                }
                            }

                            if (localMessageHits.isNotEmpty()) {
                                item(key = "search_local_msgs_header") {
                                    Text(
                                        text = "In Your Messages (${localMessageHits.size})",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                                items(
                                    items = localMessageHits,
                                    key = { "lmsg_${it.conversationId}_${it.id}" }
                                ) { msg ->
                                    val convTitle = conversationMap[msg.conversationId]?.title ?: "Chat"
                                    LocalMessageSearchRow(
                                        chatTitle = convTitle,
                                        message = msg,
                                        query = trimmedQuery,
                                        onClick = {
                                            recordRecent(query)
                                            onOpenChat(msg.conversationId)
                                        }
                                    )
                                    if (msg.id != localMessageHits.last().id) GlassDivider()
                                }
                            }

                            if (remoteAgents.isNotEmpty()) {
                                item(key = "search_people_header") {
                                    Text(
                                        text = "People & @usernames (${remoteAgents.size})",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                                items(
                                    items = remoteAgents,
                                    key = { "agent_${it.code}_${it.username}" }
                                ) { agent ->
                                    val cleanHandle = TalqentValidation.normalizeUsername(agent.username)
                                    val target = if (cleanHandle.isNotBlank()) "@$cleanHandle" else ""
                                    if (target.isNotBlank()) {
                                        RemoteAgentSearchRow(
                                            agent = agent,
                                            query = trimmedQuery,
                                            busy = connectingTarget == target,
                                            onClick = {
                                                connectingTarget = target
                                                actionError = null
                                                recordRecent(target)
                                                onConnectAgent(target) { ok, chatId, err ->
                                                    connectingTarget = null
                                                    if (ok && !chatId.isNullOrBlank()) {
                                                        onOpenChat(chatId)
                                                    } else if (!ok) {
                                                        actionError = err ?: "Could not connect to $target"
                                                    }
                                                }
                                            }
                                        )
                                        GlassDivider()
                                    }
                                }
                            }

                            if (remoteChats.isNotEmpty()) {
                                item(key = "search_groups_header") {
                                    Text(
                                        text = "Groups & Channels (${remoteChats.size})",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                                items(
                                    items = remoteChats,
                                    key = { "rchat_${it.id}_${it.code}" }
                                ) { chat ->
                                    val joinTarget = chat.code.ifBlank { chat.id }
                                    RemoteChatSearchRow(
                                        chat = chat,
                                        query = trimmedQuery,
                                        busy = connectingTarget == joinTarget,
                                        onClick = {
                                            connectingTarget = joinTarget
                                            actionError = null
                                            recordRecent(chat.title)
                                            onJoinChat(joinTarget) { ok, chatId, err ->
                                                connectingTarget = null
                                                if (ok) {
                                                    onOpenChat(chatId ?: chat.id)
                                                } else {
                                                    actionError = err ?: "Could not join ${chat.title}"
                                                }
                                            }
                                        }
                                    )
                                    GlassDivider()
                                }
                            }

                            if (remoteMessages.isNotEmpty()) {
                                item(key = "search_messages_header") {
                                    Text(
                                        text = "Directory Messages (${remoteMessages.size})",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                                items(
                                    items = remoteMessages.indices.toList(),
                                    key = { idx -> "rmsg_$idx" }
                                ) { idx ->
                                    val msg = remoteMessages[idx]
                                    RemoteMessageSearchRow(
                                        message = msg,
                                        query = trimmedQuery,
                                        onClick = {
                                            recordRecent(query)
                                            onOpenChat(msg.chatId)
                                        }
                                    )
                                    if (idx < remoteMessages.lastIndex) GlassDivider()
                                }
                            }

                            if (showDirectLookupCard) {
                                val directHandle = "@$normalizedLookup"
                                item(key = "search_direct_connect") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 6.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .liquidTouch(pressScale = 0.985f) {
                                                connectingTarget = directHandle
                                                actionError = null
                                                recordRecent(directHandle)
                                                onConnectAgent(directHandle) { ok, chatId, err ->
                                                    connectingTarget = null
                                                    if (ok && !chatId.isNullOrBlank()) {
                                                        onOpenChat(chatId)
                                                    } else if (!ok) {
                                                        actionError = err ?: "No user found for $directHandle"
                                                    }
                                                }
                                            }
                                            .padding(horizontal = 12.dp, vertical = 12.dp)
                                            .testTag("search_direct_connect_row"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(g.brand.copy(alpha = 0.14f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (connectingTarget == directHandle) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(18.dp),
                                                    strokeWidth = 2.dp,
                                                    color = g.brand
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Rounded.AlternateEmail,
                                                    contentDescription = null,
                                                    tint = g.brand,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Text(
                                            text = "Message $directHandle",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LocalMessageSearchRow(
    chatTitle: String,
    message: ChatMessage,
    query: String,
    onClick: () -> Unit
) {
    val g = LocalTalqentGlass.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .liquidTouch(pressScale = 0.985f, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(g.glassPill),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Forum,
                contentDescription = null,
                tint = g.brand,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = chatTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (message.timeLabel.isNotBlank()) {
                    Text(
                        text = message.timeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            val line = if (message.senderName.isNotBlank()) "${message.senderName}: ${message.text}" else message.text
            Text(
                text = highlightSearchMatch(line, query, g.brand),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RemoteAgentSearchRow(
    agent: RemoteSearchAgent,
    query: String,
    busy: Boolean,
    onClick: () -> Unit
) {
    val g = LocalTalqentGlass.current
    val handleText = "@${TalqentValidation.normalizeUsername(agent.username)}"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .liquidTouch(pressScale = 0.985f, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TalqentAvatar(
            initials = agent.name.take(2).ifBlank { "TQ" },
            tone = "teal",
            size = 44.dp
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = highlightSearchMatch(agent.name.ifBlank { handleText }, query, g.brand),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = highlightSearchMatch(handleText, query.removePrefix("@"), g.brand),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        GlassPill(onClick = onClick) {
            if (busy) {
                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = g.brand)
            } else {
                Text("Chat", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun RemoteChatSearchRow(
    chat: RemoteSearchChat,
    query: String,
    busy: Boolean,
    onClick: () -> Unit
) {
    val g = LocalTalqentGlass.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .liquidTouch(pressScale = 0.985f, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(g.avatarTint),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Groups,
                contentDescription = null,
                tint = g.avatarInk,
                modifier = Modifier.size(21.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = highlightSearchMatch(chat.title, query, g.brand),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = chat.about.ifBlank { "${chat.kind.replaceFirstChar { it.uppercase() }} · ${chat.memberCount} members" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        GlassPill(selected = true, onClick = onClick) {
            if (busy) {
                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = g.onBrand)
            } else {
                Text("Join", style = MaterialTheme.typography.labelMedium, color = g.onBrand)
            }
        }
    }
}

@Composable
private fun RemoteMessageSearchRow(
    message: RemoteSearchMessage,
    query: String,
    onClick: () -> Unit
) {
    val g = LocalTalqentGlass.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .liquidTouch(pressScale = 0.985f, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(g.glassPill),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Forum,
                contentDescription = null,
                tint = g.brand,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = message.chatTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (message.timeLabel.isNotBlank()) {
                    Text(
                        text = message.timeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = highlightSearchMatch("${message.senderName}: ${message.text}", query, g.brand),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
