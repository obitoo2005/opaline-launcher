package com.opaline.launcher.ui

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Average color of the system wallpaper, read through WallpaperManager's color API.
 *
 * The launcher never reads the wallpaper bitmap: doing so needs storage permissions on
 * Android 12 and is blocked on Android 13+. The real wallpaper stays visible behind the
 * transparent activity window instead, and this only supplies the palette.
 *
 * Returns null while colors are unknown (or on Android 8.0, where the color API is missing),
 * so callers can fall back to a neutral dark/light palette.
 */
@Composable
fun rememberWallpaperAverage(): Color? {
    val context = LocalContext.current.applicationContext
    var average by remember { mutableStateOf<Color?>(null) }

    DisposableEffect(context) {
        val manager = runCatching { WallpaperManager.getInstance(context) }.getOrNull()
        val scope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())
        var job: Job? = null
        val hasColorApi = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1

        fun publish(colors: WallpaperColors?) {
            average = colors?.let(::averageOf)
        }

        fun reload() {
            job?.cancel()
            if (manager == null || !hasColorApi) return
            job = scope.launch {
                val colors = withContext(Dispatchers.IO) {
                    runCatching { manager.getWallpaperColors(WallpaperManager.FLAG_SYSTEM) }.getOrNull()
                }
                if (colors != null) publish(colors)
            }
        }

        reload()

        val listener = if (hasColorApi) {
            WallpaperManager.OnColorsChangedListener { colors, which ->
                if ((which and WallpaperManager.FLAG_SYSTEM) != 0) publish(colors)
            }
        } else {
            null
        }
        if (manager != null && listener != null) {
            runCatching { manager.addOnColorsChangedListener(listener, Handler(Looper.getMainLooper())) }
        }

        // Safety net for devices that update the wallpaper without firing the colors callback.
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
            if (manager != null && listener != null) {
                runCatching { manager.removeOnColorsChangedListener(listener) }
            }
            if (registered) runCatching { context.unregisterReceiver(receiver) }
        }
    }

    return average
}

private fun averageOf(colors: WallpaperColors): Color {
    val primary: Int = colors.primaryColor.toArgb()
    val secondary: Int = colors.secondaryColor?.toArgb() ?: primary
    val tertiary: Int = colors.tertiaryColor?.toArgb() ?: primary

    fun blend(shift: Int): Float {
        val a = (primary shr shift) and 0xFF
        val b = (secondary shr shift) and 0xFF
        val c = (tertiary shr shift) and 0xFF
        return (a * 0.55f + b * 0.30f + c * 0.15f) / 255f
    }

    return Color(blend(16), blend(8), blend(0))
}
