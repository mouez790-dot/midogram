package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.AppPreferencesRepository
import com.example.data.AppSettingsState
import com.example.data.AppThemeMode
import com.example.data.SocialRepository
import com.example.data.model.UiState
import com.example.notifications.NotificationHelper
import com.example.ui.MainViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.attemptAutoSignIn
import com.example.ui.auth.signOutUser
import com.example.ui.components.AnimatedNavBarIcon
import com.example.ui.components.MidogramHelloSplashOverlay
import com.example.ui.components.VerifiedBadge
import com.example.ui.configureAppCheck
import com.example.ui.screens.ChatsScreen
import com.example.ui.screens.CreateContentMode
import com.example.ui.screens.CreateScreen
import com.example.ui.screens.DirectChatDetailScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.FeedScreen
import com.example.ui.screens.GroupChatDetailScreen
import com.example.ui.screens.GuestAppShell
import com.example.ui.screens.LiveBroadcasterScreen
import com.example.ui.screens.LiveViewerScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReelsScreen
import com.example.ui.screens.RoomChatDetailScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.IgBlue
import com.example.ui.theme.IgHeartRed
import com.example.ui.theme.NabdTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private const val ROUTE_FEED = "feed"
private const val ROUTE_EXPLORE = "explore"
private const val ROUTE_REELS = "reels"
private const val ROUTE_CREATE = "create"
private const val ROUTE_CREATE_STORY = "create_story"
private const val ROUTE_CHATS = "chats"
private const val ROUTE_PROFILE = "profile"
private const val ROUTE_DIRECT_CHAT = "direct_chat"
private const val ROUTE_GROUP_CHAT = "group_chat"
private const val ROUTE_ROOM_CHAT = "room_chat"
private const val ROUTE_GO_LIVE = "go_live"
private const val ROUTE_WATCH_LIVE = "watch_live"
private const val ROUTE_USER_PROFILE = "user_profile"
private const val ROUTE_SETTINGS = "settings"

private data class BottomTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val bottomTabs = listOf(
    BottomTab(ROUTE_FEED, R.string.nav_feed, Icons.Filled.Home, Icons.Outlined.Home, "nav_feed"),
    BottomTab(ROUTE_EXPLORE, R.string.nav_explore, Icons.Filled.Explore, Icons.Outlined.Explore, "nav_explore"),
    BottomTab(ROUTE_REELS, R.string.nav_reels, Icons.Filled.Movie, Icons.Outlined.Movie, "nav_reels"),
    BottomTab(ROUTE_CHATS, R.string.nav_chats, Icons.AutoMirrored.Filled.Chat, Icons.AutoMirrored.Outlined.Chat, "nav_chats"),
    BottomTab(ROUTE_PROFILE, R.string.nav_profile, Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val prefsRepo = remember(context) { AppPreferencesRepository(context) }
            val settingsState by prefsRepo.settingsFlow.collectAsStateWithLifecycle(initialValue = AppSettingsState())
            val useDarkTheme = when (settingsState.themeMode) {
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            NabdTheme(darkTheme = useDarkTheme) {
                AppContent(
                    prefsRepo = prefsRepo,
                    settingsState = settingsState
                )
            }
        }
    }
}

@Composable
fun AppContent(
    prefsRepo: AppPreferencesRepository,
    settingsState: AppSettingsState
) {
    val context = LocalContext.current
    val credentialManager = remember { CredentialManager.create(context) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isGuestMode by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                isGuestMode = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    isGuestMode = false
                    currentUser = Firebase.auth.currentUser
                },
                onUnauthenticated = {},
                scope = this
            )
        }
    }

    var showHelloSplash by remember { mutableStateOf(true) }

    Box(modifier = Modifier.fillMaxSize()) {
        val signedInUser = currentUser
        when {
            signedInUser != null -> {
                key(signedInUser.uid) {
                    AuthenticatedAppShell(
                        currentUserId = signedInUser.uid,
                        initialUser = signedInUser,
                        prefsRepo = prefsRepo,
                        settingsState = settingsState
                    )
                }
            }
            isGuestMode -> {
                GuestAppShell(
                    prefsRepo = prefsRepo,
                    onAuthSuccess = {
                        isGuestMode = false
                        currentUser = Firebase.auth.currentUser
                    },
                    onExitGuest = { isGuestMode = false }
                )
            }
            else -> {
                AuthScreen(
                    onAuthSuccess = {
                        isGuestMode = false
                        currentUser = Firebase.auth.currentUser
                    },
                    onContinueAsGuest = { isGuestMode = true }
                )
            }
        }

        if (showHelloSplash) {
            MidogramHelloSplashOverlay(
                onFinished = { showHelloSplash = false }
            )
        }
    }
}

@Composable
private fun AuthenticatedAppShell(
    currentUserId: String,
    initialUser: FirebaseUser,
    prefsRepo: AppPreferencesRepository,
    settingsState: AppSettingsState
) {
    val viewModel: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MainViewModel(
                    repository = SocialRepository(db),
                    personalUserId = currentUserId,
                    initialUser = initialUser
                )
            }
        }
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val showOnlineStatusState by rememberUpdatedState(settingsState.showOnlineStatus)

    DisposableEffect(lifecycleOwner, currentUserId) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> viewModel.setPresenceOnline(showOnlineStatusState)
                Lifecycle.Event.ON_STOP -> viewModel.setPresenceOnline(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(settingsState.showOnlineStatus) {
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            viewModel.setPresenceOnline(settingsState.showOnlineStatus)
        }
    }

    val currentProfile by viewModel.currentProfile.collectAsStateWithLifecycle()
    val personalProfile by viewModel.personalProfile.collectAsStateWithLifecycle()
    val activeAccountId by viewModel.activeAccountId.collectAsStateWithLifecycle()
    val verifiedBadgeColors by viewModel.verifiedBadgeColors.collectAsStateWithLifecycle()
    if (personalProfile.banned) {
        BannedAccountScreen(
            displayName = personalProfile.displayName,
            onSignOut = { signOutUser(credentialManager, scope) }
        )
        return
    }

    // Request Android 13+ notification permission once when signed in
    var notificationPromptRequested by rememberSaveable { mutableStateOf(false) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { }
    )
    LaunchedEffect(currentUserId) {
        NotificationHelper.ensureChannels(context)
        if (!notificationPromptRequested &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationHelper.hasNotificationPermission(context)
        ) {
            notificationPromptRequested = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Real-time observers for notifications (followed users & incoming messages)
    val postsState by viewModel.postsState.collectAsStateWithLifecycle()
    val storiesState by viewModel.storiesState.collectAsStateWithLifecycle()
    val liveStreamsState by viewModel.activeLiveStreamsState.collectAsStateWithLifecycle()
    val directChatsState by viewModel.directChatsState.collectAsStateWithLifecycle()
    val groupsState by viewModel.groupsState.collectAsStateWithLifecycle()
    val followingIds by viewModel.followingIds.collectAsStateWithLifecycle()
    val activeChatId by viewModel.activeChatId.collectAsStateWithLifecycle()
    val activeGroupId by viewModel.activeGroupId.collectAsStateWithLifecycle()

    val knownPostIds = remember(currentUserId) { mutableSetOf<String>() }
    var postsBaselineReady by remember(currentUserId) { mutableStateOf(false) }
    LaunchedEffect(postsState) {
        val list = (postsState as? UiState.Success)?.data ?: return@LaunchedEffect
        if (!postsBaselineReady) {
            list.forEach { knownPostIds.add(it.id) }
            postsBaselineReady = true
            return@LaunchedEffect
        }
        list.forEach { post ->
            if (knownPostIds.add(post.id) &&
                post.authorId != activeAccountId &&
                followingIds.contains(post.authorId) &&
                settingsState.notifyLikesAndComments
            ) {
                val title = if (post.mediaType == "VIDEO_REEL" || !post.videoData.isNullOrBlank()) {
                    "ريلز جديد من ${post.authorName}"
                } else {
                    "منشور جديد من ${post.authorName}"
                }
                val body = post.caption.ifBlank { "نشر @${post.authorUsername} لحظة جديدة" }
                NotificationHelper.showFollowingActivityNotification(context, "post_${post.id}", title, body)
            }
        }
    }

    val knownStoryIds = remember(currentUserId) { mutableSetOf<String>() }
    var storiesBaselineReady by remember(currentUserId) { mutableStateOf(false) }
    LaunchedEffect(storiesState) {
        val list = (storiesState as? UiState.Success)?.data ?: return@LaunchedEffect
        if (!storiesBaselineReady) {
            list.forEach { knownStoryIds.add(it.id) }
            storiesBaselineReady = true
            return@LaunchedEffect
        }
        list.forEach { story ->
            if (knownStoryIds.add(story.id) &&
                story.authorId != activeAccountId &&
                followingIds.contains(story.authorId) &&
                settingsState.notifyLikesAndComments
            ) {
                NotificationHelper.showFollowingActivityNotification(
                    context = context,
                    idKey = "story_${story.id}",
                    title = "قصة جديدة من ${story.authorName}",
                    body = story.caption.ifBlank { "أضاف @${story.authorUsername} قصة جديدة" }
                )
            }
        }
    }

    val knownLiveIds = remember(currentUserId) { mutableSetOf<String>() }
    var livesBaselineReady by remember(currentUserId) { mutableStateOf(false) }
    LaunchedEffect(liveStreamsState) {
        val list = (liveStreamsState as? UiState.Success)?.data?.filter { it.liveActive } ?: return@LaunchedEffect
        if (!livesBaselineReady) {
            list.forEach { knownLiveIds.add(it.id) }
            livesBaselineReady = true
            return@LaunchedEffect
        }
        list.forEach { live ->
            if (knownLiveIds.add(live.id) &&
                live.hostId != activeAccountId &&
                followingIds.contains(live.hostId) &&
                settingsState.notifyLikesAndComments
            ) {
                NotificationHelper.showFollowingActivityNotification(
                    context = context,
                    idKey = "live_${live.id}",
                    title = "${live.hostName} بدأ بثاً مباشراً الآن 🔴",
                    body = live.title.ifBlank { "انضم لمشاهدة البث المباشر الآن" }
                )
            }
        }
    }

    val knownChatTimestamps = remember(currentUserId) { mutableMapOf<String, Long>() }
    var chatsBaselineReady by remember(currentUserId) { mutableStateOf(false) }
    LaunchedEffect(directChatsState) {
        val list = (directChatsState as? UiState.Success)?.data ?: return@LaunchedEffect
        if (!chatsBaselineReady) {
            list.forEach { c ->
                val ts = (c.updatedAt ?: c.createdAt)?.seconds ?: 0L
                knownChatTimestamps[c.id] = ts
            }
            chatsBaselineReady = true
            return@LaunchedEffect
        }
        list.forEach { chat ->
            val ts = (chat.updatedAt ?: chat.createdAt)?.seconds ?: 0L
            val prev = knownChatTimestamps[chat.id]
            knownChatTimestamps[chat.id] = ts
            val hasNew = prev == null || ts > prev
            if (hasNew &&
                chat.lastMessage.isNotBlank() &&
                chat.lastSenderId.isNotBlank() &&
                chat.lastSenderId != activeAccountId &&
                activeChatId != chat.id &&
                settingsState.notifyDirectMessages &&
                !settingsState.mutedChatIds.contains(chat.id)
            ) {
                val senderName = chat.participantNames[chat.lastSenderId] ?: "رسالة جديدة"
                NotificationHelper.showNewMessageNotification(
                    context = context,
                    idKey = chat.id,
                    title = senderName,
                    body = chat.lastMessage
                )
            }
        }
    }

    val knownGroupTimestamps = remember(currentUserId) { mutableMapOf<String, Long>() }
    var groupsBaselineReady by remember(currentUserId) { mutableStateOf(false) }
    LaunchedEffect(groupsState) {
        val list = (groupsState as? UiState.Success)?.data ?: return@LaunchedEffect
        if (!groupsBaselineReady) {
            list.forEach { g ->
                val ts = (g.updatedAt ?: g.createdAt)?.seconds ?: 0L
                knownGroupTimestamps[g.id] = ts
            }
            groupsBaselineReady = true
            return@LaunchedEffect
        }
        list.forEach { group ->
            val ts = (group.updatedAt ?: group.createdAt)?.seconds ?: 0L
            val prev = knownGroupTimestamps[group.id]
            knownGroupTimestamps[group.id] = ts
            val hasNew = prev == null || ts > prev
            val msg = group.lastMessage.orEmpty()
            if (hasNew &&
                msg.isNotBlank() &&
                group.lastSenderId != activeAccountId &&
                activeGroupId != group.id &&
                settingsState.notifyDirectMessages &&
                !settingsState.mutedChatIds.contains("group_${group.id}")
            ) {
                NotificationHelper.showNewMessageNotification(
                    context = context,
                    idKey = "group_${group.id}",
                    title = group.name,
                    body = msg
                )
            }
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_FEED
    val snackbarHostState = remember { SnackbarHostState() }
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    var profileInitialTab by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearActionMessage()
        }
    }

    val isTopLevelRoute = bottomTabs.any {
        currentRoute == it.route || (it.route == ROUTE_REELS && currentRoute.startsWith(ROUTE_REELS))
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail && isTopLevelRoute) {
                    Column {
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.background,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            bottomTabs.forEach { tab ->
                                val selected = currentRoute == tab.route ||
                                    (tab.route == ROUTE_REELS && currentRoute.startsWith(ROUTE_REELS))
                                val interactionSource = remember(tab.route) { MutableInteractionSource() }
                                var tapCount by remember(tab.route) { mutableIntStateOf(0) }
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        tapCount++
                                        if (tab.route == ROUTE_PROFILE) {
                                            profileInitialTab = 0
                                        }
                                        navController.navigate(tab.route) {
                                            popUpTo(ROUTE_FEED) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        AnimatedNavBarIcon(
                                            selected = selected,
                                            selectedIcon = tab.selectedIcon,
                                            unselectedIcon = tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes),
                                            interactionSource = interactionSource,
                                            tapCount = tapCount
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                    interactionSource = interactionSource,
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onBackground,
                                        selectedTextColor = MaterialTheme.colorScheme.onBackground,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        indicatorColor = Color.Transparent
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
            ) {
                if (useRail && isTopLevelRoute) {
                    NavigationRail {
                        bottomTabs.forEach { tab ->
                            val selected = currentRoute == tab.route ||
                                (tab.route == ROUTE_REELS && currentRoute.startsWith(ROUTE_REELS))
                            val interactionSource = remember(tab.route) { MutableInteractionSource() }
                            var tapCount by remember(tab.route) { mutableIntStateOf(0) }
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    tapCount++
                                    if (tab.route == ROUTE_PROFILE) {
                                        profileInitialTab = 0
                                    }
                                    navController.navigate(tab.route) {
                                        popUpTo(ROUTE_FEED) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    AnimatedNavBarIcon(
                                        selected = selected,
                                        selectedIcon = tab.selectedIcon,
                                        unselectedIcon = tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                        interactionSource = interactionSource,
                                        tapCount = tapCount
                                    )
                                },
                                interactionSource = interactionSource,
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    AnimatedVisibility(
                        visible = activeAccountId != currentUserId,
                        enter = fadeIn(tween(220)) + expandVertically(),
                        exit = fadeOut(tween(180)) + shrinkVertically()
                    ) {
                        Column {
                            Surface(
                                color = IgBlue.copy(alpha = 0.12f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("active_managed_account_banner")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    VerifiedBadge(
                                        size = 15.dp,
                                        colorKey = verifiedBadgeColors[activeAccountId] ?: currentProfile.verifiedColor
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "تدير الآن: @${currentProfile.username}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = IgBlue,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = { viewModel.switchActingAccount(null) },
                                        modifier = Modifier.testTag("active_managed_switch_back")
                                    ) {
                                        Text("رجوع لحسابي", fontWeight = FontWeight.Bold, color = IgBlue)
                                    }
                                }
                            }
                            HorizontalDivider(thickness = 0.5.dp, color = IgBlue.copy(alpha = 0.25f))
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        NavHost(
                            navController = navController,
                            startDestination = ROUTE_FEED,
                            enterTransition = {
                                fadeIn(tween(240)) + slideInHorizontally(tween(240)) { it / 16 }
                            },
                            exitTransition = {
                                fadeOut(tween(180))
                            },
                            popEnterTransition = {
                                fadeIn(tween(220)) + slideInHorizontally(tween(220)) { -it / 16 }
                            },
                            popExitTransition = {
                                fadeOut(tween(180)) + slideOutHorizontally(tween(180)) { it / 16 }
                            }
                        ) {
                            composable(ROUTE_FEED) {
                                FeedScreen(
                                    viewModel = viewModel,
                                    onNavigateToCreatePost = { navController.navigate(ROUTE_CREATE) },
                                    onNavigateToCreateStory = { navController.navigate(ROUTE_CREATE_STORY) },
                                    onNavigateToChats = { navController.navigate(ROUTE_CHATS) },
                                    onOpenUserProfile = { userId ->
                                        if (userId == activeAccountId) {
                                            navController.navigate(ROUTE_PROFILE)
                                        } else {
                                            navController.navigate("$ROUTE_USER_PROFILE/$userId")
                                        }
                                    },
                                    onOpenDirectChat = { chatId ->
                                        navController.navigate("$ROUTE_DIRECT_CHAT/$chatId")
                                    },
                                    onOpenDirectChatWithUser = { targetUser ->
                                        viewModel.openDirectChatWith(targetUser) { chatId ->
                                            navController.navigate("$ROUTE_DIRECT_CHAT/$chatId")
                                        }
                                    },
                                    onOpenGroupChat = { groupId ->
                                        navController.navigate("$ROUTE_GROUP_CHAT/$groupId")
                                    },
                                    onOpenReel = { postId ->
                                        navController.navigate("$ROUTE_REELS?postId=$postId")
                                    },
                                    onStartLiveBroadcast = {
                                        navController.navigate(ROUTE_GO_LIVE)
                                    },
                                    onOpenLiveStream = { streamId ->
                                        navController.navigate("$ROUTE_WATCH_LIVE/$streamId")
                                    }
                                )
                            }

                            composable(ROUTE_EXPLORE) {
                                ExploreScreen(
                                    viewModel = viewModel,
                                    onOpenUserProfile = { userId ->
                                        if (userId == activeAccountId) {
                                            navController.navigate(ROUTE_PROFILE)
                                        } else {
                                            navController.navigate("$ROUTE_USER_PROFILE/$userId")
                                        }
                                    },
                                    onOpenDirectChatWithUser = { targetUser ->
                                        viewModel.openDirectChatWith(targetUser) { chatId ->
                                            navController.navigate("$ROUTE_DIRECT_CHAT/$chatId")
                                        }
                                    }
                                )
                            }

                            composable(
                                route = "$ROUTE_REELS?postId={postId}",
                                arguments = listOf(
                                    navArgument("postId") {
                                        type = NavType.StringType
                                        nullable = true
                                        defaultValue = null
                                    }
                                )
                            ) { entry ->
                                val postId = entry.arguments?.getString("postId")
                                ReelsScreen(
                                    viewModel = viewModel,
                                    initialPostId = postId,
                                    onNavigateToCreatePost = { navController.navigate(ROUTE_CREATE) },
                                    onOpenUserProfile = { userId ->
                                        if (userId == activeAccountId) {
                                            navController.navigate(ROUTE_PROFILE)
                                        } else {
                                            navController.navigate("$ROUTE_USER_PROFILE/$userId")
                                        }
                                    },
                                    onOpenDirectChat = { chatId ->
                                        navController.navigate("$ROUTE_DIRECT_CHAT/$chatId")
                                    },
                                    onOpenGroupChat = { groupId ->
                                        navController.navigate("$ROUTE_GROUP_CHAT/$groupId")
                                    }
                                )
                            }

                        composable(ROUTE_CREATE) {
                            CreateScreen(
                                viewModel = viewModel,
                                initialStoryMode = false,
                                onBack = { navController.popBackStack() },
                                onStartLiveBroadcast = { liveTitle ->
                                    val encoded = java.net.URLEncoder.encode(liveTitle, "UTF-8")
                                    navController.navigate("$ROUTE_GO_LIVE?title=$encoded")
                                },
                                onPublished = {
                                    navController.navigate(ROUTE_FEED) {
                                        popUpTo(ROUTE_FEED) { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable(ROUTE_CREATE_STORY) {
                            CreateScreen(
                                viewModel = viewModel,
                                initialStoryMode = true,
                                initialMode = CreateContentMode.STORY,
                                onBack = { navController.popBackStack() },
                                onStartLiveBroadcast = { liveTitle ->
                                    val encoded = java.net.URLEncoder.encode(liveTitle, "UTF-8")
                                    navController.navigate("$ROUTE_GO_LIVE?title=$encoded")
                                },
                                onPublished = {
                                    navController.navigate(ROUTE_FEED) {
                                        popUpTo(ROUTE_FEED) { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable(ROUTE_CHATS) {
                            ChatsScreen(
                                viewModel = viewModel,
                                mutedChatIds = settingsState.mutedChatIds,
                                onOpenDirectChat = { chatId ->
                                    navController.navigate("$ROUTE_DIRECT_CHAT/$chatId")
                                },
                                onOpenRoomChat = { roomId ->
                                    navController.navigate("$ROUTE_ROOM_CHAT/$roomId")
                                },
                                onOpenDirectChatWithUser = { targetUser ->
                                    viewModel.openDirectChatWith(targetUser) { chatId ->
                                        navController.navigate("$ROUTE_DIRECT_CHAT/$chatId")
                                    }
                                },
                                onOpenUserProfile = { userId ->
                                    if (userId == activeAccountId) {
                                        navController.navigate(ROUTE_PROFILE)
                                    } else {
                                        navController.navigate("$ROUTE_USER_PROFILE/$userId")
                                    }
                                },
                                onOpenGroupChat = { groupId ->
                                    navController.navigate("$ROUTE_GROUP_CHAT/$groupId")
                                }
                            )
                        }

                        composable(ROUTE_PROFILE) {
                            ProfileScreen(
                                viewModel = viewModel,
                                targetUserId = null,
                                initialTab = profileInitialTab,
                                onBack = null,
                                onOpenSettings = { navController.navigate(ROUTE_SETTINGS) },
                                onOpenUserProfile = { userId ->
                                    if (userId == activeAccountId) {
                                        navController.navigate(ROUTE_PROFILE)
                                    } else {
                                        navController.navigate("$ROUTE_USER_PROFILE/$userId")
                                    }
                                },
                                onOpenDirectChatWithUser = {}
                            )
                        }

                        composable(ROUTE_SETTINGS) {
                            SettingsScreen(
                                viewModel = viewModel,
                                prefsRepo = prefsRepo,
                                onOpenSavedPosts = {
                                    profileInitialTab = 1
                                    navController.navigate(ROUTE_PROFILE) {
                                        popUpTo(ROUTE_FEED) { saveState = true }
                                        launchSingleTop = true
                                    }
                                },
                                onOpenUserProfile = { userId ->
                                    if (userId == activeAccountId) {
                                        navController.navigate(ROUTE_PROFILE)
                                    } else {
                                        navController.navigate("$ROUTE_USER_PROFILE/$userId")
                                    }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(
                            route = "$ROUTE_USER_PROFILE/{userId}",
                            arguments = listOf(navArgument("userId") { type = NavType.StringType })
                        ) { entry ->
                            val userId = entry.arguments?.getString("userId") ?: activeAccountId
                            ProfileScreen(
                                viewModel = viewModel,
                                targetUserId = userId,
                                onBack = { navController.popBackStack() },
                                onOpenUserProfile = { clickedId ->
                                    if (clickedId == activeAccountId) {
                                        navController.navigate(ROUTE_PROFILE)
                                    } else if (clickedId != userId) {
                                        navController.navigate("$ROUTE_USER_PROFILE/$clickedId")
                                    }
                                },
                                onOpenDirectChatWithUser = { targetUser ->
                                    viewModel.openDirectChatWith(targetUser) { chatId ->
                                        navController.navigate("$ROUTE_DIRECT_CHAT/$chatId")
                                    }
                                }
                            )
                        }

                        composable(
                            route = "$ROUTE_DIRECT_CHAT/{chatId}",
                            arguments = listOf(navArgument("chatId") { type = NavType.StringType })
                        ) { entry ->
                            val chatId = entry.arguments?.getString("chatId") ?: ""
                            val isMuted = settingsState.mutedChatIds.contains(chatId)
                            DirectChatDetailScreen(
                                viewModel = viewModel,
                                chatId = chatId,
                                isMuted = isMuted,
                                localPreventScreenshots = settingsState.preventChatScreenshots,
                                onToggleMute = {
                                    scope.launch { prefsRepo.setChatMuted(chatId, !isMuted) }
                                },
                                onBack = { navController.popBackStack() },
                                onOpenProfile = { userId ->
                                    if (userId == activeAccountId) {
                                        navController.navigate(ROUTE_PROFILE)
                                    } else {
                                        navController.navigate("$ROUTE_USER_PROFILE/$userId")
                                    }
                                },
                                onOpenReel = { postId ->
                                    navController.navigate("$ROUTE_REELS?postId=$postId")
                                }
                            )
                        }

                        composable(
                            route = "$ROUTE_GROUP_CHAT/{groupId}",
                            arguments = listOf(navArgument("groupId") { type = NavType.StringType })
                        ) { entry ->
                            val groupId = entry.arguments?.getString("groupId") ?: ""
                            GroupChatDetailScreen(
                                viewModel = viewModel,
                                groupId = groupId,
                                onBack = { navController.popBackStack() },
                                onOpenProfile = { userId ->
                                    if (userId == activeAccountId) {
                                        navController.navigate(ROUTE_PROFILE)
                                    } else {
                                        navController.navigate("$ROUTE_USER_PROFILE/$userId")
                                    }
                                },
                                onOpenReel = { postId ->
                                    navController.navigate("$ROUTE_REELS?postId=$postId")
                                }
                            )
                        }

                        composable(
                            route = "$ROUTE_GO_LIVE?title={title}",
                            arguments = listOf(
                                navArgument("title") {
                                    type = NavType.StringType
                                    nullable = true
                                    defaultValue = ""
                                }
                            )
                        ) { entry ->
                            val rawTitle = entry.arguments?.getString("title") ?: ""
                            val decodedTitle = runCatching { java.net.URLDecoder.decode(rawTitle, "UTF-8") }.getOrDefault(rawTitle)
                            LiveBroadcasterScreen(
                                viewModel = viewModel,
                                initialTitle = decodedTitle,
                                onClose = { navController.popBackStack() }
                            )
                        }

                        composable(
                            route = "$ROUTE_WATCH_LIVE/{streamId}",
                            arguments = listOf(navArgument("streamId") { type = NavType.StringType })
                        ) { entry ->
                            val streamId = entry.arguments?.getString("streamId") ?: ""
                            LiveViewerScreen(
                                viewModel = viewModel,
                                streamId = streamId,
                                onClose = { navController.popBackStack() },
                                onOpenProfile = { userId ->
                                    if (userId == activeAccountId) {
                                        navController.navigate(ROUTE_PROFILE)
                                    } else {
                                        navController.navigate("$ROUTE_USER_PROFILE/$userId")
                                    }
                                }
                            )
                        }

                        composable(
                            route = "$ROUTE_ROOM_CHAT/{roomId}",
                            arguments = listOf(navArgument("roomId") { type = NavType.StringType })
                        ) { entry ->
                            val roomId = entry.arguments?.getString("roomId") ?: ""
                            RoomChatDetailScreen(
                                viewModel = viewModel,
                                roomId = roomId,
                                onBack = { navController.popBackStack() },
                                onOpenProfile = { userId ->
                                    if (userId == activeAccountId) {
                                        navController.navigate(ROUTE_PROFILE)
                                    } else {
                                        navController.navigate("$ROUTE_USER_PROFILE/$userId")
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
}

@Composable
private fun BannedAccountScreen(
    displayName: String,
    onSignOut: () -> Unit
) {
    Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Block,
                contentDescription = "حساب محظور",
                tint = IgHeartRed,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            Text(
                text = "تم حظر حسابك",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = IgHeartRed
            )
            Text(
                text = "عذراً $displayName، تم إيقاف هذا الحساب من قِبل إدارة المطور ولا يمكن استخدامه للنشر أو التفاعل.",
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 16.dp)
            )
            Button(
                onClick = onSignOut,
                colors = ButtonDefaults.buttonColors(containerColor = IgHeartRed),
                modifier = Modifier.testTag("banned_sign_out_button")
            ) {
                Text("تسجيل الخروج", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}
