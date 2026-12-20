package com.opaline.launcher.ui

import android.app.PendingIntent
import android.content.Context
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.opaline.launcher.notifications.NotifItem
import com.opaline.launcher.notifications.hasNotificationAccess
import com.opaline.launcher.ui.glass.AppSquircleShape
import com.opaline.launcher.ui.glass.GlassIconButton
import com.opaline.launcher.ui.glass.GlassPillButton
import com.opaline.launcher.ui.glass.GlassSurface
import com.opaline.launcher.ui.glass.OpalineButton
import com.opaline.launcher.ui.theme.LocalOpalinePalette

@Composable
fun NotificationCenterSheet(
    items: List<NotifItem>,
    connected: Boolean,
    onDismiss: () -> Unit,
    onEnableAccess: () -> Unit,
    onOpenPending: (PendingIntent?) -> Unit,
    onDismissNotification: (String) -> Unit,
    onClearAll: () -> Unit,
) {
    val context = LocalContext.current
    val palette = LocalOpalinePalette.current
    val now = rememberNow()
    val lifecycleOwner = LocalLifecycleOwner.current
    var access by remember { mutableStateOf(hasNotificationAccess(context)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) access = hasNotificationAccess(context)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    SheetPanel(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
                .padding(top = 20.dp),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = formatClockTime(now),
                        color = palette.ink,
                        style = MaterialTheme.typography.displayMedium,
                    )
                    Text(
                        text = formatClockDate(now),
                        color = palette.inkSecondary,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                GlassIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close notification center",
                    onClick = onDismiss,
                )
            }

            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Notifications",
                    color = palette.ink,
                    style = MaterialTheme.typography.titleLarge,
                )
                Spacer(Modifier.weight(1f))
                if (access && items.isNotEmpty()) {
                    GlassPillButton(text = "Clear all", onClick = onClearAll)
                }
            }
            Spacer(Modifier.height(12.dp))

            when {
                !access -> NotificationAccessCard(onEnableAccess = onEnableAccess)
                items.isEmpty() -> EmptyNotifications(connected = connected)
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    items(items = items, key = { it.key }) { item ->
                        NotificationCard(
                            item = item,
                            onOpen = { onOpenPending(item.pendingIntent) },
                            onDismiss = { onDismissNotification(item.key) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationAccessCard(onEnableAccess: () -> Unit) {
    val palette = LocalOpalinePalette.current
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        elevation = 0.dp,
        lensCornerDp = 28f,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(palette.accentSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Notifications,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Style your notifications",
                        color = palette.ink,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "Optional · notification access",
                        color = palette.inkSecondary,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Let Opaline mirror alerts into this glass feed. Tap a card to jump into the app, or clear it with the round button.",
                color = palette.inkSecondary,
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(14.dp))
            OpalineButton(
                text = "Enable notification access",
                onClick = onEnableAccess,
                primary = true,
            )
        }
    }
}

@Composable
private fun EmptyNotifications(connected: Boolean) {
    val palette = LocalOpalinePalette.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 48.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            GlassSurface(
                modifier = Modifier.size(86.dp),
                shape = CircleShape,
                elevation = 10.dp,
                lensCornerDp = 999f,
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Notifications,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(34.dp),
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Text(
                text = "All clear",
                color = palette.ink,
                style = MaterialTheme.typography.headlineSmall,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (connected) {
                    "You're all caught up. New notifications will land here, in glass."
                } else {
                    "Opaline is connecting to your notifications. They'll appear here in a moment."
                },
                color = palette.inkSecondary,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 260.dp),
            )
        }
    }
}

@Composable
private fun NotificationCard(
    item: NotifItem,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalOpalinePalette.current
    val openInteraction = remember { MutableInteractionSource() }
    val cardShape = RoundedCornerShape(24.dp)

    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .clickable(
                interactionSource = openInteraction,
                indication = LocalIndication.current,
                role = Role.Button,
                onClickLabel = "Open notification",
                onClick = onOpen,
            ),
        shape = cardShape,
        elevation = 0.dp,
        lensCornerDp = 24f,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            AppIcon(
                icon = item.appIcon,
                label = item.appLabel,
                shape = AppSquircleShape,
                size = 40.dp,
            )
            Spacer(Modifier.width(11.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 1.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.appLabel,
                        color = palette.inkSecondary,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "·  ${relativeTime(item.time)}",
                        color = palette.inkTertiary,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = item.title,
                    color = palette.ink,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (item.text.isNotEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = item.text,
                        color = palette.inkSecondary,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(palette.ink.copy(alpha = 0.08f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = LocalIndication.current,
                        role = Role.Button,
                        onClickLabel = "Dismiss notification",
                        onClick = onDismiss,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss ${item.appLabel} notification",
                    tint = palette.inkSecondary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}
