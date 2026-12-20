package com.opaline.launcher.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opaline.launcher.R
import com.opaline.launcher.ui.glass.AppSquircleShape
import com.opaline.launcher.ui.glass.GlassSurface
import com.opaline.launcher.ui.theme.LocalOpalinePalette
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun rememberNow(intervalMs: Long = 15_000L): LocalDateTime {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(intervalMs) {
        while (true) {
            now = LocalDateTime.now()
            val elapsed = System.currentTimeMillis() % intervalMs
            delay((intervalMs - elapsed).coerceAtLeast(500L))
        }
    }
    return now
}

fun formatClockTime(dateTime: LocalDateTime): String =
    DateTimeFormatter.ofPattern("h:mm", Locale.getDefault()).format(dateTime)

fun formatClockDate(dateTime: LocalDateTime): String =
    DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.getDefault()).format(dateTime)

fun relativeTime(timeMs: Long, nowMs: Long = System.currentTimeMillis()): String {
    val diff = (nowMs - timeMs).coerceAtLeast(0L)
    val minutes = diff / 60_000L
    return when {
        minutes < 1L -> "Just now"
        minutes < 60L -> "${minutes}m ago"
        minutes < 24L * 60L -> "${minutes / 60L}h ago"
        else -> "${minutes / (24L * 60L)}d ago"
    }
}

@Composable
fun OpalineMark(modifier: Modifier = Modifier, size: Dp = 72.dp) {
    Box(
        modifier = modifier
            .size(size)
            .clip(AppSquircleShape)
            .background(
                Brush.linearGradient(
                    listOf(
                        Color(0xFFFFF3E8),
                        Color(0xFFF2DAEA),
                        Color(0xFFD6E4F3),
                        Color(0xFFCFEBE0),
                    )
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.65f), AppSquircleShape)
    ) {
        Image(
            painter = painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = 1.55f
                    scaleY = 1.55f
                }
        )
        Box(
            Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.22f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.06f),
                        )
                    )
                )
        )
    }
}

@Composable
fun SheetPanel(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(38.dp),
    strong: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = LocalOpalinePalette.current
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .matchParentSize()
                .background(palette.scrim)
                .pointerInput(Unit) { detectTapGestures { currentOnDismiss() } }
        )
        Box(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            GlassSurface(
                modifier = modifier
                    .fillMaxSize()
                    .pointerInput(Unit) { detectTapGestures { } },
                shape = shape,
                strong = strong,
                elevation = 26.dp,
                lensCornerDp = 40f,
                content = content,
            )
        }
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    val palette = LocalOpalinePalette.current
    Text(
        text = text.uppercase(Locale.getDefault()),
        color = palette.inkTertiary,
        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
        modifier = modifier.padding(horizontal = 6.dp, vertical = 6.dp),
    )
}
