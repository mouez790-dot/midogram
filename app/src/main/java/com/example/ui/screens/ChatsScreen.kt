package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.BorderColor
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.ImageEncodingHelper
import com.example.data.model.UiState
import com.example.data.model.UserNote
import com.example.data.model.UserProfile
import com.example.ui.MainViewModel
import com.example.ui.components.ErrorStateView
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.formatRelativeArabicTime
import com.example.ui.components.parseHexColor
import com.example.ui.theme.IgBlue
import com.example.ui.theme.IgHeartRed
import com.example.ui.theme.MoodGradientHexes
import kotlinx.coroutines.launch

private val QuickNoteMoods = listOf(
    "🎧 موسيقى",
    "☕ قهوة",
    "🚀 أعمل الآن",
    "✨ مزاج رائع",
    "📍 متاح للدردشة"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ChatsScreen(
    viewModel: MainViewModel,
    mutedChatIds: Set<String> = emptySet(),
    onOpenDirectChat: (String) -> Unit,
    onOpenRoomChat: (String) -> Unit,
    onOpenDirectChatWithUser: (UserProfile) -> Unit,
    onOpenUserProfile: (String) -> Unit = {},
    onOpenGroupChat: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val currentProfile by viewModel.currentProfile.collectAsStateWithLifecycle()
    val personalProfile by viewModel.personalProfile.collectAsStateWithLifecycle()
    val activeAccountId by viewModel.activeAccountId.collectAsStateWithLifecycle()
    val isDeveloper by viewModel.isDeveloper.collectAsStateWithLifecycle()
    val managedAccounts by viewModel.managedAccounts.collectAsStateWithLifecycle()
    val verifiedUserIds by viewModel.verifiedUserIds.collectAsStateWithLifecycle()
    val verifiedBadgeColors by viewModel.verifiedBadgeColors.collectAsStateWithLifecycle()
    val chatsState by viewModel.directChatsState.collectAsStateWithLifecycle()
    val groupsState by viewModel.groupsState.collectAsStateWithLifecycle()
    val roomsState by viewModel.roomsState.collectAsStateWithLifecycle()
    val usersState by viewModel.usersState.collectAsStateWithLifecycle()
    val storiesState by viewModel.storiesState.collectAsStateWithLifecycle()
    val notesState by viewModel.notesState.collectAsStateWithLifecycle()
    val followingIds by viewModel.followingIds.collectAsStateWithLifecycle()
    val followerIds by viewModel.followerIds.collectAsStateWithLifecycle()
    val blockedByMeIds by viewModel.blockedByMeIds.collectAsStateWithLifecycle()
    val blockedMeIds by viewModel.blockedMeIds.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var showNewChatPicker by remember { mutableStateOf(false) }
    var showNewGroupSheet by remember { mutableStateOf(false) }
    var showNewRoomDialog by remember { mutableStateOf(false) }
    var showAccountSwitcherSheet by remember { mutableStateOf(false) }
    var showOwnNoteComposer by remember { mutableStateOf(false) }
    var selectedPeerNote by remember { mutableStateOf<Pair<UserNote, UserProfile?>?>(null) }
    var pendingCameraChat by remember { mutableStateOf<Pair<String, List<String>>?>(null) }

    val quickPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri: Uri? ->
            val target = pendingCameraChat
            pendingCameraChat = null
            if (uri != null && target != null && target.second.size == 2) {
                scope.launch {
                    val encoded = ImageEncodingHelper.encodeUriToBase64(context, uri).getOrNull()
                    if (encoded != null) {
                        viewModel.sendDirectMessage(
                            chatId = target.first,
                            participantIds = target.second,
                            text = "",
                            imageData = encoded,
                            onSent = { onOpenDirectChat(target.first) }
                        )
                    } else {
                        onOpenDirectChat(target.first)
                    }
                }
            }
        }
    )

    val storyAuthorIds = remember(storiesState) {
        (storiesState as? UiState.Success)?.data?.map { it.authorId }?.toSet() ?: emptySet()
    }
    val usersMap = remember(usersState) {
        (usersState as? UiState.Success)?.data?.associateBy { it.userId } ?: emptyMap()
    }
    val otherUsers = remember(usersState, activeAccountId) {
        (usersState as? UiState.Success)?.data
            ?.filter { it.userId != activeAccountId }
            .orEmpty()
    }
    val notesList = remember(notesState) {
        (notesState as? UiState.Success)?.data.orEmpty()
    }
    val notesByUserId = remember(notesList) {
        notesList.associateBy { it.userId }
    }
    val ownNote = notesByUserId[activeAccountId]
    val mutualFollowIds = remember(followingIds, followerIds) {
        followingIds.intersect(followerIds)
    }

    // Order peer notes/bubbles: active notes ONLY from mutual followers first, then discoverable peers
    val peerNoteUsers = remember(otherUsers, notesList, activeAccountId, usersMap, mutualFollowIds) {
        val withNotes = notesList
            .filter { it.userId != activeAccountId && mutualFollowIds.contains(it.userId) }
            .map { note ->
                note to (usersMap[note.userId] ?: UserProfile(
                    id = note.userId,
                    userId = note.userId,
                    username = note.username,
                    displayName = note.displayName,
                    photoUrl = note.photoUrl
                ))
            }
        val notedIds = withNotes.map { it.first.userId }.toSet()
        val remainingUsers = otherUsers
            .filter { !notedIds.contains(it.userId) }
            .sortedByDescending { it.online }
            .map { null to it }
        withNotes + remainingUsers
    }

    val isCurrentVerified = currentProfile.verified || verifiedUserIds.contains(activeAccountId)
    val currentBadgeColor = verifiedBadgeColors[activeAccountId] ?: currentProfile.verifiedColor

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Instagram Direct Inbox Top Header
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = isDeveloper && managedAccounts.isNotEmpty()) {
                                showAccountSwitcherSheet = true
                            }
                            .padding(vertical = 4.dp)
                    ) {
                        Text(
                            text = currentProfile.username.ifBlank { "الرسائل" },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isCurrentVerified) {
                            Spacer(modifier = Modifier.width(5.dp))
                            VerifiedBadge(size = 17.dp, colorKey = currentBadgeColor)
                        }
                        if (isDeveloper && managedAccounts.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(2.dp))
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = "تبديل الحساب",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = { showNewGroupSheet = true },
                        modifier = Modifier.testTag("create_group_quick_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.GroupAdd,
                            contentDescription = "إنشاء مجموعة خاصة",
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            when (selectedTab) {
                                0 -> showNewChatPicker = true
                                1 -> showNewGroupSheet = true
                                else -> showNewRoomDialog = true
                            }
                        },
                        modifier = Modifier.testTag("new_conversation_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.BorderColor,
                            contentDescription = when (selectedTab) {
                                0 -> "محادثة جديدة"
                                1 -> "إنشاء مجموعة خاصة"
                                else -> "إنشاء غرفة نقاش"
                            },
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Instagram Rounded Search Pill
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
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
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "بحث",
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
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "مسح",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Instagram Direct Tabs (DMs, Private Groups, Public Rooms)
                Row(modifier = Modifier.fillMaxWidth()) {
                    InboxTabButton(
                        title = "الرسائل الخاصة",
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tab_direct_chats")
                    )
                    InboxTabButton(
                        title = "المجموعات",
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tab_private_groups")
                    )
                    InboxTabButton(
                        title = "غرف النقاش",
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tab_community_rooms")
                    )
                }
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.CenterHorizontally)
        ) {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    fadeIn(tween(200)) togetherWith fadeOut(tween(150))
                },
                label = "chats_tab_switch"
            ) { tab ->
                if (tab == 0) {
                    when (val state = chatsState) {
                        is UiState.Loading -> {
                            Box(modifier = Modifier.fillMaxSize()) {
                                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                            }
                        }
                        is UiState.Error -> {
                            Box(modifier = Modifier.fillMaxSize()) {
                                ErrorStateView(message = state.message, modifier = Modifier.align(Alignment.Center))
                            }
                        }
                        is UiState.Success -> {
                            val query = searchQuery.trim().lowercase()
                            val filteredChats = state.data.filter { chat ->
                                val otherId = chat.participantIds.firstOrNull { it != activeAccountId } ?: ""
                                val otherName = usersMap[otherId]?.displayName ?: chat.participantNames[otherId] ?: ""
                                val otherUsername = usersMap[otherId]?.username ?: ""
                                query.isEmpty() ||
                                    otherName.lowercase().contains(query) ||
                                    otherUsername.lowercase().contains(query) ||
                                    chat.lastMessage.lowercase().contains(query)
                            }

                            LazyColumn(
                                contentPadding = PaddingValues(vertical = 8.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                // Instagram Top Notes Bar ("لي نوت")
                                item(key = "instagram_notes_strip") {
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                        modifier = Modifier.testTag("instagram_notes_row")
                                    ) {
                                        // 0. Own Note Bubble
                                        item(key = "own_note_card") {
                                            InstagramNoteBubbleCard(
                                                photoUrl = currentProfile.photoUrl,
                                                displayName = "ملاحظتك",
                                                noteText = ownNote?.text,
                                                noteMood = ownNote?.mood,
                                                placeholderBubbleText = "ملاحظة...",
                                                isOwnNote = true,
                                                isOnline = currentProfile.online,
                                                isVerified = isCurrentVerified,
                                                verifiedColor = currentBadgeColor,
                                                onClick = { showOwnNoteComposer = true },
                                                modifier = Modifier.testTag("own_note_bubble")
                                            )
                                        }

                                        // 1..N Peers' Notes & Active Friends
                                        items(
                                            items = peerNoteUsers,
                                            key = { (note, user) -> "note_${note?.userId ?: user.userId}" }
                                        ) { (note, user) ->
                                            val peerVerified = user.verified || verifiedUserIds.contains(user.userId)
                                            val peerColor = verifiedBadgeColors[user.userId] ?: user.verifiedColor
                                            InstagramNoteBubbleCard(
                                                photoUrl = note?.photoUrl ?: user.photoUrl,
                                                displayName = user.displayName,
                                                noteText = note?.text,
                                                noteMood = note?.mood,
                                                placeholderBubbleText = null,
                                                isOwnNote = false,
                                                isOnline = user.online,
                                                isVerified = peerVerified,
                                                verifiedColor = peerColor,
                                                onClick = {
                                                    if (note != null) {
                                                        selectedPeerNote = note to user
                                                    } else {
                                                        onOpenDirectChatWithUser(user)
                                                    }
                                                },
                                                modifier = Modifier.testTag("peer_note_${user.userId}")
                                            )
                                        }
                                    }
                                }

                                if (filteredChats.isEmpty()) {
                                    item(key = "empty_dm_list") {
                                        EmptyChatsSection(
                                            onStartChat = { showNewChatPicker = true },
                                            onSwitchToRooms = { selectedTab = 1 }
                                        )
                                    }
                                } else {
                                    item(key = "messages_header") {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "الرسائل",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "المجموعات",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = IgBlue,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable { selectedTab = 1 }
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }

                                    items(filteredChats, key = { it.id }) { chat ->
                                        val otherId = chat.participantIds.firstOrNull { it != activeAccountId } ?: ""
                                        val matchedUser = usersMap[otherId]
                                        val otherName = matchedUser?.displayName ?: chat.participantNames[otherId] ?: "مستخدم midogram"
                                        val otherPhoto = matchedUser?.photoUrl ?: chat.participantPhotos[otherId]
                                        val isBlocked = blockedByMeIds.contains(otherId) || blockedMeIds.contains(otherId)
                                        val isMuted = mutedChatIds.contains(chat.id)
                                        val otherVerified = matchedUser?.verified == true || verifiedUserIds.contains(otherId)
                                        val otherColor = verifiedBadgeColors[otherId] ?: matchedUser?.verifiedColor

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .animateItem()
                                                .clickable { onOpenDirectChat(chat.id) }
                                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                                .testTag("chat_row_${chat.id}"),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            UserAvatar(
                                                photoUrl = otherPhoto,
                                                displayName = otherName,
                                                size = 56.dp,
                                                hasStoryRing = storyAuthorIds.contains(otherId) && !isBlocked,
                                                isOnline = (matchedUser?.online == true) && !isBlocked
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = otherName,
                                                        style = MaterialTheme.typography.bodyLarge,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    if (otherVerified) {
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        VerifiedBadge(size = 15.dp, colorKey = otherColor)
                                                    }
                                                    if (isMuted) {
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Icon(
                                                            imageVector = Icons.Filled.NotificationsOff,
                                                            contentDescription = "مكتومة",
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    val subtitle = when {
                                                        isBlocked -> "محادثة محظورة"
                                                        chat.lastMessage.isNotBlank() -> chat.lastMessage
                                                        matchedUser?.online == true -> "نشط الآن"
                                                        else -> "ابدأ الحديث الآن..."
                                                    }
                                                    Text(
                                                        text = subtitle,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = when {
                                                            isBlocked -> IgHeartRed
                                                            chat.lastMessage.isBlank() && matchedUser?.online == true -> Color(0xFF10B981)
                                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                        },
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    if (!isBlocked) {
                                                        Text(
                                                            text = " · ${formatRelativeArabicTime(chat.updatedAt ?: chat.createdAt)}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }
                                            if (!isBlocked && chat.participantIds.size == 2) {
                                                IconButton(
                                                    onClick = {
                                                        pendingCameraChat = chat.id to chat.participantIds
                                                        quickPhotoLauncher.launch(
                                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                        )
                                                    },
                                                    modifier = Modifier.testTag("chat_camera_${chat.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.PhotoCamera,
                                                        contentDescription = "إرسال صورة سريعة",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (tab == 1) {
                    when (val state = groupsState) {
                        is UiState.Loading -> {
                            Box(modifier = Modifier.fillMaxSize()) {
                                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                            }
                        }
                        is UiState.Error -> {
                            Box(modifier = Modifier.fillMaxSize()) {
                                ErrorStateView(message = state.message, modifier = Modifier.align(Alignment.Center))
                            }
                        }
                        is UiState.Success -> {
                            val query = searchQuery.trim().lowercase()
                            val filteredGroups = state.data.filter { g ->
                                query.isEmpty() ||
                                    g.name.lowercase().contains(query) ||
                                    g.lastMessage.orEmpty().lowercase().contains(query)
                            }
                            LazyColumn(
                                contentPadding = PaddingValues(vertical = 10.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                item(key = "create_private_group_banner") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { showNewGroupSheet = true }
                                            .padding(horizontal = 16.dp, vertical = 10.dp)
                                            .testTag("create_private_group_row"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(52.dp)
                                                .clip(CircleShape)
                                                .background(IgBlue.copy(alpha = 0.14f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Outlined.GroupAdd, contentDescription = null, tint = IgBlue)
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = "إنشاء مجموعة خاصة جديدة",
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = IgBlue
                                            )
                                            Text(
                                                text = "اختر الأعضاء وأدر الاسم والصورة — تظهر للأعضاء فقط",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                                }

                                if (filteredGroups.isEmpty()) {
                                    item(key = "groups_empty") {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(28.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Groups,
                                                contentDescription = null,
                                                tint = IgBlue,
                                                modifier = Modifier.size(56.dp)
                                            )
                                            Spacer(modifier = Modifier.height(12.dp))
                                            Text(
                                                text = "لا توجد مجموعات خاصة بعد",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "أنشئ مجموعة وحدد الأعضاء الذين تود ضمهم. لن يظهر الجروب لغير أعضائه.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                } else {
                                    items(filteredGroups, key = { it.id }) { group ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .animateItem()
                                                .clickable { onOpenGroupChat(group.id) }
                                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                                .testTag("group_row_${group.id}"),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            UserAvatar(
                                                photoUrl = group.photoUrl,
                                                displayName = group.name,
                                                size = 54.dp
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = group.name,
                                                        style = MaterialTheme.typography.bodyLarge,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    if (group.adminId == activeAccountId) {
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Surface(
                                                            shape = RoundedCornerShape(6.dp),
                                                            color = IgBlue.copy(alpha = 0.14f)
                                                        ) {
                                                            Text(
                                                                text = "أدمن",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = IgBlue,
                                                                fontWeight = FontWeight.Bold,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = group.lastMessage?.takeIf { it.isNotBlank() } ?: "${group.memberIds.size} أعضاء",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    Text(
                                                        text = " · ${group.memberIds.size} عضو · ${formatRelativeArabicTime(group.updatedAt ?: group.createdAt)}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    when (val state = roomsState) {
                        is UiState.Loading -> {
                            Box(modifier = Modifier.fillMaxSize()) {
                                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                            }
                        }
                        is UiState.Error -> {
                            Box(modifier = Modifier.fillMaxSize()) {
                                ErrorStateView(message = state.message, modifier = Modifier.align(Alignment.Center))
                            }
                        }
                        is UiState.Success -> {
                            val query = searchQuery.trim().lowercase()
                            val filteredRooms = state.data.filter { room ->
                                query.isEmpty() ||
                                    room.title.lowercase().contains(query) ||
                                    room.description.lowercase().contains(query)
                            }

                            LazyColumn(
                                contentPadding = PaddingValues(vertical = 10.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                item(key = "create_room_banner") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { showNewRoomDialog = true }
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(52.dp)
                                                .clip(CircleShape)
                                                .background(IgBlue.copy(alpha = 0.14f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Filled.Add, contentDescription = null, tint = IgBlue)
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = "إنشاء غرفة نقاش جماعية",
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = IgBlue
                                            )
                                            Text(
                                                text = "افتح مساحة يتحدث فيها الجميع حول موضوع معين",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                                }

                                if (filteredRooms.isEmpty()) {
                                    item(key = "rooms_empty") {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(28.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Image(
                                                painter = painterResource(id = R.drawable.img_empty_chat_1796752662783),
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(150.dp)
                                                    .clip(RoundedCornerShape(22.dp))
                                            )
                                            Spacer(modifier = Modifier.height(14.dp))
                                            Text(
                                                text = "لا توجد غرف نقاش عامة بعد",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "أنشئ أول غرفة وادعُ الناس للحديث فيها",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                } else {
                                    items(filteredRooms, key = { it.id }) { room ->
                                        val accent = parseHexColor(room.accentHex, IgBlue)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .animateItem()
                                                .clickable { onOpenRoomChat(room.id) }
                                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                                .testTag("room_row_${room.id}"),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(52.dp)
                                                    .clip(CircleShape)
                                                    .background(accent.copy(alpha = 0.14f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Forum,
                                                    contentDescription = null,
                                                    tint = accent
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = room.title,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = room.lastMessage ?: room.description.ifBlank { "انضم للحديث الآن" },
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    Text(
                                                        text = " · ${formatRelativeArabicTime(room.updatedAt ?: room.createdAt)}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
        }
    }

    // Bottom Sheet: Own Instagram Note Composer / Editor
    if (showOwnNoteComposer) {
        var noteText by remember(ownNote) { mutableStateOf(ownNote?.text ?: "") }
        var selectedMood by remember(ownNote) { mutableStateOf(ownNote?.mood) }

        ModalBottomSheet(onDismissRequest = { showOwnNoteComposer = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ملاحظتك",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${noteText.length}/60",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = "تظهر ملاحظتك للأشخاص الذين تتابعهم ويتابعونك فقط",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { if (it.length <= 60) noteText = it },
                    placeholder = { Text("بمَ تفكر الآن؟...") },
                    maxLines = 2,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("own_note_input")
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuickNoteMoods.forEach { mood ->
                        FilterChip(
                            selected = selectedMood == mood,
                            onClick = {
                                selectedMood = if (selectedMood == mood) null else mood
                            },
                            label = { Text(mood, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (ownNote != null) {
                        OutlinedButton(
                            onClick = {
                                viewModel.deleteNote {
                                    showOwnNoteComposer = false
                                }
                            },
                            enabled = !isSubmitting,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("delete_own_note_button")
                        ) {
                            Text("حذف الملاحظة", color = MaterialTheme.colorScheme.error)
                        }
                    }
                    Button(
                        onClick = {
                            viewModel.saveNote(noteText, selectedMood) {
                                showOwnNoteComposer = false
                            }
                        },
                        enabled = noteText.isNotBlank() && !isSubmitting,
                        colors = ButtonDefaults.buttonColors(containerColor = IgBlue),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_own_note_button")
                    ) {
                        Text("مشاركة", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // Bottom Sheet: Peer Note Detail & Quick DM Reply
    val peerPair = selectedPeerNote
    if (peerPair != null) {
        val (note, peerProfileOpt) = peerPair
        val peerProfile = peerProfileOpt ?: UserProfile(
            id = note.userId,
            userId = note.userId,
            username = note.username,
            displayName = note.displayName,
            photoUrl = note.photoUrl
        )
        val isPeerVerified = peerProfile.verified || verifiedUserIds.contains(note.userId)
        val peerColor = verifiedBadgeColors[note.userId] ?: peerProfile.verifiedColor
        val isBlocked = blockedByMeIds.contains(note.userId) || blockedMeIds.contains(note.userId)
        var replyText by remember(note.userId) { mutableStateOf("") }

        ModalBottomSheet(onDismissRequest = { selectedPeerNote = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            selectedPeerNote = null
                            onOpenUserProfile(note.userId)
                        }
                        .padding(vertical = 4.dp)
                ) {
                    UserAvatar(
                        photoUrl = peerProfile.photoUrl,
                        displayName = peerProfile.displayName,
                        size = 48.dp,
                        isOnline = peerProfile.online && !isBlocked
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = peerProfile.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (isPeerVerified) {
                                Spacer(modifier = Modifier.width(5.dp))
                                VerifiedBadge(size = 15.dp, colorKey = peerColor)
                            }
                        }
                        Text(
                            text = "@${peerProfile.username} · ${formatRelativeArabicTime(note.updatedAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = {
                        selectedPeerNote = null
                        onOpenUserProfile(note.userId)
                    }) {
                        Text("الملف الشخصي", color = IgBlue, fontWeight = FontWeight.Bold)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        if (!note.mood.isNullOrBlank()) {
                            Text(
                                text = note.mood,
                                style = MaterialTheme.typography.labelMedium,
                                color = IgBlue,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                        Text(
                            text = note.text,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }

                if (isBlocked) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = IgHeartRed.copy(alpha = 0.1f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Block, contentDescription = null, tint = IgHeartRed)
                            Text(
                                text = "لا يمكنك الرد على هذه الملاحظة بسبب الحظر بين الحسابين.",
                                style = MaterialTheme.typography.bodySmall,
                                color = IgHeartRed
                            )
                        }
                    }
                } else {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf("❤️", "🔥", "😂", "👏").forEach { emoji ->
                            FilledTonalButton(
                                onClick = {
                                    if (!isSubmitting) {
                                        viewModel.openDirectChatWith(peerProfile) { chatId ->
                                            val participants = listOf(activeAccountId, peerProfile.userId).sorted()
                                            viewModel.sendDirectMessage(
                                                chatId = chatId,
                                                participantIds = participants,
                                                text = "$emoji تفاعل مع ملاحظتك (${note.text})",
                                                onSent = {
                                                    selectedPeerNote = null
                                                    onOpenDirectChat(chatId)
                                                }
                                            )
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(emoji)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = replyText,
                            onValueChange = { if (it.length <= 240) replyText = it },
                            placeholder = { Text("رد على الملاحظة...") },
                            singleLine = true,
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("note_reply_input")
                        )
                        IconButton(
                            onClick = {
                                val msg = replyText.trim()
                                if (msg.isNotBlank() && !isSubmitting) {
                                    viewModel.openDirectChatWith(peerProfile) { chatId ->
                                        val participants = listOf(activeAccountId, peerProfile.userId).sorted()
                                        viewModel.sendDirectMessage(
                                            chatId = chatId,
                                            participantIds = participants,
                                            text = "رداً على ملاحظتك (${note.text}): $msg",
                                            onSent = {
                                                selectedPeerNote = null
                                                onOpenDirectChat(chatId)
                                            }
                                        )
                                    }
                                }
                            },
                            enabled = replyText.isNotBlank() && !isSubmitting,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(IgBlue)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "إرسال الرد",
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }
    }

    // Bottom Sheet: Quick Account Switcher (when developer taps top @username chevron)
    if (showAccountSwitcherSheet && isDeveloper) {
        ModalBottomSheet(onDismissRequest = { showAccountSwitcherSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "التبديل بين الحسابات",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                val switchable = listOf(personalProfile) + managedAccounts
                switchable.forEach { acc ->
                    val isActive = acc.userId == activeAccountId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                viewModel.switchActingAccount(
                                    targetUserId = if (acc.userId == viewModel.personalUserId) null else acc.userId,
                                    label = "@${acc.username}"
                                )
                                showAccountSwitcherSheet = false
                            }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UserAvatar(photoUrl = acc.photoUrl, displayName = acc.displayName, size = 44.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(acc.displayName, fontWeight = FontWeight.Bold)
                                if (acc.verified || verifiedUserIds.contains(acc.userId)) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    VerifiedBadge(
                                        size = 14.dp,
                                        colorKey = verifiedBadgeColors[acc.userId] ?: acc.verifiedColor
                                    )
                                }
                            }
                            Text(
                                text = "@${acc.username}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isActive) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = "نشط", tint = IgBlue)
                        }
                    }
                }
            }
        }
    }

    // Bottom Sheet: Pick a user for Direct Chat
    if (showNewChatPicker) {
        ModalBottomSheet(onDismissRequest = { showNewChatPicker = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text(
                    text = "رسالة جديدة",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))
                if (otherUsers.isEmpty()) {
                    Text(
                        text = "لا يوجد مستخدمون آخرون متاحون حالياً. يمكنك إنشاء غرفة نقاش عامة والتحدث فيها!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.height(320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(otherUsers, key = { it.userId }) { user ->
                            val isBlocked = blockedByMeIds.contains(user.userId) || blockedMeIds.contains(user.userId)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        showNewChatPicker = false
                                        if (isBlocked) {
                                            onOpenUserProfile(user.userId)
                                        } else {
                                            onOpenDirectChatWithUser(user)
                                        }
                                    }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                UserAvatar(
                                    photoUrl = user.photoUrl,
                                    displayName = user.displayName,
                                    size = 44.dp,
                                    isOnline = user.online && !isBlocked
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
                                        text = if (isBlocked) "@${user.username} · محظور" else "@${user.username}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isBlocked) IgHeartRed else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialog: Create Public Room
    if (showNewRoomDialog) {
        var title by remember { mutableStateOf("") }
        var description by remember { mutableStateOf("") }
        val accentHex = remember { MoodGradientHexes[1] }

        AlertDialog(
            onDismissRequest = { showNewRoomDialog = false },
            title = { Text("غرفة نقاش جديدة", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { if (it.length <= 60) title = it },
                        label = { Text("عنوان الغرفة") },
                        placeholder = { Text("مثال: سوالف التصوير") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { if (it.length <= 200) description = it },
                        label = { Text("وصف مختصر (اختياري)") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.createRoom(title, description, accentHex) { roomId ->
                            showNewRoomDialog = false
                            onOpenRoomChat(roomId)
                        }
                    },
                    enabled = title.isNotBlank() && !isSubmitting,
                    colors = ButtonDefaults.buttonColors(containerColor = IgBlue)
                ) {
                    Text("إنشاء", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewRoomDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    // Bottom Sheet: Create Private Member-Only Group
    if (showNewGroupSheet) {
        var groupName by remember { mutableStateOf("") }
        var groupPhotoUrl by remember { mutableStateOf<String?>(null) }
        var selectedMemberIds by remember { mutableStateOf(setOf<String>()) }
        var isEncodingGroupPhoto by remember { mutableStateOf(false) }

        val groupPhotoPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia(),
            onResult = { uri: Uri? ->
                if (uri != null) {
                    isEncodingGroupPhoto = true
                    scope.launch {
                        val encoded = ImageEncodingHelper.encodeAvatarToBase64(context, uri).getOrNull()
                        isEncodingGroupPhoto = false
                        if (encoded != null) {
                            groupPhotoUrl = encoded
                        }
                    }
                }
            }
        )

        ModalBottomSheet(onDismissRequest = { showNewGroupSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "إنشاء مجموعة خاصة",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "أنت أدمن المجموعة، ولا تظهر المجموعة إلا للأعضاء الذين تختارهم.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable {
                                groupPhotoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (!groupPhotoUrl.isNullOrBlank()) {
                            UserAvatar(photoUrl = groupPhotoUrl, displayName = groupName.ifBlank { "G" }, size = 58.dp)
                        } else if (isEncodingGroupPhoto) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Outlined.CameraAlt, contentDescription = "صورة المجموعة", tint = IgBlue)
                        }
                    }

                    OutlinedTextField(
                        value = groupName,
                        onValueChange = { if (it.length <= 60) groupName = it },
                        label = { Text("اسم المجموعة") },
                        placeholder = { Text("مثال: مجموعة الأصدقاء") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("new_group_name_input")
                    )
                }

                Text(
                    text = "اختر الأعضاء (${selectedMemberIds.size} محدد):",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )

                if (otherUsers.isEmpty()) {
                    Text(
                        text = "لا يوجد مستخدمون آخرون متاحون حالياً.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.height(230.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(otherUsers, key = { "grp_pick_${it.userId}" }) { user ->
                            val checked = selectedMemberIds.contains(user.userId)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        selectedMemberIds = if (checked) {
                                            selectedMemberIds - user.userId
                                        } else {
                                            selectedMemberIds + user.userId
                                        }
                                    }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                UserAvatar(photoUrl = user.photoUrl, displayName = user.displayName, size = 40.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(user.displayName, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                        if (user.verified || verifiedUserIds.contains(user.userId)) {
                                            Spacer(modifier = Modifier.width(4.dp))
                                            VerifiedBadge(
                                                size = 13.dp,
                                                colorKey = verifiedBadgeColors[user.userId] ?: user.verifiedColor
                                            )
                                        }
                                    }
                                    Text(
                                        text = "@${user.username}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { nowChecked ->
                                        selectedMemberIds = if (nowChecked) {
                                            selectedMemberIds + user.userId
                                        } else {
                                            selectedMemberIds - user.userId
                                        }
                                    },
                                    colors = CheckboxDefaults.colors(checkedColor = IgBlue)
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        viewModel.createGroup(
                            name = groupName,
                            photoUrl = groupPhotoUrl,
                            memberIds = selectedMemberIds.toList(),
                            onCreated = { groupId ->
                                showNewGroupSheet = false
                                selectedTab = 1
                                onOpenGroupChat(groupId)
                            }
                        )
                    },
                    enabled = groupName.isNotBlank() && !isSubmitting && !isEncodingGroupPhoto,
                    colors = ButtonDefaults.buttonColors(containerColor = IgBlue),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("confirm_create_group_button")
                ) {
                    Text("إنشاء المجموعة الخاصة", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun InstagramNoteBubbleCard(
    photoUrl: String?,
    displayName: String,
    noteText: String?,
    noteMood: String?,
    placeholderBubbleText: String?,
    isOwnNote: Boolean,
    isOnline: Boolean,
    isVerified: Boolean,
    verifiedColor: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bubbleLabel = when {
        !noteText.isNullOrBlank() && !noteMood.isNullOrBlank() -> "$noteMood\n$noteText"
        !noteText.isNullOrBlank() -> noteText
        else -> placeholderBubbleText
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(78.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp)
    ) {
        Box(
            modifier = Modifier.height(92.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            UserAvatar(
                photoUrl = photoUrl,
                displayName = displayName,
                size = 64.dp,
                isOnline = isOnline
            )

            if (isOwnNote && noteText.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(IgBlue)
                        .border(2.dp, MaterialTheme.colorScheme.background, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "إضافة ملاحظة",
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }

            if (!bubbleLabel.isNullOrBlank()) {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = 0.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp,
                        shadowElevation = 3.dp,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(
                            text = bubbleLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (!noteText.isNullOrBlank()) {
                                MaterialTheme.colorScheme.onBackground
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .offset(x = (-10).dp, y = (-2).dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(5.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = displayName,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (isOwnNote) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (isVerified) {
                Spacer(modifier = Modifier.width(3.dp))
                VerifiedBadge(size = 11.dp, colorKey = verifiedColor)
            }
        }
    }
}

@Composable
private fun InboxTabButton(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lineColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onBackground else Color.Transparent,
        animationSpec = tween(220),
        label = "inbox_tab_line"
    )
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) {
                MaterialTheme.colorScheme.onBackground
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(lineColor)
        )
    }
}

@Composable
private fun EmptyChatsSection(
    onStartChat: () -> Unit,
    onSwitchToRooms: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_empty_chat_1796752662783),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(160.dp)
                .clip(RoundedCornerShape(24.dp))
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.empty_chats_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.empty_chats_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onStartChat,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = IgBlue)
            ) {
                Text("بدء محادثة خاصة", color = Color.White, fontWeight = FontWeight.Bold)
            }
            FilledTonalButton(
                onClick = onSwitchToRooms,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("غرف النقاش")
            }
        }
    }
}
