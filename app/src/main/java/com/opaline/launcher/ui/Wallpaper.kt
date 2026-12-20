package com.opaline.launcher.ui

import android.app.WallpaperManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Immutable
data class WallpaperState(
    val image: ImageBitmap,
    val average: Color,
)

private fun loadWallpaperState(context: Context): WallpaperState? = runCatching {
    val manager = WallpaperManager.getInstance(context)
    val drawable = manager.peekDrawable() ?: manager.drawable ?: return null
    val metrics = context.resources.displayMetrics
    val intrinsicW = drawable.intrinsicWidth.takeIf { it > 0 } ?: metrics.widthPixels
    val intrinsicH = drawable.intrinsicHeight.takeIf { it > 0 } ?: metrics.heightPixels
    // Bound memory: keep the wallpaper at most ~1600px on its long edge.
    val scale = min(1f, 1600f / max(intrinsicW, intrinsicH).toFloat())
    val targetW = (intrinsicW * scale).toInt().coerceAtLeast(1)
    val targetH = (intrinsicH * scale).toInt().coerceAtLeast(1)
    val bitmap = drawable.toBitmap(width = targetW, height = targetH, config = Bitmap.Config.ARGB_8888)

    val small = Bitmap.createScaledBitmap(bitmap, 24, 24, true)
    val pixels = IntArray(24 * 24)
    small.getPixels(pixels, 0, 24, 0, 0, 24, 24)
    if (small !== bitmap) small.recycle()

    var r = 0L
    var g = 0L
    var b = 0L
    var count = 0L
    for (pixel in pixels) {
        val alpha = (pixel ushr 24) and 0xFF
        if (alpha < 128) continue
        r += (pixel shr 16) and 0xFF
        g += (pixel shr 8) and 0xFF
        b += pixel and 0xFF
        count++
    }
    val average = if (count > 0L) {
        Color((r / count).toInt(), (g / count).toInt(), (b / count).toInt())
    } else {
        Color(0xFF2A2438)
    }
    WallpaperState(bitmap.asImageBitmap(), average)
}.getOrNull()

@Composable
fun rememberWallpaperState(): WallpaperState? {
    val context = LocalContext.current.applicationContext
    var state by remember { mutableStateOf<WallpaperState?>(null) }
    DisposableEffect(context) {
        val scope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())
        var job: Job? = null
        fun reload() {
            job?.cancel()
            job = scope.launch {
                val loaded = withContext(Dispatchers.IO) { loadWallpaperState(context) }
                if (loaded != null) state = loaded
            }
        }
        reload()
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) = reload()
        }
        val registered = runCatching {
            ContextCompat.registerReceiver(
                context,
                receiver,
                IntentFilter(Intent.ACTION_WALLPAPER_CHANGED),
                ContextCompat.RECEIVER_EXPORTED,
            )
        }.isSuccess
        onDispose {
            job?.cancel()
            scope.cancel()
            if (registered) runCatching { context.unregisterReceiver(receiver) }
        }
    }
    return state
}

/** Draws the wallpaper cover-fitted to the root screen, compensating for a surface's root origin. */
fun androidx.compose.ui.graphics.drawscope.DrawScope.drawWallpaper(
    wallpaper: WallpaperState,
    origin: Offset,
    screenSize: IntSize,
) {
    if (screenSize.width <= 0 || screenSize.height <= 0) return
    val image = wallpaper.image
    val scale = max(screenSize.width / image.width.toFloat(), screenSize.height / image.height.toFloat())
    val width = (image.width * scale).roundToInt().coerceAtLeast(1)
    val height = (image.height * scale).roundToInt().coerceAtLeast(1)
    val left = ((screenSize.width - width) / 2f - origin.x).roundToInt()
    val top = ((screenSize.height - height) / 2f - origin.y).roundToInt()
    drawImage(
        image = image,
        dstOffset = IntOffset(left, top),
        dstSize = IntSize(width, height),
        filterQuality = FilterQuality.High,
    )
}

@Composable
fun WallpaperBackground(
    wallpaper: WallpaperState?,
    dim: Float,
    modifier: Modifier = Modifier,
) {
    Box(modifier) {
        if (wallpaper != null) {
            Spacer(
                Modifier
                    .matchParentSize()
                    .drawBehind {
                        drawWallpaper(wallpaper, Offset.Zero, IntSize(size.width.roundToInt(), size.height.roundToInt()))
                        if (dim > 0f) drawRect(Color.Black.copy(alpha = dim))
                        drawRect(
                            Brush.radialGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.20f)),
                                center = center,
                                radius = max(size.width, size.height) * 0.82f,
                            )
                        )
                    }
            )
        } else {
            Spacer(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF2B2338), Color(0xFF3B3349), Color(0xFF1E2B33))
                        )
                    )
            )
        }
    }
}
