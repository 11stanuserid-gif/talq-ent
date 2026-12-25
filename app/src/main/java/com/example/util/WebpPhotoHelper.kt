package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

/**
 * Lightweight native WebP photo compression and async lazy-loading helper (API 24-37+).
 * Uses an in-memory LruCache so images never decode on the main thread or cause frame drops.
 */
object WebpPhotoHelper {
    private val cache = object : LruCache<String, Bitmap>(24) {}

    fun compressToWebp(bitmap: Bitmap, quality: Int = 82): ByteArray {
        val out = ByteArrayOutputStream()
        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }
        bitmap.compress(format, quality.coerceIn(40, 95), out)
        return out.toByteArray()
    }

    suspend fun loadDownsampledWebp(
        context: Context,
        uri: Uri,
        maxDimension: Int = 1080,
        quality: Int = 82
    ): Pair<Bitmap, ByteArray>? = withContext(Dispatchers.IO) {
        val key = "${uri}_$maxDimension"
        val cached = cache.get(key)
        if (cached != null) {
            return@withContext cached to compressToWebp(cached, quality)
        }
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

            var sampleSize = 1
            val largest = max(bounds.outWidth, bounds.outHeight)
            while (largest / sampleSize > maxDimension) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext null

            val webpBytes = compressToWebp(decoded, quality)
            cache.put(key, decoded)
            decoded to webpBytes
        }.getOrNull()
    }

    suspend fun lazyDecode(
        context: Context,
        uri: Uri,
        maxDimension: Int = 1080
    ): Bitmap? = loadDownsampledWebp(context, uri, maxDimension)?.first
}

/** Lazily decodes a content Uri image off the main thread with automatic WebP caching. */
@Composable
fun rememberAsyncWebpImage(
    uri: Uri?,
    maxDimension: Int = 1080
): State<ImageBitmap?> {
    val context = LocalContext.current
    return produceState<ImageBitmap?>(initialValue = null, key1 = uri, key2 = maxDimension) {
        value = if (uri != null) {
            WebpPhotoHelper.lazyDecode(context, uri, maxDimension)?.asImageBitmap()
        } else {
            null
        }
    }
}
