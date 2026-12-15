package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.MediaEncodingHelper
import com.example.data.model.LiveComment
import com.example.ui.MainViewModel
import com.example.ui.components.EncodedPhotoImage
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.IgBlue
import com.example.ui.theme.IgHeartRed
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong

@Composable
fun LiveBroadcasterScreen(
    viewModel: MainViewModel,
    initialTitle: String = "",
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentProfile by viewModel.currentProfile.collectAsStateWithLifecycle()

    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasMicPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
        onResult = { result ->
            hasCameraPerm = result[Manifest.permission.CAMERA] == true ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
            hasMicPerm = result[Manifest.permission.RECORD_AUDIO] == true ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        }
    )

    LaunchedEffect(Unit) {
        if (!hasCameraPerm || !hasMicPerm) {
            permissionLauncher.launch(
                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
            )
        }
    }

    var streamId by remember { mutableStateOf<String?>(null) }
    var startError by remember { mutableStateOf<String?>(null) }
    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_FRONT) }
    var isMicMuted by remember { mutableStateOf(false) }
    var commentDraft by remember { mutableStateOf("") }

    LaunchedEffect(hasCameraPerm) {
        if (hasCameraPerm && streamId == null && startError == null) {
            val cleanTitle = initialTitle.trim().ifBlank { "بث مباشر من ${currentProfile.displayName}" }
            viewModel.startLiveStream(
                title = cleanTitle,
                onStarted = { id -> streamId = id },
                onFailure = { msg -> startError = msg }
            )
        }
    }

    val activeStreamId = streamId
    val currentStreamIdState by rememberUpdatedState(activeStreamId)

    DisposableEffect(Unit) {
        onDispose {
            currentStreamIdState?.let { id ->
                viewModel.endLiveStream(id)
            }
        }
    }

    val liveStream by remember(activeStreamId) {
        if (activeStreamId != null) viewModel.observeLiveStream(activeStreamId) else flowOf(null)
    }.collectAsStateWithLifecycle(initialValue = null)

    val liveComments by remember(activeStreamId) {
        if (activeStreamId != null) viewModel.observeLiveComments(activeStreamId) else flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val lastFrameUploadMs = remember { AtomicLong(0L) }
    val previewView = remember { PreviewView(context) }

    DisposableEffect(Unit) {
        onDispose { cameraExecutor.shutdown() }
    }

    LaunchedEffect(hasCameraPerm, lensFacing, activeStreamId) {
        if (!hasCameraPerm) return@LaunchedEffect
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            runCatching {
                val cameraProvider = providerFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()

                analysis.setAnalyzer(cameraExecutor) { imageProxy ->
                    try {
                        val now = System.currentTimeMillis()
                        val targetId = currentStreamIdState
                        if (targetId != null && now - lastFrameUploadMs.get() >= 1500L) {
                            lastFrameUploadMs.set(now)
                            val rawBitmap = imageProxy.toBitmap()
                            val rotated = rotateBitmap(rawBitmap, imageProxy.imageInfo.rotationDegrees)
                            val b64 = MediaEncodingHelper.bitmapToJpegBase64(
                                bitmap = rotated,
                                maxDimension = 320,
                                initialQuality = 58,
                                maxBase64Length = 120_000,
                                wrapDataUri = false
                            )
                            if (rotated !== rawBitmap && !rotated.isRecycled) rotated.recycle()
                            if (!rawBitmap.isRecycled) rawBitmap.recycle()
                            viewModel.updateLivePreviewFrame(targetId, b64)
                        }
                    } catch (_: Exception) {
                    } finally {
                        imageProxy.close()
                    }
                }

                val selector = CameraSelector.Builder()
                    .requireLensFacing(lensFacing)
                    .build()
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, analysis)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (!hasCameraPerm) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Filled.RadioButtonChecked, contentDescription = null, tint = IgHeartRed, modifier = Modifier.size(56.dp))
                Text(
                    text = "يتطلب البث المباشر إذن الكاميرا والميكروفون",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = {
                        permissionLauncher.launch(
                            arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = IgBlue)
                ) {
                    Text("منح الأذونات", color = Color.White, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(onClick = onClose) {
                    Text("إلغاء", color = Color.White)
                }
            }
        } else {
            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize()
            )

            // Top/Bottom scrimmed overlay
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .align(Alignment.TopCenter)
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.68f), Color.Transparent)))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .align(Alignment.BottomCenter)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))))
            )

            // Top Host Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .align(Alignment.TopCenter),
                verticalAlignment = Alignment.CenterVertically
            ) {
                UserAvatar(
                    photoUrl = currentProfile.photoUrl,
                    displayName = currentProfile.displayName,
                    size = 38.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = currentProfile.displayName,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = IgHeartRed
                        ) {
                            Text(
                                text = "مباشر LIVE",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = liveStream?.title ?: initialTitle.ifBlank { "بث مباشر" },
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Viewer count pill
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.Visibility, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Text(
                            text = "${liveStream?.viewerCount ?: 0}",
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.Filled.Favorite, contentDescription = null, tint = IgHeartRed, modifier = Modifier.size(14.dp))
                        Text(
                            text = "${liveStream?.heartsCount ?: 0}",
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                IconButton(
                    onClick = {
                        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
                            CameraSelector.LENS_FACING_BACK
                        } else {
                            CameraSelector.LENS_FACING_FRONT
                        }
                    },
                    modifier = Modifier.testTag("live_flip_camera_button")
                ) {
                    Icon(Icons.Filled.Cameraswitch, contentDescription = "تبديل الكاميرا", tint = Color.White)
                }

                IconButton(
                    onClick = { isMicMuted = !isMicMuted },
                    modifier = Modifier.testTag("live_mic_toggle_button")
                ) {
                    Icon(
                        imageVector = if (isMicMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                        contentDescription = if (isMicMuted) "تشغيل المايك" else "كتم المايك",
                        tint = if (isMicMuted) IgHeartRed else Color.White
                    )
                }

                Button(
                    onClick = {
                        activeStreamId?.let { id ->
                            viewModel.endLiveStream(id) { onClose() }
                        } ?: onClose()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = IgHeartRed),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.testTag("end_live_button")
                ) {
                    Text("إنهاء", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }

            if (startError != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = IgHeartRed,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp)
                ) {
                    Text(
                        text = startError ?: "تعذر بدء البث",
                        color = Color.White,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            // Bottom Comments & Comment Input
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiveCommentsOverlayList(comments = liveComments, modifier = Modifier.height(170.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color.White.copy(alpha = 0.16f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            if (commentDraft.isEmpty()) {
                                Text("أضف تعليقاً في البث...", color = Color.White.copy(alpha = 0.7f))
                            }
                            BasicTextField(
                                value = commentDraft,
                                onValueChange = { if (it.length <= 200) commentDraft = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                                cursorBrush = SolidColor(Color.White),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            val id = activeStreamId
                            if (id != null && commentDraft.isNotBlank()) {
                                viewModel.addLiveComment(id, commentDraft) {
                                    commentDraft = ""
                                }
                            }
                        },
                        enabled = activeStreamId != null && commentDraft.isNotBlank(),
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(IgBlue)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "إرسال", tint = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun LiveViewerScreen(
    viewModel: MainViewModel,
    streamId: String,
    onClose: () -> Unit,
    onOpenProfile: (String) -> Unit
) {
    BackHandler(onBack = onClose)

    val liveStream by remember(streamId) {
        viewModel.observeLiveStream(streamId)
    }.collectAsStateWithLifecycle(initialValue = null)

    val liveComments by remember(streamId) {
        viewModel.observeLiveComments(streamId)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    DisposableEffect(streamId) {
        viewModel.joinOrLeaveLiveViewer(streamId, 1L)
        onDispose {
            viewModel.joinOrLeaveLiveViewer(streamId, -1L)
        }
    }

    var commentDraft by remember { mutableStateOf("") }
    var showBurstHeart by remember { mutableStateOf(false) }

    LaunchedEffect(showBurstHeart) {
        if (showBurstHeart) {
            delay(500L)
            showBurstHeart = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        val stream = liveStream
        if (stream == null) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = Color.White)
        } else {
            val frame = stream.previewFrame
            if (!frame.isNullOrBlank()) {
                EncodedPhotoImage(
                    imageData = frame,
                    contentDescription = "بث مباشر من ${stream.hostName}",
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(listOf(Color(0xFF1F1147), Color(0xFF121212)))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        UserAvatar(photoUrl = stream.hostPhotoUrl, displayName = stream.hostName, size = 96.dp, hasStoryRing = true)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (stream.liveActive) "البث المباشر قيد العرض..." else "انتهى البث المباشر",
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .align(Alignment.TopCenter)
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent)))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .align(Alignment.BottomCenter)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f))))
            )

            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .align(Alignment.TopCenter),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onOpenProfile(stream.hostId) }
                ) {
                    UserAvatar(photoUrl = stream.hostPhotoUrl, displayName = stream.hostName, size = 38.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stream.hostName,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (stream.hostVerified) {
                                Spacer(modifier = Modifier.width(4.dp))
                                VerifiedBadge(size = 14.dp, colorKey = stream.hostVerifiedColor)
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (stream.liveActive) IgHeartRed else Color.Gray
                            ) {
                                Text(
                                    text = if (stream.liveActive) "مباشر" else "منتهي",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = stream.title,
                            color = Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.Visibility, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Text("${stream.viewerCount}", color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }

                IconButton(onClick = onClose, modifier = Modifier.testTag("close_live_viewer_button")) {
                    Icon(Icons.Filled.Close, contentDescription = "إغلاق البث", tint = Color.White)
                }
            }

            if (!stream.liveActive) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Black.copy(alpha = 0.72f),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "تم إنهاء البث المباشر",
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Button(
                            onClick = onClose,
                            colors = ButtonDefaults.buttonColors(containerColor = IgBlue)
                        ) {
                            Text("رجوع", color = Color.White)
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = showBurstHeart,
                enter = fadeIn(tween(150)),
                exit = fadeOut(tween(280)),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 26.dp, bottom = 120.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = null,
                    tint = IgHeartRed,
                    modifier = Modifier.size(56.dp)
                )
            }

            // Live Chat + Heart Action
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiveCommentsOverlayList(comments = liveComments, modifier = Modifier.height(170.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color.White.copy(alpha = 0.16f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            if (commentDraft.isEmpty()) {
                                Text("اكتب تعليقاً...", color = Color.White.copy(alpha = 0.7f))
                            }
                            BasicTextField(
                                value = commentDraft,
                                onValueChange = { if (it.length <= 200) commentDraft = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                                cursorBrush = SolidColor(Color.White),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            if (commentDraft.isNotBlank()) {
                                viewModel.addLiveComment(streamId, commentDraft) {
                                    commentDraft = ""
                                }
                            }
                        },
                        enabled = commentDraft.isNotBlank(),
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(IgBlue)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "إرسال", tint = Color.White)
                    }

                    IconButton(
                        onClick = {
                            showBurstHeart = true
                            viewModel.sendLiveHeart(streamId)
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(IgHeartRed.copy(alpha = 0.9f))
                            .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                            .testTag("live_send_heart_button")
                    ) {
                        Icon(Icons.Filled.Favorite, contentDescription = "إرسال قلب", tint = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveCommentsOverlayList(
    comments: List<LiveComment>,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    LaunchedEffect(comments.size) {
        if (comments.isNotEmpty()) {
            listState.animateScrollToItem(comments.lastIndex)
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items(comments, key = { it.id }) { comment ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.Black.copy(alpha = 0.42f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UserAvatar(photoUrl = comment.authorPhotoUrl, displayName = comment.authorName, size = 24.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${comment.authorUsername.ifBlank { comment.authorName }}: ",
                        color = Color(0xFF93C5FD),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = comment.text,
                        color = Color.White,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

private fun rotateBitmap(source: Bitmap, rotationDegrees: Int): Bitmap {
    if (rotationDegrees == 0) return source
    val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
    return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
}
