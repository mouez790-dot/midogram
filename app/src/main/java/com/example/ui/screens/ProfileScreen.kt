package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ImageEncodingHelper
import com.example.data.model.Post
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.MainViewModel
import com.example.ui.components.BadgeColorPickerSheet
import com.example.ui.components.EncodedPhotoImage
import com.example.ui.components.FullscreenZoomableImageDialog
import com.example.ui.components.PostCard
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.parseHexColor
import com.example.ui.theme.IgBlue
import com.example.ui.theme.IgHeartRed
import com.example.ui.theme.IgMagenta
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

private enum class FollowListType {
    FOLLOWERS,
    FOLLOWING
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: MainViewModel,
    targetUserId: String? = null,
    initialTab: Int = 0,
    onBack: (() -> Unit)? = null,
    onOpenSettings: () -> Unit = {},
    onOpenUserProfile: (String) -> Unit = {},
    onOpenDirectChatWithUser: (UserProfile) -> Unit
) {
    if (onBack != null) {
        BackHandler(onBack = onBack)
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val currentProfile by viewModel.currentProfile.collectAsStateWithLifecycle()
    val activeAccountId by viewModel.activeAccountId.collectAsStateWithLifecycle()
    val isDeveloper by viewModel.isDeveloper.collectAsStateWithLifecycle()
    val developerUsersState by viewModel.developerUsersState.collectAsStateWithLifecycle()
    val verifiedUserIds by viewModel.verifiedUserIds.collectAsStateWithLifecycle()
    val verifiedBadgeColors by viewModel.verifiedBadgeColors.collectAsStateWithLifecycle()
    val usersState by viewModel.usersState.collectAsStateWithLifecycle()
    val postsState by viewModel.postsState.collectAsStateWithLifecycle()
    val storiesState by viewModel.storiesState.collectAsStateWithLifecycle()
    val followingIds by viewModel.followingIds.collectAsStateWithLifecycle()
    val blockedByMeIds by viewModel.blockedByMeIds.collectAsStateWithLifecycle()
    val blockedMeIds by viewModel.blockedMeIds.collectAsStateWithLifecycle()
    val likedPostIds by viewModel.likedPostIds.collectAsStateWithLifecycle()
    val savedPostIds by viewModel.savedPostIds.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()

    val effectiveUserId = targetUserId ?: activeAccountId
    val isOwnProfile = effectiveUserId == activeAccountId

    val observedTargetProfile by remember(effectiveUserId, isOwnProfile) {
        if (isOwnProfile) {
            flowOf<UserProfile?>(null)
        } else {
            viewModel.observeProfileById(effectiveUserId)
        }
    }.collectAsStateWithLifecycle(initialValue = null)

    val targetFollowerIds by remember(effectiveUserId) {
        viewModel.observeFollowerIdsOf(effectiveUserId)
    }.collectAsStateWithLifecycle(initialValue = emptySet())

    val targetFollowingIds by remember(effectiveUserId) {
        viewModel.observeFollowingIdsOf(effectiveUserId)
    }.collectAsStateWithLifecycle(initialValue = emptySet())

    val usersMap = remember(usersState) {
        (usersState as? UiState.Success)?.data?.associateBy { it.userId } ?: emptyMap()
    }
    val devUsersMap = remember(developerUsersState) {
        (developerUsersState as? UiState.Success)?.data?.associateBy { it.userId } ?: emptyMap()
    }
    val resolvedUsersMap = remember(usersMap, devUsersMap, currentProfile) {
        devUsersMap + usersMap + (currentProfile.userId to currentProfile)
    }

    val profile = if (isOwnProfile) {
        currentProfile
    } else {
        observedTargetProfile
            ?: resolvedUsersMap[effectiveUserId]
            ?: UserProfile(id = effectiveUserId, userId = effectiveUserId, displayName = "مستخدم midogram", username = "user")
    }
    val isProfileVerified = profile.verified || verifiedUserIds.contains(effectiveUserId)
    val profileBadgeColor = verifiedBadgeColors[effectiveUserId] ?: profile.verifiedColor
    val isBlockedByMe = !isOwnProfile && blockedByMeIds.contains(effectiveUserId)
    val isBlockedByOther = !isOwnProfile && blockedMeIds.contains(effectiveUserId)

    val allPosts = remember(postsState) {
        (postsState as? UiState.Success)?.data.orEmpty()
    }
    val userPosts = remember(allPosts, effectiveUserId) {
        allPosts.filter { it.authorId == effectiveUserId }
    }
    val savedPosts = remember(allPosts, savedPostIds) {
        allPosts.filter { savedPostIds.contains(it.id) }
    }
    val storyAuthorIds = remember(storiesState) {
        (storiesState as? UiState.Success)?.data?.map { it.authorId }?.toSet() ?: emptySet()
    }

    var selectedTab by remember(initialTab) { mutableIntStateOf(if (isOwnProfile) initialTab else 0) }
    LaunchedEffect(initialTab, isOwnProfile) {
        if (isOwnProfile && initialTab in 0..1) {
            selectedTab = initialTab
        }
    }

    var showEditDialog by remember { mutableStateOf(false) }
    var selectedPost by remember { mutableStateOf<Post?>(null) }
    var isUpdatingPhoto by remember { mutableStateOf(false) }
    var pendingDialogPhotoUrl by remember(showEditDialog) { mutableStateOf(profile.photoUrl) }
    var photoChangedInDialog by remember(showEditDialog) { mutableStateOf(false) }
    var activeFollowSheet by remember { mutableStateOf<FollowListType?>(null) }
    var showProfileMoreMenu by remember { mutableStateOf(false) }
    var showBlockConfirmDialog by remember { mutableStateOf(false) }
    var showBanConfirmDialog by remember { mutableStateOf(false) }
    var showBadgePickerSheet by remember { mutableStateOf(false) }
    var showExpandedAvatar by remember { mutableStateOf(false) }

    val directAvatarPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri: Uri? ->
            if (uri != null) {
                isUpdatingPhoto = true
                scope.launch {
                    val result = ImageEncodingHelper.encodeAvatarToBase64(context, uri)
                    isUpdatingPhoto = false
                    result.onSuccess { encoded ->
                        viewModel.updateProfilePhoto(encoded)
                    }
                }
            }
        }
    )

    val dialogAvatarPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri: Uri? ->
            if (uri != null) {
                isUpdatingPhoto = true
                scope.launch {
                    val result = ImageEncodingHelper.encodeAvatarToBase64(context, uri)
                    isUpdatingPhoto = false
                    result.onSuccess { encoded ->
                        pendingDialogPhotoUrl = encoded
                        photoChangedInDialog = true
                    }
                }
            }
        }
    )

    val displayedPosts = if (isOwnProfile && selectedTab == 1) savedPosts else userPosts

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Instagram Profile Top Bar
        Surface(color = MaterialTheme.colorScheme.background) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                        }
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = profile.username.ifBlank { profile.displayName },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isProfileVerified) {
                            Spacer(modifier = Modifier.width(6.dp))
                            VerifiedBadge(size = 18.dp, colorKey = profileBadgeColor)
                        }
                    }
                    if (isOwnProfile) {
                        IconButton(
                            onClick = { showEditDialog = true },
                            modifier = Modifier.testTag("edit_profile_button")
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = "تعديل الملف")
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = "الإعدادات وقسم المطور"
                            )
                        }
                    } else {
                        Box {
                            IconButton(
                                onClick = { showProfileMoreMenu = true },
                                modifier = Modifier.testTag("profile_more_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MoreVert,
                                    contentDescription = "خيارات الحساب"
                                )
                            }
                            DropdownMenu(
                                expanded = showProfileMoreMenu,
                                onDismissRequest = { showProfileMoreMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (isBlockedByMe) "إلغاء حظر المستخدم" else "حظر المستخدم",
                                            color = if (isBlockedByMe) IgBlue else IgHeartRed,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Block,
                                            contentDescription = null,
                                            tint = if (isBlockedByMe) IgBlue else IgHeartRed
                                        )
                                    },
                                    onClick = {
                                        showProfileMoreMenu = false
                                        if (isBlockedByMe) {
                                            viewModel.unblockUser(effectiveUserId)
                                        } else {
                                            showBlockConfirmDialog = true
                                        }
                                    },
                                    modifier = Modifier.testTag("profile_block_menu_item")
                                )

                                if (isDeveloper) {
                                    HorizontalDivider()
                                    DropdownMenuItem(
                                        text = { Text("اختيار شارة التوثيق الملونة") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Filled.Verified,
                                                contentDescription = null,
                                                tint = IgBlue
                                            )
                                        },
                                        onClick = {
                                            showProfileMoreMenu = false
                                            showBadgePickerSheet = true
                                        },
                                        modifier = Modifier.testTag("profile_dev_badge_menu_item")
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = if (profile.banned) "رفع الحظر من التطبيق" else "حظر الحساب من التطبيق كاملاً",
                                                color = if (profile.banned) Color(0xFF10B981) else IgHeartRed,
                                                fontWeight = FontWeight.Bold
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Filled.Block,
                                                contentDescription = null,
                                                tint = if (profile.banned) Color(0xFF10B981) else IgHeartRed
                                            )
                                        },
                                        onClick = {
                                            showProfileMoreMenu = false
                                            showBanConfirmDialog = true
                                        },
                                        modifier = Modifier.testTag("profile_dev_ban_menu_item")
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
            // Instagram Header: Avatar + 3 Stat Columns (Posts / Followers / Following) + Bio + Actions
            item(key = "profile_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(contentAlignment = Alignment.BottomEnd) {
                            UserAvatar(
                                photoUrl = profile.photoUrl,
                                displayName = profile.displayName,
                                size = 84.dp,
                                hasStoryRing = storyAuthorIds.contains(effectiveUserId) || isOwnProfile,
                                isOnline = profile.online && !isBlockedByMe && !isBlockedByOther,
                                onClick = if (isOwnProfile) {
                                    {
                                        directAvatarPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                } else null,
                                onLongClick = { showExpandedAvatar = true }
                            )
                            if (isOwnProfile) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(IgBlue)
                                        .border(2.dp, MaterialTheme.colorScheme.background, CircleShape)
                                        .clickable {
                                            directAvatarPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        }
                                        .testTag("profile_avatar_camera_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isUpdatingPhoto) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(14.dp),
                                            strokeWidth = 2.dp,
                                            color = Color.White
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.CameraAlt,
                                            contentDescription = "تغيير صورة البروفايل",
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(20.dp))
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            StatColumn(
                                value = "${userPosts.size}",
                                label = "منشورات",
                                onClick = null
                            )
                            StatColumn(
                                value = "${targetFollowerIds.size}",
                                label = "متابِعون",
                                onClick = { activeFollowSheet = FollowListType.FOLLOWERS },
                                testTag = "profile_followers_stat"
                            )
                            StatColumn(
                                value = "${targetFollowingIds.size}",
                                label = "أتابعهم",
                                onClick = { activeFollowSheet = FollowListType.FOLLOWING },
                                testTag = "profile_following_stat"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = profile.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        if (isProfileVerified) {
                            Spacer(modifier = Modifier.width(5.dp))
                            VerifiedBadge(size = 15.dp, colorKey = profileBadgeColor)
                        }
                        if (isDeveloper && profile.banned) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = IgHeartRed.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "محظور من التطبيق",
                                    color = IgHeartRed,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    val bioText = profile.bio
                    if (!bioText.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = bioText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    if (isBlockedByMe || isBlockedByOther) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = IgHeartRed.copy(alpha = 0.1f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.Block, contentDescription = null, tint = IgHeartRed, modifier = Modifier.size(16.dp))
                                Text(
                                    text = if (isBlockedByMe) {
                                        "قمت بحظر هذا المستخدم — لا يمكنه مراسلتك."
                                    } else {
                                        "المراسلة غير متاحة مع هذا الحساب."
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = IgHeartRed
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    if (isOwnProfile) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { showEditDialog = true },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onBackground
                                ),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .testTag("profile_edit_action_button")
                            ) {
                                Text(
                                    text = "تعديل الملف",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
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
                                    .height(40.dp)
                                    .testTag("profile_settings_action_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "الإعدادات",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    } else {
                        val isFollowing = followingIds.contains(effectiveUserId)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { viewModel.toggleFollow(effectiveUserId) },
                                enabled = !isBlockedByMe && !isBlockedByOther,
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
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                            ) {
                                Text(
                                    text = if (isFollowing) "تتابعه" else "متابعة",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Button(
                                onClick = {
                                    if (isBlockedByMe) {
                                        viewModel.unblockUser(effectiveUserId)
                                    } else {
                                        onOpenDirectChatWithUser(profile)
                                    }
                                },
                                enabled = !isBlockedByOther,
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isBlockedByMe) IgHeartRed.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = if (isBlockedByMe) IgHeartRed else MaterialTheme.colorScheme.onBackground
                                ),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .testTag("profile_message_button")
                            ) {
                                Text(
                                    text = when {
                                        isBlockedByMe -> "إلغاء الحظر"
                                        isBlockedByOther -> "محظور"
                                        else -> "مراسلة"
                                    },
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // Instagram Grid / Saved Tabs
            item(key = "profile_tabs") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Row(modifier = Modifier.fillMaxWidth()) {
                        ProfileTabButton(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_posts_tab")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.GridOn,
                                contentDescription = "المنشورات",
                                tint = if (selectedTab == 0) {
                                    MaterialTheme.colorScheme.onBackground
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }

                        if (isOwnProfile) {
                            ProfileTabButton(
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("profile_saved_tab")
                            ) {
                                Icon(
                                    imageVector = if (selectedTab == 1) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                    contentDescription = "المحفوظات",
                                    tint = if (selectedTab == 1) {
                                        MaterialTheme.colorScheme.onBackground
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                }
            }

            if (displayedPosts.isEmpty()) {
                item(key = "profile_posts_empty") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp, vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.onBackground),
                            color = Color.Transparent,
                            modifier = Modifier.size(64.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (selectedTab == 1) Icons.Outlined.BookmarkBorder else Icons.Filled.GridOn,
                                    contentDescription = null,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = if (selectedTab == 1) "لا توجد منشورات محفوظة بعد" else "لا توجد منشورات بعد",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (selectedTab == 1) {
                                "اضغط على أيقونة الحفظ أسفل أي منشور ليظهر هنا."
                            } else {
                                "ستظهر الصور واللحظات التي تتم مشاركتها في شبكة الملف الشخصي."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                val rows = displayedPosts.chunked(3)
                items(rows, key = { r -> r.joinToString("_") { it.id } }) { rowPosts ->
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
                                    .clickable { selectedPost = post }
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
    }

    // Followers / Following Modal Bottom Sheet
    val followSheetType = activeFollowSheet
    if (followSheetType != null) {
        val idsList = remember(followSheetType, targetFollowerIds, targetFollowingIds) {
            if (followSheetType == FollowListType.FOLLOWERS) {
                targetFollowerIds.toList()
            } else {
                targetFollowingIds.toList()
            }
        }
        ModalBottomSheet(onDismissRequest = { activeFollowSheet = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text(
                    text = if (followSheetType == FollowListType.FOLLOWERS) {
                        "المتابعون (${idsList.size})"
                    } else {
                        "يتابع (${idsList.size})"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))
                if (idsList.isEmpty()) {
                    Text(
                        text = if (followSheetType == FollowListType.FOLLOWERS) {
                            "لا يوجد متابعون حتى الآن."
                        } else {
                            "لا يتابع أي حسابات حتى الآن."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.height(340.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(idsList, key = { "fl_$it" }) { uid ->
                            FollowUserListRow(
                                userId = uid,
                                cachedProfile = resolvedUsersMap[uid],
                                viewModel = viewModel,
                                fallbackVerified = verifiedUserIds.contains(uid),
                                fallbackBadgeColor = verifiedBadgeColors[uid],
                                onClick = {
                                    activeFollowSheet = null
                                    onOpenUserProfile(uid)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Block User Confirmation Dialog
    if (showBlockConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showBlockConfirmDialog = false },
            title = { Text("حظر ${profile.displayName}؟", fontWeight = FontWeight.Bold) },
            text = {
                Text("عند الحظر، لن يتمكن هذا الحساب من إرسال رسائل إليك أو الرد على ملاحظاتك، ويمكنك إلغاء الحظر في أي وقت.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.blockUser(effectiveUserId) {
                            showBlockConfirmDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = IgHeartRed),
                    enabled = !isSubmitting,
                    modifier = Modifier.testTag("confirm_block_user_button")
                ) {
                    Text("حظر المستخدم", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBlockConfirmDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    // Developer Global App Ban Confirmation Dialog
    if (showBanConfirmDialog && isDeveloper) {
        val willBan = !profile.banned
        AlertDialog(
            onDismissRequest = { showBanConfirmDialog = false },
            title = {
                Text(
                    text = if (willBan) "حظر الحساب من التطبيق كاملاً؟" else "رفع الحظر من التطبيق؟",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    if (willBan) {
                        "سيتم إيقاف حساب ${profile.displayName} (@${profile.username}) ومنعه من استخدام تطبيق midogram بالكامل."
                    } else {
                        "سيتم إعادة تفعيل حساب ${profile.displayName} ليتمكن من استخدام التطبيق مجدداً."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.setUserBanned(effectiveUserId, willBan)
                        showBanConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (willBan) IgHeartRed else Color(0xFF10B981)
                    ),
                    modifier = Modifier.testTag("confirm_dev_ban_button")
                ) {
                    Text(
                        text = if (willBan) "حظر الحساب كاملاً" else "رفع الحظر",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showBanConfirmDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    // Developer Badge Color Picker Sheet
    if (showBadgePickerSheet && isDeveloper) {
        BadgeColorPickerSheet(
            targetDisplayName = profile.displayName,
            isCurrentlyVerified = isProfileVerified,
            currentColorKey = profileBadgeColor,
            onSelectBadgeColor = { style ->
                viewModel.setUserVerified(effectiveUserId, true, style.key)
                showBadgePickerSheet = false
            },
            onRemoveVerification = {
                viewModel.setUserVerified(effectiveUserId, false, null)
                showBadgePickerSheet = false
            },
            onDismiss = { showBadgePickerSheet = false }
        )
    }

    if (showEditDialog) {
        var displayName by remember { mutableStateOf(profile.displayName) }
        var username by remember { mutableStateOf(profile.username) }
        var bio by remember { mutableStateOf(profile.bio ?: "") }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("تعديل الملف الشخصي", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    UserAvatar(
                        photoUrl = pendingDialogPhotoUrl,
                        displayName = displayName.ifBlank { profile.displayName },
                        size = 76.dp,
                        onClick = {
                            dialogAvatarPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                dialogAvatarPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isUpdatingPhoto && !isSubmitting,
                            modifier = Modifier.testTag("edit_profile_photo_button")
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isUpdatingPhoto) "جارٍ التحميل..." else "تغيير الصورة")
                        }
                        if (!pendingDialogPhotoUrl.isNullOrBlank()) {
                            TextButton(
                                onClick = {
                                    pendingDialogPhotoUrl = null
                                    photoChangedInDialog = true
                                },
                                enabled = !isUpdatingPhoto && !isSubmitting,
                                modifier = Modifier.testTag("remove_profile_photo_button")
                            ) {
                                Text("حذف", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { if (it.length <= 50) displayName = it },
                        label = { Text("الاسم") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = username,
                        onValueChange = { if (it.length <= 30) username = it },
                        label = { Text("اسم المستخدم (بالإنجليزية)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { if (it.length <= 200) bio = it },
                        label = { Text("نبذة عنك") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateProfile(
                            displayName = displayName,
                            username = username,
                            bio = bio,
                            photoUrl = pendingDialogPhotoUrl,
                            updatePhoto = photoChangedInDialog
                        ) {
                            showEditDialog = false
                        }
                    },
                    enabled = displayName.isNotBlank() && username.trim().length >= 2 && !isSubmitting && !isUpdatingPhoto,
                    colors = ButtonDefaults.buttonColors(containerColor = IgBlue)
                ) {
                    Text("حفظ", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    val postPreview = selectedPost
    if (postPreview != null) {
        Dialog(onDismissRequest = { selectedPost = null }) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.background
            ) {
                PostCard(
                    post = postPreview,
                    isLiked = likedPostIds.contains(postPreview.id),
                    isSaved = savedPostIds.contains(postPreview.id),
                    isOwnPost = postPreview.authorId == activeAccountId,
                    isFollowingAuthor = followingIds.contains(postPreview.authorId),
                    authorHasStory = storyAuthorIds.contains(postPreview.authorId),
                    authorVerified = verifiedUserIds.contains(postPreview.authorId) ||
                        (resolvedUsersMap[postPreview.authorId]?.verified == true) ||
                        (postPreview.authorId == currentProfile.userId && currentProfile.verified),
                    authorVerifiedColor = verifiedBadgeColors[postPreview.authorId]
                        ?: resolvedUsersMap[postPreview.authorId]?.verifiedColor,
                    onLikeClick = { viewModel.toggleLike(postPreview.id) },
                    onSaveClick = { viewModel.toggleSavePost(postPreview.id) },
                    onCommentClick = { selectedPost = null },
                    onAuthorClick = { selectedPost = null },
                    onFollowClick = { viewModel.toggleFollow(postPreview.authorId) },
                    onMessageAuthorClick = {
                        selectedPost = null
                        onOpenDirectChatWithUser(
                            UserProfile(
                                id = postPreview.authorId,
                                userId = postPreview.authorId,
                                username = postPreview.authorUsername,
                                displayName = postPreview.authorName,
                                photoUrl = postPreview.authorPhotoUrl
                            )
                        )
                    },
                    onDeleteClick = {
                        viewModel.deletePost(postPreview.id)
                        selectedPost = null
                    }
                )
            }
        }
    }

    if (showExpandedAvatar) {
        val avatarPhoto = profile.photoUrl
        if (!avatarPhoto.isNullOrBlank()) {
            FullscreenZoomableImageDialog(
                imageData = avatarPhoto,
                title = profile.displayName,
                onDismiss = { showExpandedAvatar = false }
            )
        } else {
            Dialog(onDismissRequest = { showExpandedAvatar = false }) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        UserAvatar(
                            photoUrl = null,
                            displayName = profile.displayName,
                            size = 190.dp
                        )
                        Text(
                            text = profile.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "@${profile.username}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FollowUserListRow(
    userId: String,
    cachedProfile: UserProfile?,
    viewModel: MainViewModel,
    fallbackVerified: Boolean,
    fallbackBadgeColor: String?,
    onClick: () -> Unit
) {
    val fetchedProfile by remember(userId, cachedProfile) {
        if (cachedProfile != null) flowOf(cachedProfile) else viewModel.observeProfileById(userId)
    }.collectAsStateWithLifecycle(initialValue = cachedProfile)

    val user = fetchedProfile ?: UserProfile(
        id = userId,
        userId = userId,
        username = userId.take(8),
        displayName = "مستخدم midogram"
    )
    val isVerified = user.verified || fallbackVerified
    val badgeColor = fallbackBadgeColor ?: user.verifiedColor

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        UserAvatar(
            photoUrl = user.photoUrl,
            displayName = user.displayName,
            size = 46.dp,
            isOnline = user.online
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = user.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isVerified) {
                    Spacer(modifier = Modifier.width(4.dp))
                    VerifiedBadge(size = 14.dp, colorKey = badgeColor)
                }
            }
            Text(
                text = "@${user.username}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ProfileTabButton(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(top = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        icon()
        Spacer(modifier = Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(if (selected) MaterialTheme.colorScheme.onBackground else Color.Transparent)
        )
    }
}

@Composable
private fun StatColumn(
    value: String,
    label: String,
    onClick: (() -> Unit)? = null,
    testTag: String? = null
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .defaultMinSize(minWidth = 56.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}
