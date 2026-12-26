package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.local.LocalTalqentStore
import com.example.data.model.UiState
import com.example.data.repository.TalqentAiRepository
import com.example.ui.components.AppUpdateDialog
import com.example.ui.components.FloatingGlassDock
import com.example.ui.components.GlassCanvas
import com.example.ui.components.GlassPanel
import com.example.ui.components.InAppNotificationBanner
import com.example.ui.components.TalqentEmptyState
import com.example.ui.components.launchAppUpdate
import com.example.ui.components.rememberInstalledAppVersion
import com.example.ui.navigation.TalqentRoutes
import com.example.ui.theme.AccentSage
import com.example.ui.theme.AccentTerracotta
import com.example.ui.theme.LocalTalqentGlass
import com.example.ui.screens.ai.AiAssistantScreen
import com.example.ui.screens.ai.ToolsScreen
import com.example.ui.screens.auth.AccountsScreen
import com.example.ui.screens.auth.AppLockScreen
import com.example.ui.screens.auth.AuthIntroScreen
import com.example.ui.screens.auth.HashLoginScreen
import com.example.ui.screens.auth.HashSignupScreen
import com.example.ui.screens.auth.LockSetupScreen
import com.example.ui.screens.auth.SwitchAccountScreen
import com.example.ui.screens.auth.TalqentSplashScreen
import com.example.ui.screens.calls.ActiveCallScreen
import com.example.ui.screens.calls.CallsScreen
import com.example.ui.screens.calls.DialpadScreen
import com.example.ui.screens.calls.GroupCallScreen
import com.example.ui.screens.calls.MeetingsScreen
import com.example.ui.screens.calls.ScheduleMeetingScreen
import com.example.ui.screens.calls.VideoScreen
import com.example.ui.screens.chats.AdminLogScreen
import com.example.ui.screens.chats.ArchivedChatsScreen
import com.example.ui.screens.chats.AttachSheetScreen
import com.example.ui.screens.chats.BroadcastListsScreen
import com.example.ui.screens.chats.ChannelStatsScreen
import com.example.ui.screens.chats.ChatScreen
import com.example.ui.screens.chats.ChatsScreen
import com.example.ui.screens.chats.ChatsSearchScreen
import com.example.ui.screens.chats.ConnectNearbyScreen
import com.example.ui.screens.chats.ContactInfoScreen
import com.example.ui.screens.chats.DiscoverChannelsScreen
import com.example.ui.screens.chats.DraftsScreen
import com.example.ui.screens.chats.HiddenChatsScreen
import com.example.ui.screens.chats.JoinRequestsScreen
import com.example.ui.screens.chats.NewGroupScreen
import com.example.ui.screens.chats.ScheduledMessagesScreen
import com.example.ui.screens.chats.StarredMessagesScreen
import com.example.ui.screens.chats.StatusScreen
import com.example.ui.screens.media.CameraScreen
import com.example.ui.screens.media.CropRotateScreen
import com.example.ui.screens.media.MediaGalleryScreen
import com.example.ui.screens.media.MemoriesScreen
import com.example.ui.screens.media.PhotoEditorScreen
import com.example.ui.screens.media.VideoNoteScreen
import com.example.ui.screens.profile.EditProfileScreen
import com.example.ui.screens.profile.InviteFriendsScreen
import com.example.ui.screens.profile.LinkedDevicesScreen
import com.example.ui.screens.profile.ProfileFrameScreen
import com.example.ui.screens.profile.ProfileScreen
import com.example.ui.screens.profile.QrCodeScreen
import com.example.ui.screens.profile.WrappedStatsScreen
import com.example.ui.screens.settings.BackupRestoreScreen
import com.example.ui.screens.settings.BatteryHelpScreen
import com.example.ui.screens.settings.BlockedUsersScreen
import com.example.ui.screens.settings.EmailRecoveryScreen
import com.example.ui.screens.settings.FontSizeScreen
import com.example.ui.screens.settings.PrivacyPolicyScreen
import com.example.ui.screens.settings.PrivacyScreen
import com.example.ui.screens.settings.PrivacySettingsScreen
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.screens.settings.StorageUsageScreen
import com.example.ui.screens.settings.ThemeColoursScreen
import com.example.ui.screens.settings.WallpaperScreen
import com.example.ui.theme.TalqentTheme
import com.example.ui.viewmodel.TalqentViewModel
import com.example.util.CrashReporter

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CrashReporter.install(this)
        // Configure Firebase App Check so Talqent AI stays live (no sign-in needed)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            TalqentRoot()
        }
    }
}

@Composable
private fun TalqentRoot() {
    val rootCtx = LocalContext.current
    val vm: TalqentViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                TalqentViewModel(
                    store = LocalTalqentStore(app),
                    aiRepository = TalqentAiRepository()
                )
            }
        }
    )

    LaunchedEffect(Unit) {
        CrashReporter.consumePendingReport(rootCtx)?.let { pending ->
            vm.flushPendingCrashReport(pending)
        }
    }

    val activeHashId by vm.activeHashId.collectAsStateWithLifecycle()
    val savedAccounts by vm.savedAccounts.collectAsStateWithLifecycle()
    val prefs by vm.preferences.collectAsStateWithLifecycle()
    var showSplash by remember { mutableStateOf(true) }

    Crossfade(
        targetState = showSplash,
        animationSpec = tween(durationMillis = if (prefs.reduceMotion) 120 else 360, easing = FastOutSlowInEasing),
        label = "splash_transition"
    ) { splashVisible ->
        if (splashVisible) {
            TalqentSplashScreen(
                reduceMotion = prefs.reduceMotion,
                onFinished = { showSplash = false }
            )
        } else if (activeHashId == null) {
            var unauthMode by remember { mutableStateOf("intro") }
            TalqentTheme(themeMode = "light", wallpaperId = "smoke") {
                AnimatedContent(
                    targetState = unauthMode,
                    transitionSpec = {
                        val forward = targetState != "intro"
                        (slideInHorizontally(tween(180, easing = FastOutSlowInEasing)) { if (forward) it / 5 else -it / 10 } +
                            fadeIn(tween(140))) togetherWith
                            (slideOutHorizontally(tween(150, easing = FastOutSlowInEasing)) { if (forward) -it / 10 else it / 5 } +
                                fadeOut(tween(110)))
                    },
                    label = "auth_flow"
                ) { mode ->
                    when (mode) {
                        "hash_login" -> {
                            BackHandler { unauthMode = "intro" }
                            HashLoginScreen(
                                currentHash = "",
                                savedAccounts = savedAccounts,
                                onLoginWithHash = { input -> vm.loginWithHash(input) },
                                onLoginWithHashAsync = { input, cb -> vm.loginWithHashAsync(input, cb) },
                                onLoginWith2faAsync = { hash, totp, backup, cb ->
                                    vm.loginWithHashAndCodeAsync(hash, totp, backup, cb)
                                },
                                onOpenSignup = { unauthMode = "hash_signup" },
                                onBack = { unauthMode = "intro" }
                            )
                        }
                        "hash_signup" -> {
                            BackHandler { unauthMode = "intro" }
                            val signupUsernameCheck by vm.usernameCheckState.collectAsStateWithLifecycle()
                            HashSignupScreen(
                                initialHash = remember { vm.generateFreshHash() },
                                isSignedInRotate = false,
                                usernameCheckState = signupUsernameCheck,
                                onCheckUsername = { handle -> vm.checkUsernameAvailability(handle, "") },
                                onResetUsernameCheck = vm::resetUsernameCheckState,
                                onGenerateHash = vm::generateFreshHash,
                                onCreateOrSave = { name, hash ->
                                    vm.createHashAccount(name, hash)
                                },
                                onRegisterLive = { name, username, fallbackHash, onDone ->
                                    vm.registerWithBackend(name, username, fallbackHash, onDone)
                                },
                                onOpenLogin = { unauthMode = "hash_login" },
                                onBack = { unauthMode = "intro" }
                            )
                        }
                        else -> AuthIntroScreen(
                            onOpenHashSignup = { unauthMode = "hash_signup" },
                            onOpenHashLogin = { unauthMode = "hash_login" }
                        )
                    }
                }
            }
        } else {
            TalqentAppShell(vm = vm)
        }
    }
}

@Composable
private fun TalqentAppShell(vm: TalqentViewModel) {
    val prefs by vm.preferences.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val savedAccounts by vm.savedAccounts.collectAsStateWithLifecycle()
    val conversationsState by vm.conversationsState.collectAsStateWithLifecycle()
    val activeFilter by vm.activeFilter.collectAsStateWithLifecycle()
    val scheduled by vm.scheduledMessages.collectAsStateWithLifecycle()
    val calls by vm.callLogs.collectAsStateWithLifecycle()
    val meetings by vm.meetings.collectAsStateWithLifecycle()
    val statuses by vm.statuses.collectAsStateWithLifecycle()
    val broadcasts by vm.broadcasts.collectAsStateWithLifecycle()
    val blocked by vm.blockedUsers.collectAsStateWithLifecycle()
    val devices by vm.devices.collectAsStateWithLifecycle()
    val joinRequests by vm.joinRequests.collectAsStateWithLifecycle()
    val adminLogs by vm.adminLogs.collectAsStateWithLifecycle()
    val aiMessages by vm.aiMessages.collectAsStateWithLifecycle()
    val allMessages by vm.allMessages.collectAsStateWithLifecycle()
    val aiStreaming by vm.aiStreamingText.collectAsStateWithLifecycle()
    val aiBusy by vm.aiBusy.collectAsStateWithLifecycle()
    val aiError by vm.aiError.collectAsStateWithLifecycle()
    val toastMsg by vm.toastMessage.collectAsStateWithLifecycle()
    val unlocked by vm.appUnlockedThisSession.collectAsStateWithLifecycle()
    val activeCropLabel by vm.activeCropPhotoLabel.collectAsStateWithLifecycle()
    val lastDeleted by vm.lastDeletedMessage.collectAsStateWithLifecycle()
    val inAppBanner by vm.inAppBanner.collectAsStateWithLifecycle()
    val chatAiBusy by vm.chatAiBusy.collectAsStateWithLifecycle()
    val chatAiSummary by vm.chatAiSummary.collectAsStateWithLifecycle()
    val chatAiSmartReplies by vm.chatAiSmartReplies.collectAsStateWithLifecycle()
    val chatAiTranslation by vm.chatAiTranslation.collectAsStateWithLifecycle()
    val chatAiError by vm.chatAiError.collectAsStateWithLifecycle()
    val backendHealth by vm.backendHealth.collectAsStateWithLifecycle()
    val backendVersion by vm.backendVersion.collectAsStateWithLifecycle()
    val checkingUpdate by vm.checkingUpdate.collectAsStateWithLifecycle()
    val autoUpdatePrompt by vm.autoUpdatePrompt.collectAsStateWithLifecycle()
    val wsConnected by vm.wsConnected.collectAsStateWithLifecycle()
    val remoteAgentCode by vm.remoteAgentCode.collectAsStateWithLifecycle()
    val featureFlags by vm.featureFlags.collectAsStateWithLifecycle()
    val twoFactorEnabled by vm.twoFactorEnabled.collectAsStateWithLifecycle()
    val twoFactorSetup by vm.twoFactorSetup.collectAsStateWithLifecycle()
    val twoFactorBackupCodes by vm.twoFactorBackupCodes.collectAsStateWithLifecycle()
    val twoFactorBusy by vm.twoFactorBusy.collectAsStateWithLifecycle()
    val twoFactorError by vm.twoFactorError.collectAsStateWithLifecycle()
    val isRefreshingChats by vm.isRefreshingChats.collectAsStateWithLifecycle()
    val isRefreshingCalls by vm.isRefreshingCalls.collectAsStateWithLifecycle()
    val isRefreshingMeetings by vm.isRefreshingMeetings.collectAsStateWithLifecycle()
    val usernameCheckState by vm.usernameCheckState.collectAsStateWithLifecycle()
    val liveSearchState by vm.liveSearchState.collectAsStateWithLifecycle()
    val discoveredChannels by vm.discoveredChannels.collectAsStateWithLifecycle()
    val typingChats by vm.typingChats.collectAsStateWithLifecycle()
    val activeCallSession by vm.activeCallSession.collectAsStateWithLifecycle()
    val incomingCall by vm.incomingCall.collectAsStateWithLifecycle()

    val conversations = (conversationsState as? UiState.Success)?.data ?: emptyList()
    val unreadTotal = remember(conversations) {
        conversations.filter { !it.archived && !it.hidden && it.kind != "saved" }.sumOf { it.unreadCount }.toInt()
    }
    var splitConvId by remember { mutableStateOf<String?>(null) }

    TalqentTheme(
        themeMode = prefs.themeMode,
        accentId = prefs.accentId,
        fontScale = prefs.fontScale,
        wallpaperId = prefs.wallpaperId,
        reduceMotion = prefs.reduceMotion
    ) {
        if (prefs.appLockEnabled && !unlocked) {
            AppLockScreen(
                expectedHash = prefs.appLockPinHash,
                hashPinFn = vm::hashPin,
                biometricEnabled = prefs.biometricEnabled,
                onUnlocked = { vm.unlockAppSession() }
            )
            return@TalqentTheme
        }

        val navController = rememberNavController()
        val snackbarHostState = remember { SnackbarHostState() }
        val backStack by navController.currentBackStackEntryAsState()
        val currentRoute = backStack?.destination?.route ?: TalqentRoutes.CHATS

        LaunchedEffect(toastMsg, lastDeleted) {
            val msg = toastMsg
            if (msg != null) {
                val res = snackbarHostState.showSnackbar(
                    message = msg,
                    actionLabel = if (lastDeleted != null && msg == "Message deleted") "Undo" else null
                )
                if (res == androidx.compose.material3.SnackbarResult.ActionPerformed && lastDeleted != null) {
                    vm.undoDeleteMessage()
                } else if (lastDeleted != null && msg == "Message deleted") {
                    vm.clearDeletedBuffer()
                }
                vm.clearToast()
            }
        }

        val primaryTabsSet = remember {
            setOf(
                TalqentRoutes.CHATS,
                TalqentRoutes.CALLS,
                TalqentRoutes.VIDEO,
                TalqentRoutes.PROFILE
            )
        }
        val showDock = currentRoute in primaryTabsSet
        val rootContext = LocalContext.current
        val installedVersion = rememberInstalledAppVersion()

        if (autoUpdatePrompt != null) {
            AppUpdateDialog(
                installed = installedVersion,
                remote = autoUpdatePrompt,
                checking = checkingUpdate,
                onCheckAgain = { vm.checkForAppUpdate(manual = true) },
                onUpdateNow = { remote ->
                    launchAppUpdate(rootContext, remote)
                    vm.dismissAutoUpdatePrompt()
                },
                onDismiss = { vm.dismissAutoUpdatePrompt() }
            )
        }

        val tabOrder = remember {
            mapOf(
                TalqentRoutes.CHATS to 0,
                TalqentRoutes.CALLS to 1,
                TalqentRoutes.VIDEO to 2,
                TalqentRoutes.PROFILE to 3
            )
        }

        GlassCanvas(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = TalqentRoutes.CHATS,
                modifier = Modifier.fillMaxSize(),
                enterTransition = {
                    val from = initialState.destination.route
                    val to = targetState.destination.route
                    val isTabSwitch = from in primaryTabsSet && to in primaryTabsSet
                    when {
                        isTabSwitch && prefs.reduceMotion ->
                            fadeIn(tween(180, easing = FastOutSlowInEasing))
                        isTabSwitch ->
                            fadeIn(tween(190, easing = FastOutSlowInEasing)) +
                                scaleIn(tween(190, easing = FastOutSlowInEasing), initialScale = 0.985f)
                        prefs.reduceMotion ->
                            fadeIn(tween(150, easing = FastOutSlowInEasing))
                        to == TalqentRoutes.SEARCH ->
                            fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                                slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it / 20 } +
                                scaleIn(tween(240, easing = FastOutSlowInEasing), initialScale = 0.985f)
                        else -> slideInHorizontally(tween(180, easing = FastOutSlowInEasing)) { it / 6 } + fadeIn(tween(140))
                    }
                },
                exitTransition = {
                    val from = initialState.destination.route
                    val to = targetState.destination.route
                    val isTabSwitch = from in primaryTabsSet && to in primaryTabsSet
                    when {
                        isTabSwitch && prefs.reduceMotion ->
                            fadeOut(tween(150, easing = FastOutSlowInEasing))
                        isTabSwitch ->
                            fadeOut(tween(145, easing = FastOutSlowInEasing))
                        prefs.reduceMotion ->
                            fadeOut(tween(130, easing = FastOutSlowInEasing))
                        to == TalqentRoutes.SEARCH ->
                            fadeOut(tween(160, easing = FastOutSlowInEasing))
                        else -> slideOutHorizontally(tween(150, easing = FastOutSlowInEasing)) { -it / 12 } + fadeOut(tween(110))
                    }
                },
                popEnterTransition = {
                    val from = initialState.destination.route
                    val to = targetState.destination.route
                    val isTabSwitch = from in primaryTabsSet && to in primaryTabsSet
                    when {
                        isTabSwitch && prefs.reduceMotion ->
                            fadeIn(tween(180, easing = FastOutSlowInEasing))
                        isTabSwitch ->
                            fadeIn(tween(190, easing = FastOutSlowInEasing)) +
                                scaleIn(tween(190, easing = FastOutSlowInEasing), initialScale = 0.985f)
                        prefs.reduceMotion ->
                            fadeIn(tween(150, easing = FastOutSlowInEasing))
                        from == TalqentRoutes.SEARCH ->
                            fadeIn(tween(190, easing = FastOutSlowInEasing))
                        else -> slideInHorizontally(tween(175, easing = FastOutSlowInEasing)) { -it / 12 } + fadeIn(tween(130))
                    }
                },
                popExitTransition = {
                    val from = initialState.destination.route
                    val to = targetState.destination.route
                    val isTabSwitch = from in primaryTabsSet && to in primaryTabsSet
                    when {
                        isTabSwitch && prefs.reduceMotion ->
                            fadeOut(tween(150, easing = FastOutSlowInEasing))
                        isTabSwitch ->
                            fadeOut(tween(145, easing = FastOutSlowInEasing))
                        prefs.reduceMotion ->
                            fadeOut(tween(130, easing = FastOutSlowInEasing))
                        from == TalqentRoutes.SEARCH ->
                            fadeOut(tween(200, easing = FastOutSlowInEasing)) +
                                slideOutVertically(tween(220, easing = FastOutSlowInEasing)) { it / 20 } +
                                scaleOut(tween(200, easing = FastOutSlowInEasing), targetScale = 0.985f)
                        else -> slideOutHorizontally(tween(155, easing = FastOutSlowInEasing)) { it / 6 } + fadeOut(tween(110))
                    }
                }
            ) {
                // Primary 4 Tabs
                composable(TalqentRoutes.CHATS) {
                    val g = LocalTalqentGlass.current
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val isWide = maxWidth >= 700.dp
                        if (isWide) {
                            val activeConv = conversations.firstOrNull { it.id == splitConvId }
                                ?: conversations.firstOrNull { !it.archived && !it.hidden && it.kind != "saved" }
                                ?: conversations.firstOrNull()
                            val activeConvId = activeConv?.id
                            Row(modifier = Modifier.fillMaxSize()) {
                                Box(modifier = Modifier.width(360.dp).fillMaxHeight()) {
                                    ChatsScreen(
                                        conversationsState = conversationsState,
                                        activeFilter = activeFilter,
                                        onFilterChange = vm::setFilter,
                                        onOpenChat = { id ->
                                            vm.markConversationRead(id)
                                            splitConvId = id
                                        },
                                        onTogglePin = { id, pin -> vm.toggleConversationFlag(id, "pinned", pin) },
                                        onToggleMute = { id, mute -> vm.toggleConversationFlag(id, "muted", mute) },
                                        onArchive = { id -> vm.toggleConversationFlag(id, "archived", true) },
                                        onToggleRead = { id, hasUnread ->
                                            if (hasUnread) vm.markConversationRead(id) else vm.markConversationUnread(id)
                                        },
                                        onNavigate = { route -> navController.navigate(route) },
                                        backendVersion = backendVersion,
                                        checkingUpdate = checkingUpdate,
                                        onCheckUpdate = { vm.checkForAppUpdate(manual = true) },
                                        isRefreshing = isRefreshingChats,
                                        onRefresh = { vm.syncRemoteChats(manual = true) },
                                        onRetry = { vm.syncRemoteChats(manual = true) },
                                        typingChats = typingChats
                                    )
                                }
                                Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(g.glassDivider))
                                Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                                    if (activeConvId == null) {
                                        GlassCanvas {
                                            Box(
                                                modifier = Modifier.fillMaxSize().padding(32.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                GlassPanel {
                                                    TalqentEmptyState(
                                                        icon = Icons.Outlined.ChatBubbleOutline,
                                                        title = "No conversation selected",
                                                        subtitle = "Find someone by @username to start chatting.",
                                                        actionLabel = "Find by @username",
                                                        onAction = { navController.navigate(TalqentRoutes.CONNECT_NEARBY) }
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        LaunchedEffect(activeConvId) { vm.openRemoteChatSocket(activeConvId) }
                                        val paneMessages by vm.observeMessages(activeConvId).collectAsStateWithLifecycle(initialValue = emptyList())
                                        ChatScreen(
                                            conversation = activeConv,
                                            conversationId = activeConvId,
                                            messages = paneMessages,
                                            initialUnreadCount = (activeConv.unreadCount).toInt(),
                                            showBackButton = false,
                                            onBack = {},
                                            onSendMessage = { txt, kind, dur, reply -> vm.sendMessage(activeConvId, txt, kind, dur, reply) },
                                            onSaveDraft = { draft -> vm.updateDraft(activeConvId, draft) },
                                            onToggleStar = { msgId, st -> vm.toggleStar(activeConvId, msgId, st) },
                                            onReact = { msgId, emoji -> vm.reactMessage(activeConvId, msgId, emoji) },
                                            onOpenContactInfo = { navController.navigate(TalqentRoutes.contactInfo(activeConvId)) },
                                            onOpenAttach = { navController.navigate(TalqentRoutes.attachSheet(activeConvId)) },
                                            onOpenCamera = { navController.navigate(TalqentRoutes.camera(activeConvId)) },
                                            onOpenVideoNote = { navController.navigate(TalqentRoutes.videoNote(activeConvId)) },
                                            onStartCall = { peer, media ->
                                                vm.startOutgoingCall(peer, media)
                                                navController.navigate(TalqentRoutes.activeCall(peer, media))
                                            },
                                            onEditMessage = { msgId, txt -> vm.editMessage(activeConvId, msgId, txt) },
                                            onDeleteMessage = { msgId -> vm.deleteMessage(activeConvId, msgId) },
                                            onTogglePinMessage = { msgId -> vm.togglePinMessage(activeConvId, msgId) },
                                            allConversations = conversations,
                                            onSetTimer = { t -> vm.setConversationTimer(activeConvId, t) },
                                            onBulkDelete = { ids -> vm.deleteMessagesBulk(activeConvId, ids) },
                                            onBulkStar = { ids, st -> vm.starMessagesBulk(activeConvId, ids, st) },
                                            onForwardMessages = { targetId, list -> vm.forwardMessages(targetId, list) },
                                            aiBusy = chatAiBusy,
                                            aiSummary = chatAiSummary,
                                            aiSmartReplies = chatAiSmartReplies,
                                            aiTranslation = chatAiTranslation,
                                            aiError = chatAiError,
                                            onSummarizeChat = { vm.summarizeChat(activeConvId) },
                                            onGenerateSmartReplies = { vm.generateChatSmartReplies(activeConvId) },
                                            onTranslateText = { txt, lang -> vm.translateChatText(txt, lang) },
                                            onClearAiTools = vm::clearChatAiState,
                                            typingName = typingChats[activeConvId]
                                        )
                                    }
                                }
                            }
                        } else {
                            ChatsScreen(
                                conversationsState = conversationsState,
                                activeFilter = activeFilter,
                                onFilterChange = vm::setFilter,
                                onOpenChat = { id ->
                                    vm.markConversationRead(id)
                                    navController.navigate(TalqentRoutes.chat(id))
                                },
                                onTogglePin = { id, pin -> vm.toggleConversationFlag(id, "pinned", pin) },
                                onToggleMute = { id, mute -> vm.toggleConversationFlag(id, "muted", mute) },
                                onArchive = { id -> vm.toggleConversationFlag(id, "archived", true) },
                                onToggleRead = { id, hasUnread ->
                                    if (hasUnread) vm.markConversationRead(id) else vm.markConversationUnread(id)
                                },
                                onNavigate = { route -> navController.navigate(route) },
                                backendVersion = backendVersion,
                                checkingUpdate = checkingUpdate,
                                onCheckUpdate = { vm.checkForAppUpdate(manual = true) },
                                isRefreshing = isRefreshingChats,
                                onRefresh = { vm.syncRemoteChats(manual = true) },
                                onRetry = { vm.syncRemoteChats(manual = true) },
                                typingChats = typingChats
                            )
                        }
                    }
                }
                composable(TalqentRoutes.CALLS) {
                    CallsScreen(
                        calls = calls,
                        conversations = conversations,
                        liveSearchState = liveSearchState,
                        onSearchQueryChanged = vm::performLiveSearch,
                        isRefreshing = isRefreshingCalls,
                        onRefresh = { vm.syncRemoteCallHistory(manual = true) },
                        onStartCall = { peer, media ->
                            vm.startOutgoingCall(peer, media)
                            navController.navigate(TalqentRoutes.activeCall(peer, media))
                        },
                        onOpenDialpad = { navController.navigate(TalqentRoutes.DIALPAD) },
                        onOpenGroupCall = { room ->
                            vm.joinMeetingRoom(room, isCode = true) { ok, title, _ ->
                                if (ok) navController.navigate(TalqentRoutes.groupCall(title))
                            }
                        }
                    )
                }
                composable(TalqentRoutes.VIDEO) {
                    VideoScreen(
                        meetings = meetings,
                        isRefreshing = isRefreshingMeetings,
                        onRefresh = { vm.syncRemoteMeetings(manual = true) },
                        onJoinRoom = { room ->
                            val matched = meetings.firstOrNull { it.title == room || it.code == room || it.id == room }
                            val idOrCode = matched?.id?.ifBlank { matched.code } ?: room
                            vm.joinMeetingRoom(idOrCode, isCode = matched == null) { ok, title, _ ->
                                if (ok) navController.navigate(TalqentRoutes.groupCall(title))
                            }
                        },
                        onOpenMeetings = { navController.navigate(TalqentRoutes.MEETINGS) },
                        onOpenScheduleMeeting = { navController.navigate(TalqentRoutes.SCHEDULE_MEETING) }
                    )
                }
                composable(TalqentRoutes.PROFILE) {
                    ProfileScreen(
                        profile = profile,
                        notificationsEnabled = prefs.notificationsEnabled,
                        onToggleNotifications = { enabled ->
                            vm.updatePreferences(
                                mapOf("notificationsEnabled" to enabled),
                                if (enabled) "Notifications enabled" else "Notifications muted"
                            )
                        },
                        onOpenSavedChat = {
                            val savedId = vm.openOrCreateSavedConversation()
                            navController.navigate(TalqentRoutes.chat(savedId))
                        },
                        onSignOut = { vm.logout() },
                        onNavigate = { navController.navigate(it) }
                    )
                }

                // Messaging & Chat Sub-Screens
                composable(TalqentRoutes.SEARCH) {
                    ChatsSearchScreen(
                        conversations = conversations,
                        allMessages = allMessages,
                        liveSearchState = liveSearchState,
                        onSearchQueryChanged = vm::performLiveSearch,
                        onConnectAgent = vm::connectDirectByCodeAsync,
                        onJoinChat = vm::joinGroupByCodeAsync,
                        onBack = { navController.popBackStack() },
                        onOpenChat = { id ->
                            vm.markConversationRead(id)
                            splitConvId = id
                            navController.navigate(TalqentRoutes.chat(id))
                        },
                        onNavigate = { route -> navController.navigate(route) }
                    )
                }
                composable(
                    route = TalqentRoutes.CHAT,
                    arguments = listOf(navArgument("conversationId") { type = NavType.StringType })
                ) { entry ->
                    val convId = entry.arguments?.getString("conversationId").orEmpty()
                    LaunchedEffect(convId) { if (convId.isNotBlank()) vm.openRemoteChatSocket(convId) }
                    val conv = conversations.firstOrNull { it.id == convId }
                    val messages by vm.observeMessages(convId).collectAsStateWithLifecycle(initialValue = emptyList())
                    ChatScreen(
                        conversation = conv,
                        conversationId = convId,
                        messages = messages,
                        initialUnreadCount = (conv?.unreadCount ?: 0L).toInt(),
                        onBack = { navController.popBackStack() },
                        onSendMessage = { txt, kind, dur, reply -> vm.sendMessage(convId, txt, kind, dur, reply) },
                        onSaveDraft = { draft -> vm.updateDraft(convId, draft) },
                        onToggleStar = { msgId, st -> vm.toggleStar(convId, msgId, st) },
                        onReact = { msgId, emoji -> vm.reactMessage(convId, msgId, emoji) },
                        onOpenContactInfo = { navController.navigate(TalqentRoutes.contactInfo(convId)) },
                        onOpenAttach = { navController.navigate(TalqentRoutes.attachSheet(convId)) },
                        onOpenCamera = { navController.navigate(TalqentRoutes.camera(convId)) },
                        onOpenVideoNote = { navController.navigate(TalqentRoutes.videoNote(convId)) },
                        onStartCall = { peer, media ->
                            vm.startOutgoingCall(peer, media)
                            navController.navigate(TalqentRoutes.activeCall(peer, media))
                        },
                        onEditMessage = { msgId, txt -> vm.editMessage(convId, msgId, txt) },
                        onDeleteMessage = { msgId -> vm.deleteMessage(convId, msgId) },
                        onTogglePinMessage = { msgId -> vm.togglePinMessage(convId, msgId) },
                        allConversations = conversations,
                        onSetTimer = { t -> vm.setConversationTimer(convId, t) },
                        onBulkDelete = { ids -> vm.deleteMessagesBulk(convId, ids) },
                        onBulkStar = { ids, st -> vm.starMessagesBulk(convId, ids, st) },
                        onForwardMessages = { targetId, list -> vm.forwardMessages(targetId, list) },
                        aiBusy = chatAiBusy,
                        aiSummary = chatAiSummary,
                        aiSmartReplies = chatAiSmartReplies,
                        aiTranslation = chatAiTranslation,
                        aiError = chatAiError,
                        onSummarizeChat = { vm.summarizeChat(convId) },
                        onGenerateSmartReplies = { vm.generateChatSmartReplies(convId) },
                        onTranslateText = { txt, lang -> vm.translateChatText(txt, lang) },
                        onClearAiTools = vm::clearChatAiState,
                        typingName = typingChats[convId]
                    )
                }
                composable(
                    route = TalqentRoutes.CONTACT_INFO,
                    arguments = listOf(navArgument("conversationId") { type = NavType.StringType })
                ) { entry ->
                    val convId = entry.arguments?.getString("conversationId").orEmpty()
                    val conv = conversations.firstOrNull { it.id == convId }
                    ContactInfoScreen(
                        conversation = conv,
                        onBack = { navController.popBackStack() },
                        onCall = { media ->
                            val peer = conv?.title ?: "Contact"
                            vm.startOutgoingCall(peer, media)
                            navController.navigate(TalqentRoutes.activeCall(peer, media))
                        },
                        onOpenMedia = { navController.navigate(TalqentRoutes.mediaGallery(convId)) },
                        onOpenStarred = { navController.navigate(TalqentRoutes.STARRED_MESSAGES) },
                        onOpenChannelStats = { navController.navigate(TalqentRoutes.channelStats(convId)) },
                        onToggleFlag = { field, v -> vm.toggleConversationFlag(convId, field, v) },
                        onOpenBlocked = { navController.navigate(TalqentRoutes.BLOCKED_USERS) },
                        onReport = if (convId.isNotBlank()) { { vm.reportConversation(convId) } } else null
                    )
                }
                composable(
                    route = TalqentRoutes.ATTACH_SHEET,
                    arguments = listOf(navArgument("conversationId") { type = NavType.StringType })
                ) { entry ->
                    val convId = entry.arguments?.getString("conversationId").orEmpty()
                    val conv = conversations.firstOrNull { it.id == convId }
                    AttachSheetScreen(
                        conversationTitle = conv?.title ?: "Chat",
                        onBack = { navController.popBackStack() },
                        onSendAttachment = { txt, kind -> vm.sendMessage(convId, txt, kind) },
                        onSendFile = { dataUrl, fileName, fileSize, caption, kind ->
                            vm.sendFileAttachment(convId, dataUrl, fileName, fileSize, caption, kind)
                        },
                        onCreatePoll = { question, options -> vm.createPoll(convId, question, options) },
                        onOpenCamera = { navController.navigate(TalqentRoutes.camera(convId)) },
                        onOpenVideoNote = { navController.navigate(TalqentRoutes.videoNote(convId)) },
                        onOpenSchedule = { navController.navigate(TalqentRoutes.SCHEDULED_MESSAGES) }
                    )
                }
                composable(TalqentRoutes.ARCHIVED_CHATS) {
                    ArchivedChatsScreen(
                        conversations = conversations,
                        onOpenChat = { navController.navigate(TalqentRoutes.chat(it)) },
                        onUnarchive = { vm.toggleConversationFlag(it, "archived", false) },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(TalqentRoutes.HIDDEN_CHATS) {
                    HiddenChatsScreen(
                        conversations = conversations,
                        onOpenChat = { navController.navigate(TalqentRoutes.chat(it)) },
                        onUnhide = { vm.toggleConversationFlag(it, "hidden", false) },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(TalqentRoutes.DRAFTS) {
                    DraftsScreen(
                        conversations = conversations,
                        onOpenChat = { navController.navigate(TalqentRoutes.chat(it)) },
                        onClearDraft = { vm.updateDraft(it, "") },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(TalqentRoutes.SCHEDULED_MESSAGES) {
                    ScheduledMessagesScreen(
                        scheduled = scheduled,
                        conversations = conversations,
                        onAdd = { convId, recipient, text, label -> vm.scheduleMessage(convId, recipient, text, label) },
                        onDelete = vm::deleteScheduled,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(TalqentRoutes.STARRED_MESSAGES) {
                    StarredMessagesScreen(
                        starredMessages = allMessages.filter { it.starred },
                        conversations = conversations,
                        onOpenChat = { id -> navController.navigate(TalqentRoutes.chat(id)) },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(TalqentRoutes.NEW_GROUP) {
                    NewGroupScreen(
                        conversations = conversations,
                        onCreateGroup = { title, sub, codes -> vm.createConversation(title, "group", sub, memberCodes = codes) },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(TalqentRoutes.BROADCAST_LISTS) {
                    BroadcastListsScreen(
                        broadcasts = broadcasts,
                        onAdd = vm::addBroadcast,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(TalqentRoutes.DISCOVER_CHANNELS) {
                    DiscoverChannelsScreen(
                        channels = conversations.filter { it.kind == "channel" },
                        discoveredChannels = discoveredChannels,
                        onRefreshDiscover = vm::loadDiscoveredChannels,
                        onJoinByCode = { code -> vm.joinGroupByCode(code) },
                        onJoinByCodeAsync = vm::joinGroupByCodeAsync,
                        onJoinDiscoveredAsync = vm::joinDiscoveredChannelAsync,
                        onCreateChannel = { title, about -> vm.createConversation(title, "channel", about) },
                        onOpenChat = { id -> navController.navigate(TalqentRoutes.chat(id)) },
                        onOpenStats = { id -> navController.navigate(TalqentRoutes.channelStats(id)) },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(
                    route = TalqentRoutes.CHANNEL_STATS,
                    arguments = listOf(navArgument("conversationId") { type = NavType.StringType })
                ) { entry ->
                    val id = entry.arguments?.getString("conversationId").orEmpty()
                    val conv = conversations.firstOrNull { it.id == id }
                    val messages by vm.observeMessages(id).collectAsStateWithLifecycle(initialValue = emptyList())
                    ChannelStatsScreen(conversation = conv, messages = messages, onBack = { navController.popBackStack() })
                }
                composable(TalqentRoutes.JOIN_REQUESTS) {
                    LaunchedEffect(Unit) { vm.syncJoinRequests() }
                    JoinRequestsScreen(
                        requests = joinRequests,
                        onDecision = vm::handleJoinRequest,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(TalqentRoutes.ADMIN_LOG) {
                    AdminLogScreen(logs = adminLogs, onBack = { navController.popBackStack() })
                }
                composable(TalqentRoutes.CONNECT_NEARBY) {
                    ConnectNearbyScreen(
                        myAgentCode = remoteAgentCode.orEmpty(),
                        myHandle = profile.handle,
                        liveSearchState = liveSearchState,
                        onSearchQueryChanged = vm::performLiveSearch,
                        onConnectByCode = { code -> vm.connectDirectByCode(code) },
                        onJoinGroupByCode = { code -> vm.joinGroupByCode(code) },
                        onConnectByCodeAsync = vm::connectDirectByCodeAsync,
                        onJoinGroupByCodeAsync = vm::joinGroupByCodeAsync,
                        onOpenChat = { id ->
                            vm.markConversationRead(id)
                            navController.navigate(TalqentRoutes.chat(id))
                        },
                        onCopyNotice = vm::showMessage,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(TalqentRoutes.STATUS) {
                    StatusScreen(
                        statuses = statuses,
                        onPostStatus = vm::postStatus,
                        onMarkViewed = vm::markStatusViewed,
                        onBack = { navController.popBackStack() }
                    )
                }

                // Calls & Video
                composable(
                    route = TalqentRoutes.ACTIVE_CALL,
                    arguments = listOf(
                        navArgument("peerName") { type = NavType.StringType },
                        navArgument("mediaType") { type = NavType.StringType }
                    )
                ) { entry ->
                    val peer = Uri.decode(entry.arguments?.getString("peerName") ?: "Contact")
                    val media = entry.arguments?.getString("mediaType") ?: "voice"
                    ActiveCallScreen(
                        peerName = peer,
                        mediaType = media,
                        callSession = activeCallSession,
                        onToggleMute = vm::toggleCallMute,
                        onToggleVideo = vm::toggleCallVideo,
                        onEndCall = { duration ->
                            vm.endActiveCall(duration)
                            navController.popBackStack()
                        }
                    )
                }
                composable(TalqentRoutes.DIALPAD) {
                    DialpadScreen(
                        onCallNumber = { number, media ->
                            vm.startOutgoingCall(number, media)
                            navController.navigate(TalqentRoutes.activeCall(number, media))
                        },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(
                    route = TalqentRoutes.GROUP_CALL,
                    arguments = listOf(navArgument("roomTitle") { type = NavType.StringType })
                ) { entry ->
                    val room = Uri.decode(entry.arguments?.getString("roomTitle") ?: "Talqent Room")
                    GroupCallScreen(
                        roomTitle = room,
                        localDisplayName = profile.displayName,
                        callSession = activeCallSession,
                        onToggleMute = vm::toggleCallMute,
                        onToggleHand = vm::toggleCallHand,
                        onHostControl = vm::sendHostControl,
                        onDecideWaitlist = vm::decideWaitlist,
                        onToggleRecording = vm::toggleRecordingMetadata,
                        onEndForAll = {
                            vm.endMeetingForAll()
                            navController.popBackStack()
                        },
                        onLeave = {
                            vm.leaveMeetingRoom()
                            navController.popBackStack()
                        }
                    )
                }
                composable(TalqentRoutes.MEETINGS) {
                    MeetingsScreen(
                        meetings = meetings,
                        onJoinRoom = { room ->
                            val matched = meetings.firstOrNull { it.title == room || it.code == room || it.id == room }
                            val idOrCode = matched?.id?.ifBlank { matched.code } ?: room
                            vm.joinMeetingRoom(idOrCode, isCode = matched == null) { ok, title, _ ->
                                if (ok) navController.navigate(TalqentRoutes.groupCall(title))
                            }
                        },
                        onOpenSchedule = { navController.navigate(TalqentRoutes.SCHEDULE_MEETING) },
                        onCopyNotice = vm::showMessage,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(TalqentRoutes.SCHEDULE_MEETING) {
                    ScheduleMeetingScreen(
                        onCreate = vm::createMeeting,
                        onCreateAsync = vm::createMeetingAsync,
                        onBack = { navController.popBackStack() }
                    )
                }

                // Media & Memories
                composable(
                    route = TalqentRoutes.CAMERA,
                    arguments = listOf(navArgument("conversationId") { type = NavType.StringType })
                ) { entry ->
                    val convId = entry.arguments?.getString("conversationId").orEmpty()
                    CameraScreen(
                        onOpenEditor = { label ->
                            vm.setCropPhotoLabel(label)
                            navController.navigate(TalqentRoutes.photoEditor(convId))
                        },
                        onOpenVideoNote = { navController.navigate(TalqentRoutes.videoNote(convId)) },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(
                    route = TalqentRoutes.PHOTO_EDITOR,
                    arguments = listOf(navArgument("conversationId") { type = NavType.StringType })
                ) { entry ->
                    val convId = entry.arguments?.getString("conversationId").orEmpty()
                    PhotoEditorScreen(
                        photoLabel = activeCropLabel,
                        onOpenCrop = { navController.navigate(TalqentRoutes.cropRotate(convId)) },
                        onSend = { caption ->
                            if (convId.isNotBlank()) vm.sendMessage(convId, caption, "image")
                            navController.popBackStack(TalqentRoutes.chat(convId), inclusive = false)
                        },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(
                    route = TalqentRoutes.CROP_ROTATE,
                    arguments = listOf(navArgument("conversationId") { type = NavType.StringType })
                ) {
                    CropRotateScreen(
                        onApply = {
                            vm.showMessage("Crop applied")
                            navController.popBackStack()
                        },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(
                    route = TalqentRoutes.VIDEO_NOTE,
                    arguments = listOf(navArgument("conversationId") { type = NavType.StringType })
                ) { entry ->
                    val convId = entry.arguments?.getString("conversationId").orEmpty()
                    VideoNoteScreen(
                        onSendNote = { dur ->
                            if (convId.isNotBlank()) vm.sendMessage(convId, "Video note ($dur)", "video_note", dur)
                            navController.popBackStack()
                        },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(
                    route = TalqentRoutes.MEDIA_GALLERY,
                    arguments = listOf(navArgument("conversationId") { type = NavType.StringType })
                ) { entry ->
                    val convId = entry.arguments?.getString("conversationId").orEmpty()
                    val title = conversations.firstOrNull { it.id == convId }?.title ?: "Media"
                    val convMessages by vm.observeMessages(convId).collectAsStateWithLifecycle(initialValue = emptyList())
                    MediaGalleryScreen(
                        conversationTitle = title,
                        messages = convMessages,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(TalqentRoutes.MEMORIES) {
                    val highlights = remember(allMessages, conversations) {
                        val titleMap = conversations.associateBy({ it.id }, { it.title })
                        allMessages
                            .filter { it.starred || it.kind == "image" }
                            .takeLast(8)
                            .reversed()
                            .mapIndexed { idx, m ->
                                Triple(
                                    titleMap[m.conversationId] ?: m.senderName.ifBlank { "Chat" },
                                    m.text,
                                    if (idx % 2 == 0) AccentTerracotta else AccentSage
                                )
                            }
                    }
                    MemoriesScreen(highlights = highlights, onBack = { navController.popBackStack() })
                }

                // AI & Tools
                composable(TalqentRoutes.AI_ASSISTANT) {
                    AiAssistantScreen(
                        messages = aiMessages,
                        streamingText = aiStreaming,
                        isBusy = aiBusy,
                        errorMessage = aiError,
                        onSendPrompt = vm::askTalqentAi,
                        onNewThread = vm::clearAiThread,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(TalqentRoutes.TOOLS) {
                    ToolsScreen(
                        onNavigate = { route -> navController.navigate(route) },
                        onBack = { navController.popBackStack() }
                    )
                }

                // Auth / Hash Account Sub-Screens
                composable(TalqentRoutes.INTRO) {
                    AuthIntroScreen(
                        onOpenHashSignup = { navController.navigate(TalqentRoutes.HASH_SIGNUP) },
                        onOpenHashLogin = { navController.navigate(TalqentRoutes.HASH_LOGIN) },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(TalqentRoutes.HASH_LOGIN) {
                    HashLoginScreen(
                        currentHash = profile.hashCodeId,
                        savedAccounts = savedAccounts,
                        onLoginWithHash = { input ->
                            val ok = vm.loginWithHash(input)
                            if (ok) navController.popBackStack()
                            ok
                        },
                        onLoginWithHashAsync = { input, cb ->
                            vm.loginWithHashAsync(input) { ok, err ->
                                cb(ok, err)
                                if (ok) navController.popBackStack()
                            }
                        },
                        onLoginWith2faAsync = { hash, totp, backup, cb ->
                            vm.loginWithHashAndCodeAsync(hash, totp, backup) { ok, needs2fa, err ->
                                cb(ok, needs2fa, err)
                                if (ok) navController.popBackStack()
                            }
                        },
                        onOpenSignup = { navController.navigate(TalqentRoutes.HASH_SIGNUP) },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(TalqentRoutes.HASH_SIGNUP) {
                    HashSignupScreen(
                        initialHash = remember { vm.generateFreshHash() },
                        initialDisplayName = profile.displayName,
                        isSignedInRotate = true,
                        onGenerateHash = vm::generateFreshHash,
                        onCreateOrSave = { _, newHash ->
                            if (vm.rotateCurrentHash(newHash)) {
                                navController.popBackStack()
                            }
                        },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(TalqentRoutes.APP_LOCK) {
                    AppLockScreen(
                        expectedHash = prefs.appLockPinHash,
                        hashPinFn = vm::hashPin,
                        biometricEnabled = prefs.biometricEnabled,
                        onUnlocked = {
                            vm.unlockAppSession()
                            navController.popBackStack()
                        },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(TalqentRoutes.LOCK_SETUP) {
                    LockSetupScreen(
                        preferences = prefs,
                        hashPinFn = vm::hashPin,
                        onUpdatePrefs = { updates, msg -> vm.updatePreferences(updates, msg) },
                        onPreviewLock = { navController.navigate(TalqentRoutes.APP_LOCK) },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(TalqentRoutes.ACCOUNTS) {
                    AccountsScreen(
                        profile = profile,
                        savedCount = savedAccounts.size,
                        onOpenSwitchAccount = { navController.navigate(TalqentRoutes.SWITCH_ACCOUNT) },
                        onOpenDevices = { navController.navigate(TalqentRoutes.LINKED_DEVICES) },
                        onOpenHashLogin = { navController.navigate(TalqentRoutes.HASH_LOGIN) },
                        onOpenHashSignup = { navController.navigate(TalqentRoutes.HASH_SIGNUP) },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(TalqentRoutes.SWITCH_ACCOUNT) {
                    SwitchAccountScreen(
                        profile = profile,
                        savedAccounts = savedAccounts,
                        onSwitchAccount = { hash -> vm.switchToAccount(hash) },
                        onAddHashAccount = { vm.logout() },
                        onSignedOut = { vm.logout() },
                        onBack = { navController.popBackStack() }
                    )
                }

                // Profile Sub-Screens
                composable(TalqentRoutes.EDIT_PROFILE) {
                    EditProfileScreen(
                        profile = profile,
                        usernameCheckState = usernameCheckState,
                        onCheckUsername = vm::checkUsernameAvailability,
                        onResetUsernameCheck = vm::resetUsernameCheckState,
                        onSaveProfileAsync = vm::saveProfileWithUsernameAsync,
                        onSave = { updates -> vm.updateProfile(updates, "Profile updated") },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(TalqentRoutes.PROFILE_FRAME) {
                    ProfileFrameScreen(
                        profile = profile,
                        onSelectFrame = { frame -> vm.updateProfile(mapOf("frameStyle" to frame), "Profile frame updated") },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(TalqentRoutes.QR_CODE) {
                    QrCodeScreen(profile = profile, onBack = { navController.popBackStack() })
                }
                composable(TalqentRoutes.INVITE_FRIENDS) {
                    InviteFriendsScreen(profile = profile, onBack = { navController.popBackStack() })
                }
                composable(TalqentRoutes.LINKED_DEVICES) {
                    LinkedDevicesScreen(devices = devices, onRemove = vm::removeDevice, onBack = { navController.popBackStack() })
                }
                composable(TalqentRoutes.WRAPPED_STATS) {
                    val topConvId = remember(allMessages) {
                        allMessages.groupingBy { it.conversationId }.eachCount().maxByOrNull { it.value }?.key
                    }
                    val topThreadTitle = conversations.firstOrNull { it.id == topConvId }?.title
                        ?: conversations.firstOrNull()?.title.orEmpty()
                    WrappedStatsScreen(
                        chatCount = conversations.size,
                        callCount = calls.size,
                        topThreadTitle = topThreadTitle,
                        totalMessagesCount = allMessages.size,
                        onBack = { navController.popBackStack() }
                    )
                }

                // Settings, Privacy & System
                composable(TalqentRoutes.SETTINGS) {
                    val healthStr = backendHealth?.let {
                        val dbLabel = if (it.ok) "DB ${it.db}" else "Degraded"
                        "$dbLabel · ${it.ms}ms"
                    } ?: "Offline / Standby"
                    SettingsScreen(
                        preferences = prefs,
                        onUpdatePrefs = vm::updatePreferences,
                        onNavigate = { navController.navigate(it) },
                        onBack = { navController.popBackStack() },
                        profile = profile,
                        backendStatusLabel = healthStr,
                        wsConnected = wsConnected,
                        remoteAgentCode = remoteAgentCode,
                        backendVersionName = backendVersion?.name?.takeIf { it.isNotBlank() },
                        onRefreshBackend = {
                            vm.checkBackendHealth()
                            vm.syncRemoteChats()
                        }
                    )
                }
                composable(TalqentRoutes.PRIVACY) {
                    PrivacyScreen(preferences = prefs, onNavigate = { navController.navigate(it) }, onBack = { navController.popBackStack() })
                }
                composable(TalqentRoutes.PRIVACY_SETTINGS) {
                    PrivacySettingsScreen(
                        preferences = prefs,
                        onUpdatePrefs = vm::updatePreferences,
                        showTwoFactor = featureFlags.twoFactor,
                        twoFactorEnabled = twoFactorEnabled,
                        twoFactorSetup = twoFactorSetup,
                        twoFactorBackupCodes = twoFactorBackupCodes,
                        twoFactorBusy = twoFactorBusy,
                        twoFactorError = twoFactorError,
                        onStartTwoFactorSetup = vm::startTwoFactorSetup,
                        onConfirmEnableTwoFactor = vm::confirmEnableTwoFactor,
                        onDisableTwoFactor = vm::disableTwoFactor,
                        onClearTwoFactorSecrets = vm::clearTwoFactorSetupSecrets,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(TalqentRoutes.PRIVACY_POLICY) {
                    PrivacyPolicyScreen(onBack = { navController.popBackStack() })
                }
                composable(TalqentRoutes.BLOCKED_USERS) {
                    BlockedUsersScreen(blocked = blocked, onUnblock = vm::unblockUser, onBack = { navController.popBackStack() })
                }
                composable(TalqentRoutes.THEME_COLOURS) {
                    ThemeColoursScreen(preferences = prefs, onUpdatePrefs = vm::updatePreferences, onBack = { navController.popBackStack() })
                }
                composable(TalqentRoutes.FONT_SIZE) {
                    FontSizeScreen(preferences = prefs, onUpdatePrefs = vm::updatePreferences, onBack = { navController.popBackStack() })
                }
                composable(TalqentRoutes.WALLPAPER) {
                    WallpaperScreen(preferences = prefs, onUpdatePrefs = vm::updatePreferences, onBack = { navController.popBackStack() })
                }
                composable(TalqentRoutes.BACKUP_RESTORE) {
                    BackupRestoreScreen(
                        onBackupNow = { vm.showMessage("Local hash snapshot verified just now") },
                        onExportEncrypted = vm::exportEncryptedBackupJson,
                        onImportEncrypted = vm::importEncryptedBackupJson,
                        onNotify = vm::showMessage,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(TalqentRoutes.STORAGE_USAGE) {
                    var cacheRev by remember { mutableIntStateOf(0) }
                    val (totalBytes, msgCount, mediaCount) = remember(allMessages, cacheRev) { vm.getStorageStats() }
                    StorageUsageScreen(
                        totalBytes = totalBytes,
                        messageCount = msgCount,
                        mediaCount = mediaCount,
                        onClearCache = {
                            vm.clearAppCache()
                            cacheRev += 1
                        },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(TalqentRoutes.EMAIL_RECOVERY) {
                    EmailRecoveryScreen(
                        profile = profile,
                        onSaveEmail = { mail -> vm.updateProfile(mapOf("recoveryEmail" to mail), "Recovery email saved") },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(TalqentRoutes.BATTERY_HELP) {
                    BatteryHelpScreen(onBack = { navController.popBackStack() })
                }
            }

            if (showDock) {
                FloatingGlassDock(
                    currentRoute = currentRoute,
                    unreadBadgeCount = unreadTotal,
                    onNavigateTab = { tab ->
                        if (tab != currentRoute) {
                            navController.navigate(tab) {
                                popUpTo(TalqentRoutes.CHATS) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }

            InAppNotificationBanner(
                event = inAppBanner,
                privacyMaskEnabled = prefs.appLockEnabled,
                onOpen = { convId ->
                    vm.markConversationRead(convId)
                    navController.navigate(TalqentRoutes.chat(convId))
                },
                onDismiss = vm::dismissInAppBanner,
                modifier = Modifier.align(Alignment.TopCenter)
            )

            incomingCall?.let { inc ->
                val gCall = LocalTalqentGlass.current
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { vm.declineIncomingCall() },
                    title = {
                        androidx.compose.material3.Text(
                            if (inc.video) "Incoming Video Call" else "Incoming Voice Call"
                        )
                    },
                    text = {
                        androidx.compose.material3.Text("${inc.fromName} is calling you…")
                    },
                    confirmButton = {
                        androidx.compose.material3.Button(
                            onClick = {
                                vm.acceptIncomingCall { peer, media ->
                                    navController.navigate(TalqentRoutes.activeCall(peer, media))
                                }
                            },
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = gCall.onlineGreen,
                                contentColor = gCall.onBrand
                            )
                        ) {
                            androidx.compose.material3.Text("Accept")
                        }
                    },
                    dismissButton = {
                        androidx.compose.material3.TextButton(
                            onClick = { vm.declineIncomingCall() }
                        ) {
                            androidx.compose.material3.Text("Decline", color = gCall.danger)
                        }
                    }
                )
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = if (showDock) 84.dp else 16.dp)
            )
        }
        }
    }
}
