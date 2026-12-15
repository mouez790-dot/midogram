package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.net.Uri
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ImageEncodingHelper
import com.example.data.MediaEncodingHelper
import com.example.data.VoiceAudioRecorder
import com.example.data.model.DirectMessage
import com.example.data.model.GroupMessage
import com.example.data.model.UiState
import com.example.ui.MainViewModel
import com.example.ui.components.AudioMessagePlayerPill
import com.example.ui.components.EncodedPhotoImage
import com.example.ui.components.ErrorStateView
import com.example.ui.components.FullscreenZoomableImageDialog
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.formatRelativeArabicTime
import com.example.ui.theme.IgBlue
import com.example.ui.theme.IgHeartRed
import com.example.ui.theme.IgPurple
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private tailrec fun Context.findChatActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findChatActivity()
    else -> null
}

@Composable
fun DirectChatDetailScreen(
    viewModel: MainViewModel,
    chatId: String,
    isMuted: Boolean = false,
    localPreventScreenshots: Boolean = false,
    onToggleMute: () -> Unit = {},
    onBack: () -> Unit,
    onOpenProfile: (String) -> Unit,
    onOpenReel: (String) -> Unit = {}
) {
    BackHandler(onBack = onBack)

    val chatsState by viewModel.directChatsState.collectAsStateWithLifecycle()
    val messagesState by viewModel.activeDirectMessagesState.collectAsStateWithLifecycle()
    val usersState by viewModel.usersState.collectAsStateWithLifecycle()
    val currentProfile by viewModel.currentProfile.collectAsStateWithLifecycle()
    val activeAccountId by viewModel.activeAccountId.collectAsStateWithLifecycle()
    val verifiedUserIds by viewModel.verifiedUserIds.collectAsStateWithLifecycle()
    val verifiedBadgeColors by viewModel.verifiedBadgeColors.collectAsStateWithLifecycle()
    val blockedByMeIds by viewModel.blockedByMeIds.collectAsStateWithLifecycle()
    val blockedMeIds by viewModel.blockedMeIds.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()

    val chat = (chatsState as? UiState.Success)?.data?.firstOrNull { it.id == chatId }
    val otherId = chat?.participantIds?.firstOrNull { it != activeAccountId } ?: ""
    val usersMap = remember(usersState) {
        (usersState as? UiState.Success)?.data?.associateBy { it.userId } ?: emptyMap()
    }
    val observedOtherProfile by remember(otherId) {
        if (otherId.isBlank()) kotlinx.coroutines.flow.flowOf(null) else viewModel.observeProfileById(otherId)
    }.collectAsStateWithLifecycle(initialValue = null)
    val matchedUser = observedOtherProfile ?: usersMap[otherId]
    val otherName = matchedUser?.displayName ?: chat?.participantNames?.get(otherId) ?: "محادثة خاصة"
    val otherUsername = matchedUser?.username ?: ""
    val otherPhoto = matchedUser?.photoUrl ?: chat?.participantPhotos?.get(otherId)
    val otherVerified = otherId.isNotBlank() &&
        ((matchedUser?.verified == true) || verifiedUserIds.contains(otherId))
    val otherBadgeColor = verifiedBadgeColors[otherId] ?: matchedUser?.verifiedColor
    val participantIds = chat?.participantIds ?: emptyList()

    val isBlockedByMe = otherId.isNotBlank() && blockedByMeIds.contains(otherId)
    val isBlockedByOther = otherId.isNotBlank() && blockedMeIds.contains(otherId)
    val isConversationBlocked = isBlockedByMe || isBlockedByOther
    val isScreenshotProtected = localPreventScreenshots ||
        currentProfile.preventChatScreenshots ||
        (matchedUser?.preventChatScreenshots == true)

    var text by remember { mutableStateOf("") }
    var isEncoding by remember { mutableStateOf(false) }
    var showMediaSourceSheet by remember { mutableStateOf(false) }
    var showChatOptionsMenu by remember { mutableStateOf(false) }
    var pendingPhotoBase64 by remember { mutableStateOf<String?>(null) }
    var zoomImageData by remember { mutableStateOf<String?>(null) }
    var activeFlameImageData by remember { mutableStateOf<String?>(null) }
    var replyDraft by remember { mutableStateOf<ReplyDraft?>(null) }
    var focusedMessage by remember { mutableStateOf<DirectMessage?>(null) }

    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val activityWindow = remember(context) { context.findChatActivity()?.window }
    DisposableEffect(activityWindow, isScreenshotProtected) {
        if (isScreenshotProtected) {
            activityWindow?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        onDispose {
            if (isScreenshotProtected) {
                activityWindow?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
    }

    val voiceRecorder = remember { VoiceAudioRecorder(context) }
    var isRecordingVoice by remember { mutableStateOf(false) }
    var recordingElapsedSec by remember { mutableLongStateOf(0L) }

    LaunchedEffect(isRecordingVoice) {
        recordingElapsedSec = 0L
        while (isRecordingVoice) {
            delay(1000L)
            recordingElapsedSec += 1L
            if (recordingElapsedSec >= 45L && participantIds.size == 2) {
                isRecordingVoice = false
                isEncoding = true
                val rec = voiceRecorder.stopAndEncode()
                isEncoding = false
                rec.onSuccess { (audioBase64, durationSec) ->
                    val currentReply = replyDraft
                    viewModel.sendDirectMessage(
                        chatId = chatId,
                        participantIds = participantIds,
                        text = "",
                        audioData = audioBase64,
                        audioDurationSec = durationSec,
                        replyToMessageId = currentReply?.messageId,
                        replyToSenderName = currentReply?.senderName,
                        replyToPreview = currentReply?.preview,
                        onSent = { replyDraft = null }
                    )
                }
            }
        }
    }

    DisposableEffect(chatId) {
        viewModel.setActiveChat(chatId)
        onDispose {
            voiceRecorder.stopAndDiscard()
            viewModel.setActiveChat(null)
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            if (granted && !isConversationBlocked && !isRecordingVoice) {
                if (voiceRecorder.startRecording().isSuccess) {
                    isRecordingVoice = true
                }
            }
        }
    )

    val galleryPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri: Uri? ->
            if (uri != null && participantIds.size == 2 && !isConversationBlocked) {
                isEncoding = true
                scope.launch {
                    val encoded = ImageEncodingHelper.encodeUriToBase64(context, uri).getOrNull()
                    isEncoding = false
                    if (encoded != null) {
                        pendingPhotoBase64 = encoded
                    }
                }
            }
        }
    )

    val cameraPreviewLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview(),
        onResult = { bitmap ->
            if (bitmap != null && participantIds.size == 2 && !isConversationBlocked) {
                isEncoding = true
                scope.launch {
                    val encoded = MediaEncodingHelper.bitmapToJpegBase64(bitmap, maxDimension = 960, initialQuality = 78)
                    isEncoding = false
                    pendingPhotoBase64 = encoded
                }
            }
        }
    )

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            if (granted) {
                cameraPreviewLauncher.launch(null)
            }
        }
    )

    val messageCount = (messagesState as? UiState.Success)?.data?.size ?: 0
    val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    LaunchedEffect(messageCount, isImeVisible) {
        if (messageCount > 0) {
            listState.animateScrollToItem(messageCount - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Instagram Direct Chat Top Header
        Surface(color = MaterialTheme.colorScheme.background) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = otherId.isNotBlank()) { onOpenProfile(otherId) }
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UserAvatar(
                            photoUrl = otherPhoto,
                            displayName = otherName,
                            size = 38.dp,
                            isOnline = (matchedUser?.online == true) && !isConversationBlocked
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = otherName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (otherVerified) {
                                    Spacer(modifier = Modifier.width(5.dp))
                                    VerifiedBadge(size = 15.dp, colorKey = otherBadgeColor)
                                }
                                if (isMuted) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Filled.NotificationsOff,
                                        contentDescription = "الرسائل مكتومة",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            val statusText = when {
                                isConversationBlocked -> "محادثة مقيدة"
                                isMuted -> "الإشعارات مكتومة"
                                matchedUser?.online == true -> "نشط الآن"
                                otherUsername.isNotBlank() -> "@$otherUsername"
                                else -> "رسالة مباشرة"
                            }
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (!isConversationBlocked && !isMuted && matchedUser?.online == true) {
                                    Color(0xFF10B981)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }

                    Box {
                        IconButton(
                            onClick = { showChatOptionsMenu = true },
                            modifier = Modifier.testTag("chat_more_options_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "خيارات المحادثة",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        DropdownMenu(
                            expanded = showChatOptionsMenu,
                            onDismissRequest = { showChatOptionsMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(if (isMuted) "إلغاء كتم الرسائل" else "كتم الرسائل") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (isMuted) Icons.Outlined.NotificationsActive else Icons.Outlined.NotificationsOff,
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    showChatOptionsMenu = false
                                    onToggleMute()
                                },
                                modifier = Modifier.testTag("chat_menu_mute_item")
                            )
                            if (otherId.isNotBlank()) {
                                DropdownMenuItem(
                                    text = { Text("عرض الملف الشخصي") },
                                    leadingIcon = {
                                        Icon(Icons.Outlined.Info, contentDescription = null)
                                    },
                                    onClick = {
                                        showChatOptionsMenu = false
                                        onOpenProfile(otherId)
                                    },
                                    modifier = Modifier.testTag("chat_menu_profile_item")
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                if (isScreenshotProtected) {
                    Surface(
                        color = IgBlue.copy(alpha = 0.08f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chat_screenshot_protection_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = IgBlue,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "حماية الخصوصية مفعّلة: منع لقطات الشاشة في هذه المحادثة",
                                style = MaterialTheme.typography.labelSmall,
                                color = IgBlue,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Messages
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (val state = messagesState) {
                is UiState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                is UiState.Error -> {
                    ErrorStateView(message = state.message, modifier = Modifier.align(Alignment.Center))
                }
                is UiState.Success -> {
                    if (state.data.isEmpty()) {
                        Text(
                            text = "أرسل أول رسالة لبدء الحديث!",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    } else {
                        val dmMessages = state.data
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(dmMessages, key = { it.id }) { msg ->
                                val isMine = msg.senderId == activeAccountId
                                val msgSenderDisplay = if (isMine) {
                                    currentProfile.displayName.ifBlank { "أنت" }
                                } else {
                                    otherName
                                }
                                SwipeToReplyContainer(
                                    messageKey = msg.id,
                                    enabled = !isConversationBlocked,
                                    onSwipeReply = {
                                        replyDraft = ReplyDraft(
                                            messageId = msg.id,
                                            senderName = msgSenderDisplay,
                                            preview = buildMessagePreview(
                                                text = msg.text,
                                                imageData = msg.imageData,
                                                audioData = msg.audioData,
                                                audioDurationSec = msg.audioDurationSec,
                                                sharedPostId = msg.sharedPostId,
                                                sharedPostAuthor = msg.sharedPostAuthor,
                                                flameOnce = msg.flameOnce
                                            )
                                        )
                                    },
                                    modifier = Modifier.animateItem()
                                ) {
                                    ChatBubble(
                                        messageId = msg.id,
                                        senderLabel = null,
                                        text = msg.text,
                                        imageData = msg.imageData,
                                        audioData = msg.audioData,
                                        audioDurationSec = msg.audioDurationSec,
                                        sharedPostId = msg.sharedPostId,
                                        sharedPostAuthor = msg.sharedPostAuthor,
                                        sharedPostCaption = msg.sharedPostCaption,
                                        sharedPostMediaType = msg.sharedPostMediaType,
                                        flameOnce = msg.flameOnce,
                                        flameViewed = msg.flameViewed,
                                        replyToMessageId = msg.replyToMessageId,
                                        replyToSenderName = msg.replyToSenderName,
                                        replyToPreview = msg.replyToPreview,
                                        reactions = msg.reactions,
                                        currentUserId = activeAccountId,
                                        timeLabel = formatRelativeArabicTime(msg.createdAt),
                                        isMine = isMine,
                                        onImageClick = { img -> zoomImageData = img },
                                        onOpenFlame = { img ->
                                            activeFlameImageData = img
                                            viewModel.markDirectMessageFlameViewed(chatId, msg.id)
                                        },
                                        onOpenReel = { postId -> onOpenReel(postId) },
                                        onReplyQuoteClick = { targetId ->
                                            val idx = dmMessages.indexOfFirst { it.id == targetId }
                                            if (idx >= 0) {
                                                scope.launch { listState.animateScrollToItem(idx) }
                                            }
                                        },
                                        onReactionChipClick = { focusedMessage = msg },
                                        onLongPress = { focusedMessage = msg }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Bar: Blocked Notice or Voice Recorder / Pill Composer
        if (isBlockedByMe) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("blocked_by_me_banner")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Block, contentDescription = null, tint = IgHeartRed, modifier = Modifier.size(18.dp))
                        Text(
                            text = "لقد قمت بحظر هذا المستخدم ولا يمكنه مراسلتك.",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    OutlinedButton(
                        onClick = { viewModel.unblockUser(otherId) },
                        enabled = !isSubmitting,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("chat_unblock_button")
                    ) {
                        Text("إلغاء الحظر", color = IgBlue, fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else if (isBlockedByOther) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("blocked_by_other_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Block, contentDescription = null, tint = IgHeartRed, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "لا يمكنك مراسلة هذا المستخدم لأنك محظور.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = IgHeartRed,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        } else if (isRecordingVoice) {
            Column {
                AnimatedVisibility(visible = replyDraft != null) {
                    replyDraft?.let { draft ->
                        ReplyComposerBanner(
                            reply = draft,
                            onCancel = { replyDraft = null }
                        )
                    }
                }
                VoiceRecordingComposerBar(
                    elapsedSec = recordingElapsedSec,
                    onCancel = {
                        voiceRecorder.stopAndDiscard()
                        isRecordingVoice = false
                    },
                    onSend = {
                        isRecordingVoice = false
                        if (participantIds.size == 2) {
                            scope.launch {
                                isEncoding = true
                                val rec = voiceRecorder.stopAndEncode()
                                isEncoding = false
                                rec.onSuccess { (audioBase64, durationSec) ->
                                    val currentReply = replyDraft
                                    viewModel.sendDirectMessage(
                                        chatId = chatId,
                                        participantIds = participantIds,
                                        text = "",
                                        audioData = audioBase64,
                                        audioDurationSec = durationSec,
                                        replyToMessageId = currentReply?.messageId,
                                        replyToSenderName = currentReply?.senderName,
                                        replyToPreview = currentReply?.preview,
                                        onSent = { replyDraft = null }
                                    )
                                }
                            }
                        } else {
                            voiceRecorder.stopAndDiscard()
                        }
                    }
                )
            }
        } else {
            Column {
                AnimatedVisibility(
                    visible = replyDraft != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    replyDraft?.let { draft ->
                        ReplyComposerBanner(
                            reply = draft,
                            onCancel = { replyDraft = null }
                        )
                    }
                }
                RichChatPillComposer(
                    text = text,
                    onTextChange = { if (it.length <= 1000) text = it },
                    isEncoding = isEncoding,
                    canSend = participantIds.size == 2 && !isSubmitting,
                    onMediaClick = { showMediaSourceSheet = true },
                    onMicClick = {
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                            if (voiceRecorder.startRecording().isSuccess) {
                                isRecordingVoice = true
                            }
                        } else {
                            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    onSendClick = {
                        if (text.isNotBlank() && participantIds.size == 2 && !isSubmitting) {
                            val currentReply = replyDraft
                            viewModel.sendDirectMessage(
                                chatId = chatId,
                                participantIds = participantIds,
                                text = text,
                                replyToMessageId = currentReply?.messageId,
                                replyToSenderName = currentReply?.senderName,
                                replyToPreview = currentReply?.preview,
                                onSent = {
                                    text = ""
                                    replyDraft = null
                                }
                            )
                        }
                    }
                )
            }
        }
    }

    if (showMediaSourceSheet) {
        MediaSourcePickerSheet(
            onDismiss = { showMediaSourceSheet = false },
            onPickGallery = {
                showMediaSourceSheet = false
                galleryPhotoPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onTakeCamera = {
                showMediaSourceSheet = false
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                    cameraPreviewLauncher.launch(null)
                } else {
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }
            }
        )
    }

    val pendingPhoto = pendingPhotoBase64
    if (pendingPhoto != null) {
        SendPhotoOrFlameDialog(
            imageData = pendingPhoto,
            isSubmitting = isSubmitting,
            onDismiss = { pendingPhotoBase64 = null },
            onSendRegular = {
                val currentReply = replyDraft
                viewModel.sendDirectMessage(
                    chatId = chatId,
                    participantIds = participantIds,
                    text = text,
                    imageData = pendingPhoto,
                    flameOnce = false,
                    replyToMessageId = currentReply?.messageId,
                    replyToSenderName = currentReply?.senderName,
                    replyToPreview = currentReply?.preview,
                    onSent = {
                        text = ""
                        replyDraft = null
                        pendingPhotoBase64 = null
                    }
                )
            },
            onSendFlame = {
                val currentReply = replyDraft
                viewModel.sendDirectMessage(
                    chatId = chatId,
                    participantIds = participantIds,
                    text = text,
                    imageData = pendingPhoto,
                    flameOnce = true,
                    replyToMessageId = currentReply?.messageId,
                    replyToSenderName = currentReply?.senderName,
                    replyToPreview = currentReply?.preview,
                    onSent = {
                        text = ""
                        replyDraft = null
                        pendingPhotoBase64 = null
                    }
                )
            }
        )
    }

    val zoomImg = zoomImageData
    if (zoomImg != null) {
        FullscreenZoomableImageDialog(
            imageData = zoomImg,
            title = otherName,
            onDismiss = { zoomImageData = null }
        )
    }

    val flameImg = activeFlameImageData
    if (flameImg != null) {
        FlameOnceViewerDialog(
            imageData = flameImg,
            senderName = otherName,
            onDismiss = { activeFlameImageData = null }
        )
    }

    val selectedMsg = focusedMessage
    if (selectedMsg != null) {
        val isMine = selectedMsg.senderId == activeAccountId
        val senderDisplay = if (isMine) currentProfile.displayName.ifBlank { "أنت" } else otherName
        val previewLabel = buildMessagePreview(
            text = selectedMsg.text,
            imageData = selectedMsg.imageData,
            audioData = selectedMsg.audioData,
            audioDurationSec = selectedMsg.audioDurationSec,
            sharedPostId = selectedMsg.sharedPostId,
            sharedPostAuthor = selectedMsg.sharedPostAuthor,
            flameOnce = selectedMsg.flameOnce
        )
        InstagramMessageOverlayDialog(
            senderLabel = senderDisplay,
            previewText = previewLabel,
            rawCopyText = selectedMsg.text,
            isMine = isMine,
            canUnsend = isMine,
            myReaction = selectedMsg.reactions[activeAccountId],
            timeLabel = formatRelativeArabicTime(selectedMsg.createdAt),
            onDismiss = { focusedMessage = null },
            onReact = { emoji ->
                focusedMessage = null
                if (!isConversationBlocked) {
                    viewModel.toggleDirectMessageReaction(
                        chatId = chatId,
                        messageId = selectedMsg.id,
                        currentReactions = selectedMsg.reactions,
                        emoji = emoji
                    )
                }
            },
            onReply = {
                focusedMessage = null
                if (!isConversationBlocked) {
                    replyDraft = ReplyDraft(
                        messageId = selectedMsg.id,
                        senderName = senderDisplay,
                        preview = previewLabel
                    )
                }
            },
            onCopy = {
                focusedMessage = null
                if (selectedMsg.text.isNotBlank()) {
                    clipboardManager.setText(AnnotatedString(selectedMsg.text))
                    Toast.makeText(context, "تم نسخ الرسالة", Toast.LENGTH_SHORT).show()
                }
            },
            onUnsend = {
                focusedMessage = null
                viewModel.deleteDirectMessage(chatId, selectedMsg.id)
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupChatDetailScreen(
    viewModel: MainViewModel,
    groupId: String,
    onBack: () -> Unit,
    onOpenProfile: (String) -> Unit,
    onOpenReel: (String) -> Unit = {}
) {
    BackHandler(onBack = onBack)

    val groupsState by viewModel.groupsState.collectAsStateWithLifecycle()
    val messagesState by viewModel.activeGroupMessagesState.collectAsStateWithLifecycle()
    val usersState by viewModel.usersState.collectAsStateWithLifecycle()
    val activeAccountId by viewModel.activeAccountId.collectAsStateWithLifecycle()
    val currentProfile by viewModel.currentProfile.collectAsStateWithLifecycle()
    val verifiedUserIds by viewModel.verifiedUserIds.collectAsStateWithLifecycle()
    val verifiedBadgeColors by viewModel.verifiedBadgeColors.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()

    val group = (groupsState as? UiState.Success)?.data?.firstOrNull { it.id == groupId }
    val usersList = remember(usersState) {
        (usersState as? UiState.Success)?.data.orEmpty()
    }
    val usersMap = remember(usersList, currentProfile) {
        usersList.associateBy { it.userId } + (currentProfile.userId to currentProfile)
    }
    val memberIds = group?.memberIds.orEmpty()
    val isAdmin = group != null && group.adminId == activeAccountId
    val isMember = group != null && memberIds.contains(activeAccountId)

    var text by remember { mutableStateOf("") }
    var isEncoding by remember { mutableStateOf(false) }
    var showMediaSourceSheet by remember { mutableStateOf(false) }
    var pendingPhotoBase64 by remember { mutableStateOf<String?>(null) }
    var zoomImageData by remember { mutableStateOf<String?>(null) }
    var activeFlamePair by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showGroupInfoSheet by remember { mutableStateOf(false) }
    var showAddMembersDialog by remember { mutableStateOf(false) }
    var replyDraft by remember { mutableStateOf<ReplyDraft?>(null) }
    var focusedMessage by remember { mutableStateOf<GroupMessage?>(null) }

    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val voiceRecorder = remember { VoiceAudioRecorder(context) }
    var isRecordingVoice by remember { mutableStateOf(false) }
    var recordingElapsedSec by remember { mutableLongStateOf(0L) }

    LaunchedEffect(isRecordingVoice) {
        recordingElapsedSec = 0L
        while (isRecordingVoice) {
            delay(1000L)
            recordingElapsedSec += 1L
            if (recordingElapsedSec >= 45L && isMember) {
                isRecordingVoice = false
                isEncoding = true
                val rec = voiceRecorder.stopAndEncode()
                isEncoding = false
                rec.onSuccess { (audioBase64, durationSec) ->
                    val currentReply = replyDraft
                    viewModel.sendGroupMessage(
                        groupId = groupId,
                        memberIds = memberIds,
                        text = "",
                        audioData = audioBase64,
                        audioDurationSec = durationSec,
                        replyToMessageId = currentReply?.messageId,
                        replyToSenderName = currentReply?.senderName,
                        replyToPreview = currentReply?.preview,
                        onSent = { replyDraft = null }
                    )
                }
            }
        }
    }

    DisposableEffect(groupId) {
        viewModel.setActiveGroup(groupId)
        onDispose {
            voiceRecorder.stopAndDiscard()
            viewModel.setActiveGroup(null)
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            if (granted && isMember && !isRecordingVoice) {
                if (voiceRecorder.startRecording().isSuccess) {
                    isRecordingVoice = true
                }
            }
        }
    )

    val galleryPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri: Uri? ->
            if (uri != null && isMember) {
                isEncoding = true
                scope.launch {
                    val encoded = ImageEncodingHelper.encodeUriToBase64(context, uri).getOrNull()
                    isEncoding = false
                    if (encoded != null) {
                        pendingPhotoBase64 = encoded
                    }
                }
            }
        }
    )

    val cameraPreviewLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview(),
        onResult = { bitmap ->
            if (bitmap != null && isMember) {
                isEncoding = true
                scope.launch {
                    val encoded = MediaEncodingHelper.bitmapToJpegBase64(bitmap, maxDimension = 960, initialQuality = 78)
                    isEncoding = false
                    pendingPhotoBase64 = encoded
                }
            }
        }
    )

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            if (granted) cameraPreviewLauncher.launch(null)
        }
    )

    val count = (messagesState as? UiState.Success)?.data?.size ?: 0
    val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    LaunchedEffect(count, isImeVisible) {
        if (count > 0) listState.animateScrollToItem(count - 1)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("group_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = group != null) { showGroupInfoSheet = true }
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UserAvatar(
                            photoUrl = group?.photoUrl,
                            displayName = group?.name ?: "مجموعة",
                            size = 38.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = group?.name ?: "مجموعة خاصة",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (group != null) {
                                    "${group.memberIds.size} أعضاء" + if (isAdmin) " · أنت الأدمن" else ""
                                } else {
                                    "غير متاح"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (group != null) {
                        IconButton(
                            onClick = { showGroupInfoSheet = true },
                            modifier = Modifier.testTag("group_info_button")
                        ) {
                            Icon(Icons.Outlined.Info, contentDescription = "إعدادات المجموعة")
                        }
                    }
                }
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (groupsState is UiState.Success && group == null) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(44.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "هذه المجموعة خاصة بالأعضاء فقط",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(onClick = onBack) {
                        Text("العودة للمحادثات")
                    }
                }
            } else {
                when (val state = messagesState) {
                    is UiState.Loading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    is UiState.Error -> ErrorStateView(message = state.message, modifier = Modifier.align(Alignment.Center))
                    is UiState.Success -> {
                        if (state.data.isEmpty()) {
                            Text(
                                text = "ابدأ الحديث في المجموعة!",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        } else {
                            val groupMsgs = state.data
                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(groupMsgs, key = { it.id }) { msg ->
                                    val isMine = msg.senderId == activeAccountId
                                    val senderProfile = usersMap[msg.senderId]
                                    val senderName = senderProfile?.displayName ?: msg.senderName
                                    SwipeToReplyContainer(
                                        messageKey = msg.id,
                                        enabled = isMember,
                                        onSwipeReply = {
                                            replyDraft = ReplyDraft(
                                                messageId = msg.id,
                                                senderName = if (isMine) currentProfile.displayName.ifBlank { "أنت" } else senderName,
                                                preview = buildMessagePreview(
                                                    text = msg.text,
                                                    imageData = msg.imageData,
                                                    audioData = msg.audioData,
                                                    audioDurationSec = msg.audioDurationSec,
                                                    sharedPostId = msg.sharedPostId,
                                                    sharedPostAuthor = msg.sharedPostAuthor,
                                                    flameOnce = msg.flameOnce
                                                )
                                            )
                                        },
                                        modifier = Modifier.animateItem()
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
                                            verticalAlignment = Alignment.Bottom
                                        ) {
                                            if (!isMine) {
                                                UserAvatar(
                                                    photoUrl = senderProfile?.photoUrl ?: msg.senderPhotoUrl,
                                                    displayName = senderName,
                                                    size = 30.dp,
                                                    onClick = { onOpenProfile(msg.senderId) }
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                            }
                                            ChatBubble(
                                                messageId = msg.id,
                                                senderLabel = if (isMine) null else senderName,
                                                senderVerified = !isMine && (senderProfile?.verified == true || verifiedUserIds.contains(msg.senderId)),
                                                senderVerifiedColor = verifiedBadgeColors[msg.senderId] ?: senderProfile?.verifiedColor,
                                                onSenderClick = if (isMine) null else ({ onOpenProfile(msg.senderId) }),
                                                text = msg.text,
                                                imageData = msg.imageData,
                                                audioData = msg.audioData,
                                                audioDurationSec = msg.audioDurationSec,
                                                sharedPostId = msg.sharedPostId,
                                                sharedPostAuthor = msg.sharedPostAuthor,
                                                sharedPostCaption = msg.sharedPostCaption,
                                                sharedPostMediaType = msg.sharedPostMediaType,
                                                flameOnce = msg.flameOnce,
                                                flameViewed = msg.flameViewed,
                                                replyToMessageId = msg.replyToMessageId,
                                                replyToSenderName = msg.replyToSenderName,
                                                replyToPreview = msg.replyToPreview,
                                                reactions = msg.reactions,
                                                currentUserId = activeAccountId,
                                                timeLabel = formatRelativeArabicTime(msg.createdAt),
                                                isMine = isMine,
                                                onImageClick = { img -> zoomImageData = img },
                                                onOpenFlame = { img ->
                                                    activeFlamePair = img to senderName
                                                    viewModel.markGroupMessageFlameViewed(groupId, msg.id)
                                                },
                                                onOpenReel = { postId -> onOpenReel(postId) },
                                                onReplyQuoteClick = { targetId ->
                                                    val idx = groupMsgs.indexOfFirst { it.id == targetId }
                                                    if (idx >= 0) {
                                                        scope.launch { listState.animateScrollToItem(idx) }
                                                    }
                                                },
                                                onReactionChipClick = { focusedMessage = msg },
                                                onLongPress = { focusedMessage = msg }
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

        if (isMember) {
            if (isRecordingVoice) {
                Column {
                    AnimatedVisibility(visible = replyDraft != null) {
                        replyDraft?.let { draft ->
                            ReplyComposerBanner(
                                reply = draft,
                                onCancel = { replyDraft = null }
                            )
                        }
                    }
                    VoiceRecordingComposerBar(
                        elapsedSec = recordingElapsedSec,
                        onCancel = {
                            voiceRecorder.stopAndDiscard()
                            isRecordingVoice = false
                        },
                        onSend = {
                            isRecordingVoice = false
                            scope.launch {
                                isEncoding = true
                                val rec = voiceRecorder.stopAndEncode()
                                isEncoding = false
                                rec.onSuccess { (audioBase64, durationSec) ->
                                    val currentReply = replyDraft
                                    viewModel.sendGroupMessage(
                                        groupId = groupId,
                                        memberIds = memberIds,
                                        text = "",
                                        audioData = audioBase64,
                                        audioDurationSec = durationSec,
                                        replyToMessageId = currentReply?.messageId,
                                        replyToSenderName = currentReply?.senderName,
                                        replyToPreview = currentReply?.preview,
                                        onSent = { replyDraft = null }
                                    )
                                }
                            }
                        }
                    )
                }
            } else {
                Column {
                    AnimatedVisibility(
                        visible = replyDraft != null,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        replyDraft?.let { draft ->
                            ReplyComposerBanner(
                                reply = draft,
                                onCancel = { replyDraft = null }
                            )
                        }
                    }
                    RichChatPillComposer(
                        text = text,
                        onTextChange = { if (it.length <= 1000) text = it },
                        isEncoding = isEncoding,
                        canSend = !isSubmitting,
                        onMediaClick = { showMediaSourceSheet = true },
                        onMicClick = {
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                if (voiceRecorder.startRecording().isSuccess) {
                                    isRecordingVoice = true
                                }
                            } else {
                                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        onSendClick = {
                            if (text.isNotBlank() && !isSubmitting) {
                                val currentReply = replyDraft
                                viewModel.sendGroupMessage(
                                    groupId = groupId,
                                    memberIds = memberIds,
                                    text = text,
                                    replyToMessageId = currentReply?.messageId,
                                    replyToSenderName = currentReply?.senderName,
                                    replyToPreview = currentReply?.preview,
                                    onSent = {
                                        text = ""
                                        replyDraft = null
                                    }
                                )
                            }
                        }
                    )
                }
            }
        }
    }

    if (showMediaSourceSheet) {
        MediaSourcePickerSheet(
            onDismiss = { showMediaSourceSheet = false },
            onPickGallery = {
                showMediaSourceSheet = false
                galleryPhotoPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onTakeCamera = {
                showMediaSourceSheet = false
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                    cameraPreviewLauncher.launch(null)
                } else {
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }
            }
        )
    }

    val pendingPhoto = pendingPhotoBase64
    if (pendingPhoto != null) {
        SendPhotoOrFlameDialog(
            imageData = pendingPhoto,
            isSubmitting = isSubmitting,
            onDismiss = { pendingPhotoBase64 = null },
            onSendRegular = {
                val currentReply = replyDraft
                viewModel.sendGroupMessage(
                    groupId = groupId,
                    memberIds = memberIds,
                    text = text,
                    imageData = pendingPhoto,
                    flameOnce = false,
                    replyToMessageId = currentReply?.messageId,
                    replyToSenderName = currentReply?.senderName,
                    replyToPreview = currentReply?.preview,
                    onSent = {
                        text = ""
                        replyDraft = null
                        pendingPhotoBase64 = null
                    }
                )
            },
            onSendFlame = {
                val currentReply = replyDraft
                viewModel.sendGroupMessage(
                    groupId = groupId,
                    memberIds = memberIds,
                    text = text,
                    imageData = pendingPhoto,
                    flameOnce = true,
                    replyToMessageId = currentReply?.messageId,
                    replyToSenderName = currentReply?.senderName,
                    replyToPreview = currentReply?.preview,
                    onSent = {
                        text = ""
                        replyDraft = null
                        pendingPhotoBase64 = null
                    }
                )
            }
        )
    }

    val zoomImg = zoomImageData
    if (zoomImg != null) {
        FullscreenZoomableImageDialog(
            imageData = zoomImg,
            title = group?.name,
            onDismiss = { zoomImageData = null }
        )
    }

    val flameData = activeFlamePair
    if (flameData != null) {
        FlameOnceViewerDialog(
            imageData = flameData.first,
            senderName = flameData.second,
            onDismiss = { activeFlamePair = null }
        )
    }

    val selectedGroupMsg = focusedMessage
    if (selectedGroupMsg != null) {
        val isMine = selectedGroupMsg.senderId == activeAccountId
        val senderProfile = usersMap[selectedGroupMsg.senderId]
        val senderName = if (isMine) {
            currentProfile.displayName.ifBlank { "أنت" }
        } else {
            senderProfile?.displayName ?: selectedGroupMsg.senderName
        }
        val previewLabel = buildMessagePreview(
            text = selectedGroupMsg.text,
            imageData = selectedGroupMsg.imageData,
            audioData = selectedGroupMsg.audioData,
            audioDurationSec = selectedGroupMsg.audioDurationSec,
            sharedPostId = selectedGroupMsg.sharedPostId,
            sharedPostAuthor = selectedGroupMsg.sharedPostAuthor,
            flameOnce = selectedGroupMsg.flameOnce
        )
        InstagramMessageOverlayDialog(
            senderLabel = senderName,
            previewText = previewLabel,
            rawCopyText = selectedGroupMsg.text,
            isMine = isMine,
            canUnsend = isMine || isAdmin,
            myReaction = selectedGroupMsg.reactions[activeAccountId],
            timeLabel = formatRelativeArabicTime(selectedGroupMsg.createdAt),
            onDismiss = { focusedMessage = null },
            onReact = { emoji ->
                focusedMessage = null
                if (isMember) {
                    viewModel.toggleGroupMessageReaction(
                        groupId = groupId,
                        messageId = selectedGroupMsg.id,
                        currentReactions = selectedGroupMsg.reactions,
                        emoji = emoji
                    )
                }
            },
            onReply = {
                focusedMessage = null
                if (isMember) {
                    replyDraft = ReplyDraft(
                        messageId = selectedGroupMsg.id,
                        senderName = senderName,
                        preview = previewLabel
                    )
                }
            },
            onCopy = {
                focusedMessage = null
                if (selectedGroupMsg.text.isNotBlank()) {
                    clipboardManager.setText(AnnotatedString(selectedGroupMsg.text))
                    Toast.makeText(context, "تم نسخ الرسالة", Toast.LENGTH_SHORT).show()
                }
            },
            onUnsend = {
                focusedMessage = null
                viewModel.deleteGroupMessage(groupId, selectedGroupMsg.id)
            }
        )
    }

    // Group Info & Admin Management ModalBottomSheet
    if (showGroupInfoSheet && group != null) {
        var editableName by remember(group.name) { mutableStateOf(group.name) }
        var isUpdatingGroupPhoto by remember { mutableStateOf(false) }

        val groupAvatarPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia(),
            onResult = { uri: Uri? ->
                if (uri != null && isAdmin) {
                    isUpdatingGroupPhoto = true
                    scope.launch {
                        val encoded = ImageEncodingHelper.encodeAvatarToBase64(context, uri).getOrNull()
                        isUpdatingGroupPhoto = false
                        if (encoded != null) {
                            viewModel.updateGroupInfo(
                                groupId = group.id,
                                name = editableName.ifBlank { group.name },
                                photoUrl = encoded,
                                updatePhoto = true
                            )
                        }
                    }
                }
            }
        )

        ModalBottomSheet(onDismissRequest = { showGroupInfoSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        UserAvatar(photoUrl = group.photoUrl, displayName = group.name, size = 62.dp)
                        if (isAdmin) {
                            Surface(
                                shape = CircleShape,
                                color = IgBlue,
                                modifier = Modifier
                                    .size(24.dp)
                                    .clickable {
                                        groupAvatarPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (isUpdatingGroupPhoto) {
                                        CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 2.dp, color = Color.White)
                                    } else {
                                        Icon(Icons.Filled.CameraAlt, contentDescription = "تغيير صورة المجموعة", tint = Color.White, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = group.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${group.memberIds.size} أعضاء",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (isAdmin) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = editableName,
                            onValueChange = { if (it.length <= 60) editableName = it },
                            label = { Text("تعديل اسم المجموعة") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                viewModel.updateGroupInfo(
                                    groupId = group.id,
                                    name = editableName,
                                    photoUrl = null,
                                    updatePhoto = false
                                )
                            },
                            enabled = editableName.isNotBlank() && editableName.trim() != group.name && !isSubmitting,
                            colors = ButtonDefaults.buttonColors(containerColor = IgBlue)
                        ) {
                            Text("حفظ", color = Color.White)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "أعضاء المجموعة",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    if (isAdmin) {
                        FilledTonalButton(
                            onClick = { showAddMembersDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("group_add_member_button")
                        ) {
                            Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إضافة عضو")
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.height(240.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(group.memberIds, key = { "gm_$it" }) { uid ->
                        val member = usersMap[uid]
                        val memberName = member?.displayName ?: uid.take(8)
                        val memberVerified = member?.verified == true || verifiedUserIds.contains(uid)
                        val memberColor = verifiedBadgeColors[uid] ?: member?.verifiedColor
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    showGroupInfoSheet = false
                                    onOpenProfile(uid)
                                }
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            UserAvatar(photoUrl = member?.photoUrl, displayName = memberName, size = 40.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(memberName, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    if (memberVerified) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        VerifiedBadge(size = 13.dp, colorKey = memberColor)
                                    }
                                    if (uid == group.adminId) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = IgBlue.copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                text = "الأدمن",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = IgBlue,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                if (member != null) {
                                    Text(
                                        text = "@${member.username}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (isAdmin && uid != group.adminId) {
                                IconButton(
                                    onClick = {
                                        val updated = group.memberIds.filter { it != uid }
                                        viewModel.updateGroupMembers(group.id, updated)
                                    },
                                    enabled = !isSubmitting,
                                    modifier = Modifier.testTag("kick_member_$uid")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PersonRemove,
                                        contentDescription = "إخراج من المجموعة",
                                        tint = IgHeartRed
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddMembersDialog && group != null && isAdmin) {
        val candidates = usersList.filter { !group.memberIds.contains(it.userId) }
        AlertDialog(
            onDismissRequest = { showAddMembersDialog = false },
            title = { Text("إضافة عضو للمجموعة", fontWeight = FontWeight.Bold) },
            text = {
                if (candidates.isEmpty()) {
                    Text("جميع المستخدمين المتاحين أعضاء بالفعل في هذه المجموعة.")
                } else {
                    LazyColumn(
                        modifier = Modifier.height(260.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(candidates, key = { "add_cand_${it.userId}" }) { candidate ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        val updated = (group.memberIds + candidate.userId).distinct()
                                        viewModel.updateGroupMembers(group.id, updated) {
                                            showAddMembersDialog = false
                                        }
                                    }
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                UserAvatar(photoUrl = candidate.photoUrl, displayName = candidate.displayName, size = 38.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(candidate.displayName, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = "@${candidate.username}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(Icons.Filled.PersonAdd, contentDescription = "إضافة", tint = IgBlue)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddMembersDialog = false }) {
                    Text("إغلاق")
                }
            }
        )
    }
}

@Composable
fun RoomChatDetailScreen(
    viewModel: MainViewModel,
    roomId: String,
    onBack: () -> Unit,
    onOpenProfile: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val roomsState by viewModel.roomsState.collectAsStateWithLifecycle()
    val messagesState by viewModel.activeRoomMessagesState.collectAsStateWithLifecycle()
    val activeAccountId by viewModel.activeAccountId.collectAsStateWithLifecycle()
    val verifiedUserIds by viewModel.verifiedUserIds.collectAsStateWithLifecycle()
    val verifiedBadgeColors by viewModel.verifiedBadgeColors.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()

    val room = (roomsState as? UiState.Success)?.data?.firstOrNull { it.id == roomId }
    var text by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    DisposableEffect(roomId) {
        viewModel.setActiveRoom(roomId)
        onDispose { viewModel.setActiveRoom(null) }
    }

    val count = (messagesState as? UiState.Success)?.data?.size ?: 0
    val isImeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    LaunchedEffect(count, isImeVisible) {
        if (count > 0) listState.animateScrollToItem(count - 1)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("room_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = room?.title ?: "غرفة النقاش",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = room?.description?.ifBlank { "غرفة عامة" } ?: "غرفة عامة",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (val state = messagesState) {
                is UiState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                is UiState.Error -> {
                    ErrorStateView(message = state.message, modifier = Modifier.align(Alignment.Center))
                }
                is UiState.Success -> {
                    if (state.data.isEmpty()) {
                        Text(
                            text = "كن أول من يبدأ الحوار في هذه الغرفة!",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    } else {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(state.data, key = { it.id }) { msg ->
                                val isMine = msg.senderId == activeAccountId
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateItem(),
                                    horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    if (!isMine) {
                                        UserAvatar(
                                            photoUrl = msg.senderPhotoUrl,
                                            displayName = msg.senderName,
                                            size = 32.dp,
                                            onClick = { onOpenProfile(msg.senderId) }
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }
                                    ChatBubble(
                                        messageId = msg.id,
                                        senderLabel = if (isMine) null else msg.senderName,
                                        senderVerified = !isMine && verifiedUserIds.contains(msg.senderId),
                                        senderVerifiedColor = verifiedBadgeColors[msg.senderId],
                                        onSenderClick = if (isMine) null else ({ onOpenProfile(msg.senderId) }),
                                        text = msg.text,
                                        imageData = null,
                                        timeLabel = formatRelativeArabicTime(msg.createdAt),
                                        isMine = isMine
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 3.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { if (it.length <= 1000) text = it },
                    placeholder = { Text("شارك برأيك في الغرفة...") },
                    maxLines = 4,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("room_message_input")
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (text.isNotBlank() && !isSubmitting) {
                            viewModel.sendRoomMessage(roomId, text) {
                                text = ""
                            }
                        }
                    },
                    enabled = text.isNotBlank() && !isSubmitting,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(IgBlue)
                        .testTag("room_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "إرسال",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun RichChatPillComposer(
    text: String,
    onTextChange: (String) -> Unit,
    isEncoding: Boolean,
    canSend: Boolean,
    onMediaClick: () -> Unit,
    onMicClick: () -> Unit,
    onSendClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onMediaClick,
                    enabled = !isEncoding && canSend,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(IgBlue)
                        .testTag("chat_camera_media_button")
                ) {
                    if (isEncoding) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.PhotoCamera,
                            contentDescription = "إرسال صورة أو فلام",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                BasicTextField(
                    value = text,
                    onValueChange = onTextChange,
                    maxLines = 4,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onBackground,
                        textDirection = TextDirection.ContentOrRtl
                    ),
                    cursorBrush = SolidColor(IgBlue),
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 8.dp)
                        .testTag("dm_message_input"),
                    decorationBox = { innerTextField ->
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (text.isEmpty()) {
                                Text(
                                    text = "مراسلة...",
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        textDirection = TextDirection.ContentOrRtl
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            innerTextField()
                        }
                    }
                )

                if (text.isBlank()) {
                    IconButton(
                        onClick = onMicClick,
                        enabled = !isEncoding && canSend,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .testTag("chat_mic_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Mic,
                            contentDescription = "إرسال فوكال",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                } else {
                    IconButton(
                        onClick = onSendClick,
                        enabled = canSend,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .testTag("dm_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "إرسال",
                            tint = IgBlue
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceRecordingComposerBar(
    elapsedSec: Long,
    onCancel: () -> Unit,
    onSend: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = IgHeartRed.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, IgHeartRed.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onCancel,
                    modifier = Modifier.testTag("voice_record_cancel")
                ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "إلغاء التسجيل", tint = IgHeartRed)
                }
                Icon(Icons.Filled.Mic, contentDescription = null, tint = IgHeartRed, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "جاري التسجيل... ${elapsedSec}ث / 45ث",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = IgHeartRed,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onSend,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(IgBlue)
                        .testTag("voice_record_send")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "إرسال الفوكال",
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MediaSourcePickerSheet(
    onDismiss: () -> Unit,
    onPickGallery: () -> Unit,
    onTakeCamera: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "إرسال صورة أو فلام 🔥",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onTakeCamera)
                    .testTag("pick_camera_photo")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = null, tint = IgBlue)
                    Column {
                        Text("التقاط صورة بالكاميرا", fontWeight = FontWeight.Bold)
                        Text("صوّر لحظتك الآن", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onPickGallery)
                    .testTag("pick_gallery_photo")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = IgBlue)
                    Column {
                        Text("اختيار صورة من المعرض", fontWeight = FontWeight.Bold)
                        Text("صورة عادية أو فلام لمرة واحدة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun SendPhotoOrFlameDialog(
    imageData: String,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSendRegular: () -> Unit,
    onSendFlame: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("اختر نوع الإرسال", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                EncodedPhotoImage(
                    imageData = imageData,
                    contentDescription = "معاينة الصورة",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                Text(
                    text = "يمكنك إرسالها كصورة دائمة (قابلة للتكبير)، أو كفلام 🔥 تُفتح لمرة واحدة فقط ثم تختفي.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onSendFlame,
                    enabled = !isSubmitting,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5722)),
                    modifier = Modifier.testTag("send_flame_photo_button")
                ) {
                    Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("فلام 🔥", color = Color.White, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onSendRegular,
                    enabled = !isSubmitting,
                    colors = ButtonDefaults.buttonColors(containerColor = IgBlue),
                    modifier = Modifier.testTag("send_regular_photo_button")
                ) {
                    Text("صورة عادية", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}

@Composable
private fun FlameOnceViewerDialog(
    imageData: String,
    senderName: String,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .clickable(onClick = onDismiss)
        ) {
            EncodedPhotoImage(
                imageData = imageData,
                contentDescription = "فلام مشاهدة مرة واحدة",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(Color.Black.copy(alpha = 0.52f))
                    .padding(horizontal = 14.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = Color(0xFFFF7043))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "فلام من $senderName · عرض لمرة واحدة",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "إغلاق", tint = Color.White)
                }
            }
        }
    }
}

private data class ReplyDraft(
    val messageId: String,
    val senderName: String,
    val preview: String
)

private fun buildMessagePreview(
    text: String,
    imageData: String?,
    audioData: String?,
    audioDurationSec: Long?,
    sharedPostId: String?,
    sharedPostAuthor: String?,
    flameOnce: Boolean
): String = when {
    text.isNotBlank() -> text.trim().take(140)
    flameOnce -> "🔥 صورة فلام"
    !audioData.isNullOrBlank() -> "🎤 رسالة صوتية (${audioDurationSec ?: 1}ث)"
    !sharedPostId.isNullOrBlank() -> "🎬 ريلز: ${sharedPostAuthor ?: "midogram"}"
    !imageData.isNullOrBlank() -> "📷 صورة"
    else -> "رسالة"
}

@Composable
private fun SwipeToReplyContainer(
    messageKey: String,
    enabled: Boolean,
    onSwipeReply: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val offsetX = remember(messageKey) { Animatable(0f) }
    var triggeredHaptic by remember(messageKey) { mutableStateOf(false) }

    val maxDragPx = with(density) { 74.dp.toPx() }
    val triggerPx = with(density) { 46.dp.toPx() }
    val progress = (abs(offsetX.value) / triggerPx).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (enabled) {
                    Modifier.pointerInput(messageKey) {
                        detectHorizontalDragGestures(
                            onDragStart = { triggeredHaptic = false },
                            onHorizontalDrag = { _, dragAmount ->
                                val next = (offsetX.value + dragAmount).coerceIn(-maxDragPx, maxDragPx)
                                scope.launch { offsetX.snapTo(next) }
                                if (abs(next) >= triggerPx && !triggeredHaptic) {
                                    triggeredHaptic = true
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                } else if (abs(next) < triggerPx * 0.7f) {
                                    triggeredHaptic = false
                                }
                            },
                            onDragEnd = {
                                val shouldReply = abs(offsetX.value) >= triggerPx
                                if (shouldReply) {
                                    onSwipeReply()
                                }
                                scope.launch {
                                    offsetX.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMedium
                                        )
                                    )
                                }
                            },
                            onDragCancel = {
                                scope.launch {
                                    offsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                                }
                            }
                        )
                    }
                } else {
                    Modifier
                }
            )
    ) {
        if (abs(offsetX.value) > 2f) {
            val iconAlignment = if (offsetX.value >= 0f) Alignment.CenterStart else Alignment.CenterEnd
            Surface(
                shape = CircleShape,
                color = if (progress >= 1f) IgBlue else MaterialTheme.colorScheme.surfaceVariant,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .align(iconAlignment)
                    .padding(horizontal = 6.dp)
                    .size(34.dp)
                    .scale(0.65f + (0.4f * progress))
                    .alpha(progress)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Reply,
                        contentDescription = "رد",
                        tint = if (progress >= 1f) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
        ) {
            content()
        }
    }
}

@Composable
private fun ReplyComposerBanner(
    reply: ReplyDraft,
    onCancel: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(top = 6.dp)
            .clip(RoundedCornerShape(14.dp))
            .testTag("reply_composer_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(34.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(IgBlue)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "الرد على ${reply.senderName}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = IgBlue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = reply.preview,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onCancel,
                modifier = Modifier
                    .size(32.dp)
                    .testTag("cancel_reply_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "إلغاء الرد",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun InstagramMessageOverlayDialog(
    senderLabel: String,
    previewText: String,
    rawCopyText: String,
    isMine: Boolean,
    canUnsend: Boolean,
    myReaction: String?,
    timeLabel: String,
    onDismiss: () -> Unit,
    onReact: (String) -> Unit,
    onReply: () -> Unit,
    onCopy: () -> Unit,
    onUnsend: () -> Unit
) {
    val quickEmojis = remember { listOf("❤️", "😂", "😮", "😢", "😡", "👍") }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.65f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 330.dp)
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
            ) {
                // 1. Instagram Emoji Reaction Bar
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 10.dp,
                    shadowElevation = 12.dp,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .testTag("instagram_reaction_bar")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        quickEmojis.forEach { emoji ->
                            val selected = myReaction == emoji
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) IgBlue.copy(alpha = 0.18f) else Color.Transparent)
                                    .clickable { onReact(emoji) }
                                    .testTag("reaction_emoji_$emoji")
                            ) {
                                Text(text = emoji, fontSize = 23.sp)
                            }
                        }
                    }
                }

                // 2. Focused Message Preview Bubble
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isMine) IgBlue else MaterialTheme.colorScheme.surfaceVariant,
                    tonalElevation = 6.dp,
                    modifier = Modifier.widthIn(max = 280.dp)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Text(
                            text = senderLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isMine) Color.White.copy(alpha = 0.85f) else IgBlue
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = previewText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = timeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isMine) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // 3. Instagram Long-Press Action Menu Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp,
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .widthIn(min = 210.dp, max = 250.dp)
                        .testTag("message_long_press_menu")
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onReply)
                                .padding(horizontal = 16.dp, vertical = 13.dp)
                                .testTag("msg_action_reply"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "رد",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Reply,
                                contentDescription = "رد",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        if (rawCopyText.isNotBlank()) {
                            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onCopy)
                                    .padding(horizontal = 16.dp, vertical = 13.dp)
                                    .testTag("msg_action_copy"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "نسخ",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = "نسخ",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        if (canUnsend) {
                            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onUnsend)
                                    .padding(horizontal = 16.dp, vertical = 13.dp)
                                    .testTag("msg_action_unsend"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "إلغاء الإرسال",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = IgHeartRed,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "إلغاء الإرسال",
                                    tint = IgHeartRed,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatBubble(
    messageId: String,
    senderLabel: String?,
    senderVerified: Boolean = false,
    senderVerifiedColor: String? = null,
    onSenderClick: (() -> Unit)? = null,
    text: String,
    imageData: String?,
    audioData: String? = null,
    audioDurationSec: Long? = null,
    sharedPostId: String? = null,
    sharedPostAuthor: String? = null,
    sharedPostCaption: String? = null,
    sharedPostMediaType: String? = null,
    flameOnce: Boolean = false,
    flameViewed: Boolean = false,
    replyToMessageId: String? = null,
    replyToSenderName: String? = null,
    replyToPreview: String? = null,
    reactions: Map<String, String> = emptyMap(),
    currentUserId: String = "",
    timeLabel: String,
    isMine: Boolean,
    onImageClick: (String) -> Unit = {},
    onOpenFlame: (String) -> Unit = {},
    onOpenReel: (String) -> Unit = {},
    onReplyQuoteClick: ((String) -> Unit)? = null,
    onReactionChipClick: (() -> Unit)? = null,
    onLongPress: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val bubbleShape = RoundedCornerShape(
        topStart = 20.dp,
        topEnd = 20.dp,
        bottomStart = if (isMine) 20.dp else 6.dp,
        bottomEnd = if (isMine) 6.dp else 20.dp
    )
    val outgoingGradient = remember {
        Brush.linearGradient(listOf(IgPurple, Color(0xFF5851DB), IgBlue))
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
    ) {
        Column(
            horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 290.dp)
                    .clip(bubbleShape)
                    .then(
                        if (isMine) {
                            Modifier.background(outgoingGradient)
                        } else {
                            Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
                        }
                    )
                    .then(
                        if (onLongPress != null) {
                            Modifier.combinedClickable(
                                onClick = {},
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onLongPress()
                                }
                            )
                        } else {
                            Modifier
                        }
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Column {
                    if (!senderLabel.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(enabled = onSenderClick != null) { onSenderClick?.invoke() }
                                .padding(vertical = 1.dp)
                        ) {
                            Text(
                                text = senderLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = IgBlue
                            )
                            if (senderVerified) {
                                Spacer(modifier = Modifier.width(4.dp))
                                VerifiedBadge(size = 13.dp, colorKey = senderVerifiedColor)
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                    }

                    // Quoted Reply Preview Block (Instagram style)
                    if (!replyToPreview.isNullOrBlank() || !replyToSenderName.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isMine) Color.Black.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = !replyToMessageId.isNullOrBlank() && onReplyQuoteClick != null) {
                                    if (!replyToMessageId.isNullOrBlank()) {
                                        onReplyQuoteClick?.invoke(replyToMessageId)
                                    }
                                }
                                .testTag("quoted_reply_$messageId")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(2.5.dp)
                                        .height(28.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(if (isMine) Color.White else IgBlue)
                                )
                                Spacer(modifier = Modifier.width(7.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    if (!replyToSenderName.isNullOrBlank()) {
                                        Text(
                                            text = replyToSenderName,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isMine) Color.White else IgBlue,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (!replyToPreview.isNullOrBlank()) {
                                        Text(
                                            text = replyToPreview,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isMine) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Shared Reel Card (tap to open the Reel directly!)
                    if (!sharedPostId.isNullOrBlank()) {
                        val isVideoOrAudioReel = sharedPostMediaType == "VIDEO_REEL" || sharedPostMediaType == "PHOTO_AUDIO"
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isMine) Color.Black.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                0.5.dp,
                                if (isMine) Color.White.copy(alpha = 0.25f) else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onOpenReel(sharedPostId) }
                                .testTag("shared_reel_card_$sharedPostId")
                        ) {
                            Column {
                                if (!imageData.isNullOrBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(155.dp)
                                    ) {
                                        EncodedPhotoImage(
                                            imageData = imageData,
                                            contentDescription = "ريلز مشارك",
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = Color.Black.copy(alpha = 0.6f),
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(Icons.Filled.Movie, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                                Text(
                                                    text = if (isVideoOrAudioReel) "ريلز" else "منشور",
                                                    color = Color.White,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "🎬 ${sharedPostAuthor ?: "منشور midogram"}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (!sharedPostCaption.isNullOrBlank()) {
                                        Text(
                                            text = sharedPostCaption,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            color = if (isMine) Color.White.copy(alpha = 0.86f) else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "اضغط للمشاهدة في الريلز ↗",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isMine) Color.White else IgBlue
                                    )
                                }
                            }
                        }
                        if (text.isNotBlank()) Spacer(modifier = Modifier.height(6.dp))
                    } else if (flameOnce) {
                        // Flame (View-Once Photo) Bubble
                        val canOpenFlame = !isMine && !flameViewed && !imageData.isNullOrBlank()
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = when {
                                flameViewed -> if (isMine) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface
                                canOpenFlame -> Color(0xFFFF5722)
                                else -> if (isMine) Color.White.copy(alpha = 0.2f) else Color(0xFFFF5722).copy(alpha = 0.16f)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(enabled = canOpenFlame) {
                                    imageData?.let { onOpenFlame(it) }
                                }
                                .testTag("flame_bubble_$messageId")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = if (flameViewed) {
                                        if (isMine) Color.White.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        if (canOpenFlame) Color.White else Color(0xFFFF7043)
                                    },
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = when {
                                        flameViewed -> "تمت مشاهدة الفلام"
                                        isMine -> "صورة فلام 🔥 (لم تُفتح بعد)"
                                        else -> "صورة فلام 🔥 · اضغط للمشاهدة مرة واحدة"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        canOpenFlame -> Color.White
                                        isMine -> Color.White
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                        if (text.isNotBlank()) Spacer(modifier = Modifier.height(6.dp))
                    } else if (!imageData.isNullOrBlank()) {
                        // Normal Tap-to-Expand Photo
                        EncodedPhotoImage(
                            imageData = imageData,
                            contentDescription = "صورة في المحادثة",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onImageClick(imageData) }
                                .testTag("chat_photo_$messageId")
                        )
                        if (text.isNotBlank()) Spacer(modifier = Modifier.height(6.dp))
                    }

                    // Voice Note Bubble
                    if (!audioData.isNullOrBlank()) {
                        AudioMessagePlayerPill(
                            messageId = messageId,
                            audioBase64 = audioData,
                            durationSec = audioDurationSec ?: 1L,
                            isMine = isMine
                        )
                        if (text.isNotBlank()) Spacer(modifier = Modifier.height(4.dp))
                    }

                    if (text.isNotBlank()) {
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isMine) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (reactions.isNotEmpty()) {
                val distinctEmojis = reactions.values.distinct()
                val hasMyReaction = reactions.containsKey(currentUserId)
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (hasMyReaction) 1.dp else 0.5.dp,
                        color = if (hasMyReaction) IgBlue else MaterialTheme.colorScheme.outlineVariant
                    ),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .offset(y = (-6).dp)
                        .padding(horizontal = 8.dp)
                        .clip(CircleShape)
                        .clickable(enabled = onReactionChipClick != null) { onReactionChipClick?.invoke() }
                        .testTag("message_reactions_pill_$messageId")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        distinctEmojis.take(4).forEach { emoji ->
                            Text(text = emoji, fontSize = 13.sp)
                        }
                        if (reactions.size > 1) {
                            Text(
                                text = reactions.size.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
