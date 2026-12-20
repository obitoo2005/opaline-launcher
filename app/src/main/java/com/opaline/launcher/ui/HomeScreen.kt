package com.opaline.launcher.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opaline.launcher.data.AppEntry
import com.opaline.launcher.data.OpalinePrefs
import com.opaline.launcher.ui.glass.GlassIconButton
import com.opaline.launcher.ui.glass.GlassSurface
import com.opaline.launcher.ui.glass.iconShapeFor
import com.opaline.launcher.ui.theme.LocalOpalinePalette
import kotlin.math.abs

@Composable
fun HomeScreen(
    prefs: OpalinePrefs,
    apps: List<AppEntry>,
    dockApps: List<AppEntry>,
    notificationCount: Int,
    onOpenDrawer: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onLaunch: (AppEntry) -> Unit,
    onLongPress: (AppEntry) -> Unit,
) {
    val palette = LocalOpalinePalette.current
    val density = LocalDensity.current
    val now = rememberNow()
    val system = rememberSystemSnapshot()
    val shape = iconShapeFor(prefs.iconShape)
    val columns = prefs.columns.coerceIn(4, 5)
    val swipeThreshold = with(density) { 72.dp.toPx() }

    val openDrawer by rememberUpdatedState(onOpenDrawer)
    val openNotifications by rememberUpdatedState(onOpenNotifications)
    val openControlCenter by rememberUpdatedState(onOpenControlCenter)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startX = down.position.x
                    var fired = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!fired) {
                            val delta = change.position - down.position
                            if (abs(delta.y) > swipeThreshold && abs(delta.y) > abs(delta.x) * 1.35f) {
                                fired = true
                                when {
                                    delta.y < 0f -> openDrawer()
                                    startX > size.width * 0.62f -> openControlCenter()
                                    else -> openNotifications()
                                }
                            }
                        }
                        if (!change.pressed) break
                    }
                }
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 18.dp),
        ) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassSurface(
                    shape = RoundedCornerShape(28.dp),
                    elevation = 12.dp,
                    lensCornerDp = 28f,
                ) {
                    Column(Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
                        Text(
                            text = formatClockTime(now),
                            color = palette.ink,
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontSize = 30.sp,
                                lineHeight = 32.sp,
                                fontWeight = FontWeight.W500,
                                letterSpacing = (-0.5).sp,
                            ),
                        )
                        Text(
                            text = formatClockDate(now),
                            color = palette.inkSecondary,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                val pillInteraction = remember { MutableInteractionSource() }
                GlassSurface(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = pillInteraction,
                            indication = LocalIndication.current,
                            role = Role.Button,
                            onClick = onOpenControlCenter,
                        ),
                    shape = CircleShape,
                    elevation = 10.dp,
                    lensCornerDp = 999f,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = if (system.charging) Icons.Rounded.Bolt else Icons.Rounded.BatteryFull,
                            contentDescription = null,
                            tint = palette.ink,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "${system.batteryPercent}%",
                            color = palette.ink,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                GlassIconButton(
                    icon = Icons.Rounded.Notifications,
                    contentDescription = "Notification center",
                    onClick = onOpenNotifications,
                    badge = notificationCount,
                )
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(top = 10.dp),
            ) {
                val rows = ((maxHeight - 24.dp) / 94.dp).toInt().coerceIn(3, 6)
                val pageSize = (columns * rows).coerceAtLeast(1)
                val pages = if (apps.isEmpty()) 1 else (apps.size + pageSize - 1) / pageSize
                val pagerState = rememberPagerState(initialPage = 0) { pages }

                LaunchedEffect(pages) {
                    if (pagerState.currentPage > pages - 1) pagerState.scrollToPage(pages - 1)
                }

                Column(Modifier.fillMaxSize()) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        pageSpacing = 8.dp,
                    ) { page ->
                        val pageItems = apps.drop(page * pageSize).take(pageSize)
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            for (row in 0 until rows) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    for (col in 0 until columns) {
                                        val app = pageItems.getOrNull(row * columns + col)
                                        Box(
                                            modifier = Modifier.weight(1f),
                                            contentAlignment = Alignment.TopCenter,
                                        ) {
                                            if (app != null) {
                                                AppTile(
                                                    app = app,
                                                    shape = shape,
                                                    showLabel = prefs.showLabels,
                                                    iconSize = if (columns >= 5) 50.dp else 58.dp,
                                                    onClick = { onLaunch(app) },
                                                    onLongClick = { onLongPress(app) },
                                                )
                                            } else {
                                                Spacer(Modifier.height(if (prefs.showLabels) 88.dp else 68.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(24.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        repeat(pages) { index ->
                            val selected = pagerState.currentPage == index
                            val dotWidth by animateDpAsState(
                                targetValue = if (selected) 20.dp else 6.dp,
                                animationSpec = spring(dampingRatio = 0.7f, stiffness = 500f),
                                label = "dotWidth",
                            )
                            val dotColor by animateColorAsState(
                                targetValue = if (selected) palette.ink else palette.ink.copy(alpha = 0.35f),
                                animationSpec = tween(220),
                                label = "dotColor",
                            )
                            Box(
                                Modifier
                                    .padding(horizontal = 3.dp)
                                    .size(width = dotWidth, height = 6.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            val searchInteraction = remember { MutableInteractionSource() }
            GlassSurface(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = searchInteraction,
                        indication = LocalIndication.current,
                        role = Role.Button,
                        onClickLabel = "Search apps",
                        onClick = onOpenSearch,
                    ),
                shape = CircleShape,
                elevation = 10.dp,
                lensCornerDp = 999f,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = palette.inkSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Search apps",
                        color = palette.inkSecondary,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Dock(
                dockApps = dockApps,
                shape = shape,
                onLaunch = onLaunch,
                onLongPress = onLongPress,
            )
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun Dock(
    dockApps: List<AppEntry>,
    shape: androidx.compose.ui.graphics.Shape,
    onLaunch: (AppEntry) -> Unit,
    onLongPress: (AppEntry) -> Unit,
) {
    val palette = LocalOpalinePalette.current
    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp),
        shape = RoundedCornerShape(34.dp),
        strong = true,
        elevation = 22.dp,
        lensCornerDp = 36f,
    ) {
        if (dockApps.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Long-press any app to pin it here",
                    color = palette.inkSecondary,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                dockApps.forEach { app ->
                    AppTile(
                        app = app,
                        shape = shape,
                        showLabel = false,
                        iconSize = 58.dp,
                        onClick = { onLaunch(app) },
                        onLongClick = { onLongPress(app) },
                    )
                }
            }
        }
    }
}
