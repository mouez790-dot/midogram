package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.util.Base64
import android.view.Surface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.max
import kotlin.math.min

data class EncodedVideoResult(
    val videoData: String,
    val thumbnailData: String
)

object MediaEncodingHelper {

    private const val MAX_VIDEO_BASE64_LENGTH = 900_000
    private const val MAX_VIDEO_RAW_BYTES = 670_000
    private const val MAX_AUDIO_BASE64_LENGTH = 215_000
    private const val MAX_AUDIO_RAW_BYTES = 160_000
    private const val MAX_VIDEO_THUMB_BASE64 = 60_000
    private const val MAX_CLIP_DURATION_MS = 61_500L
    private const val MAX_CLIP_DURATION_US = 60_000_000L // 1 minute cap

    fun bitmapToJpegBase64(
        bitmap: Bitmap,
        maxDimension: Int = 640,
        initialQuality: Int = 72,
        maxBase64Length: Int = 220_000,
        wrapDataUri: Boolean = false
    ): String {
        val scaled = scaleBitmap(bitmap, maxDimension)
        var quality = initialQuality
        var encoded = compressJpegBase64(scaled, quality)
        while (encoded.length > maxBase64Length && quality > 30) {
            quality -= 12
            encoded = compressJpegBase64(scaled, quality)
        }
        if (encoded.length > maxBase64Length) {
            val smaller = scaleBitmap(scaled, (maxDimension * 0.65f).toInt().coerceAtLeast(160))
            encoded = compressJpegBase64(smaller, 45)
            if (smaller !== scaled && smaller !== bitmap) smaller.recycle()
        }
        if (scaled !== bitmap && !scaled.isRecycled) {
            scaled.recycle()
        }
        return if (wrapDataUri) "data:image/jpeg;base64,$encoded" else encoded
    }

    suspend fun encodeVideoToBase64(
        context: Context,
        uri: Uri
    ): Result<EncodedVideoResult> = withContext(Dispatchers.IO) {
        val tempOut = File(context.cacheDir, "vid_enc_${System.currentTimeMillis()}.mp4")
        try {
            val durationMs = extractDurationMillis(context, uri)
            if (durationMs > MAX_CLIP_DURATION_MS) {
                return@withContext Result.failure(
                    IllegalArgumentException("أقصى مدة لنشر الفيديو هي دقيقة واحدة (٦٠ ثانية)")
                )
            }

            val thumbnailData = extractVideoThumbnailBase64(context, uri)
                ?: return@withContext Result.failure(IllegalArgumentException("تعذر قراءة إطارات الفيديو"))

            // Fast path: if the original MP4 is already compact, use directly without re-encoding
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { stream ->
                val buffer = ByteArrayOutputStream()
                val chunk = ByteArray(16 * 1024)
                var total = 0
                while (true) {
                    val read = stream.read(chunk)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_VIDEO_RAW_BYTES) {
                        break
                    }
                    buffer.write(chunk, 0, read)
                }
                if (total <= MAX_VIDEO_RAW_BYTES) buffer.toByteArray() else null
            }

            if (rawBytes != null) {
                val b64 = Base64.encodeToString(rawBytes, Base64.NO_WRAP)
                if (b64.length <= MAX_VIDEO_BASE64_LENGTH) {
                    return@withContext Result.success(EncodedVideoResult(b64, thumbnailData))
                }
            }

            // Transcode down to compact H.264 + AAC MP4 tailored to clip duration (up to 60s)
            transcodeVideoCompact(context, uri, tempOut, durationMs = durationMs)
            val compressedBytes = tempOut.readBytes()
            val encoded = Base64.encodeToString(compressedBytes, Base64.NO_WRAP)
            if (encoded.length > MAX_VIDEO_BASE64_LENGTH) {
                return@withContext Result.failure(
                    IllegalArgumentException("حجم الفيديو كبير جداً بعد الضغط؛ اختر مقطعاً بدقة أقل أو مدة حتى ٦٠ ثانية")
                )
            }
            Result.success(EncodedVideoResult(encoded, thumbnailData))
        } catch (e: Exception) {
            Result.failure(
                IllegalArgumentException(
                    e.localizedMessage?.takeIf { it.isNotBlank() } ?: "تعذر ضغط الفيديو للمشاركة"
                )
            )
        } finally {
            runCatching { tempOut.delete() }
        }
    }

    suspend fun encodeAudioUriToBase64(
        context: Context,
        uri: Uri
    ): Result<Pair<String, Long>> = withContext(Dispatchers.IO) {
        val tempOut = File(context.cacheDir, "aud_enc_${System.currentTimeMillis()}.m4a")
        try {
            val durationSec = extractDurationSeconds(context, uri)
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { stream ->
                val buffer = ByteArrayOutputStream()
                val chunk = ByteArray(16 * 1024)
                var total = 0
                while (true) {
                    val read = stream.read(chunk)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_AUDIO_RAW_BYTES) break
                    buffer.write(chunk, 0, read)
                }
                if (total <= MAX_AUDIO_RAW_BYTES) buffer.toByteArray() else null
            }
            if (rawBytes != null) {
                val b64 = Base64.encodeToString(rawBytes, Base64.NO_WRAP)
                if (b64.length <= MAX_AUDIO_BASE64_LENGTH) {
                    return@withContext Result.success(b64 to durationSec.coerceAtLeast(1L))
                }
            }

            // Trim / remux or transcode audio to low-bitrate AAC M4A
            transcodeOrTrimAudioCompact(context, uri, tempOut)
            val outBytes = tempOut.readBytes()
            val encoded = Base64.encodeToString(outBytes, Base64.NO_WRAP)
            if (encoded.length > MAX_AUDIO_BASE64_LENGTH) {
                return@withContext Result.failure(
                    IllegalArgumentException("الملف الصوتي كبير جداً؛ اختر مقطعاً صوتياً أقصر")
                )
            }
            val finalDuration = min(durationSec.coerceAtLeast(1L), 40L)
            Result.success(encoded to finalDuration)
        } catch (e: Exception) {
            Result.failure(
                IllegalArgumentException(
                    e.localizedMessage?.takeIf { it.isNotBlank() } ?: "تعذر معالجة الملف الصوتي"
                )
            )
        } finally {
            runCatching { tempOut.delete() }
        }
    }

    fun getOrCreateTempMediaFile(
        context: Context,
        cacheKey: String,
        base64Data: String,
        extension: String
    ): File? {
        if (base64Data.isBlank()) return null
        val safeKey = cacheKey.replace(Regex("[^a-zA-Z0-9_-]"), "_") + "_" + base64Data.hashCode()
        val dir = File(context.cacheDir, "media_playback").apply { mkdirs() }
        val file = File(dir, "$safeKey.$extension")
        if (file.exists() && file.length() > 0) return file
        return try {
            val clean = if (base64Data.contains("base64,")) {
                base64Data.substringAfter("base64,")
            } else {
                base64Data
            }
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            file.writeBytes(bytes)
            file
        } catch (_: Exception) {
            runCatching { file.delete() }
            null
        }
    }

    private fun extractVideoThumbnailBase64(context: Context, uri: Uri): String? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val frame = retriever.getFrameAtTime(200_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.frameAtTime
                ?: return null
            val b64 = bitmapToJpegBase64(
                bitmap = frame,
                maxDimension = 360,
                initialQuality = 65,
                maxBase64Length = MAX_VIDEO_THUMB_BASE64,
                wrapDataUri = false
            )
            frame.recycle()
            b64
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun extractDurationMillis(context: Context, uri: Uri): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 5_000L
        } catch (_: Exception) {
            5_000L
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun extractDurationSeconds(context: Context, uri: Uri): Long {
        return (extractDurationMillis(context, uri) / 1000L).coerceAtLeast(1L)
    }

    private fun transcodeVideoCompact(context: Context, uri: Uri, outputFile: File, durationMs: Long = 15_000L) {
        val extractor = MediaExtractor()
        val audioExtractor = MediaExtractor()
        var decoder: MediaCodec? = null
        var encoder: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var eglHelper: EglSurfaceCopier? = null

        try {
            extractor.setDataSource(context, uri, null)
            audioExtractor.setDataSource(context, uri, null)

            var videoTrackIndex = -1
            var videoFormat: MediaFormat? = null
            var audioTrackIndex = -1
            var audioFormat: MediaFormat? = null

            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("video/") && videoTrackIndex == -1) {
                    videoTrackIndex = i
                    videoFormat = fmt
                } else if (mime.startsWith("audio/") && audioTrackIndex == -1) {
                    audioTrackIndex = i
                    audioFormat = fmt
                }
            }

            if (videoTrackIndex == -1 || videoFormat == null) {
                throw IllegalStateException("الملف لا يحتوي على مسار فيديو صالح")
            }

            extractor.selectTrack(videoTrackIndex)

            val srcWidth = videoFormat.getInteger(MediaFormat.KEY_WIDTH)
            val srcHeight = videoFormat.getInteger(MediaFormat.KEY_HEIGHT)
            val rotation = if (videoFormat.containsKey(MediaFormat.KEY_ROTATION)) {
                videoFormat.getInteger(MediaFormat.KEY_ROTATION)
            } else {
                0
            }
            val logicalW = if (rotation == 90 || rotation == 270) srcHeight else srcWidth
            val logicalH = if (rotation == 90 || rotation == 270) srcWidth else srcHeight

            val durationSec = (durationMs / 1000L).coerceIn(1L, 60L)
            val estAudioBps = if (audioTrackIndex != -1 && audioFormat != null && audioFormat.containsKey(MediaFormat.KEY_BIT_RATE)) {
                audioFormat.getInteger(MediaFormat.KEY_BIT_RATE).toLong().coerceIn(24_000L, 128_000L)
            } else if (audioTrackIndex != -1) {
                64_000L
            } else {
                0L
            }
            val targetVideoBps = (((590_000L * 8L) / durationSec) - estAudioBps).toInt().coerceIn(52_000, 240_000)

            val maxTargetDim = if (durationSec > 25L) 240 else 288
            val scale = maxTargetDim.toFloat() / max(logicalW, logicalH).toFloat()
            val targetW = (((logicalW * scale).toInt().coerceAtLeast(128)) / 16) * 16
            val targetH = (((logicalH * scale).toInt().coerceAtLeast(128)) / 16) * 16

            val outVideoFormat = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, targetW, targetH).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, targetVideoBps)
                setInteger(MediaFormat.KEY_FRAME_RATE, if (durationSec > 30L) 16 else 20)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, if (durationSec > 25L) 3 else 2)
            }

            encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            encoder.configure(outVideoFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val encoderInputSurface = encoder.createInputSurface()
            encoder.start()

            eglHelper = EglSurfaceCopier(encoderInputSurface, targetW, targetH)
            val decoderSurface = eglHelper.decoderSurface

            val inMime = videoFormat.getString(MediaFormat.KEY_MIME)!!
            decoder = MediaCodec.createDecoderByType(inMime)
            decoder.configure(videoFormat, decoderSurface, null, 0)
            decoder.start()

            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            val canCopyAudio = audioTrackIndex != -1 && audioFormat != null &&
                (audioFormat.getString(MediaFormat.KEY_MIME) == MediaFormat.MIMETYPE_AUDIO_AAC)

            var muxVideoTrack = -1
            var muxAudioTrack = -1

            val decInfo = MediaCodec.BufferInfo()
            val encInfo = MediaCodec.BufferInfo()
            var inputDone = false
            var decodeDone = false
            var encodeDone = false
            var firstPts = -1L

            while (!encodeDone) {
                if (!inputDone) {
                    val inIdx = decoder.dequeueInputBuffer(10_000)
                    if (inIdx >= 0) {
                        val buf = decoder.getInputBuffer(inIdx)!!
                        val sampleSize = extractor.readSampleData(buf, 0)
                        val pts = extractor.sampleTime
                        if (sampleSize < 0 || (firstPts >= 0 && pts - firstPts > MAX_CLIP_DURATION_US)) {
                            decoder.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            if (firstPts < 0) firstPts = pts
                            decoder.queueInputBuffer(inIdx, 0, sampleSize, pts, extractor.sampleFlags)
                            extractor.advance()
                        }
                    }
                }

                if (!decodeDone) {
                    val outIdx = decoder.dequeueOutputBuffer(decInfo, 10_000)
                    if (outIdx >= 0) {
                        val doRender = decInfo.size != 0
                        decoder.releaseOutputBuffer(outIdx, doRender)
                        if (doRender) {
                            eglHelper.awaitNewImage()
                            eglHelper.drawImage()
                            eglHelper.setPresentationTime(decInfo.presentationTimeUs * 1000L)
                            eglHelper.swapBuffers()
                        }
                        if ((decInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            encoder.signalEndOfInputStream()
                            decodeDone = true
                        }
                    }
                }

                while (true) {
                    val encIdx = encoder.dequeueOutputBuffer(encInfo, 10_000)
                    when {
                        encIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> break
                        encIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            muxVideoTrack = muxer.addTrack(encoder.outputFormat)
                            if (canCopyAudio) {
                                muxAudioTrack = muxer.addTrack(audioFormat!!)
                            }
                            muxer.start()
                            muxerStarted = true
                        }
                        encIdx >= 0 -> {
                            val encBuf = encoder.getOutputBuffer(encIdx)!!
                            if ((encInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                                encInfo.size = 0
                            }
                            if (encInfo.size > 0 && muxerStarted) {
                                encBuf.position(encInfo.offset)
                                encBuf.limit(encInfo.offset + encInfo.size)
                                muxer.writeSampleData(muxVideoTrack, encBuf, encInfo)
                            }
                            encoder.releaseOutputBuffer(encIdx, false)
                            if ((encInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                encodeDone = true
                                break
                            }
                        }
                    }
                }
            }

            if (canCopyAudio && muxAudioTrack != -1 && muxerStarted) {
                audioExtractor.selectTrack(audioTrackIndex)
                val audioBuf = ByteBuffer.allocate(64 * 1024)
                val audioInfo = MediaCodec.BufferInfo()
                var audioStartPts = -1L
                while (true) {
                    val sz = audioExtractor.readSampleData(audioBuf, 0)
                    if (sz < 0) break
                    val pts = audioExtractor.sampleTime
                    if (audioStartPts < 0) audioStartPts = pts
                    if (pts - audioStartPts > MAX_CLIP_DURATION_US) break
                    audioInfo.offset = 0
                    audioInfo.size = sz
                    audioInfo.presentationTimeUs = pts
                    audioInfo.flags = audioExtractor.sampleFlags
                    muxer.writeSampleData(muxAudioTrack, audioBuf, audioInfo)
                    audioExtractor.advance()
                }
            }
        } finally {
            runCatching { decoder?.stop() }
            runCatching { decoder?.release() }
            runCatching { encoder?.stop() }
            runCatching { encoder?.release() }
            runCatching { eglHelper?.release() }
            runCatching { if (muxerStarted) muxer?.stop() }
            runCatching { muxer?.release() }
            runCatching { extractor.release() }
            runCatching { audioExtractor.release() }
        }
    }

    private fun transcodeOrTrimAudioCompact(context: Context, uri: Uri, outputFile: File) {
        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        try {
            extractor.setDataSource(context, uri, null)
            var audioIdx = -1
            var audioFmt: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("audio/")) {
                    audioIdx = i
                    audioFmt = fmt
                    break
                }
            }
            if (audioIdx == -1 || audioFmt == null) {
                throw IllegalStateException("لم يتم العثور على مسار صوتي")
            }
            val mime = audioFmt.getString(MediaFormat.KEY_MIME) ?: ""
            if (mime != MediaFormat.MIMETYPE_AUDIO_AAC) {
                throw IllegalArgumentException("يُفضّل اختيار ملف صوتي AAC/M4A قصير أو التسجيل بالميكروفون مباشرة")
            }
            extractor.selectTrack(audioIdx)
            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val track = muxer.addTrack(audioFmt)
            muxer.start()
            muxerStarted = true

            val buffer = ByteBuffer.allocate(64 * 1024)
            val info = MediaCodec.BufferInfo()
            var startPts = -1L
            var totalBytes = 0
            while (totalBytes < MAX_AUDIO_RAW_BYTES - 8_192) {
                val sz = extractor.readSampleData(buffer, 0)
                if (sz < 0) break
                val pts = extractor.sampleTime
                if (startPts < 0) startPts = pts
                if (pts - startPts > 40_000_000L) break
                info.offset = 0
                info.size = sz
                info.presentationTimeUs = pts
                info.flags = extractor.sampleFlags
                muxer.writeSampleData(track, buffer, info)
                totalBytes += sz
                extractor.advance()
            }
        } finally {
            runCatching { if (muxerStarted) muxer?.stop() }
            runCatching { muxer?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun scaleBitmap(source: Bitmap, maxDimension: Int): Bitmap {
        val w = source.width
        val h = source.height
        if (w <= maxDimension && h <= maxDimension) return source
        val ratio = maxDimension.toFloat() / max(w, h).toFloat()
        val nw = (w * ratio).toInt().coerceAtLeast(1)
        val nh = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, nw, nh, true)
    }

    private fun compressJpegBase64(bitmap: Bitmap, quality: Int): String {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    fun rotateBitmap(source: Bitmap, degrees: Float): Bitmap {
        if (degrees == 0f) return source
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }
}

private class EglSurfaceCopier(
    inputSurface: Surface,
    width: Int,
    height: Int
) : SurfaceTexture.OnFrameAvailableListener {

    private val eglDisplay: EGLDisplay
    private val eglContext: EGLContext
    private val eglSurface: EGLSurface
    private val textureId: Int
    private val surfaceTexture: SurfaceTexture
    val decoderSurface: Surface

    private val frameSyncObject = Object()
    private var frameAvailable = false

    private val program: Int
    private val mvpMatrixHandle: Int
    private val stMatrixHandle: Int
    private val posHandle: Int
    private val texHandle: Int

    private val stMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16).apply {
        android.opengl.Matrix.setIdentityM(this, 0)
    }

    private val triangleVertices: FloatBuffer

    init {
        eglDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        val version = IntArray(2)
        EGL14.eglInitialize(eglDisplay, version, 0, version, 1)

        val attribList = intArrayOf(
            EGL14.EGL_RED_SIZE, 8,
            EGL14.EGL_GREEN_SIZE, 8,
            EGL14.EGL_BLUE_SIZE, 8,
            EGL14.EGL_ALPHA_SIZE, 8,
            EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
            0x3142, 1, // EGL_RECORDABLE_ANDROID
            EGL14.EGL_NONE
        )
        val configs = arrayOfNulls<EGLConfig>(1)
        val numConfigs = IntArray(1)
        EGL14.eglChooseConfig(eglDisplay, attribList, 0, configs, 0, configs.size, numConfigs, 0)

        val ctxAttribs = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE)
        eglContext = EGL14.eglCreateContext(eglDisplay, configs[0], EGL14.EGL_NO_CONTEXT, ctxAttribs, 0)

        val surfaceAttribs = intArrayOf(EGL14.EGL_NONE)
        eglSurface = EGL14.eglCreateWindowSurface(eglDisplay, configs[0], inputSurface, surfaceAttribs, 0)

        EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)
        GLES20.glViewport(0, 0, width, height)

        val vertices = floatArrayOf(
            -1.0f, -1.0f, 0f, 0f, 0f,
            1.0f, -1.0f, 0f, 1f, 0f,
            -1.0f, 1.0f, 0f, 0f, 1f,
            1.0f, 1.0f, 0f, 1f, 1f
        )
        triangleVertices = ByteBuffer.allocateDirect(vertices.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(vertices)
                position(0)
            }

        program = createProgram()
        posHandle = GLES20.glGetAttribLocation(program, "aPosition")
        texHandle = GLES20.glGetAttribLocation(program, "aTextureCoord")
        mvpMatrixHandle = GLES20.glGetUniformLocation(program, "uMVPMatrix")
        stMatrixHandle = GLES20.glGetUniformLocation(program, "uSTMatrix")

        val textures = IntArray(1)
        GLES20.glGenTextures(1, textures, 0)
        textureId = textures[0]
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, textureId)
        GLES20.glTexParameterf(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_NEAREST.toFloat())
        GLES20.glTexParameterf(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR.toFloat())
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)

        surfaceTexture = SurfaceTexture(textureId)
        surfaceTexture.setOnFrameAvailableListener(this)
        decoderSurface = Surface(surfaceTexture)
    }

    override fun onFrameAvailable(surfaceTexture: SurfaceTexture?) {
        synchronized(frameSyncObject) {
            frameAvailable = true
            frameSyncObject.notifyAll()
        }
    }

    fun awaitNewImage() {
        synchronized(frameSyncObject) {
            while (!frameAvailable) {
                frameSyncObject.wait(1500)
                if (!frameAvailable) break
            }
            frameAvailable = false
        }
        surfaceTexture.updateTexImage()
    }

    fun drawImage() {
        surfaceTexture.getTransformMatrix(stMatrix)
        GLES20.glClearColor(0f, 0f, 0f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        GLES20.glUseProgram(program)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, textureId)

        triangleVertices.position(0)
        GLES20.glVertexAttribPointer(posHandle, 3, GLES20.GL_FLOAT, false, 20, triangleVertices)
        GLES20.glEnableVertexAttribArray(posHandle)

        triangleVertices.position(3)
        GLES20.glVertexAttribPointer(texHandle, 2, GLES20.GL_FLOAT, false, 20, triangleVertices)
        GLES20.glEnableVertexAttribArray(texHandle)

        GLES20.glUniformMatrix4fv(mvpMatrixHandle, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(stMatrixHandle, 1, false, stMatrix, 0)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
    }

    fun setPresentationTime(nsecs: Long) {
        android.opengl.EGLExt.eglPresentationTimeANDROID(eglDisplay, eglSurface, nsecs)
    }

    fun swapBuffers() {
        EGL14.eglSwapBuffers(eglDisplay, eglSurface)
    }

    fun release() {
        runCatching {
            EGL14.eglMakeCurrent(eglDisplay, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
            EGL14.eglDestroySurface(eglDisplay, eglSurface)
            EGL14.eglDestroyContext(eglDisplay, eglContext)
            EGL14.eglTerminate(eglDisplay)
        }
        runCatching { decoderSurface.release() }
        runCatching { surfaceTexture.release() }
    }

    private fun createProgram(): Int {
        val vs = """
            uniform mat4 uMVPMatrix;
            uniform mat4 uSTMatrix;
            attribute vec4 aPosition;
            attribute vec4 aTextureCoord;
            varying vec2 vTextureCoord;
            void main() {
                gl_Position = uMVPMatrix * aPosition;
                vTextureCoord = (uSTMatrix * aTextureCoord).xy;
            }
        """.trimIndent()
        val fs = """
            #extension GL_OES_EGL_image_external : require
            precision mediump float;
            varying vec2 vTextureCoord;
            uniform samplerExternalOES sTexture;
            void main() {
                gl_FragColor = texture2D(sTexture, vTextureCoord);
            }
        """.trimIndent()
        val vShader = compileShader(GLES20.GL_VERTEX_SHADER, vs)
        val fShader = compileShader(GLES20.GL_FRAGMENT_SHADER, fs)
        return GLES20.glCreateProgram().also {
            GLES20.glAttachShader(it, vShader)
            GLES20.glAttachShader(it, fShader)
            GLES20.glLinkProgram(it)
        }
    }

    private fun compileShader(type: Int, src: String): Int {
        return GLES20.glCreateShader(type).also {
            GLES20.glShaderSource(it, src)
            GLES20.glCompileShader(it)
        }
    }
}
