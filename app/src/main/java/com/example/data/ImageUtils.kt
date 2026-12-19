package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

/**
 * Compresses an image selected via the zero-permission Android Photo Picker into a compact
 * Base64 JPEG string safely within Firestore document size rules (<= 250,000 chars).
 */
suspend fun uriToCompactBase64(context: Context, uri: Uri, maxDim: Int = 640): Result<String> =
    withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val original = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: return@withContext Result.failure(IllegalArgumentException("Could not decode image"))

            val scale = minOf(
                1f,
                maxDim.toFloat() / maxOf(original.width, original.height).toFloat()
            )
            val targetW = maxOf(1, (original.width * scale).toInt())
            val targetH = maxOf(1, (original.height * scale).toInt())
            val scaled = if (scale < 1f) {
                Bitmap.createScaledBitmap(original, targetW, targetH, true)
            } else {
                original
            }

            var quality = 70
            var encoded: String
            do {
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                quality -= 12
            } while (encoded.length > 200_000 && quality >= 22)

            if (encoded.length > 240_000) {
                Result.failure(IllegalStateException("Image is too large even after compression"))
            } else {
                Result.success(encoded)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

fun base64ToImageBitmap(base64: String): ImageBitmap? {
    if (base64.isBlank()) return null
    return try {
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    } catch (_: Exception) {
        null
    }
}
