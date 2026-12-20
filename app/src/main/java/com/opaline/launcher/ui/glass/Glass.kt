package com.opaline.launcher.ui.glass

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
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
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.opaline.launcher.data.GlassQuality
import com.opaline.launcher.data.IconShapeStyle
import com.opaline.launcher.ui.WallpaperState
import com.opaline.launcher.ui.drawWallpaper
import com.opaline.launcher.ui.theme.LocalOpalinePalette
import com.opaline.launcher.ui.theme.OpalinePalette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

@Immutable
data class Backdrop(
    val wallpaper: WallpaperState?,
    val screenSize: IntSize,
)

val LocalBackdrop = staticCompositionLocalOf { Backdrop(null, IntSize.Zero) }
val LocalGlassQuality = compositionLocalOf { GlassQuality.FULL }
val LocalInGlass = compositionLocalOf { false }

fun resolveGlassQuality(requested: GlassQuality): GlassQuality = when {
    requested == GlassQuality.FULL && Build.VERSION.SDK_INT >= 33 -> GlassQuality.FULL
    requested != GlassQuality.SOLID && Build.VERSION.SDK_INT >= 31 -> GlassQuality.REDUCED
    else -> GlassQuality.SOLID
}

/**
 * A glass surface that renders the real wallpaper behind it with blur and, on Android 13+,
 * an AGSL lens pass that refracts the wallpaper near the edges. Nested glass skips its own
 * backdrop pass and layers translucent tint + rim instead, so panels only blur once.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    strong: Boolean = false,
    elevation: Dp = 18.dp,
    highlight: Float = 0f,
    lensCornerDp: Float = 32f,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = LocalOpalinePalette.current
    val quality = LocalGlassQuality.current
    val nested = LocalInGlass.current
    val backdrop = LocalBackdrop.current
    val density = LocalDensity.current

    var origin by remember { mutableStateOf(Offset.Zero) }
    var sizePx by remember { mutableStateOf(IntSize.Zero) }

    val useBackdrop = !nested && quality != GlassQuality.SOLID && backdrop.wallpaper != null
    val blurPx = with(density) { 14.dp.toPx() }
    val cornerPx = with(density) { lensCornerDp.dp.toPx() }
    val effect: RenderEffect? = if (useBackdrop) {
        remember(quality, sizePx, blurPx, cornerPx, density) {
            buildGlassEffect(quality, sizePx, blurPx, cornerPx, density)
        }
    } else {
        null
    }

    Box(
        modifier = modifier
            .onGloballyPositioned { coordinates -> origin = coordinates.positionInRoot() }
            .onSizeChanged { sizePx = it }
            .then(
                if (nested) {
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
        if (useBackdrop) {
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer { renderEffect = effect?.asComposeRenderEffect() }
                    .drawBehind {
                        val wallpaper = backdrop.wallpaper ?: return@drawBehind
                        drawWallpaper(wallpaper, origin = origin, screenSize = backdrop.screenSize)
                    }
            )
        }

        Box(
            Modifier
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
            Modifier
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

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawGlassWash(
    palette: OpalinePalette,
    quality: GlassQuality,
    nested: Boolean,
    strong: Boolean,
    highlight: Float,
) {
    val solidBase = quality == GlassQuality.SOLID || nested && quality == GlassQuality.SOLID
    if (solidBase) {
        drawRect(
            color = when {
                nested -> palette.surfaceRaised
                else -> palette.surfaceSolid
            }
        )
        drawRect(
            brush = Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = if (palette.dark) 0.045f else 0.55f),
                    Color.Transparent,
                )
            )
        )
    }

    val wash = if (strong) palette.glassWashStrong else palette.glassWash
    val washScale = when {
        nested -> 0.62f
        quality == GlassQuality.SOLID -> 0.65f
        else -> 1f
    }
    if (!nested || quality != GlassQuality.SOLID) {
        drawRect(
            brush = Brush.verticalGradient(
                listOf(
                    wash.copy(alpha = (wash.alpha * washScale).coerceIn(0f, 1f)),
                    wash.copy(alpha = (wash.alpha * washScale * 0.82f).coerceIn(0f, 1f)),
                )
            )
        )
    }

    // Soft opal bloom from the top-left corner.
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                palette.accent.copy(alpha = (if (palette.dark) 0.10f else 0.12f) * if (nested) 0.5f else 1f),
                Color.Transparent,
            ),
            center = Offset(size.width * 0.12f, 0f),
            radius = size.width * 0.85f,
        )
    )

    if (highlight > 0f) {
        drawRect(color = palette.accent.copy(alpha = 0.16f * highlight.coerceIn(0f, 1f)))
    }

    // Top gloss sheen.
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = (if (palette.dark) 0.12f else 0.30f) * if (nested) 0.55f else 1f),
                Color.Transparent,
            ),
            center = Offset(size.width * 0.5f, -size.height * 0.45f),
            radius = size.height * 1.5f,
        )
    )
}

private fun buildGlassEffect(
    quality: GlassQuality,
    size: IntSize,
    blurPx: Float,
    requestedCornerPx: Float,
    density: Density,
): RenderEffect? {
    if (size.width <= 0 || size.height <= 0) return null
    return when {
        quality == GlassQuality.FULL && Build.VERSION.SDK_INT >= 33 -> {
            runCatching {
                val minSide = min(size.width, size.height).toFloat()
                val corner = min(requestedCornerPx, minSide * 0.5f)
                val lensHeight = with(density) { 20.dp.toPx() }.coerceAtMost(minSide * 0.34f)
                val lensAmount = lensHeight * 0.55f
                val shader = RuntimeShader(GLASS_AGSL)
                shader.setFloatUniform("size", size.width.toFloat(), size.height.toFloat())
                shader.setFloatUniform("blurRadius", blurPx * 0.7f)
                shader.setFloatUniform("lensHeight", lensHeight)
                shader.setFloatUniform("lensAmount", lensAmount)
                shader.setFloatUniform("cornerRadius", corner)
                RenderEffect.createRuntimeShaderEffect(shader, "content")
            }.getOrNull() ?: blurredEffect(blurPx)
        }
        quality != GlassQuality.SOLID && Build.VERSION.SDK_INT >= 31 -> blurredEffect(blurPx)
        else -> null
    }
}

private fun blurredEffect(blurPx: Float): RenderEffect? =
    if (Build.VERSION.SDK_INT >= 31) {
        runCatching {
            RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
        }.getOrNull()
    } else {
        null
    }

private const val GLASS_AGSL = """
uniform shader content;
uniform float2 size;
uniform float blurRadius;
uniform float lensHeight;
uniform float lensAmount;
uniform float cornerRadius;

float3 fetch(float2 uv) {
    float2 clamped = clamp(uv, float2(0.5, 0.5), size - float2(0.5, 0.5));
    half4 c = content.eval(clamped);
    return float3(float(c.r), float(c.g), float(c.b));
}

half4 main(float2 coord) {
    float2 halfSize = size * 0.5;
    float2 p = coord - halfSize;
    float r = clamp(cornerRadius, 0.0, min(halfSize.x, halfSize.y));
    float2 q = abs(p) - (halfSize - float2(r, r));
    float sd = length(max(q, float2(0.0, 0.0))) + min(max(q.x, q.y), 0.0) - r;
    float inside = max(-sd, 0.0);
    float edge = 1.0 - clamp(inside / max(lensHeight, 0.001), 0.0, 1.0);
    float lens = edge * edge;
    float2 dir = p / max(length(p), 0.0001);
    float2 base = coord - dir * lens * lensAmount;
    float br = max(blurRadius, 0.001);
    float3 acc = fetch(base);
    acc += fetch(base + float2(0.0, 1.0) * br);
    acc += fetch(base + float2(0.5, 0.866) * br);
    acc += fetch(base + float2(0.866, 0.5) * br);
    acc += fetch(base + float2(1.0, 0.0) * br);
    acc += fetch(base + float2(0.866, -0.5) * br);
    acc += fetch(base + float2(0.5, -0.866) * br);
    acc += fetch(base + float2(0.0, -1.0) * br);
    acc += fetch(base + float2(-0.5, -0.866) * br);
    acc += fetch(base + float2(-0.866, -0.5) * br);
    acc += fetch(base + float2(-1.0, 0.0) * br);
    acc += fetch(base + float2(-0.866, 0.5) * br);
    acc += fetch(base + float2(-0.5, 0.866) * br);
    float3 pixel = acc / 13.0;
    float innerGlow = 1.0 - clamp(inside / max(lensHeight * 2.2, 0.001), 0.0, 1.0);
    pixel += float3(1.0, 1.0, 1.0) * innerGlow * innerGlow * 0.045;
    return half4(pixel, 1.0);
}
"""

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
