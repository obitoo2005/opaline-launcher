package com.opaline.launcher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.opaline.launcher.R
import kotlin.math.pow
import kotlin.math.roundToInt

@Immutable
data class OpalinePalette(
    val dark: Boolean,
    val ink: Color,
    val inkSecondary: Color,
    val inkTertiary: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val glassWash: Color,
    val glassWashStrong: Color,
    val rimLight: Color,
    val rimShade: Color,
    val scrim: Color,
    val surfaceSolid: Color,
    val surfaceRaised: Color,
    val shadow: Color,
)

private fun linearize(channel: Float): Float =
    if (channel <= 0.03928f) channel / 12.92f else ((channel + 0.055f) / 1.055f).pow(2.4f)

fun relativeLuminance(color: Color): Float =
    0.2126f * linearize(color.red) + 0.7152f * linearize(color.green) + 0.0722f * linearize(color.blue)

private fun deriveAccent(average: Color, dark: Boolean): Color {
    val hsv = FloatArray(3)
    val argb = android.graphics.Color.rgb(
        (average.red * 255f).roundToInt().coerceIn(0, 255),
        (average.green * 255f).roundToInt().coerceIn(0, 255),
        (average.blue * 255f).roundToInt().coerceIn(0, 255),
    )
    android.graphics.Color.colorToHSV(argb, hsv)
    if (hsv[1] < 0.10f) {
        // Nearly neutral wallpaper: fall back to Opaline's signature warm opal.
        return if (dark) Color(0xFFF2C9B4) else Color(0xFFB5623F)
    }
    val h = hsv[0]
    val s = if (dark) hsv[1].coerceIn(0.28f, 0.55f) else hsv[1].coerceIn(0.36f, 0.62f)
    val v = if (dark) hsv[2].coerceIn(0.82f, 0.96f) else hsv[2].coerceIn(0.46f, 0.64f)
    return Color(android.graphics.Color.HSVToColor(floatArrayOf(h, s, v)))
}

fun paletteFor(average: Color?): OpalinePalette {
    val dark = average?.let { relativeLuminance(it) < 0.42f } ?: true
    val accent = average?.let { deriveAccent(it, dark) } ?: if (dark) Color(0xFFF2C9B4) else Color(0xFFB5623F)
    return if (dark) {
        OpalinePalette(
            dark = true,
            ink = Color(0xFFF8F5FA),
            inkSecondary = Color(0xFFF8F5FA).copy(alpha = 0.72f),
            inkTertiary = Color(0xFFF8F5FA).copy(alpha = 0.50f),
            accent = accent,
            onAccent = Color(0xFF1B1620),
            accentSoft = accent.copy(alpha = 0.22f),
            glassWash = Color(0xFF0A0C14).copy(alpha = 0.42f),
            glassWashStrong = Color(0xFF080A11).copy(alpha = 0.58f),
            rimLight = Color.White.copy(alpha = 0.55f),
            rimShade = Color.White.copy(alpha = 0.07f),
            scrim = Color(0xFF04050A).copy(alpha = 0.34f),
            surfaceSolid = Color(0xFF171922),
            surfaceRaised = Color(0xFF232632),
            shadow = Color.Black.copy(alpha = 0.35f),
        )
    } else {
        OpalinePalette(
            dark = false,
            ink = Color(0xFF1A1820),
            inkSecondary = Color(0xFF1A1820).copy(alpha = 0.68f),
            inkTertiary = Color(0xFF1A1820).copy(alpha = 0.46f),
            accent = accent,
            onAccent = Color.White,
            accentSoft = accent.copy(alpha = 0.16f),
            glassWash = Color.White.copy(alpha = 0.46f),
            glassWashStrong = Color.White.copy(alpha = 0.66f),
            rimLight = Color.White.copy(alpha = 0.92f),
            rimShade = Color.White.copy(alpha = 0.18f),
            scrim = Color(0xFF14121A).copy(alpha = 0.22f),
            surfaceSolid = Color(0xFFF3EFF4),
            surfaceRaised = Color(0xFFFDFBFD),
            shadow = Color(0xFF1A1420).copy(alpha = 0.22f),
        )
    }
}

val LocalOpalinePalette = staticCompositionLocalOf { paletteFor(null) }

@OptIn(ExperimentalTextApi::class)
private fun outfitFont(weight: Int): Font = Font(
    resId = R.font.outfit,
    weight = FontWeight(weight),
    style = FontStyle.Normal,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

@OptIn(ExperimentalTextApi::class)
private val Outfit: FontFamily = FontFamily(
    outfitFont(300),
    outfitFont(400),
    outfitFont(500),
    outfitFont(600),
    outfitFont(700),
)

val OpalineTypography = Typography(
    displayLarge = TextStyle(fontFamily = Outfit, fontWeight = FontWeight.W300, fontSize = 64.sp, lineHeight = 68.sp, letterSpacing = (-2.5).sp),
    displayMedium = TextStyle(fontFamily = Outfit, fontWeight = FontWeight.W300, fontSize = 46.sp, lineHeight = 50.sp, letterSpacing = (-1.5).sp),
    displaySmall = TextStyle(fontFamily = Outfit, fontWeight = FontWeight.W300, fontSize = 34.sp, lineHeight = 38.sp, letterSpacing = (-0.8).sp),
    headlineLarge = TextStyle(fontFamily = Outfit, fontWeight = FontWeight.W600, fontSize = 32.sp, lineHeight = 38.sp, letterSpacing = (-0.6).sp),
    headlineMedium = TextStyle(fontFamily = Outfit, fontWeight = FontWeight.W600, fontSize = 26.sp, lineHeight = 32.sp, letterSpacing = (-0.4).sp),
    headlineSmall = TextStyle(fontFamily = Outfit, fontWeight = FontWeight.W600, fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-0.2).sp),
    titleLarge = TextStyle(fontFamily = Outfit, fontWeight = FontWeight.W600, fontSize = 20.sp, lineHeight = 26.sp, letterSpacing = (-0.1).sp),
    titleMedium = TextStyle(fontFamily = Outfit, fontWeight = FontWeight.W600, fontSize = 17.sp, lineHeight = 23.sp),
    titleSmall = TextStyle(fontFamily = Outfit, fontWeight = FontWeight.W600, fontSize = 15.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = Outfit, fontWeight = FontWeight.W400, fontSize = 16.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontFamily = Outfit, fontWeight = FontWeight.W400, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = Outfit, fontWeight = FontWeight.W500, fontSize = 12.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontFamily = Outfit, fontWeight = FontWeight.W600, fontSize = 15.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = Outfit, fontWeight = FontWeight.W500, fontSize = 13.sp, lineHeight = 18.sp),
    labelSmall = TextStyle(fontFamily = Outfit, fontWeight = FontWeight.W600, fontSize = 11.sp, lineHeight = 15.sp, letterSpacing = 0.3.sp),
)

@Composable
fun OpalineTheme(palette: OpalinePalette, content: @Composable () -> Unit) {
    val scheme = if (palette.dark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            secondary = palette.accent,
            onSecondary = palette.onAccent,
            background = Color.Transparent,
            onBackground = palette.ink,
            surface = palette.surfaceSolid,
            onSurface = palette.ink,
            surfaceVariant = palette.surfaceRaised,
            onSurfaceVariant = palette.inkSecondary,
            outline = palette.rimLight,
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            secondary = palette.accent,
            onSecondary = palette.onAccent,
            background = Color.Transparent,
            onBackground = palette.ink,
            surface = palette.surfaceSolid,
            onSurface = palette.ink,
            surfaceVariant = palette.surfaceRaised,
            onSurfaceVariant = palette.inkSecondary,
            outline = palette.rimLight,
        )
    }
    CompositionLocalProvider(LocalOpalinePalette provides palette) {
        MaterialTheme(colorScheme = scheme, typography = OpalineTypography, content = content)
    }
}
