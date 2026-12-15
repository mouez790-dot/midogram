package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Post
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.MainViewModel
import com.example.ui.components.EncodedPhotoImage
import com.example.ui.components.ErrorStateView
import com.example.ui.components.PostCard
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.parseHexColor
import com.example.ui.theme.IgBlue
import com.example.ui.theme.IgMagenta

@Composable
fun ExploreScreen(
    viewModel: MainViewModel,
    onOpenUserProfile: (String) -> Unit,
    onOpenDirectChatWithUser: (UserProfile) -> Unit
) {
    val currentProfile by viewModel.currentProfile.collectAsStateWithLifecycle()
    val activeAccountId by viewModel.activeAccountId.collectAsStateWithLifecycle()
    val verifiedUserIds by viewModel.verifiedUserIds.collectAsStateWithLifecycle()
    val verifiedBadgeColors by viewModel.verifiedBadgeColors.collectAsStateWithLifecycle()
    val usersState by viewModel.usersState.collectAsStateWithLifecycle()
    val postsState by viewModel.postsState.collectAsStateWithLifecycle()
    val storiesState by viewModel.storiesState.collectAsStateWithLifecycle()
    val followingIds by viewModel.followingIds.collectAsStateWithLifecycle()
    val likedPostIds by viewModel.likedPostIds.collectAsStateWithLifecycle()
    val savedPostIds by viewModel.savedPostIds.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var previewPost by remember { mutableStateOf<Post?>(null) }

    val usersMap = remember(usersState) {
        (usersState as? UiState.Success)?.data?.associateBy { it.userId } ?: emptyMap()
    }
    val storyAuthorIds = remember(storiesState) {
        (storiesState as? UiState.Success)?.data?.map { it.authorId }?.toSet() ?: emptySet()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Instagram Explore Search Pill Header
        Surface(color = MaterialTheme.colorScheme.background) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "بحث...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onBackground
                                    ),
                                    cursorBrush = SolidColor(IgBlue),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("explore_search_input")
                                )
                            }
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "مسح البحث",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            item(key = "people_header") {
                Text(
                    text = "اكتشف أشخاصاً",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }

            when (val uState = usersState) {
                is UiState.Loading -> {
                    item(key = "users_loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(26.dp))
                        }
                    }
                }
                is UiState.Error -> {
                    item(key = "users_error") {
                        ErrorStateView(message = uState.message)
                    }
                }
                is UiState.Success -> {
                    val query = searchQuery.trim().lowercase()
                    val otherUsers = uState.data
                        .filter { it.userId != activeAccountId }
                        .filter {
                            query.isEmpty() ||
                                it.displayName.lowercase().contains(query) ||
                                it.username.lowercase().contains(query)
                        }

                    if (otherUsers.isEmpty()) {
                        item(key = "users_empty") {
                            Text(
                                text = "سيظهر الأعضاء الآخرون هنا فور انضمامهم لتطبيق midogram",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    } else {
                        item(key = "users_horizontal_strip") {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(otherUsers, key = { it.userId }) { user ->
                                    val isFollowing = followingIds.contains(user.userId)
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline),
                                        modifier = Modifier
                                            .width(152.dp)
                                            .clickable { onOpenUserProfile(user.userId) }
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Box(modifier = Modifier.fillMaxWidth()) {
                                                IconButton(
                                                    onClick = { onOpenDirectChatWithUser(user) },
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .size(32.dp)
                                                        .testTag("explore_chat_${user.userId}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Outlined.Send,
                                                        contentDescription = "مراسلة",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.Center)
                                                        .padding(top = 6.dp)
                                                ) {
                                                    UserAvatar(
                                                        photoUrl = user.photoUrl,
                                                        displayName = user.displayName,
                                                        size = 58.dp,
                                                        hasStoryRing = storyAuthorIds.contains(user.userId)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                Text(
                                                    text = user.displayName,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = TextAlign.Center,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                if (user.verified || verifiedUserIds.contains(user.userId)) {
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    VerifiedBadge(
                                                        size = 14.dp,
                                                        colorKey = verifiedBadgeColors[user.userId] ?: user.verifiedColor
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "@${user.username}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Button(
                                                onClick = { viewModel.toggleFollow(user.userId) },
                                                shape = RoundedCornerShape(8.dp),
                                                colors = if (isFollowing) {
                                                    ButtonDefaults.buttonColors(
                                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                                        contentColor = MaterialTheme.colorScheme.onBackground
                                                    )
                                                } else {
                                                    ButtonDefaults.buttonColors(
                                                        containerColor = IgBlue,
                                                        contentColor = Color.White
                                                    )
                                                },
                                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(34.dp)
                                            ) {
                                                Text(
                                                    text = if (isFollowing) "تتابعه" else "متابعة",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                    }
                }
            }

            item(key = "gallery_header") {
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            }

            val posts = (postsState as? UiState.Success)?.data.orEmpty()
                .filter {
                    val q = searchQuery.trim().lowercase()
                    q.isEmpty() ||
                        it.caption.lowercase().contains(q) ||
                        it.authorName.lowercase().contains(q) ||
                        it.authorUsername.lowercase().contains(q)
                }

            val chunkedPosts = posts.chunked(3)
            items(chunkedPosts, key = { row -> row.joinToString("_") { it.id } }) { rowPosts ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 1.5.dp),
                    horizontalArrangement = Arrangement.spacedBy(1.5.dp)
                ) {
                    rowPosts.forEach { post ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clickable { previewPost = post }
                        ) {
                            if (!post.imageData.isNullOrBlank()) {
                                EncodedPhotoImage(
                                    imageData = post.imageData,
                                    contentDescription = post.caption,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                val bg = parseHexColor(post.accentHex, IgMagenta)
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Brush.linearGradient(listOf(bg, bg.copy(alpha = 0.72f))))
                                        .padding(8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = post.caption,
                                        color = Color.White,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                            if (!post.videoData.isNullOrBlank() || !post.audioData.isNullOrBlank()) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.58f),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(5.dp)
                                ) {
                                    Icon(
                                        imageVector = if (!post.videoData.isNullOrBlank()) Icons.Filled.Movie else Icons.Filled.MusicNote,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.padding(4.dp).size(13.dp)
                                    )
                                }
                            }
                        }
                    }
                    repeat(3 - rowPosts.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }

    val selected = previewPost
    if (selected != null) {
        Dialog(onDismissRequest = { previewPost = null }) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.background
            ) {
                PostCard(
                    post = selected,
                    isLiked = likedPostIds.contains(selected.id),
                    isSaved = savedPostIds.contains(selected.id),
                    isOwnPost = selected.authorId == activeAccountId,
                    isFollowingAuthor = followingIds.contains(selected.authorId),
                    authorHasStory = storyAuthorIds.contains(selected.authorId),
                    authorVerified = verifiedUserIds.contains(selected.authorId) ||
                        (usersMap[selected.authorId]?.verified == true) ||
                        (selected.authorId == currentProfile.userId && currentProfile.verified),
                    authorVerifiedColor = verifiedBadgeColors[selected.authorId]
                        ?: usersMap[selected.authorId]?.verifiedColor,
                    onLikeClick = { viewModel.toggleLike(selected.id) },
                    onSaveClick = { viewModel.toggleSavePost(selected.id) },
                    onCommentClick = { previewPost = null },
                    onAuthorClick = {
                        previewPost = null
                        onOpenUserProfile(selected.authorId)
                    },
                    onFollowClick = { viewModel.toggleFollow(selected.authorId) },
                    onMessageAuthorClick = {
                        previewPost = null
                        onOpenDirectChatWithUser(
                            UserProfile(
                                id = selected.authorId,
                                userId = selected.authorId,
                                username = selected.authorUsername,
                                displayName = selected.authorName,
                                photoUrl = selected.authorPhotoUrl
                            )
                        )
                    },
                    onDeleteClick = {
                        viewModel.deletePost(selected.id)
                        previewPost = null
                    }
                )
            }
        }
    }
}
