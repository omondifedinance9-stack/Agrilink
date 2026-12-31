package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.max

const val MAX_PRODUCE_PHOTOS = 4

data class CompressedProducePhoto(
    val base64: String,
    val sizeKb: Int
)

fun createTempCameraPhotoUri(context: Context): Uri {
    val dir = File(context.cacheDir, "camera_photos").apply { mkdirs() }
    val photoFile = File(dir, "harvest_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        photoFile
    )
}

suspend fun compressPhotoUriToBase64(
    context: Context,
    uri: Uri,
    maxDimensionPx: Int = 560,
    maxRawBytes: Int = 65_000
): Result<CompressedProducePhoto> = withContext(Dispatchers.IO) {
    try {
        val resolver = context.applicationContext.contentResolver

        // Pass 1: read image bounds only to prevent OOM on large camera photos
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOptions)
        } ?: return@withContext Result.failure(IllegalArgumentException("Could not open selected image."))

        val srcWidth = boundsOptions.outWidth
        val srcHeight = boundsOptions.outHeight
        if (srcWidth <= 0 || srcHeight <= 0) {
            return@withContext Result.failure(IllegalArgumentException("Selected file is not a valid image."))
        }

        var sampleSize = 1
        while (max(srcWidth / sampleSize, srcHeight / sampleSize) > maxDimensionPx * 2) {
            sampleSize *= 2
        }

        // Pass 2: decode downsampled bitmap
        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: return@withContext Result.failure(IllegalArgumentException("Failed to decode image."))

        // Pass 3: scale cleanly to maxDimensionPx on the longest side
        val scale = maxDimensionPx.toFloat() / max(decoded.width, decoded.height).toFloat()
        val finalBitmap = if (scale < 1f) {
            val targetW = max(1, (decoded.width * scale).toInt())
            val targetH = max(1, (decoded.height * scale).toInt())
            Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                if (it != decoded) decoded.recycle()
            }
        } else {
            decoded
        }

        // Pass 4: compress JPEG progressively so up to 4 photos fit comfortably inside Firestore 1 MiB doc limit
        var quality = 72
        var compressedBytes: ByteArray
        val out = ByteArrayOutputStream()
        do {
            out.reset()
            finalBitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            compressedBytes = out.toByteArray()
            quality -= 10
        } while (compressedBytes.size > maxRawBytes && quality >= 30)

        finalBitmap.recycle()

        if (compressedBytes.size > 140_000) {
            return@withContext Result.failure(
                IllegalArgumentException("Photo is too detailed after compression. Please try another shot.")
            )
        }

        val encoded = Base64.encodeToString(compressedBytes, Base64.NO_WRAP)
        Result.success(
            CompressedProducePhoto(
                base64 = encoded,
                sizeKb = max(1, compressedBytes.size / 1024)
            )
        )
    } catch (e: Exception) {
        Result.failure(e)
    }
}

fun decodePhotoBase64(base64: String?): ByteArray? {
    if (base64.isNullOrBlank()) return null
    return try {
        Base64.decode(base64, Base64.DEFAULT)
    } catch (_: IllegalArgumentException) {
        null
    }
}
