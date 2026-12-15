package com.example.data

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File

class VoiceAudioRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startedAtMs: Long = 0L

    fun startRecording(): Result<Unit> {
        return try {
            stopAndDiscard()
            val file = File(context.cacheDir, "voice_${System.currentTimeMillis()}.m4a")
            val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            r.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(16_000)
                setAudioEncodingBitRate(24_000)
                setMaxDuration(45_000)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = r
            outputFile = file
            startedAtMs = System.currentTimeMillis()
            Result.success(Unit)
        } catch (e: Exception) {
            stopAndDiscard()
            Result.failure(e)
        }
    }

    suspend fun stopAndEncode(): Result<Pair<String, Long>> = withContext(Dispatchers.IO) {
        val file = outputFile
        val elapsedSec = ((System.currentTimeMillis() - startedAtMs) / 1000L).coerceAtLeast(1L)
        try {
            recorder?.run {
                runCatching { stop() }
                runCatching { release() }
            }
            recorder = null
            outputFile = null

            if (file == null || !file.exists() || file.length() == 0L) {
                return@withContext Result.failure(IllegalStateException("التسجيل الصوتي فارغ"))
            }
            val bytes = file.readBytes()
            runCatching { file.delete() }
            val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
            if (b64.length > 215_000) {
                return@withContext Result.failure(IllegalArgumentException("التسجيل أطول من الحد المسموح (٤٥ ثانية)"))
            }
            Result.success(b64 to elapsedSec)
        } catch (e: Exception) {
            runCatching { file?.delete() }
            Result.failure(e)
        }
    }

    fun stopAndDiscard() {
        runCatching { recorder?.stop() }
        runCatching { recorder?.release() }
        recorder = null
        runCatching { outputFile?.delete() }
        outputFile = null
    }
}

object SharedAudioPlayer {
    private var player: MediaPlayer? = null

    private val _playingKey = MutableStateFlow<String?>(null)
    val playingKey: StateFlow<String?> = _playingKey.asStateFlow()

    fun togglePlay(
        context: Context,
        key: String,
        audioBase64: String,
        looping: Boolean = false
    ) {
        if (_playingKey.value == key) {
            stop()
            return
        }
        stop()
        val tempFile = MediaEncodingHelper.getOrCreateTempMediaFile(
            context = context,
            cacheKey = "aud_$key",
            base64Data = audioBase64,
            extension = "m4a"
        ) ?: return

        try {
            val mp = MediaPlayer().apply {
                setDataSource(tempFile.absolutePath)
                isLooping = looping
                setOnCompletionListener {
                    if (!looping) {
                        _playingKey.value = null
                        runCatching { release() }
                        if (player === this) player = null
                    }
                }
                setOnErrorListener { _, _, _ ->
                    _playingKey.value = null
                    runCatching { release() }
                    if (player === this) player = null
                    true
                }
                prepare()
                start()
            }
            player = mp
            _playingKey.value = key
        } catch (_: Exception) {
            stop()
        }
    }

    fun stop() {
        _playingKey.value = null
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
    }
}
