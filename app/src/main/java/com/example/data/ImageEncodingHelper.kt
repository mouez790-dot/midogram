package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

object ImageEncodingHelper {

    private const val MAX_DIMENSION_PX = 640
    private const val MAX_BASE64_LENGTH = 220_000
    private const val MAX_AVATAR_DIMENSION_PX = 256
    private const val MAX_AVATAR_BASE64_LENGTH = 80_000

    suspend fun encodeUriToBase64(context: Context, uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        encodeWithLimit(context, uri, MAX_DIMENSION_PX, MAX_BASE64_LENGTH, wrapDataUri = false)
    }

    suspend fun encodeAvatarToBase64(context: Context, uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        encodeWithLimit(context, uri, MAX_AVATAR_DIMENSION_PX, MAX_AVATAR_BASE64_LENGTH, wrapDataUri = true)
    }

    suspend fun decodeUriToBitmap(
        context: Context,
        uri: Uri,
        maxDim: Int = 960
    ): Result<Bitmap> = withContext(Dispatchers.IO) {
        try {
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            }
            val origMax = max(boundsOptions.outWidth, boundsOptions.outHeight)
            var sampleSize = 1
            while (origMax / sampleSize > maxDim * 2) {
                sampleSize *= 2
            }
            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val rawBitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: return@withContext Result.failure(IllegalArgumentException("تعذر قراءة الصورة المختارة"))

            val scaledBitmap = scaleBitmap(rawBitmap, maxDim)
            if (scaledBitmap !== rawBitmap) {
                rawBitmap.recycle()
            }
            Result.success(scaledBitmap)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun encodeWithLimit(
        context: Context,
        uri: Uri,
        maxDimensionPx: Int,
        maxLength: Int,
        wrapDataUri: Boolean
    ): Result<String> {
        return try {
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            }

            val maxDim = max(boundsOptions.outWidth, boundsOptions.outHeight)
            var sampleSize = 1
            while (maxDim / sampleSize > maxDimensionPx * 2) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val rawBitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: return Result.failure(IllegalArgumentException("تعذر قراءة الصورة المختارة"))

            val scaledBitmap = scaleBitmap(rawBitmap, maxDimensionPx)
            if (scaledBitmap !== rawBitmap) {
                rawBitmap.recycle()
            }

            var quality = 75
            var encoded = compressToBase64(scaledBitmap, quality)
            while (encoded.length > maxLength && quality > 35) {
                quality -= 12
                encoded = compressToBase64(scaledBitmap, quality)
            }

            if (encoded.length > maxLength) {
                val smaller = scaleBitmap(scaledBitmap, (maxDimensionPx * 0.65f).toInt().coerceAtLeast(160))
                if (smaller !== scaledBitmap) scaledBitmap.recycle()
                encoded = compressToBase64(smaller, 45)
                smaller.recycle()
            } else {
                scaledBitmap.recycle()
            }

            val finalPayload = if (wrapDataUri) "data:image/jpeg;base64,$encoded" else encoded
            Result.success(finalPayload)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun scaleBitmap(source: Bitmap, maxDimension: Int): Bitmap {
        val width = source.width
        val height = source.height
        if (width <= maxDimension && height <= maxDimension) return source
        val ratio = maxDimension.toFloat() / max(width, height).toFloat()
        val newWidth = (width * ratio).toInt().coerceAtLeast(1)
        val newHeight = (height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, newWidth, newHeight, true)
    }

    private fun compressToBase64(bitmap: Bitmap, quality: Int): String {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    fun decodeBase64ToBytes(encoded: String?): ByteArray? {
        if (encoded.isNullOrBlank()) return null
        return try {
            val clean = if (encoded.startsWith("data:image")) {
                encoded.substringAfter("base64,", "")
            } else {
                encoded
            }
            if (clean.isEmpty()) null else Base64.decode(clean, Base64.DEFAULT)
        } catch (_: Exception) {
            null
        }
    }
}
