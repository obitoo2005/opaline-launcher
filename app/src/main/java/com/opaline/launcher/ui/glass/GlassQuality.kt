package com.opaline.launcher.ui.glass

import android.os.Build
import com.opaline.launcher.data.GlassQuality

/**
 * Picks the best glass pipeline the device can draw.
 *
 * FULL and REDUCED both rely on RenderEffect blur of the content behind open sheets,
 * which is available from Android 12 (API 31). Below that, and for the explicit SOLID
 * preference, surfaces use opaque frosted fills so text stays legible without blur.
 */
fun resolveGlassQuality(
    requested: GlassQuality,
    sdkInt: Int = Build.VERSION.SDK_INT,
): GlassQuality = when {
    requested == GlassQuality.SOLID -> GlassQuality.SOLID
    sdkInt >= Build.VERSION_CODES.S -> requested
    else -> GlassQuality.SOLID
}
