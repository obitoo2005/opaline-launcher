package com.opaline.launcher.ui.glass

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.opaline.launcher.data.GlassQuality
import com.opaline.launcher.data.IconShapeStyle
import com.opaline.launcher.ui.theme.LocalOpalinePalette
import com.opaline.launcher.ui.theme.OpalinePalette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

val LocalGlassQuality = compositionLocalOf { GlassQuality.FULL }
val LocalInGlass = compositionLocalOf { false }

/**
 * A frosted glass surface drawn over the real system wallpaper that shows through the
 * transparent launcher window. The launcher cannot read wallpaper pixels on modern Android
 * without storage permissions, so the glass is built from layered fills instead:
 *
 *  - non-nested surfaces paint a translucent wash (or an opaque base for SOLID),
 *  - nested surfaces layer a light tint + rim on top of their parent glass,
 *  - every surface adds an accent opal bloom, a top gloss and a luminous 1dp rim.
 *
 * Blur of the home behind open sheets is handled once at the root (see OpalineRoot).
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    strong: Boolean = false,
    elevation: Dp = 18.dp,
    highlight: Float = 0f,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = LocalOpalinePalette.current
    val quality = LocalGlassQuality.current
    val nested = LocalInGlass.current

    Box(
        modifier = modifier
            .then(
                if (nested || elevation <= 0.dp) {
                    Modifier
                } else {
                    Modifier.shadow(
                        elevation = elevation,
                        shape = shape,
                        clip = false,
                        ambientColor = palette.shadow,
                        spotColor = palette.shadow,
                    )
                }
            )
            .clip(shape)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawBehind {
                    drawGlassWash(
                        palette = palette,
                        quality = quality,
                        nested = nested,
                        strong = strong,
                        highlight = highlight,
                    )
                }
        )

        Box(
            modifier = Modifier
                .matchParentSize()
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        0f to palette.rimLight,
                        0.32f to Color.White.copy(alpha = if (palette.dark) 0.20f else 0.55f),
                        0.64f to palette.accent.copy(alpha = if (palette.dark) 0.26f else 0.20f),
                        1f to palette.rimShade,
                    ),
                    shape = shape,
                )
        )

        CompositionLocalProvider(LocalInGlass provides true) {
            Box(
                modifier = Modifier.padding(contentPadding),
                content = content,
            )
        }
    }
}

private fun DrawScope.drawGlassWash(
    palette: OpalinePalette,
    quality: GlassQuality,
    nested: Boolean,
    strong: Boolean,
    highlight: Float,
) {
    val solid = quality == GlassQuality.SOLID
    val dark = palette.dark

    if (!nested) {
        if (solid) {
            drawRect(color = palette.surfaceSolid)
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (dark) 0.05f else 0.50f),
                        Color.Transparent,
                        palette.shadow.copy(alpha = if (dark) 0.22f else 0.10f),
                    )
                )
            )
        } else {
            drawRect(color = if (strong) palette.glassWashStrong else palette.glassWash)
            // Soft vertical falloff: a lifted top edge and a grounded bottom.
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (dark) 0.07f else 0.16f),
                        Color.Transparent,
                        Color.Black.copy(alpha = if (dark) 0.10f else 0.025f),
                    )
                )
            )
        }
    } else {
        // Nested card or button: lift it off the parent glass with a translucent highlight.
        drawRect(
            color = if (dark) {
                Color.White.copy(alpha = if (strong) 0.10f else 0.065f)
            } else {
                Color.White.copy(alpha = if (solid || strong) 0.55f else 0.40f)
            }
        )
        if (solid) {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = if (dark) 0.035f else 0.20f), Color.Transparent)
                )
            )
        }
    }

    val layerScale = if (nested) 0.45f else 1f

    // Opal bloom from the top-left corner, tinted by the wallpaper-derived accent.
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                palette.accent.copy(alpha = (if (dark) 0.13f else 0.15f) * layerScale),
                Color.Transparent,
            ),
            center = Offset(size.width * 0.12f, 0f),
            radius = size.width * 0.9f,
        )
    )

    if (highlight > 0f) {
        drawRect(color = palette.accent.copy(alpha = 0.18f * highlight.coerceIn(0f, 1f)))
    }

    // Top gloss sheen.
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = (if (dark) 0.13f else 0.34f) * layerScale),
                Color.Transparent,
            ),
            center = Offset(size.width * 0.5f, -size.height * 0.45f),
            radius = size.height * 1.5f,
        )
    )
}

/** Continuous-corner superellipse, the iOS-like squircle for app icons. */
class SquircleShape(
    private val exponent: Float = 5f,
    private val steps: Int = 128,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val a = size.width / 2f
        val b = size.height / 2f
        if (a <= 0f || b <= 0f) return Outline.Rectangle(Rect(Offset.Zero, size))
        val power = 2f / exponent
        val path = Path()
        for (i in 0 until steps) {
            val t = (i.toFloat() / steps.toFloat()) * (2f * PI.toFloat())
            val ct = cos(t)
            val st = sin(t)
            val x = a + a * sign(ct) * abs(ct).pow(power)
            val y = b + b * sign(st) * abs(st).pow(power)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

val AppSquircleShape: Shape = SquircleShape()

fun iconShapeFor(style: IconShapeStyle): Shape = when (style) {
    IconShapeStyle.SQUIRCLE -> AppSquircleShape
    IconShapeStyle.CIRCLE -> CircleShape
    IconShapeStyle.ROUNDED -> RoundedCornerShape(percent = 30)
}
