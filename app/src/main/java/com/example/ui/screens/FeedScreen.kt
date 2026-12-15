package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.Post
import com.example.data.model.Story
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.MainViewModel
import com.example.ui.components.EncodedPhotoImage
import com.example.ui.components.ErrorStateView
import com.example.ui.components.PostCard
import com.example.ui.components.StoryBubbleItem
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.formatRelativeArabicTime
import com.example.ui.components.parseHexColor
import com.example.ui.theme.AppleHelloScriptFontFamily
import com.example.ui.theme.IgBlue
import com.example.ui.theme.IgHeartRed
import com.example.ui.theme.IgMagenta
import com.example.ui.theme.StoryRingColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
    viewModel: MainViewModel,
    onNavigateToCreatePost: () -> Unit,
    onNavigateToCreateStory: () -> Unit,
    onNavigateToChats: () -> Unit,
    onOpenUserProfile: (String) -> Unit,
    onOpenDirectChat: (String) -> Unit,
    onOpenDirectChatWithUser: (UserProfile) -> Unit,
    onOpenGroupChat: (String) -> Unit = {},
    onOpenReel: (String) -> Unit = {},
    onStartLiveBroadcast: () -> Unit = {},
    onOpenLiveStream: (String) -> Unit = {}
) {
    val postsState by viewModel.postsState.collectAsStateWithLifecycle()
    val storiesState by viewModel.storiesState.collectAsStateWithLifecycle()
    val liveStreamsState by viewModel.activeLiveStreamsState.collectAsStateWithLifecycle()
    val usersState by viewModel.usersState.collectAsStateWithLifecycle()
    val groupsState by viewModel.groupsState.collectAsStateWithLifecycle()
    val likedPostIds by viewModel.likedPostIds.collectAsStateWithLifecycle()
    val likedStoryIds by viewModel.likedStoryIds.collectAsStateWithLifecycle()
    val savedPostIds by viewModel.savedPostIds.collectAsStateWithLifecycle()
    val followingIds by viewModel.followingIds.collectAsStateWithLifecycle()
    val followerIds by viewModel.followerIds.collectAsStateWithLifecycle()
    val currentProfile by viewModel.currentProfile.collectAsStateWithLifecycle()
    val activeAccountId by viewModel.activeAccountId.collectAsStateWithLifecycle()
    val verifiedUserIds by viewModel.verifiedUserIds.collectAsStateWithLifecycle()
    val verifiedBadgeColors by viewModel.verifiedBadgeColors.collectAsStateWithLifecycle()
    val commentsState by viewModel.activeCommentsState.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()

    var selectedCommentPost by remember { mutableStateOf<Post?>(null) }
    var shareTargetPost by remember { mutableStateOf<Post?>(null) }
    var selectedStoryId by remember { mutableStateOf<String?>(null) }
    var showActivitySheet by remember { mutableStateOf(false) }

    val usersMap = remember(usersState) {
        (usersState as? UiState.Success)?.data?.associateBy { it.userId } ?: emptyMap()
    }
    val storiesList = remember(storiesState) {
        (storiesState as? UiState.Success)?.data.orEmpty()
    }
    val storyAuthorIds = remember(storiesList) {
        storiesList.map { it.authorId }.toSet()
    }
    val activeLiveStreams = remember(liveStreamsState) {
        (liveStreamsState as? UiState.Success)?.data?.filter { it.liveActive }.orEmpty()
    }
    val myGroups = remember(groupsState) {
        (groupsState as? UiState.Success)?.data.orEmpty()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Instagram Top Header Bar
        Surface(color = MaterialTheme.colorScheme.background) {
            Column {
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
                        ),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    IconButton(
                        onClick = onStartLiveBroadcast,
                        modifier = Modifier.testTag("feed_go_live_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.RadioButtonChecked,
                            contentDescription = "بدء بث مباشر",
                            tint = IgHeartRed,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    IconButton(
                        onClick = onNavigateToCreatePost,
                        modifier = Modifier.testTag("feed_create_post_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "نشر جديد",
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    IconButton(
                        onClick = { showActivitySheet = true },
                        modifier = Modifier.testTag("feed_activity_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FavoriteBorder,
                            contentDescription = "الإشعارات والنشاط"
                        )
                    }
                    IconButton(
                        onClick = onNavigateToChats,
                        modifier = Modifier.testTag("feed_open_chats_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Send,
                            contentDescription = "الرسائل المباشرة"
                        )
                    }
                }
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            }
        }

        // Feed + Stories + Active Live Streams Scroll
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            // Stories & Active Live Broadcasts Strip
            item(key = "stories_strip") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item(key = "add_story") {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(78.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(onClick = onNavigateToCreateStory)
                                    .padding(vertical = 4.dp)
                                    .testTag("add_story_button")
                            ) {
                                Box(contentAlignment = Alignment.BottomEnd) {
                                    UserAvatar(
                                        photoUrl = currentProfile.photoUrl,
                                        displayName = currentProfile.displayName,
                                        size = 64.dp
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(IgBlue)
                                            .border(2.dp, MaterialTheme.colorScheme.background, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Add,
                                            contentDescription = "إضافة قصة",
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(5.dp))
                                Text(
                                    text = stringResource(R.string.stories_add),
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        items(activeLiveStreams, key = { "live_${it.id}" }) { live ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(78.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onOpenLiveStream(live.id) }
                                    .padding(vertical = 4.dp)
                                    .testTag("live_bubble_${live.id}")
                            ) {
                                Box(contentAlignment = Alignment.BottomCenter) {
                                    Box(
                                        modifier = Modifier
                                            .size(70.dp)
                                            .clip(CircleShape)
                                            .border(2.5.dp, IgHeartRed, CircleShape)
                                            .padding(4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        UserAvatar(
                                            photoUrl = live.hostPhotoUrl,
                                            displayName = live.hostName,
                                            size = 60.dp
                                        )
                                    }
                                    Surface(
                                        color = IgHeartRed,
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.border(1.5.dp, MaterialTheme.colorScheme.background, RoundedCornerShape(6.dp))
                                    ) {
                                        Text(
                                            text = "مباشر",
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(5.dp))
                                Text(
                                    text = live.hostUsername.ifBlank { live.hostName },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = IgHeartRed,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        items(storiesList, key = { it.id }) { story ->
                            val storyVerified = verifiedUserIds.contains(story.authorId) ||
                                (usersMap[story.authorId]?.verified == true) ||
                                (story.authorId == currentProfile.userId && currentProfile.verified)
                            StoryBubbleItem(
                                story = story,
                                authorVerified = storyVerified,
                                authorVerifiedColor = verifiedBadgeColors[story.authorId]
                                    ?: usersMap[story.authorId]?.verifiedColor,
                                onClick = { selectedStoryId = story.id }
                            )
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                }
            }

            when (val state = postsState) {
                is UiState.Loading -> {
                    item(key = "feed_loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }

                is UiState.Error -> {
                    item(key = "feed_error") {
                        ErrorStateView(message = state.message)
                    }
                }

                is UiState.Success -> {
                    if (state.data.isEmpty()) {
                        item(key = "feed_empty") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_empty_feed_1796752662306),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(180.dp)
                                        .clip(RoundedCornerShape(24.dp))
                                )
                                Spacer(modifier = Modifier.height(18.dp))
                                Text(
                                    text = stringResource(R.string.empty_feed_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = stringResource(R.string.empty_feed_subtitle),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(18.dp))
                                Button(
                                    onClick = onNavigateToCreatePost,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = IgBlue),
                                    modifier = Modifier.testTag("empty_create_post_button")
                                ) {
                                    Text("مشاركة أول صورة", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        items(state.data, key = { it.id }) { post ->
                            val isLiked = likedPostIds.contains(post.id)
                            val isSaved = savedPostIds.contains(post.id)
                            val isOwn = post.authorId == activeAccountId
                            val isVerifiedAuthor = verifiedUserIds.contains(post.authorId) ||
                                (usersMap[post.authorId]?.verified == true) ||
                                (isOwn && currentProfile.verified)
                            PostCard(
                                post = post,
                                isLiked = isLiked,
                                isSaved = isSaved,
                                isOwnPost = isOwn,
                                isFollowingAuthor = followingIds.contains(post.authorId),
                                authorHasStory = storyAuthorIds.contains(post.authorId),
                                authorVerified = isVerifiedAuthor,
                                authorVerifiedColor = verifiedBadgeColors[post.authorId]
                                    ?: usersMap[post.authorId]?.verifiedColor,
                                onLikeClick = { viewModel.toggleLike(post.id) },
                                onSaveClick = { viewModel.toggleSavePost(post.id) },
                                onCommentClick = {
                                    selectedCommentPost = post
                                    viewModel.setActiveCommentPost(post.id)
                                },
                                onAuthorClick = { onOpenUserProfile(post.authorId) },
                                onFollowClick = { viewModel.toggleFollow(post.authorId) },
                                onMessageAuthorClick = { shareTargetPost = post },
                                onDeleteClick = { viewModel.deletePost(post.id) },
                                onOpenReel = { onOpenReel(post.id) }
                            )
                        }
                    }
                }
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
                                                val commentVerified = verifiedUserIds.contains(comment.authorId) ||
                                                    (usersMap[comment.authorId]?.verified == true) ||
                                                    (comment.authorId == currentProfile.userId && currentProfile.verified)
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
                        modifier = Modifier
                            .weight(1f)
                            .testTag("comment_input")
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
                        enabled = commentText.isNotBlank() && !isSubmitting,
                        modifier = Modifier.testTag("send_comment_button")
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

    // Share Post to Direct Message Sheet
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
                        .testTag("feed_share_search_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (mutualUsers.isEmpty() && myGroups.isEmpty()) {
                    Text(
                        text = "يمكنك إرسال الريلز والمنشورات فقط للأشخاص الذين تتابعهم ويتابعونك (أو لمجموعاتك).",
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
                            item(key = "feed_share_groups_header") {
                                Text(
                                    text = "المجموعات الخاصة",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            items(filteredGroups, key = { "fgrp_${it.id}" }) { group ->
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
                                        size = 44.dp
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.Group, contentDescription = null, modifier = Modifier.size(14.dp), tint = IgBlue)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(group.name, fontWeight = FontWeight.Bold)
                                        }
                                        Text(
                                            "${group.memberIds.size} أعضاء",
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
                                item(key = "feed_share_users_header") {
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
                                    size = 44.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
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

    // Instagram Activity / Notifications Sheet
    if (showActivitySheet) {
        ModalBottomSheet(onDismissRequest = { showActivitySheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text(
                    text = "النشاطات",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))
                val followers = followerIds.mapNotNull { usersMap[it] }
                val ownPosts = (postsState as? UiState.Success)?.data
                    ?.filter { it.authorId == activeAccountId && (it.likesCount > 0 || it.commentsCount > 0) }
                    .orEmpty()

                if (followers.isEmpty() && ownPosts.isEmpty()) {
                    Text(
                        text = "ستظهر هنا المتابعات والتفاعلات الجديدة على منشوراتك.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.height(300.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(followers, key = { "f_${it.userId}" }) { follower ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showActivitySheet = false
                                        onOpenUserProfile(follower.userId)
                                    }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                UserAvatar(
                                    photoUrl = follower.photoUrl,
                                    displayName = follower.displayName,
                                    size = 42.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "بدأ @${follower.username}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (follower.verified || verifiedUserIds.contains(follower.userId)) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        VerifiedBadge(
                                            size = 13.dp,
                                            colorKey = verifiedBadgeColors[follower.userId] ?: follower.verifiedColor
                                        )
                                    }
                                    Text(
                                        text = " بمتابعتك",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }
                        items(ownPosts, key = { "p_${it.id}" }) { post ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.FavoriteBorder,
                                    contentDescription = null,
                                    tint = IgMagenta
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "حصد منشورك ${post.likesCount} إعجاب و ${post.commentsCount} تعليق",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Instagram-Style Fullscreen Story Viewer with Like ❤️ + Quick Reply Bar
    val viewingStory = selectedStoryId?.let { id -> storiesList.firstOrNull { it.id == id } }
    if (viewingStory != null) {
        var storyReply by remember(viewingStory.id) { mutableStateOf("") }
        val isStoryLiked = likedStoryIds.contains(viewingStory.id)

        Dialog(
            onDismissRequest = { selectedStoryId = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            val bg = parseHexColor(viewingStory.accentHex, IgMagenta)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(listOf(bg, Color(0xFF141414), Color.Black))
                    )
                    .padding(16.dp)
            ) {
                if (!viewingStory.imageData.isNullOrBlank()) {
                    EncodedPhotoImage(
                        imageData = viewingStory.imageData,
                        contentDescription = viewingStory.caption,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 72.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                }

                // Top Story Progress & Author Header
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(top = 18.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { 1f },
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.3f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(50))
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    selectedStoryId = null
                                    onOpenUserProfile(viewingStory.authorId)
                                }
                                .padding(vertical = 4.dp, horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            UserAvatar(
                                photoUrl = viewingStory.authorPhotoUrl,
                                displayName = viewingStory.authorName,
                                size = 38.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                val viewerVerified = verifiedUserIds.contains(viewingStory.authorId) ||
                                    (usersMap[viewingStory.authorId]?.verified == true) ||
                                    (viewingStory.authorId == currentProfile.userId && currentProfile.verified)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = viewingStory.authorUsername.ifBlank { viewingStory.authorName },
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (viewerVerified) {
                                        Spacer(modifier = Modifier.width(5.dp))
                                        VerifiedBadge(
                                            size = 14.dp,
                                            colorKey = verifiedBadgeColors[viewingStory.authorId]
                                                ?: usersMap[viewingStory.authorId]?.verifiedColor
                                        )
                                    }
                                }
                                Text(
                                    text = formatRelativeArabicTime(viewingStory.createdAt),
                                    color = Color.White.copy(alpha = 0.78f),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                        if (viewingStory.authorId == activeAccountId) {
                            IconButton(onClick = {
                                viewModel.deleteStory(viewingStory.id)
                                selectedStoryId = null
                            }) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "حذف القصة",
                                    tint = Color.White
                                )
                            }
                        }
                        IconButton(onClick = { selectedStoryId = null }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "إغلاق",
                                tint = Color.White
                            )
                        }
                    }
                }

                // Bottom Caption + Story Like Heart + Direct Reply Input
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (viewingStory.caption.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.Black.copy(alpha = 0.5f)
                        ) {
                            Text(
                                text = viewingStory.caption,
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (viewingStory.authorId != activeAccountId) {
                            OutlinedTextField(
                                value = storyReply,
                                onValueChange = { if (it.length <= 300) storyReply = it },
                                placeholder = { Text("أرسل رسالة...", color = Color.White.copy(alpha = 0.75f)) },
                                singleLine = true,
                                shape = RoundedCornerShape(50),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = Color.White,
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.6f)
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            IconButton(
                                onClick = {
                                    val target = usersMap[viewingStory.authorId] ?: UserProfile(
                                        id = viewingStory.authorId,
                                        userId = viewingStory.authorId,
                                        username = viewingStory.authorUsername,
                                        displayName = viewingStory.authorName,
                                        photoUrl = viewingStory.authorPhotoUrl
                                    )
                                    val replyText = storyReply.trim().ifBlank { "رد على قصتك" }
                                    selectedStoryId = null
                                    viewModel.openDirectChatWith(target) { chatId ->
                                        viewModel.sendDirectMessage(
                                            chatId = chatId,
                                            participantIds = listOf(activeAccountId, target.userId).sorted(),
                                            text = replyText,
                                            onSent = { onOpenDirectChat(chatId) }
                                        )
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "إرسال رد",
                                    tint = Color.White
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }

                        // Story Like Button + Likes Count
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = if (isStoryLiked) 0.22f else 0.14f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { viewModel.toggleStoryLike(viewingStory.id) }
                                .testTag("story_like_button_${viewingStory.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (isStoryLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = if (isStoryLiked) "إلغاء الإعجاب بالقصة" else "إعجاب بالقصة",
                                    tint = if (isStoryLiked) IgHeartRed else Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = "${viewingStory.likesCount}",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
