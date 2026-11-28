package com.example.util

import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Bounded in-memory LRU cache that decodes Base64 product thumbnails strictly off the main thread
 * on Dispatchers.Default so scrolling the Catalog stays locked at 120 FPS.
 */
object ProductBitmapCache {
    private val cache = LruCache<String, ImageBitmap>(64)

    fun get(key: String): ImageBitmap? = cache.get(key)

    suspend fun getOrDecode(key: String, base64: String?): ImageBitmap? {
        if (base64.isNullOrBlank()) return null
        cache.get(key)?.let { return it }
        val decoded = withContext(Dispatchers.Default) {
            GstInvoicePdfGenerator.base64ToBitmap(base64)?.asImageBitmap()
        }
        if (decoded != null) {
            cache.put(key, decoded)
        }
        return decoded
    }
}

@Composable
fun rememberAsyncProductBitmap(
    productId: String,
    base64: String?
): ImageBitmap? {
    if (base64.isNullOrBlank()) return null
    val cacheKey = "${productId}_${base64.hashCode()}"
    val immediateHit = ProductBitmapCache.get(cacheKey)
    val state by produceState(initialValue = immediateHit, key1 = cacheKey) {
        if (value == null) {
            value = ProductBitmapCache.getOrDecode(cacheKey, base64)
        }
    }
    return state
}
