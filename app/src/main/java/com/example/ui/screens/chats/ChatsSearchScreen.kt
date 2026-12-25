package com.example.ui.screens.chats

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Drafts
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Conversation
import com.example.ui.components.GlassCanvas
import com.example.ui.components.GlassDivider
import com.example.ui.components.GlassPanel
import com.example.ui.components.MascotMood
import com.example.ui.components.ResponsiveGlassContainer
import com.example.ui.components.TalqentAnimatedMascot
import com.example.ui.components.TalqentEmptyState
import com.example.ui.components.TalqentFilterChip
import com.example.ui.components.liquidTouch
import com.example.ui.components.rememberDebouncedText
import com.example.ui.navigation.TalqentRoutes
import com.example.ui.theme.LocalTalqentGlass
import com.example.ui.theme.PillShape
import kotlinx.coroutines.delay

/**
 * Dedicated full-screen Search screen opened when tapping the search icon on Chats.
 * Auto-focuses the frosted search field, provides quick jump chips, recent queries,
 * and live debounced filtering across chats, groups, channels, and message previews.
 */
@Composable
fun ChatsSearchScreen(
    conversations: List<Conversation>,
    onBack: () -> Unit,
    onOpenChat: (String) -> Unit,
    onNavigate: (String) -> Unit
) {
    val g = LocalTalqentGlass.current
    var query by remember { mutableStateOf("") }
    val debouncedQuery = rememberDebouncedText(query, 180L)
    var category by remember { mutableStateOf("all") }
    val recentSearches = remember { mutableStateListOf<String>() }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        delay(120L)
        runCatching { focusRequester.requestFocus() }
    }

    val searchable = remember(conversations) {
        conversations.filter { c ->
            !c.hidden &&
                c.kind != "saved" &&
                !c.title.equals("Saved Messages", ignoreCase = true)
        }
    }

    val filtered = remember(searchable, debouncedQuery, category) {
        searchable.filter { c ->
            val matchesCat = when (category) {
                "groups" -> c.kind == "group"
                "channels" -> c.kind == "channel"
                "unread" -> c.unreadCount > 0L
                "archived" -> c.archived
                else -> !c.archived
            }
            val q = debouncedQuery.trim()
            val matchesQuery = q.isBlank() ||
                c.title.contains(q, ignoreCase = true) ||
                c.lastMessage.contains(q, ignoreCase = true) ||
                c.kind.contains(q, ignoreCase = true)
            matchesCat && matchesQuery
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
            // Sticky Frosted Search Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(g.glassHeader)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(start = 6.dp, end = 14.dp, top = 10.dp, bottom = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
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
                                .height(46.dp)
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
                                    .padding(start = 14.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Box(modifier = Modifier.weight(1f)) {
                                    if (query.isEmpty()) {
                                        Text(
                                            text = "Search chats, groups, messages",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    BasicTextField(
                                        value = query,
                                        onValueChange = { query = it },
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
                                if (query.isNotEmpty()) {
                                    IconButton(
                                        onClick = { query = "" },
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

                    Spacer(Modifier.height(6.dp))

                    // Category Filter Pills
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(start = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "all" to "All",
                            "unread" to "Unread",
                            "groups" to "Groups",
                            "channels" to "Channels",
                            "archived" to "Archived"
                        ).forEach { (key, label) ->
                            TalqentFilterChip(
                                label = label,
                                selected = category == key,
                                onClick = { category = key },
                                testTag = "search_filter_$key"
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(g.glassDivider)
                )
            }

            // Results & Quick Discovery Area
            ResponsiveGlassContainer(
                maxWidth = 640.dp,
                modifier = Modifier.weight(1f)
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = 12.dp,
                        bottom = 28.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Quick shortcuts when search bar is empty on "All"
                    if (debouncedQuery.isBlank() && category == "all") {
                        item(key = "search_quick_shortcuts") {
                            GlassPanel(
                                cornerRadius = 22.dp,
                                contentPadding = PaddingValues(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Quick filters",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 10.dp, start = 2.dp)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SearchShortcutPill(
                                        icon = Icons.Rounded.MarkChatUnread,
                                        label = "Unread",
                                        onClick = { category = "unread" },
                                        modifier = Modifier.weight(1f)
                                    )
                                    SearchShortcutPill(
                                        icon = Icons.Rounded.Groups,
                                        label = "Groups",
                                        onClick = { category = "groups" },
                                        modifier = Modifier.weight(1f)
                                    )
                                    SearchShortcutPill(
                                        icon = Icons.Rounded.Campaign,
                                        label = "Channels",
                                        onClick = { category = "channels" },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SearchShortcutPill(
                                        icon = Icons.Rounded.Star,
                                        label = "Starred",
                                        onClick = { onNavigate(TalqentRoutes.STARRED_MESSAGES) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    SearchShortcutPill(
                                        icon = Icons.Rounded.Drafts,
                                        label = "Drafts",
                                        onClick = { onNavigate(TalqentRoutes.DRAFTS) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    SearchShortcutPill(
                                        icon = Icons.Rounded.Archive,
                                        label = "Archived",
                                        onClick = { onNavigate(TalqentRoutes.ARCHIVED_CHATS) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        if (recentSearches.isNotEmpty()) {
                            item(key = "search_recent_queries") {
                                GlassPanel(
                                    cornerRadius = 22.dp,
                                    contentPadding = PaddingValues(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Recent",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "Clear",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = g.brand,
                                            modifier = Modifier
                                                .clip(PillShape)
                                                .clickable { recentSearches.clear() }
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    recentSearches.forEachIndexed { idx, term ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { query = term }
                                                .padding(horizontal = 6.dp, vertical = 10.dp),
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
                                        if (idx < recentSearches.lastIndex) GlassDivider()
                                    }
                                }
                            }
                        }
                    }

                    // Results Card
                    if (filtered.isEmpty()) {
                        item(key = "search_empty") {
                            GlassPanel(
                                cornerRadius = 24.dp,
                                contentPadding = PaddingValues(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    TalqentAnimatedMascot(
                                        size = 96.dp,
                                        mood = if (debouncedQuery.isNotBlank()) MascotMood.THINKING else MascotMood.IDLE,
                                        showGroundShadow = true,
                                        enableTapBounce = true,
                                        contentDescription = "Talqent"
                                    )
                                    TalqentEmptyState(
                                        icon = Icons.Outlined.Search,
                                        title = "No matching chats",
                                        subtitle = if (debouncedQuery.isNotBlank()) {
                                            "Nothing found for \"$debouncedQuery\". Try another name or message."
                                        } else {
                                            "No chats in this filter yet."
                                        },
                                        actionLabel = if (query.isNotBlank() || category != "all") "Reset search" else null,
                                        onAction = {
                                            query = ""
                                            category = "all"
                                        }
                                    )
                                }
                            }
                        }
                    } else {
                        item(key = "search_results_card") {
                            GlassPanel(
                                cornerRadius = 24.dp,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (debouncedQuery.isBlank() && category == "all") "Chats" else "Results (${filtered.size})",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                                filtered.forEachIndexed { idx, conv ->
                                    ConversationRow(
                                        conv = conv,
                                        onClick = {
                                            val clean = query.trim()
                                            if (clean.isNotEmpty() && !recentSearches.contains(clean)) {
                                                recentSearches.add(0, clean)
                                                if (recentSearches.size > 5) {
                                                    recentSearches.removeAt(recentSearches.lastIndex)
                                                }
                                            }
                                            onOpenChat(conv.id)
                                        }
                                    )
                                    if (idx < filtered.lastIndex) GlassDivider()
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
private fun SearchShortcutPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val g = LocalTalqentGlass.current
    Surface(
        color = g.glassPill,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, g.glassBorder),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .liquidTouch(pressScale = 0.96f, onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = g.brand,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
