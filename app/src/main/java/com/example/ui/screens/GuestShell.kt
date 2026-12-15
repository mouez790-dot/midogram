package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.AppPreferencesRepository
import com.example.data.AppSettingsState
import com.example.data.AppThemeMode
import com.example.data.model.Post
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.components.AnimatedNavBarIcon
import com.example.ui.components.PostCard
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.parseHexColor
import com.example.ui.theme.AppleHelloScriptFontFamily
import com.example.ui.theme.IgBlue
import com.example.ui.theme.IgHeartRed
import com.example.ui.theme.IgMagenta
import com.google.firebase.Timestamp
import kotlinx.coroutines.launch

private data class GuestPreviewCreator(
    val id: String,
    val displayName: String,
    val username: String,
    val verified: Boolean,
    val bio: String,
    val badgeColor: String? = null
)

private val guestPreviewCreators = listOf(
    GuestPreviewCreator("g1", "midogram official", "midogram", true, "الحساب الرسمي لمجتمع midogram — معاينة وضع الضيف", "BLUE"),
    GuestPreviewCreator("g2", "عدسة الإبداع", "creative_lens", true, "تصوير، لحظات وإلهام يومي", "GOLD"),
    GuestPreviewCreator("g3", "يوميات المصور", "daily_shots", false, "لقطات من المدن والطبيعة", null)
)

private val guestPreviewPosts = listOf(
    Post(
        id = "guest_post_1",
        authorId = "g1",
        authorName = "midogram official",
        authorUsername = "midogram",
        caption = "أهلاً بك في midogram! سجّل دخولك بحساب Google لنشر صورك، إضافة قصصك، ومراسلة الأصدقاء.",
        accentHex = "#DD2A7B",
        likesCount = 128,
        commentsCount = 14,
        createdAt = Timestamp.now()
    ),
    Post(
        id = "guest_post_2",
        authorId = "g2",
        authorName = "عدسة الإبداع",
        authorUsername = "creative_lens",
        caption = "شارك صورك ولحظاتك وقصصك مع أصدقائك بسهولة في midogram!",
        accentHex = "#0095F6",
        likesCount = 86,
        commentsCount = 9,
        createdAt = Timestamp.now()
    )
)

@Composable
fun GuestAppShell(
    prefsRepo: AppPreferencesRepository,
    onAuthSuccess: () -> Unit,
    onExitGuest: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val settingsState by prefsRepo.settingsFlow.collectAsStateWithLifecycle(initialValue = AppSettingsState())

    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0: Feed, 1: Explore, 2: Reels, 3: Chats, 4: Profile
    var showGuestSettings by rememberSaveable { mutableStateOf(false) }
    var signInPromptReason by remember { mutableStateOf<String?>(null) }
    var selectedCreatorPreview by remember { mutableStateOf<GuestPreviewCreator?>(null) }
    var isSigningIn by remember { mutableStateOf(false) }
    var signInError by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    val triggerGoogleSignIn: () -> Unit = {
        signInError = null
        isSigningIn = true
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isSigningIn = false
                signInPromptReason = null
                onAuthSuccess()
            },
            onAuthError = { msg ->
                isSigningIn = false
                signInError = msg
            },
            scope = scope,
            onAuthCancelled = {
                isSigningIn = false
            }
        )
    }

    if (showGuestSettings) {
        GuestSettingsScreen(
            prefsRepo = prefsRepo,
            settingsState = settingsState,
            isSigningIn = isSigningIn,
            onSignInWithGoogle = triggerGoogleSignIn,
            onExitGuest = onExitGuest,
            onBack = { showGuestSettings = false }
        )
        return
    }

    val navItems = remember {
        listOf(
            Triple(0, R.string.nav_feed, Icons.Filled.Home to Icons.Outlined.Home),
            Triple(1, R.string.nav_explore, Icons.Filled.Explore to Icons.Outlined.Explore),
            Triple(2, R.string.nav_reels, Icons.Filled.Movie to Icons.Outlined.Movie),
            Triple(3, R.string.nav_chats, Icons.AutoMirrored.Filled.Chat to Icons.AutoMirrored.Outlined.Chat),
            Triple(4, R.string.nav_profile, Icons.Filled.Person to Icons.Outlined.Person)
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    Column {
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.background,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            navItems.forEach { (idx, labelRes, icons) ->
                                val selected = selectedTab == idx
                                val interactionSource = remember(idx) { MutableInteractionSource() }
                                var tapCount by remember(idx) { mutableIntStateOf(0) }
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        tapCount++
                                        selectedTab = idx
                                    },
                                    icon = {
                                        AnimatedNavBarIcon(
                                            selected = selected,
                                            selectedIcon = icons.first,
                                            unselectedIcon = icons.second,
                                            contentDescription = stringResource(labelRes),
                                            interactionSource = interactionSource,
                                            tapCount = tapCount
                                        )
                                    },
                                    label = { Text(stringResource(labelRes)) },
                                    interactionSource = interactionSource,
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onBackground,
                                        selectedTextColor = MaterialTheme.colorScheme.onBackground,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        indicatorColor = Color.Transparent
                                    ),
                                    modifier = Modifier.testTag("guest_nav_$idx")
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
                if (useRail) {
                    NavigationRail {
                        navItems.forEach { (idx, labelRes, icons) ->
                            val selected = selectedTab == idx
                            val interactionSource = remember(idx) { MutableInteractionSource() }
                            var tapCount by remember(idx) { mutableIntStateOf(0) }
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    tapCount++
                                    selectedTab = idx
                                },
                                icon = {
                                    AnimatedNavBarIcon(
                                        selected = selected,
                                        selectedIcon = icons.first,
                                        unselectedIcon = icons.second,
                                        contentDescription = stringResource(labelRes),
                                        interactionSource = interactionSource,
                                        tapCount = tapCount
                                    )
                                },
                                label = { Text(stringResource(labelRes)) },
                                interactionSource = interactionSource
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Persistent Guest Banner
                        Surface(
                            color = IgBlue.copy(alpha = 0.1f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PersonOutline,
                                    contentDescription = null,
                                    tint = IgBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "وضع الضيف (معاينة)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = triggerGoogleSignIn,
                                    enabled = !isSigningIn,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                    modifier = Modifier.testTag("guest_banner_login_button")
                                ) {
                                    if (isSigningIn) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    } else {
                                        Text("تسجيل الدخول", color = IgBlue, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        when (selectedTab) {
                            0 -> GuestFeedTab(
                                onOpenCreatorProfile = { selectedCreatorPreview = it },
                                onRequireSignIn = { reason -> signInPromptReason = reason }
                            )
                            1 -> GuestExploreTab(
                                onOpenCreatorProfile = { selectedCreatorPreview = it },
                                onRequireSignIn = { reason -> signInPromptReason = reason }
                            )
                            2 -> GuestReelsTab(
                                onOpenCreatorProfile = { selectedCreatorPreview = it },
                                onRequireSignIn = { reason -> signInPromptReason = reason }
                            )
                            3 -> GuestSignInRequiredCard(
                                title = "المحادثات الفورية والغرف",
                                subtitle = "سجّل الدخول بحساب Google لإرسال الرسائل الخاصة والانضمام لغرف النقاش.",
                                isSigningIn = isSigningIn,
                                onSignInWithGoogle = triggerGoogleSignIn
                            )
                            4 -> GuestProfileTab(
                                isSigningIn = isSigningIn,
                                onOpenSettings = { showGuestSettings = true },
                                onSignInWithGoogle = triggerGoogleSignIn,
                                onExitGuest = onExitGuest
                            )
                        }
                    }
                }
            }
        }
    }

    val previewCreator = selectedCreatorPreview
    if (previewCreator != null) {
        GuestCreatorProfileDialog(
            creator = previewCreator,
            onDismiss = { selectedCreatorPreview = null },
            onRequireSignIn = { reason ->
                selectedCreatorPreview = null
                signInPromptReason = reason
            }
        )
    }

    val promptReason = signInPromptReason
    if (promptReason != null) {
        AlertDialog(
            onDismissRequest = { signInPromptReason = null },
            title = { Text("تسجيل الدخول مطلوب", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(promptReason)
                    if (!signInError.isNullOrBlank()) {
                        Text(
                            text = signInError ?: "",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = triggerGoogleSignIn,
                    enabled = !isSigningIn,
                    colors = ButtonDefaults.buttonColors(containerColor = IgBlue)
                ) {
                    Text(
                        text = if (isSigningIn) "جارٍ..." else "تسجيل الدخول بحساب Google",
                        color = Color.White
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { signInPromptReason = null }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@Composable
private fun GuestFeedTab(
    onOpenCreatorProfile: (GuestPreviewCreator) -> Unit,
    onRequireSignIn: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item(key = "guest_feed_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = AppleHelloScriptFontFamily,
                        fontWeight = FontWeight.Normal
                    )
                )
                Spacer(modifier = Modifier.weight(1f))
                IconButton(
                    onClick = { onRequireSignIn("سجّل الدخول بحساب Google لنشر صورك وقصصك.") },
                    modifier = Modifier.testTag("guest_feed_create_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "نشر جديد",
                        modifier = Modifier.size(28.dp)
                    )
                }
                IconButton(onClick = { onRequireSignIn("سجّل الدخول لعرض إشعاراتك ونشاطك.") }) {
                    Icon(Icons.Outlined.FavoriteBorder, contentDescription = "النشاطات")
                }
                IconButton(onClick = { onRequireSignIn("سجّل الدخول لفتح الرسائل المباشرة.") }) {
                    Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = "الرسائل")
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
        }

        item(key = "guest_stories_preview") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(guestPreviewCreators, key = { it.id }) { creator ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(74.dp)
                            .clickable { onRequireSignIn("سجّل الدخول لمشاهدة القصص ومشاركتها.") }
                    ) {
                        UserAvatar(
                            photoUrl = null,
                            displayName = creator.displayName,
                            size = 60.dp,
                            hasStoryRing = true
                        )
                        Spacer(modifier = Modifier.height(5.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = creator.username,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (creator.verified) {
                                Spacer(modifier = Modifier.width(3.dp))
                                VerifiedBadge(size = 11.dp, colorKey = creator.badgeColor)
                            }
                        }
                    }
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
        }

        items(guestPreviewPosts, key = { it.id }) { post ->
            val creator = guestPreviewCreators.firstOrNull { it.id == post.authorId }
            PostCard(
                post = post,
                isLiked = false,
                isSaved = false,
                isOwnPost = false,
                isFollowingAuthor = false,
                authorHasStory = true,
                authorVerified = creator?.verified == true,
                authorVerifiedColor = creator?.badgeColor,
                onLikeClick = { onRequireSignIn("سجّل الدخول للإعجاب بالمنشورات.") },
                onSaveClick = { onRequireSignIn("سجّل الدخول لحفظ المنشورات.") },
                onCommentClick = { onRequireSignIn("سجّل الدخول لكتابة التعليقات.") },
                onAuthorClick = {
                    val target = creator ?: GuestPreviewCreator(post.authorId, post.authorName, post.authorUsername, false, "")
                    onOpenCreatorProfile(target)
                },
                onFollowClick = { onRequireSignIn("سجّل الدخول لمتابعة الحسابات.") },
                onMessageAuthorClick = { onRequireSignIn("سجّل الدخول لمراسلة الأعضاء.") },
                onDeleteClick = {}
            )
        }
    }
}

@Composable
private fun GuestReelsTab(
    onOpenCreatorProfile: (GuestPreviewCreator) -> Unit,
    onRequireSignIn: (String) -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { guestPreviewPosts.size })
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        VerticalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val post = guestPreviewPosts[page]
            val creator = guestPreviewCreators.firstOrNull { it.id == post.authorId }
            val bg = parseHexColor(post.accentHex, IgMagenta)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(bg, bg.copy(alpha = 0.65f), Color(0xFF0E0E10))))
                    .padding(16.dp)
            ) {
                Text(
                    text = post.caption,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    val target = creator ?: GuestPreviewCreator(post.authorId, post.authorName, post.authorUsername, false, "")
                                    onOpenCreatorProfile(target)
                                }
                                .padding(horizontal = 4.dp, vertical = 6.dp)
                                .testTag("guest_reel_author_${post.id}")
                        ) {
                            UserAvatar(photoUrl = null, displayName = post.authorName, size = 38.dp, hasStoryRing = true)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = post.authorUsername,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            if (creator?.verified == true) {
                                Spacer(modifier = Modifier.width(4.dp))
                                VerifiedBadge(size = 14.dp, colorKey = creator.badgeColor)
                            }
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        IconButton(onClick = { onRequireSignIn("سجّل الدخول للإعجاب بالريلز.") }) {
                            Icon(Icons.Outlined.FavoriteBorder, contentDescription = "إعجاب", tint = Color.White)
                        }
                        IconButton(onClick = { onRequireSignIn("سجّل الدخول للتعليق على الريلز.") }) {
                            Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = "تعليق", tint = Color.White)
                        }
                        IconButton(onClick = { onRequireSignIn("سجّل الدخول لمشاركة الريلز.") }) {
                            Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = "مشاركة", tint = Color.White)
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "ريلز",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { onRequireSignIn("سجّل الدخول بحساب Google لنشر ريلز جديد.") }) {
                Icon(Icons.Filled.Add, contentDescription = "نشر", tint = Color.White, modifier = Modifier.size(28.dp))
            }
        }
    }
}

@Composable
private fun GuestExploreTab(
    onOpenCreatorProfile: (GuestPreviewCreator) -> Unit,
    onRequireSignIn: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "guest_explore_title") {
            Text(
                text = "استكشف حسابات midogram (معاينة)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        items(guestPreviewCreators, key = { it.id }) { creator ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.clickable { onOpenCreatorProfile(creator) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UserAvatar(photoUrl = null, displayName = creator.displayName, size = 50.dp, hasStoryRing = true)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(creator.displayName, fontWeight = FontWeight.Bold)
                            if (creator.verified) {
                                Spacer(modifier = Modifier.width(4.dp))
                                VerifiedBadge(size = 15.dp, colorKey = creator.badgeColor)
                            }
                        }
                        Text("@${creator.username}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(creator.bio, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Button(
                        onClick = { onRequireSignIn("سجّل الدخول لمتابعة @${creator.username}.") },
                        colors = ButtonDefaults.buttonColors(containerColor = IgBlue),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("متابعة", color = Color.White)
                    }
                }
            }
        }
        item(key = "guest_explore_grid") {
            val previewColors = listOf("#DD2A7B", "#0095F6", "#8134AF")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                previewColors.forEachIndexed { i, hex ->
                    val bg = parseHexColor(hex, IgMagenta)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .background(Brush.linearGradient(listOf(bg, bg.copy(alpha = 0.7f))), RoundedCornerShape(8.dp))
                            .clickable { onRequireSignIn("سجّل الدخول لاستكشاف كامل منشورات المجتمع.") }
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "معاينة #${i + 1}",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GuestSignInRequiredCard(
    title: String,
    subtitle: String,
    isSigningIn: Boolean,
    onSignInWithGoogle: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.widthIn(max = 460.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = IgBlue,
                    modifier = Modifier.size(44.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onSignInWithGoogle,
                    enabled = !isSigningIn,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = IgBlue),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("تسجيل الدخول بحساب Google", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun GuestProfileTab(
    isSigningIn: Boolean,
    onOpenSettings: () -> Unit,
    onSignInWithGoogle: () -> Unit,
    onExitGuest: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "guest",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("guest_profile_settings_button")
            ) {
                Icon(Icons.Outlined.Settings, contentDescription = "الإعدادات")
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                UserAvatar(photoUrl = null, displayName = "ضيف", size = 80.dp)
                Spacer(modifier = Modifier.width(20.dp))
                Column {
                    Text(
                        text = "ضيف midogram",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "وضع المعاينة — سجّل الدخول لحفظ حسابك ونشر لحظاتك",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onSignInWithGoogle,
                    enabled = !isSigningIn,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = IgBlue),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("تسجيل الدخول", color = Color.White, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onOpenSettings,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onBackground
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("guest_profile_settings_action_button")
                ) {
                    Icon(Icons.Outlined.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("الإعدادات", fontWeight = FontWeight.SemiBold)
                }
            }

            OutlinedButton(
                onClick = onExitGuest,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("العودة إلى شاشة الدخول")
            }
        }

        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Filled.GridOn, contentDescription = null, modifier = Modifier.size(44.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "تصفح كضيف",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "سجّل الدخول بحساب Google لتخصيص ملفك الشخصي ونشر صورك.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun GuestSettingsScreen(
    prefsRepo: AppPreferencesRepository,
    settingsState: AppSettingsState,
    isSigningIn: Boolean,
    onSignInWithGoogle: () -> Unit,
    onExitGuest: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val scope = rememberCoroutineScope()
    var showAboutDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("guest_settings_back")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
            }
            Text(
                text = "إعدادات الضيف",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "guest_account_cta") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("أنت تتصفح كضيف", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "سجّل الدخول بحساب Google للحصول على ملف شخصي متكامل، نشر الصور، والمراسلة.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onSignInWithGoogle,
                            enabled = !isSigningIn,
                            colors = ButtonDefaults.buttonColors(containerColor = IgBlue),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("تسجيل الدخول بحساب Google", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item(key = "guest_theme_prefs") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("المظهر والوسائط", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = settingsState.themeMode == AppThemeMode.SYSTEM,
                                onClick = { scope.launch { prefsRepo.setThemeMode(AppThemeMode.SYSTEM) } },
                                label = { Text("تلقائي") },
                                leadingIcon = { Icon(Icons.Filled.SettingsBrightness, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = settingsState.themeMode == AppThemeMode.LIGHT,
                                onClick = { scope.launch { prefsRepo.setThemeMode(AppThemeMode.LIGHT) } },
                                label = { Text("فاتح") },
                                leadingIcon = { Icon(Icons.Filled.LightMode, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = settingsState.themeMode == AppThemeMode.DARK,
                                onClick = { scope.launch { prefsRepo.setThemeMode(AppThemeMode.DARK) } },
                                label = { Text("داكن") },
                                leadingIcon = { Icon(Icons.Filled.DarkMode, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.NotificationsActive, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("إشعارات التفاعل", modifier = Modifier.weight(1f))
                            Switch(
                                checked = settingsState.notifyLikesAndComments,
                                onCheckedChange = { scope.launch { prefsRepo.setNotifyLikesAndComments(it) } }
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("التحميل بأعلى جودة", modifier = Modifier.weight(1f))
                            Switch(
                                checked = settingsState.highQualityUploads,
                                onCheckedChange = { scope.launch { prefsRepo.setHighQualityUploads(it) } }
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.BookmarkBorder, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("أرشفة القصص تلقائياً", modifier = Modifier.weight(1f))
                            Switch(
                                checked = settingsState.autoSaveStories,
                                onCheckedChange = { scope.launch { prefsRepo.setAutoSaveStories(it) } }
                            )
                        }
                    }
                }
            }

            item(key = "guest_about_exit") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showAboutDialog = true }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.Info, contentDescription = null)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("حول midogram", fontWeight = FontWeight.SemiBold)
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        Button(
                            onClick = onExitGuest,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = IgHeartRed.copy(alpha = 0.12f),
                                contentColor = IgHeartRed
                            ),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("الخروج من وضع الضيف", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("حول midogram", fontWeight = FontWeight.Bold) },
            text = { Text("تطبيق midogram يتيح لك التصفح في وضع الضيف، وعند تسجيل الدخول بحساب Google تحصل على كامل المزايا.") },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text("حسناً") }
            }
        )
    }
}

@Composable
private fun GuestCreatorProfileDialog(
    creator: GuestPreviewCreator,
    onDismiss: () -> Unit,
    onRequireSignIn: (String) -> Unit
) {
    val creatorPosts = remember(creator.id) {
        guestPreviewPosts.filter { it.authorId == creator.id }
    }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("guest_creator_profile_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = creator.username,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    if (creator.verified) {
                        VerifiedBadge(size = 18.dp, colorKey = creator.badgeColor)
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    TextButton(onClick = onDismiss) {
                        Text("إغلاق")
                    }
                }

                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

                Row(verticalAlignment = Alignment.CenterVertically) {
                    UserAvatar(
                        photoUrl = null,
                        displayName = creator.displayName,
                        size = 72.dp,
                        hasStoryRing = true
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = creator.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (creator.verified) {
                                Spacer(modifier = Modifier.width(4.dp))
                                VerifiedBadge(size = 15.dp, colorKey = creator.badgeColor)
                            }
                        }
                        Text(
                            text = "@${creator.username}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (creator.bio.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = creator.bio,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onRequireSignIn("سجّل الدخول لمتابعة @${creator.username}.") },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IgBlue),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("متابعة", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { onRequireSignIn("سجّل الدخول لمراسلة @${creator.username}.") },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("مراسلة")
                    }
                }

                if (creatorPosts.isNotEmpty()) {
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = "المنشورات (${creatorPosts.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    creatorPosts.forEach { post ->
                        val bg = parseHexColor(post.accentHex, IgMagenta)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = bg.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = post.caption,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
