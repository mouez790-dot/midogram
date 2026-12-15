package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ImageEncodingHelper
import com.example.data.MediaEncodingHelper
import com.example.data.SharedAudioPlayer
import com.example.data.VoiceAudioRecorder
import com.example.ui.MainViewModel
import com.example.ui.components.AudioMessagePlayerPill
import com.example.ui.components.EncodedPhotoImage
import com.example.ui.components.VideoReelSurfacePlayer
import com.example.ui.components.parseHexColor
import com.example.ui.theme.CoralPrimary
import com.example.ui.theme.IgBlue
import com.example.ui.theme.IgHeartRed
import com.example.ui.theme.MoodGradientHexes
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class CreateContentMode {
    PHOTO_POST,
    VIDEO_REEL,
    STORY,
    LIVE
}

@Composable
fun CreateScreen(
    viewModel: MainViewModel,
    initialStoryMode: Boolean = false,
    initialMode: CreateContentMode = if (initialStoryMode) CreateContentMode.STORY else CreateContentMode.PHOTO_POST,
    initialCaption: String = "",
    onBack: (() -> Unit)? = null,
    onStartLiveBroadcast: ((String) -> Unit)? = null,
    onPublished: () -> Unit
) {
    if (onBack != null) {
        BackHandler(onBack = onBack)
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()

    var mode by remember(initialMode) { mutableStateOf(initialMode) }
    var caption by remember(initialCaption) { mutableStateOf(initialCaption) }
    var encodedImage by remember { mutableStateOf<String?>(null) }
    var encodedVideo by remember { mutableStateOf<String?>(null) }
    var encodedVideoThumb by remember { mutableStateOf<String?>(null) }
    var encodedAudio by remember { mutableStateOf<String?>(null) }
    var audioDurationSec by remember { mutableLongStateOf(0L) }
    var isVideoMuted by remember { mutableStateOf(false) }

    var selectedHex by remember { mutableStateOf(MoodGradientHexes.first()) }
    var isProcessingMedia by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }
    var liveTitle by remember { mutableStateOf("") }

    val voiceRecorder = remember(context) { VoiceAudioRecorder(context) }
    var isRecordingAudio by remember { mutableStateOf(false) }
    var recordingElapsedSec by remember { mutableLongStateOf(0L) }

    LaunchedEffect(isRecordingAudio) {
        if (isRecordingAudio) {
            recordingElapsedSec = 0L
            while (isRecordingAudio) {
                delay(1000L)
                recordingElapsedSec += 1L
                if (recordingElapsedSec >= 42L) {
                    isRecordingAudio = false
                    voiceRecorder.stopAndEncode().onSuccess { (b64, dur) ->
                        encodedAudio = b64
                        audioDurationSec = dur
                    }.onFailure { err ->
                        localError = err.localizedMessage
                    }
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            voiceRecorder.stopAndDiscard()
            SharedAudioPlayer.stop()
        }
    }

    val maxChars = if (mode == CreateContentMode.STORY) 150 else 500

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri: Uri? ->
            if (uri != null) {
                isProcessingMedia = true
                localError = null
                scope.launch {
                    val result = ImageEncodingHelper.encodeUriToBase64(context, uri)
                    isProcessingMedia = false
                    result.onSuccess { encoded ->
                        encodedImage = encoded
                    }.onFailure { err ->
                        localError = err.localizedMessage ?: "تعذر تجهيز الصورة"
                    }
                }
            }
        }
    )

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri: Uri? ->
            if (uri != null) {
                isProcessingMedia = true
                localError = null
                scope.launch {
                    val result = MediaEncodingHelper.encodeVideoToBase64(context, uri)
                    isProcessingMedia = false
                    result.onSuccess { encoded ->
                        encodedVideo = encoded.videoData
                        encodedVideoThumb = encoded.thumbnailData
                    }.onFailure { err ->
                        localError = err.localizedMessage ?: "تعذر تجهيز الفيديو"
                    }
                }
            }
        }
    )

    val audioFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri: Uri? ->
            if (uri != null) {
                isProcessingMedia = true
                localError = null
                scope.launch {
                    val result = MediaEncodingHelper.encodeAudioUriToBase64(context, uri)
                    isProcessingMedia = false
                    result.onSuccess { (b64, dur) ->
                        encodedAudio = b64
                        audioDurationSec = dur
                    }.onFailure { err ->
                        localError = err.localizedMessage ?: "تعذر إرفاق الصوت"
                    }
                }
            }
        }
    )

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            if (granted) {
                voiceRecorder.startRecording().onSuccess {
                    isRecordingAudio = true
                    localError = null
                }.onFailure { err ->
                    localError = err.localizedMessage ?: "تعذر بدء التسجيل الصوتي"
                }
            } else {
                localError = "يرجى السماح بصلاحية الميكروفون لإضافة صوت من تسجيلك"
            }
        }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBack != null) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("create_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                }
                Text(
                    text = when (mode) {
                        CreateContentMode.STORY -> "إضافة قصة جديدة"
                        CreateContentMode.VIDEO_REEL -> "مشاركة فيديو ريلز"
                        CreateContentMode.LIVE -> "بث مباشر (لايف)"
                        CreateContentMode.PHOTO_POST -> "منشور جديد"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(18.dp)
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Mode Switcher Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = mode == CreateContentMode.PHOTO_POST,
                    onClick = {
                        mode = CreateContentMode.PHOTO_POST
                        if (caption.length > 500) caption = caption.take(500)
                    },
                    label = { Text("منشور صورة") },
                    modifier = Modifier.testTag("mode_post_chip")
                )
                FilterChip(
                    selected = mode == CreateContentMode.VIDEO_REEL,
                    onClick = {
                        mode = CreateContentMode.VIDEO_REEL
                        if (caption.length > 500) caption = caption.take(500)
                    },
                    leadingIcon = { Icon(Icons.Filled.Movie, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("فيديو ريلز") },
                    modifier = Modifier.testTag("mode_video_reel_chip")
                )
                FilterChip(
                    selected = mode == CreateContentMode.STORY,
                    onClick = {
                        mode = CreateContentMode.STORY
                        if (caption.length > 150) caption = caption.take(150)
                    },
                    label = { Text("قصة سريعة") },
                    modifier = Modifier.testTag("mode_story_chip")
                )
                if (onStartLiveBroadcast != null) {
                    FilterChip(
                        selected = mode == CreateContentMode.LIVE,
                        onClick = { mode = CreateContentMode.LIVE },
                        leadingIcon = {
                            Icon(
                                Icons.Filled.RadioButtonChecked,
                                contentDescription = null,
                                tint = IgHeartRed,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("بث مباشر") },
                        modifier = Modifier.testTag("mode_live_chip")
                    )
                }
            }

            if (mode == CreateContentMode.LIVE && onStartLiveBroadcast != null) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xFF141418),
                    border = BorderStroke(1.dp, IgHeartRed.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(IgHeartRed.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.RadioButtonChecked,
                                contentDescription = null,
                                tint = IgHeartRed,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        Text(
                            text = "ابدأ بثاً مباشراً مع متابعيك",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "سيظهر البث مباشرة في أعلى شريط القصص مع عدد المشاهدين والقلوب والتعليقات الفورية.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                        OutlinedTextField(
                            value = liveTitle,
                            onValueChange = { if (it.length <= 80) liveTitle = it },
                            label = { Text("عنوان البث (اختياري)") },
                            placeholder = { Text("مثال: دردشة مباشرة مع الأصدقاء") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("live_title_input")
                        )
                        Button(
                            onClick = { onStartLiveBroadcast(liveTitle.trim().ifBlank { "بث مباشر على midogram" }) },
                            colors = ButtonDefaults.buttonColors(containerColor = IgHeartRed),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("launch_live_button")
                        ) {
                            Text("فتح اللايف الآن 🔴", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                return@Column
            }

            if (mode == CreateContentMode.VIDEO_REEL) {
                if (!encodedVideo.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(0.85f)
                            .clip(RoundedCornerShape(22.dp))
                    ) {
                        VideoReelSurfacePlayer(
                            videoKey = "create_preview",
                            videoBase64 = encodedVideo ?: "",
                            isActive = true,
                            isMuted = isVideoMuted,
                            onToggleMute = { isVideoMuted = !isVideoMuted },
                            modifier = Modifier.fillMaxSize()
                        )
                        IconButton(
                            onClick = {
                                encodedVideo = null
                                encodedVideoThumb = null
                            },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f))
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "إزالة الفيديو", tint = Color.White)
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = Color(0xFF141418),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VideoLibrary,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "اختر فيديو لمشاركته كـ ريلز مع صوته الأصلي",
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "أقصى مدة للفيديو دقيقة واحدة (٦٠ ثانية) ويُنشر بالصوت الأصلي",
                                color = Color.White.copy(alpha = 0.68f),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        videoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    },
                    enabled = !isProcessingMedia && !isSubmitting,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("pick_video_button")
                ) {
                    if (isProcessingMedia) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("جارٍ تجهيز الفيديو...")
                    } else {
                        Icon(Icons.Filled.Movie, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (encodedVideo == null) "اختيار فيديو من المعرض" else "تغيير الفيديو")
                    }
                }
            } else {
                // PHOTO_POST or STORY preview
                if (!encodedImage.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(22.dp))
                    ) {
                        EncodedPhotoImage(
                            imageData = encodedImage ?: "",
                            contentDescription = "الصورة المختارة",
                            modifier = Modifier.fillMaxSize()
                        )
                        IconButton(
                            onClick = { encodedImage = null },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f))
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "إزالة الصورة",
                                tint = Color.White
                            )
                        }
                    }
                } else {
                    val baseColor = parseHexColor(selectedHex, CoralPrimary)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Brush.linearGradient(listOf(baseColor, baseColor.copy(alpha = 0.72f))))
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = caption.ifBlank { "اختر صورة من معرضك أو اكتب فكرة ملهمة لتظهر هنا" },
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                    }
                }

                // Zero-Permission Photo Picker Button
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !isProcessingMedia && !isSubmitting,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("pick_photo_button")
                ) {
                    if (isProcessingMedia) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (encodedImage == null) "اختيار صورة من المعرض" else "تغيير الصورة")
                    }
                }

                // Custom Sound / Audio attachment for Photo Post!
                if (mode == CreateContentMode.PHOTO_POST && !encodedImage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.MusicNote, contentDescription = null, tint = IgBlue)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "إضافة صوت مخصص للصورة (اختياري)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            if (!encodedAudio.isNullOrBlank()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.background,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        AudioMessagePlayerPill(
                                            messageId = "create_post_audio",
                                            audioBase64 = encodedAudio ?: "",
                                            durationSec = audioDurationSec.coerceAtLeast(1L),
                                            isMine = false,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    IconButton(
                                        onClick = {
                                            SharedAudioPlayer.stop()
                                            encodedAudio = null
                                            audioDurationSec = 0L
                                        }
                                    ) {
                                        Icon(Icons.Filled.Close, contentDescription = "حذف الصوت")
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            if (isRecordingAudio) {
                                                isRecordingAudio = false
                                                scope.launch {
                                                    voiceRecorder.stopAndEncode().onSuccess { (b64, dur) ->
                                                        encodedAudio = b64
                                                        audioDurationSec = dur
                                                    }.onFailure { err ->
                                                        localError = err.localizedMessage ?: "تعذر حفظ التسجيل"
                                                    }
                                                }
                                            } else {
                                                val granted = ContextCompat.checkSelfPermission(
                                                    context,
                                                    Manifest.permission.RECORD_AUDIO
                                                ) == PackageManager.PERMISSION_GRANTED
                                                if (granted) {
                                                    voiceRecorder.startRecording().onSuccess {
                                                        isRecordingAudio = true
                                                        localError = null
                                                    }.onFailure { err ->
                                                        localError = err.localizedMessage
                                                    }
                                                } else {
                                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                }
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = if (isRecordingAudio) {
                                            ButtonDefaults.outlinedButtonColors(contentColor = IgHeartRed)
                                        } else {
                                            ButtonDefaults.outlinedButtonColors()
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("record_post_audio_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isRecordingAudio) Icons.Filled.Stop else Icons.Filled.Mic,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            if (isRecordingAudio) "إيقاف (${recordingElapsedSec}ث)" else "تسجيل صوت",
                                            maxLines = 1
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = { audioFileLauncher.launch(arrayOf("audio/*")) },
                                        enabled = !isRecordingAudio && !isProcessingMedia,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("pick_post_audio_button")
                                    ) {
                                        Icon(Icons.Filled.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("ملف صوتي", maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Backdrop Color Picker (shown when no image selected or for story backdrop)
            if (mode == CreateContentMode.STORY || (mode == CreateContentMode.PHOTO_POST && encodedImage == null)) {
                Column {
                    Text(
                        text = "لون الخلفية",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MoodGradientHexes.forEach { hex ->
                            val color = parseHexColor(hex)
                            val isSelected = selectedHex == hex
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(3.dp, MaterialTheme.colorScheme.onBackground, CircleShape)
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clickable { selectedHex = hex }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = caption,
                onValueChange = { if (it.length <= maxChars) caption = it },
                label = {
                    Text(
                        when (mode) {
                            CreateContentMode.STORY -> "نص القصة"
                            CreateContentMode.VIDEO_REEL -> "وصف الريلز"
                            else -> "اكتب تعليقاً أو وصفاً"
                        }
                    )
                },
                supportingText = { Text("${caption.length} / $maxChars") },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_caption_input")
            )

            if (!localError.isNullOrBlank()) {
                Text(
                    text = localError ?: "",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            val canPublish = !isSubmitting && !isProcessingMedia && !isRecordingAudio && when (mode) {
                CreateContentMode.VIDEO_REEL -> !encodedVideo.isNullOrBlank()
                else -> caption.isNotBlank() || !encodedImage.isNullOrBlank()
            }

            Button(
                onClick = {
                    localError = null
                    SharedAudioPlayer.stop()
                    when (mode) {
                        CreateContentMode.STORY -> {
                            viewModel.createStory(
                                caption = caption,
                                imageData = encodedImage,
                                accentHex = selectedHex,
                                onSuccess = {
                                    caption = ""
                                    encodedImage = null
                                    onPublished()
                                }
                            )
                        }
                        CreateContentMode.VIDEO_REEL -> {
                            viewModel.createPost(
                                caption = caption,
                                imageData = encodedVideoThumb,
                                accentHex = null,
                                videoData = encodedVideo,
                                mediaType = "VIDEO_REEL",
                                onSuccess = {
                                    caption = ""
                                    encodedVideo = null
                                    encodedVideoThumb = null
                                    onPublished()
                                }
                            )
                        }
                        CreateContentMode.PHOTO_POST -> {
                            val type = when {
                                encodedImage != null && encodedAudio != null -> "PHOTO_AUDIO"
                                encodedImage != null -> "PHOTO"
                                else -> "TEXT"
                            }
                            viewModel.createPost(
                                caption = caption,
                                imageData = encodedImage,
                                accentHex = if (encodedImage == null) selectedHex else null,
                                audioData = if (encodedImage != null) encodedAudio else null,
                                mediaType = type,
                                onSuccess = {
                                    caption = ""
                                    encodedImage = null
                                    encodedAudio = null
                                    onPublished()
                                }
                            )
                        }
                        CreateContentMode.LIVE -> Unit
                    }
                },
                enabled = canPublish,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CoralPrimary,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("publish_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = Color.White,
                        strokeWidth = 2.5.dp
                    )
                } else {
                    Text(
                        text = when (mode) {
                            CreateContentMode.STORY -> "نشر القصة"
                            CreateContentMode.VIDEO_REEL -> "نشر الريلز 🎬"
                            else -> "نشر المشاركة"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
