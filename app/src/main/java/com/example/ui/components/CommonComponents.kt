package com.example.ui.components

import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.ImageEncodingHelper
import com.example.data.MediaEncodingHelper
import com.example.data.SharedAudioPlayer
import com.example.data.model.Post
import com.example.data.model.Story
import com.example.ui.theme.IgBlue
import com.example.ui.theme.IgHeartRed
import com.example.ui.theme.IgMagenta
import com.example.ui.theme.StoryRingColors
import com.google.firebase.Timestamp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

fun parseHexColor(hex: String?, fallback: Color = IgMagenta): Color {
    if (hex.isNullOrBlank()) return fallback
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (_: Exception) {
        fallback
    }
}

fun formatRelativeArabicTime(timestamp: Timestamp?): String {
    if (timestamp == null) return "الآن"
    val diffSec = ((System.currentTimeMillis() - timestamp.toDate().time) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60 -> "الآن"
        diffSec < 3600 -> "منذ ${diffSec / 60} د"
        diffSec < 86400 -> "منذ ${diffSec / 3600} س"
        else -> "منذ ${diffSec / 86400} ي"
    }
}

enum class VerifiedBadgeStyle(
    val key: String,
    val arabicLabel: String,
    val colors: List<Color>
) {
    BLUE("BLUE", "أزرق رسمي", listOf(Color(0xFF0095F6), Color(0xFF0095F6))),
    GOLD("GOLD", "ذهبي ملكي", listOf(Color(0xFFFBBF24), Color(0xFFD97706))),
    PURPLE("PURPLE", "أرجواني", listOf(Color(0xFFA855F7), Color(0xFF6D28D9))),
    PINK("PINK", "وردي نيون", listOf(Color(0xFFEC4899), Color(0xFFDD2A7B))),
    GREEN("GREEN", "زمردي", listOf(Color(0xFF10B981), Color(0xFF059669))),
    RED("RED", "ياقوتي", listOf(Color(0xFFEF4444), Color(0xFFDC2626))),
    CYAN("CYAN", "فيروزي", listOf(Color(0xFF06B6D4), Color(0xFF0284C7))),
    ORANGE("ORANGE", "برتقالي", listOf(Color(0xFFF97316), Color(0xFFEA580C))),
    SILVER("SILVER", "بلاتيني", listOf(Color(0xFF94A3B8), Color(0xFF475569))),
    RAINBOW(
        "RAINBOW",
        "قوس قزح",
        listOf(
            Color(0xFFF58529),
            Color(0xFFDD2A7B),
            Color(0xFF8134AF),
            Color(0xFF0095F6),
            Color(0xFF10B981)
        )
    );

    companion object {
        fun fromKey(key: String?): VerifiedBadgeStyle {
            if (key.isNullOrBlank()) return BLUE
            return entries.firstOrNull { it.key.equals(key.trim(), ignoreCase = true) } ?: BLUE
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun UserAvatar(
    photoUrl: String?,
    displayName: String,
    size: Dp = 42.dp,
    hasStoryRing: Boolean = false,
    isOnline: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null
) {
    val initial = displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "M"
    val palette = listOf(
        Color(0xFFDD2A7B),
        Color(0xFF0095F6),
        Color(0xFF8134AF),
        Color(0xFFF58529),
        Color(0xFF10B981)
    )
    val bgColor = palette[abs(displayName.hashCode()) % palette.size]

    val totalSize = if (hasStoryRing) size + 6.dp else size
    val interactionModifier = when {
        onLongClick != null || onClick != null -> Modifier.combinedClickable(
            onClick = { onClick?.invoke() },
            onLongClick = onLongClick
        )
        else -> Modifier
    }
    val outerModifier = Modifier
        .size(totalSize)
        .clip(CircleShape)
        .then(
            if (hasStoryRing) {
                Modifier
                    .background(Brush.sweepGradient(StoryRingColors + StoryRingColors.first()), CircleShape)
                    .padding(2.5.dp)
                    .background(MaterialTheme.colorScheme.background, CircleShape)
                    .padding(2.dp)
            } else {
                Modifier
            }
        )
        .then(interactionModifier)

    val encodedBytes = remember(photoUrl) {
        if (!photoUrl.isNullOrBlank() && !photoUrl.startsWith("http")) {
            ImageEncodingHelper.decodeBase64ToBytes(photoUrl)
        } else {
            null
        }
    }

    Box(modifier = Modifier.size(totalSize), contentAlignment = Alignment.Center) {
        Box(modifier = outerModifier, contentAlignment = Alignment.Center) {
            when {
                encodedBytes != null -> {
                    AsyncImage(
                        model = encodedBytes,
                        contentDescription = displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                }
                !photoUrl.isNullOrBlank() && photoUrl.startsWith("http") -> {
                    AsyncImage(
                        model = photoUrl,
                        contentDescription = displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                }
                else -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(bgColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initial,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
        if (isOnline) {
            val dotSize = (size * 0.26f).coerceIn(11.dp, 16.dp)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(Color(0xFF1CD14F))
                    .border(2.dp, MaterialTheme.colorScheme.background, CircleShape)
            )
        }
    }
}

@Composable
fun VerifiedBadge(
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
    colorKey: String? = null
) {
    val style = VerifiedBadgeStyle.fromKey(colorKey)
    val distinctColors = style.colors.distinct()
    if (distinctColors.size <= 1) {
        Icon(
            imageVector = Icons.Filled.Verified,
            contentDescription = "حساب موثق (${style.arabicLabel})",
            tint = distinctColors.firstOrNull() ?: IgBlue,
            modifier = modifier.size(size)
        )
    } else {
        Icon(
            imageVector = Icons.Filled.Verified,
            contentDescription = "حساب موثق (${style.arabicLabel})",
            tint = style.colors.first(),
            modifier = modifier
                .size(size)
                .graphicsLayer(alpha = 0.99f)
                .drawWithCache {
                    val brush = Brush.linearGradient(style.colors)
                    onDrawWithContent {
                        drawContent()
                        drawRect(brush = brush, blendMode = BlendMode.SrcAtop)
                    }
                }
        )
    }
}

@Composable
fun EncodedPhotoImage(
    imageData: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current
    val request = remember(imageData, context) {
        if (imageData.startsWith("http")) {
            ImageRequest.Builder(context)
                .data(imageData)
                .build()
        } else {
            val bytes = ImageEncodingHelper.decodeBase64ToBytes(imageData)
            if (bytes != null) {
                val key = "b64_${imageData.length}_${imageData.hashCode()}_${imageData.takeLast(16)}"
                ImageRequest.Builder(context)
                    .data(bytes)
                    .memoryCacheKey(key)
                    .build()
            } else {
                null
            }
        }
    }
    if (request != null) {
        AsyncImage(
            model = request,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    }
}

@Composable
fun StoryBubbleItem(
    story: Story,
    authorVerified: Boolean = false,
    authorVerifiedColor: String? = null,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(78.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .testTag("story_item_${story.id}")
    ) {
        UserAvatar(
            photoUrl = story.authorPhotoUrl,
            displayName = story.authorName,
            size = 64.dp,
            hasStoryRing = true
        )
        Spacer(modifier = Modifier.height(5.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = story.authorUsername.ifBlank { story.authorName },
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (authorVerified) {
                Spacer(modifier = Modifier.width(3.dp))
                VerifiedBadge(size = 11.dp, colorKey = authorVerifiedColor)
            }
        }
    }
}

@Composable
fun VideoReelSurfacePlayer(
    videoKey: String,
    videoBase64: String,
    modifier: Modifier = Modifier,
    isActive: Boolean = true,
    isMuted: Boolean = false,
    onToggleMute: (() -> Unit)? = null,
    showMuteBadge: Boolean = true
) {
    val context = LocalContext.current
    val tempFile = remember(videoKey, videoBase64) {
        MediaEncodingHelper.getOrCreateTempMediaFile(
            context = context,
            cacheKey = "vid_$videoKey",
            base64Data = videoBase64,
            extension = "mp4"
        )
    }
    var mediaPlayer by remember(tempFile) { mutableStateOf<MediaPlayer?>(null) }
    var isPrepared by remember(tempFile) { mutableStateOf(false) }

    LaunchedEffect(mediaPlayer, isPrepared, isActive, isMuted) {
        val mp = mediaPlayer ?: return@LaunchedEffect
        if (!isPrepared) return@LaunchedEffect
        val vol = if (isMuted) 0f else 1f
        runCatching { mp.setVolume(vol, vol) }
        if (isActive) {
            runCatching { if (!mp.isPlaying) mp.start() }
        } else {
            runCatching { if (mp.isPlaying) mp.pause() }
        }
    }

    DisposableEffect(tempFile) {
        onDispose {
            runCatching { mediaPlayer?.stop() }
            runCatching { mediaPlayer?.release() }
            mediaPlayer = null
            isPrepared = false
        }
    }

    Box(modifier = modifier.background(Color.Black)) {
        if (tempFile != null) {
            AndroidView(
                factory = { ctx ->
                    TextureView(ctx).apply {
                        surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                            override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
                                runCatching {
                                    mediaPlayer?.release()
                                    val mp = MediaPlayer().apply {
                                        setDataSource(tempFile.absolutePath)
                                        setSurface(Surface(st))
                                        setVideoScalingMode(MediaPlayer.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING)
                                        isLooping = true
                                        setOnPreparedListener { preparedMp ->
                                            isPrepared = true
                                            val vol = if (isMuted) 0f else 1f
                                            preparedMp.setVolume(vol, vol)
                                            if (isActive) preparedMp.start()
                                        }
                                        setOnErrorListener { _, _, _ -> true }
                                        prepareAsync()
                                    }
                                    mediaPlayer = mp
                                }
                            }

                            override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) = Unit

                            override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                                runCatching { mediaPlayer?.stop() }
                                runCatching { mediaPlayer?.release() }
                                mediaPlayer = null
                                isPrepared = false
                                return true
                            }

                            override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                        }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        if (showMuteBadge && onToggleMute != null) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.56f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggleMute)
                    .testTag("video_mute_toggle_$videoKey")
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = if (isMuted) "تشغيل الصوت" else "كتم الصوت",
                    tint = Color.White,
                    modifier = Modifier.padding(8.dp).size(18.dp)
                )
            }
        }
    }
}

@Composable
fun AudioPostBadgeBar(
    postId: String,
    audioBase64: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val playingKey by SharedAudioPlayer.playingKey.collectAsStateWithLifecycle()
    val audioKey = "post_$postId"
    val isPlaying = playingKey == audioKey

    DisposableEffect(audioKey) {
        onDispose {
            if (SharedAudioPlayer.playingKey.value == audioKey) {
                SharedAudioPlayer.stop()
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = Color.Black.copy(alpha = 0.65f),
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .clickable {
                SharedAudioPlayer.togglePlay(context, audioKey, audioBase64, looping = true)
            }
            .testTag("audio_post_toggle_$postId")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.AutoMirrored.Filled.VolumeUp else Icons.Filled.MusicNote,
                contentDescription = if (isPlaying) "إيقاف الصوت" else "تشغيل الصوت",
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = if (isPlaying) "يعمل الصوت" else "تشغيل الصوت",
                color = Color.White,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun AudioMessagePlayerPill(
    messageId: String,
    audioBase64: String,
    durationSec: Long,
    isMine: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val playingKey by SharedAudioPlayer.playingKey.collectAsStateWithLifecycle()
    val audioKey = "msg_$messageId"
    val isPlaying = playingKey == audioKey
    val fgColor = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface
    val barHeights = remember { listOf(8, 16, 12, 22, 14, 19, 10, 20, 14, 9, 17, 11) }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable {
                SharedAudioPlayer.togglePlay(context, audioKey, audioBase64, looping = false)
            }
            .padding(vertical = 4.dp, horizontal = 2.dp)
            .testTag("voice_msg_player_$messageId"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = if (isMine) Color.White.copy(alpha = 0.22f) else IgBlue.copy(alpha = 0.16f),
            modifier = Modifier.size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (isPlaying) "إيقاف الفوكال" else "تشغيل الفوكال",
                    tint = if (isMine) Color.White else IgBlue,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.5.dp)
        ) {
            barHeights.forEachIndexed { idx, h ->
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(h.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (isPlaying && idx % 2 == 0) fgColor
                            else fgColor.copy(alpha = 0.6f)
                        )
                )
            }
        }
        Text(
            text = "${durationSec.coerceAtLeast(1L)}ث",
            color = fgColor.copy(alpha = 0.9f),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun FullscreenZoomableImageDialog(
    imageData: String,
    title: String? = null,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        var scale by remember { mutableFloatStateOf(1f) }
        var offset by remember { mutableStateOf(Offset.Zero) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val newScale = (scale * zoom).coerceIn(1f, 4f)
                        scale = newScale
                        offset = if (newScale > 1f) {
                            Offset(offset.x + pan.x, offset.y + pan.y)
                        } else {
                            Offset.Zero
                        }
                    }
                }
        ) {
            EncodedPhotoImage(
                imageData = imageData,
                contentDescription = title ?: "عرض مكبّر",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!title.isNullOrBlank()) {
                    Text(
                        text = title,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_fullscreen_image_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "إغلاق",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun PostCard(
    post: Post,
    isLiked: Boolean,
    isSaved: Boolean = false,
    isOwnPost: Boolean,
    isFollowingAuthor: Boolean = true,
    authorHasStory: Boolean = false,
    authorVerified: Boolean = false,
    authorVerifiedColor: String? = null,
    onLikeClick: () -> Unit,
    onSaveClick: () -> Unit = {},
    onCommentClick: () -> Unit,
    onAuthorClick: () -> Unit,
    onFollowClick: () -> Unit = {},
    onMessageAuthorClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onOpenReel: (() -> Unit)? = null
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var showDoubleTapHeart by remember { mutableStateOf(false) }

    LaunchedEffect(showDoubleTapHeart) {
        if (showDoubleTapHeart) {
            delay(650L)
            showDoubleTapHeart = false
        }
    }

    val heartScale by animateFloatAsState(
        targetValue = if (isLiked) 1.15f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "heart_scale"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Instagram Post Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            UserAvatar(
                photoUrl = post.authorPhotoUrl,
                displayName = post.authorName,
                size = 36.dp,
                hasStoryRing = authorHasStory,
                onClick = onAuthorClick
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onAuthorClick)
                    .padding(vertical = 2.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = post.authorUsername.ifBlank { post.authorName },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (authorVerified) {
                        Spacer(modifier = Modifier.width(4.dp))
                        VerifiedBadge(size = 15.dp, colorKey = authorVerifiedColor)
                    }
                }
                if (post.authorName.isNotBlank() && post.authorName != post.authorUsername) {
                    Text(
                        text = post.authorName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (!isOwnPost && !isFollowingAuthor) {
                TextButton(
                    onClick = onFollowClick,
                    modifier = Modifier.testTag("post_follow_${post.id}")
                ) {
                    Text(
                        text = "متابعة",
                        color = IgBlue,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            if (isOwnPost) {
                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.testTag("post_more_${post.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = "خيارات المنشور"
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("حذف المنشور") },
                            leadingIcon = {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = null)
                            },
                            onClick = {
                                menuExpanded = false
                                onDeleteClick()
                            }
                        )
                    }
                }
            }
        }

        // Full-Bleed Instagram Media / Video Reel / Audio Photo / Gradient Post
        var isVideoMuted by remember(post.id) { mutableStateOf(false) }
        var isVideoActive by remember(post.id) { mutableStateOf(true) }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(post.id, isLiked) {
                    detectTapGestures(
                        onDoubleTap = {
                            showDoubleTapHeart = true
                            if (!isLiked) onLikeClick()
                        },
                        onTap = {
                            if (!post.videoData.isNullOrBlank()) {
                                isVideoActive = !isVideoActive
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            if (!post.videoData.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.88f)
                ) {
                    VideoReelSurfacePlayer(
                        videoKey = "feed_${post.id}",
                        videoBase64 = post.videoData,
                        isActive = isVideoActive,
                        isMuted = isVideoMuted,
                        onToggleMute = { isVideoMuted = !isVideoMuted },
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.62f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable(enabled = onOpenReel != null) { onOpenReel?.invoke() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Movie,
                                contentDescription = "فيديو ريلز",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "ريلز",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    if (!isVideoActive) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "تشغيل",
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(64.dp)
                                .background(Color.Black.copy(alpha = 0.4f), CircleShape)
                                .padding(12.dp)
                        )
                    }
                }
            } else if (!post.imageData.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                ) {
                    EncodedPhotoImage(
                        imageData = post.imageData,
                        contentDescription = post.caption.ifBlank { "صورة من ${post.authorName}" },
                        modifier = Modifier.fillMaxSize()
                    )
                    if (!post.audioData.isNullOrBlank()) {
                        AudioPostBadgeBar(
                            postId = post.id,
                            audioBase64 = post.audioData,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(12.dp)
                        )
                    }
                }
            } else if (post.caption.isNotBlank()) {
                val baseColor = parseHexColor(post.accentHex, IgMagenta)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.15f)
                        .background(
                            Brush.linearGradient(
                                listOf(baseColor, baseColor.copy(alpha = 0.72f))
                            )
                        )
                        .padding(28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = post.caption,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = showDoubleTapHeart,
                enter = scaleIn(initialScale = 0.4f) + fadeIn(),
                exit = scaleOut(targetScale = 1.3f) + fadeOut()
            ) {
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.size(92.dp)
                )
            }
        }

        // Classic Instagram Action Row (Like, Comment, Share/Send ... Bookmark)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onLikeClick,
                modifier = Modifier.testTag("like_button_${post.id}")
            ) {
                Icon(
                    imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = if (isLiked) "إلغاء الإعجاب" else "إعجاب",
                    tint = if (isLiked) IgHeartRed else MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier
                        .size(26.dp)
                        .scale(heartScale)
                )
            }

            IconButton(
                onClick = onCommentClick,
                modifier = Modifier.testTag("comment_button_${post.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.ChatBubbleOutline,
                    contentDescription = "التعليقات",
                    modifier = Modifier.size(24.dp)
                )
            }

            IconButton(
                onClick = onMessageAuthorClick,
                modifier = Modifier.testTag("message_author_${post.id}")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Send,
                    contentDescription = "إرسال في محادثة",
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            IconButton(
                onClick = onSaveClick,
                modifier = Modifier.testTag("save_button_${post.id}")
            ) {
                Icon(
                    imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = if (isSaved) "إلغاء الحفظ" else "حفظ المنشور",
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(25.dp)
                )
            }
        }

        // Likes count, inline username + caption, comments link, timestamp
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
        ) {
            Text(
                text = "${post.likesCount} إعجاب",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            if ((!post.imageData.isNullOrBlank() || !post.videoData.isNullOrBlank()) && post.caption.isNotBlank()) {
                Spacer(modifier = Modifier.height(3.dp))
                val inlineBadgeContent = mapOf(
                    "verified" to InlineTextContent(
                        Placeholder(
                            width = 16.sp,
                            height = 16.sp,
                            placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter
                        )
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            VerifiedBadge(size = 14.dp, colorKey = authorVerifiedColor)
                        }
                    }
                )
                Text(
                    text = buildAnnotatedString {
                        withLink(
                            LinkAnnotation.Clickable(
                                tag = "author",
                                styles = TextLinkStyles(style = SpanStyle(fontWeight = FontWeight.Bold)),
                                linkInteractionListener = { onAuthorClick() }
                            )
                        ) {
                            append(post.authorUsername.ifBlank { post.authorName })
                        }
                        if (authorVerified) {
                            append(" ")
                            appendInlineContent("verified", "[✓]")
                        }
                        append("  ")
                        append(post.caption)
                    },
                    inlineContent = inlineBadgeContent,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            if (post.commentsCount > 0) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "عرض كل الـ ${post.commentsCount} تعليقات",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clickable(onClick = onCommentClick)
                )
            }

            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = formatRelativeArabicTime(post.createdAt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        HorizontalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant
        )
    }
}

@Composable
fun ErrorStateView(
    message: String,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.ErrorOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (onRetry != null) {
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onRetry) {
                Text("إعادة المحاولة")
            }
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun BadgeColorPickerSheet(
    targetDisplayName: String,
    isCurrentlyVerified: Boolean,
    currentColorKey: String?,
    onSelectBadgeColor: (VerifiedBadgeStyle) -> Unit,
    onRemoveVerification: () -> Unit,
    onDismiss: () -> Unit
) {
    androidx.compose.material3.ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "شارات التوثيق الملونة",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "اختر لون شارة التوثيق لحساب $targetDisplayName",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val rows = VerifiedBadgeStyle.entries.chunked(2)
            rows.forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { style ->
                        val isSelected = isCurrentlyVerified &&
                            VerifiedBadgeStyle.fromKey(currentColorKey) == style
                        androidx.compose.material3.Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) {
                                style.colors.first().copy(alpha = 0.14f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            },
                            border = androidx.compose.foundation.BorderStroke(
                                width = if (isSelected) 1.5.dp else 0.5.dp,
                                color = if (isSelected) style.colors.first() else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectBadgeColor(style) }
                                .testTag("badge_style_${style.key}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                VerifiedBadge(size = 22.dp, colorKey = style.key)
                                Text(
                                    text = style.arabicLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            if (isCurrentlyVerified) {
                TextButton(
                    onClick = onRemoveVerification,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("remove_verification_button")
                ) {
                    Text(
                        text = "إزالة شارة التوثيق عن الحساب",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun AnimatedNavBarIcon(
    selected: Boolean,
    selectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    unselectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    interactionSource: MutableInteractionSource,
    tapCount: Int,
    modifier: Modifier = Modifier
) {
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.84f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "nav_icon_press_scale"
    )
    val bounceScale = remember { Animatable(if (selected) 1.08f else 1f) }
    val hopY = remember { Animatable(0f) }
    var hasInitialized by remember { mutableStateOf(false) }

    LaunchedEffect(selected, tapCount) {
        if (!hasInitialized) {
            hasInitialized = true
            bounceScale.snapTo(if (selected) 1.08f else 1f)
            return@LaunchedEffect
        }
        if (tapCount > 0 || selected) {
            coroutineScope {
                launch {
                    bounceScale.animateTo(
                        targetValue = 1.22f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                    bounceScale.animateTo(
                        targetValue = if (selected) 1.08f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessLow
                        )
                    )
                }
                launch {
                    hopY.animateTo(
                        targetValue = -6f,
                        animationSpec = tween(durationMillis = 110)
                    )
                    hopY.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                }
            }
        } else {
            bounceScale.animateTo(1f, animationSpec = spring(stiffness = Spring.StiffnessMedium))
            hopY.animateTo(0f, animationSpec = spring(stiffness = Spring.StiffnessMedium))
        }
    }

    Icon(
        imageVector = if (selected) selectedIcon else unselectedIcon,
        contentDescription = contentDescription,
        modifier = modifier.graphicsLayer {
            val s = pressScale * bounceScale.value
            scaleX = s
            scaleY = s
            translationY = hopY.value
        }
    )
}

