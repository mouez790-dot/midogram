package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.SharedAudioPlayer
import com.example.data.model.Post
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.MainViewModel
import com.example.ui.components.EncodedPhotoImage
import com.example.ui.components.ErrorStateView
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.VideoReelSurfacePlayer
import com.example.ui.components.formatRelativeArabicTime
import com.example.ui.components.parseHexColor
import com.example.ui.theme.IgBlue
import com.example.ui.theme.IgHeartRed
import com.example.ui.theme.IgMagenta
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReelsScreen(
    viewModel: MainViewModel,
    initialPostId: String? = null,
    onNavigateToCreatePost: () -> Unit,
    onOpenUserProfile: (String) -> Unit,
    onOpenDirectChat: (String) -> Unit,
    onOpenGroupChat: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val postsState by viewModel.postsState.collectAsStateWithLifecycle()
    val usersState by viewModel.usersState.collectAsStateWithLifecycle()
    val groupsState by viewModel.groupsState.collectAsStateWithLifecycle()
    val storiesState by viewModel.storiesState.collectAsStateWithLifecycle()
    val verifiedUserIds by viewModel.verifiedUserIds.collectAsStateWithLifecycle()
    val verifiedBadgeColors by viewModel.verifiedBadgeColors.collectAsStateWithLifecycle()
    val likedPostIds by viewModel.likedPostIds.collectAsStateWithLifecycle()
    val savedPostIds by viewModel.savedPostIds.collectAsStateWithLifecycle()
    val followingIds by viewModel.followingIds.collectAsStateWithLifecycle()
    val followerIds by viewModel.followerIds.collectAsStateWithLifecycle()
    val currentProfile by viewModel.currentProfile.collectAsStateWithLifecycle()
    val activeAccountId by viewModel.activeAccountId.collectAsStateWithLifecycle()
    val commentsState by viewModel.activeCommentsState.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()

    var selectedCommentPost by remember { mutableStateOf<Post?>(null) }
    var shareTargetPost by remember { mutableStateOf<Post?>(null) }

    val usersMap = remember(usersState) {
        (usersState as? UiState.Success)?.data?.associateBy { it.userId } ?: emptyMap()
    }
    val storyAuthorIds = remember(storiesState) {
        (storiesState as? UiState.Success)?.data?.map { it.authorId }?.toSet() ?: emptySet()
    }
    val myGroups = remember(groupsState) {
        (groupsState as? UiState.Success)?.data.orEmpty()
    }

    DisposableEffect(Unit) {
        onDispose { SharedAudioPlayer.stop() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        when (val state = postsState) {
            is UiState.Loading -> {
                CircularProgressIndicator(
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            is UiState.Error -> {
                ErrorStateView(
                    message = state.message,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            is UiState.Success -> {
                val reels = state.data
                if (reels.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Movie,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.75f),
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "لا توجد مقاطع ريلز بعد",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "كن أول من يشارك لحظة مميزة لتظهر في الريلز",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.72f),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = onNavigateToCreatePost,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = IgBlue),
                            modifier = Modifier.testTag("reels_empty_create_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إضافة ريلز / منشور", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    val pagerState = rememberPagerState(pageCount = { reels.size })
                    LaunchedEffect(initialPostId, reels.size) {
                        if (!initialPostId.isNullOrBlank()) {
                            val idx = reels.indexOfFirst { it.id == initialPostId }
                            if (idx >= 0 && pagerState.currentPage != idx) {
                                pagerState.scrollToPage(idx)
                            }
                        }
                    }

                    // Auto-play audio track when viewing a PHOTO_AUDIO reel page
                    val currentReel = reels.getOrNull(pagerState.currentPage)
                    LaunchedEffect(currentReel?.id) {
                        SharedAudioPlayer.stop()
                        if (currentReel != null &&
                            currentReel.videoData.isNullOrBlank() &&
                            !currentReel.audioData.isNullOrBlank()
                        ) {
                            SharedAudioPlayer.togglePlay(
                                context = context,
                                key = "reel_aud_${currentReel.id}",
                                audioBase64 = currentReel.audioData,
                                looping = true
                            )
                        }
                    }

                    VerticalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize()
                    ) { page ->
                        val post = reels[page]
                        val isLiked = likedPostIds.contains(post.id)
                        val isSaved = savedPostIds.contains(post.id)
                        val isOwn = post.authorId == activeAccountId
                        val isFollowing = followingIds.contains(post.authorId)
                        val authorVerified = verifiedUserIds.contains(post.authorId) ||
                            (usersMap[post.authorId]?.verified == true) ||
                            (isOwn && currentProfile.verified)

                        ReelPageItem(
                            post = post,
                            isCurrentPage = pagerState.currentPage == page,
                            isLiked = isLiked,
                            isSaved = isSaved,
                            isOwnPost = isOwn,
                            isFollowingAuthor = isFollowing,
                            authorHasStory = storyAuthorIds.contains(post.authorId),
                            authorVerified = authorVerified,
                            authorVerifiedColor = verifiedBadgeColors[post.authorId]
                                ?: usersMap[post.authorId]?.verifiedColor,
                            onLikeClick = { viewModel.toggleLike(post.id) },
                            onSaveClick = { viewModel.toggleSavePost(post.id) },
                            onCommentClick = {
                                selectedCommentPost = post
                                viewModel.setActiveCommentPost(post.id)
                            },
                            onShareClick = { shareTargetPost = post },
                            onAuthorClick = { onOpenUserProfile(post.authorId) },
                            onFollowClick = { viewModel.toggleFollow(post.authorId) },
                            onDeleteClick = { viewModel.deletePost(post.id) }
                        )
                    }
                }
            }
        }

        // Top Reels Overlay Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.58f), Color.Transparent)
                    )
                )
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
            IconButton(
                onClick = onNavigateToCreatePost,
                modifier = Modifier.testTag("reels_create_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "نشر جديد",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }

    // Comments Sheet
    val activePost = selectedCommentPost
    if (activePost != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var commentText by remember { mutableStateOf("") }

        ModalBottomSheet(
            onDismissRequest = {
                selectedCommentPost = null
                viewModel.setActiveCommentPost(null)
            },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = "التعليقات",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(10.dp))

                when (val cState = commentsState) {
                    is UiState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                    is UiState.Error -> ErrorStateView(message = cState.message)
                    is UiState.Success -> {
                        if (cState.data.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "لا توجد تعليقات بعد. كن أول من يعلّق!",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(260.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(cState.data, key = { it.id }) { comment ->
                                    val commentVerified = verifiedUserIds.contains(comment.authorId) ||
                                        (usersMap[comment.authorId]?.verified == true) ||
                                        (comment.authorId == currentProfile.userId && currentProfile.verified)
                                    val openCommentAuthor = {
                                        selectedCommentPost = null
                                        viewModel.setActiveCommentPost(null)
                                        onOpenUserProfile(comment.authorId)
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        UserAvatar(
                                            photoUrl = comment.authorPhotoUrl,
                                            displayName = comment.authorName,
                                            size = 34.dp,
                                            onClick = openCommentAuthor
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .clickable(onClick = openCommentAuthor)
                                                    .padding(vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = comment.authorUsername.ifBlank { comment.authorName },
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                if (commentVerified) {
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    VerifiedBadge(
                                                        size = 13.dp,
                                                        colorKey = verifiedBadgeColors[comment.authorId]
                                                            ?: usersMap[comment.authorId]?.verifiedColor
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = formatRelativeArabicTime(comment.createdAt),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = comment.text,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = commentText,
                        onValueChange = { if (it.length <= 300) commentText = it },
                        placeholder = { Text("أضف تعليقاً...") },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (commentText.isNotBlank() && !isSubmitting) {
                                viewModel.addComment(activePost.id, commentText) {
                                    commentText = ""
                                }
                            }
                        },
                        enabled = commentText.isNotBlank() && !isSubmitting
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "إرسال التعليق",
                            tint = IgBlue
                        )
                    }
                }
            }
        }
    }

    // Share Post Sheet
    val postToShare = shareTargetPost
    if (postToShare != null) {
        ModalBottomSheet(onDismissRequest = { shareTargetPost = null }) {
            var shareSearchQuery by remember(postToShare.id) { mutableStateOf("") }
            val normalizedQuery = shareSearchQuery.trim()
            val mutualIds = remember(followingIds, followerIds) {
                followingIds.intersect(followerIds)
            }
            val mutualUsers = (usersState as? UiState.Success)?.data
                ?.filter { it.userId != activeAccountId && mutualIds.contains(it.userId) }
                .orEmpty()
            val filteredGroups = if (normalizedQuery.isBlank()) {
                myGroups
            } else {
                myGroups.filter { it.name.contains(normalizedQuery, ignoreCase = true) }
            }
            val filteredMutualUsers = if (normalizedQuery.isBlank()) {
                mutualUsers
            } else {
                mutualUsers.filter {
                    it.displayName.contains(normalizedQuery, ignoreCase = true) ||
                        it.username.contains(normalizedQuery, ignoreCase = true)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = "إرسال إلى",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = shareSearchQuery,
                    onValueChange = { shareSearchQuery = it },
                    placeholder = { Text("ابحث بالاسم أو اسم المستخدم...") },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (shareSearchQuery.isNotEmpty()) {
                            IconButton(onClick = { shareSearchQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "مسح البحث")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reels_share_search_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (mutualUsers.isEmpty() && myGroups.isEmpty()) {
                    Text(
                        text = "يمكنك إرسال الريلز فقط للأشخاص الذين تتابعهم ويتابعونك (أو لمجموعاتك).",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else if (filteredMutualUsers.isEmpty() && filteredGroups.isEmpty()) {
                    Text(
                        text = "لا توجد نتائج مطابقة للبحث",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.height(300.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (filteredGroups.isNotEmpty()) {
                            item(key = "share_groups_header") {
                                Text(
                                    text = "المجموعات الخاصة",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            items(filteredGroups, key = { "grp_${it.id}" }) { group ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            shareTargetPost = null
                                            viewModel.sharePostToGroup(group, postToShare) { gid ->
                                                onOpenGroupChat(gid)
                                            }
                                        }
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    UserAvatar(
                                        photoUrl = group.photoUrl,
                                        displayName = group.name,
                                        size = 42.dp
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.Group, contentDescription = null, modifier = Modifier.size(14.dp), tint = IgBlue)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(group.name, fontWeight = FontWeight.Bold)
                                        }
                                        Text(
                                            text = "${group.memberIds.size} أعضاء",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            shareTargetPost = null
                                            viewModel.sharePostToGroup(group, postToShare) { gid ->
                                                onOpenGroupChat(gid)
                                            }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = IgBlue)
                                    ) {
                                        Text("إرسال", color = Color.White)
                                    }
                                }
                            }
                            if (filteredMutualUsers.isNotEmpty()) {
                                item(key = "share_users_header") {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                    Text(
                                        text = "الأصدقاء المتبادلون",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 6.dp)
                                    )
                                }
                            }
                        }

                        items(filteredMutualUsers, key = { it.userId }) { user ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        shareTargetPost = null
                                        viewModel.sharePostToDirectChat(user, postToShare) { chatId ->
                                            onOpenDirectChat(chatId)
                                        }
                                    }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                UserAvatar(
                                    photoUrl = user.photoUrl,
                                    displayName = user.displayName,
                                    size = 42.dp,
                                    onClick = {
                                        shareTargetPost = null
                                        onOpenUserProfile(user.userId)
                                    }
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            shareTargetPost = null
                                            onOpenUserProfile(user.userId)
                                        }
                                        .padding(vertical = 2.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(user.displayName, fontWeight = FontWeight.Bold)
                                        if (user.verified || verifiedUserIds.contains(user.userId)) {
                                            Spacer(modifier = Modifier.width(4.dp))
                                            VerifiedBadge(
                                                size = 14.dp,
                                                colorKey = verifiedBadgeColors[user.userId] ?: user.verifiedColor
                                            )
                                        }
                                    }
                                    Text(
                                        "@${user.username}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Button(
                                    onClick = {
                                        shareTargetPost = null
                                        viewModel.sharePostToDirectChat(user, postToShare) { chatId ->
                                            onOpenDirectChat(chatId)
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = IgBlue)
                                ) {
                                    Text("إرسال", color = Color.White)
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
private fun ReelPageItem(
    post: Post,
    isCurrentPage: Boolean,
    isLiked: Boolean,
    isSaved: Boolean,
    isOwnPost: Boolean,
    isFollowingAuthor: Boolean,
    authorHasStory: Boolean,
    authorVerified: Boolean,
    authorVerifiedColor: String? = null,
    onLikeClick: () -> Unit,
    onSaveClick: () -> Unit,
    onCommentClick: () -> Unit,
    onShareClick: () -> Unit,
    onAuthorClick: () -> Unit,
    onFollowClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    var showDoubleTapHeart by remember { mutableStateOf(false) }
    var isMuted by remember(post.id) { mutableStateOf(false) }
    var isPaused by remember(post.id) { mutableStateOf(false) }

    LaunchedEffect(showDoubleTapHeart) {
        if (showDoubleTapHeart) {
            delay(650L)
            showDoubleTapHeart = false
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(post.id, isLiked) {
                    detectTapGestures(
                        onDoubleTap = {
                            showDoubleTapHeart = true
                            if (!isLiked) onLikeClick()
                        },
                        onTap = {
                            if (!post.videoData.isNullOrBlank()) {
                                isPaused = !isPaused
                            }
                        }
                    )
                }
        ) {
            if (!post.videoData.isNullOrBlank()) {
                VideoReelSurfacePlayer(
                    videoKey = "reel_${post.id}",
                    videoBase64 = post.videoData,
                    isActive = isCurrentPage && !isPaused,
                    isMuted = isMuted,
                    onToggleMute = null,
                    showMuteBadge = false,
                    modifier = Modifier.fillMaxSize()
                )
                if (isPaused) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "تشغيل",
                        tint = Color.White.copy(alpha = 0.88f),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(72.dp)
                            .background(Color.Black.copy(alpha = 0.45f), CircleShape)
                            .padding(14.dp)
                    )
                }
            } else if (!post.imageData.isNullOrBlank()) {
                EncodedPhotoImage(
                    imageData = post.imageData,
                    contentDescription = post.caption.ifBlank { "ريلز من ${post.authorName}" },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                val baseColor = parseHexColor(post.accentHex, IgMagenta)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(baseColor, baseColor.copy(alpha = 0.65f), Color(0xFF0E0E10))
                            )
                        )
                        .padding(horizontal = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = post.caption,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Subtle Bottom Readability Scrim
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                    )
                )
        )

        AnimatedVisibility(
            visible = showDoubleTapHeart,
            enter = scaleIn(initialScale = 0.4f) + fadeIn(),
            exit = scaleOut(targetScale = 1.3f) + fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.92f),
                modifier = Modifier.size(96.dp)
            )
        }

        // Bottom Content Row: Author & Caption on Start, Vertical Action Rail on End
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 14.dp, vertical = 18.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onAuthorClick)
                            .padding(horizontal = 4.dp, vertical = 6.dp)
                            .testTag("reel_author_${post.id}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UserAvatar(
                            photoUrl = post.authorPhotoUrl,
                            displayName = post.authorName,
                            size = 40.dp,
                            hasStoryRing = authorHasStory,
                            onClick = onAuthorClick
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f, fill = false)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = post.authorUsername.ifBlank { post.authorName },
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (authorVerified) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    VerifiedBadge(size = 15.dp, colorKey = authorVerifiedColor)
                                }
                            }
                            if (post.authorName.isNotBlank() && post.authorName != post.authorUsername) {
                                Text(
                                    text = post.authorName,
                                    color = Color.White.copy(alpha = 0.8f),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    if (!isOwnPost) {
                        Spacer(modifier = Modifier.width(10.dp))
                        OutlinedButton(
                            onClick = onFollowClick,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            shape = RoundedCornerShape(8.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.8f)),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Text(
                                text = if (isFollowingAuthor) "تتابعه" else "متابعة",
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if ((!post.imageData.isNullOrBlank() || !post.videoData.isNullOrBlank()) && post.caption.isNotBlank()) {
                    Text(
                        text = post.caption,
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = formatRelativeArabicTime(post.createdAt),
                    color = Color.White.copy(alpha = 0.72f),
                    style = MaterialTheme.typography.labelSmall
                )
            }

            // Right/End Vertical Reels Action Bar
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!post.videoData.isNullOrBlank()) {
                    ReelActionButton(
                        icon = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        label = if (isMuted) "صامت" else "صوت",
                        tint = Color.White,
                        contentDescription = "تبديل الصوت",
                        onClick = { isMuted = !isMuted }
                    )
                }
                ReelActionButton(
                    icon = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    label = "${post.likesCount}",
                    tint = if (isLiked) IgHeartRed else Color.White,
                    contentDescription = "إعجاب",
                    onClick = onLikeClick
                )
                ReelActionButton(
                    icon = Icons.Outlined.ChatBubbleOutline,
                    label = "${post.commentsCount}",
                    tint = Color.White,
                    contentDescription = "التعليقات",
                    onClick = onCommentClick
                )
                ReelActionButton(
                    icon = Icons.AutoMirrored.Outlined.Send,
                    label = "مشاركة",
                    tint = Color.White,
                    contentDescription = "مشاركة",
                    onClick = onShareClick
                )
                ReelActionButton(
                    icon = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    label = if (isSaved) "محفوظ" else "حفظ",
                    tint = Color.White,
                    contentDescription = "حفظ",
                    onClick = onSaveClick
                )
                if (isOwnPost) {
                    IconButton(onClick = onDeleteClick) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "حذف",
                            tint = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReelActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    contentDescription: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(28.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = Color.White,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold
        )
    }
}
