package com.example.ui.components

import android.app.ActivityManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.MahnegarThemes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Memory-safe, persistent in-memory WebP asset decoder for Mahnegar themes:
 * - Caches the active full background in an LruCache(2) so navigating to sub-screens and back
 *   never unloads, re-decodes, or flashes the background.
 * - Keeps a bounded LruCache(12) for picker thumbnails, loaded lazily.
 * - Detects low-RAM devices and lifecycle pause state so ambient animations don't waste battery.
 */
object BackgroundAssetLoader {
    private val fullCache = object : LruCache<String, ImageBitmap>(2) {}
    private val thumbCache = object : LruCache<String, ImageBitmap>(12) {}

    fun isLowEndDevice(context: Context): Boolean {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return false
        return am.isLowRamDevice || am.memoryClass <= 128
    }

    fun getCachedFullBackground(themeId: String): ImageBitmap? {
        val validId = MahnegarThemes.byId(themeId).id
        return fullCache.get(validId)
    }

    suspend fun loadFullBackground(context: Context, themeId: String): ImageBitmap? {
        val validId = MahnegarThemes.byId(themeId).id
        fullCache.get(validId)?.let { return it }
        return withContext(Dispatchers.IO) {
            val sample = if (isLowEndDevice(context)) 2 else 1
            val primaryPath = MahnegarThemes.byId(validId).assetPath
            val decoded = decodeAssetBitmap(context, primaryPath, inSampleSize = sample)
                ?: decodeAssetBitmap(context, MahnegarThemes.defaultTheme.assetPath, inSampleSize = sample)
            if (decoded != null) {
                fullCache.put(validId, decoded)
            }
            decoded
        }
    }

    suspend fun loadThumbnail(context: Context, themeId: String): ImageBitmap? {
        val validId = MahnegarThemes.byId(themeId).id
        thumbCache.get(validId)?.let { return it }
        return withContext(Dispatchers.IO) {
            val tokens = MahnegarThemes.byId(validId)
            val decoded = decodeAssetBitmap(context, tokens.thumbAssetPath)
                ?: decodeAssetBitmap(context, tokens.assetPath, inSampleSize = 4)
            if (decoded != null) {
                thumbCache.put(validId, decoded)
            }
            decoded
        }
    }

    private fun decodeAssetBitmap(
        context: Context,
        assetPath: String,
        inSampleSize: Int = 1
    ): ImageBitmap? {
        return runCatching {
            val opts = BitmapFactory.Options().apply {
                this.inSampleSize = inSampleSize
                this.inPreferredConfig = Bitmap.Config.RGB_565
            }
            context.assets.open(assetPath).use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)?.asImageBitmap()
            }
        }.getOrNull()
    }
}

@Composable
fun rememberLazyThemeThumb(themeId: String): ImageBitmap? {
    val context = LocalContext.current
    var bitmap by remember(themeId) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(themeId) {
        bitmap = BackgroundAssetLoader.loadThumbnail(context, themeId)
    }
    return bitmap
}

@Composable
fun rememberIsLifecycleResumed(): Boolean {
    val lifecycleOwner = LocalLifecycleOwner.current
    var resumed by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, _ ->
            resumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    return resumed
}
