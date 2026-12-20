package com.opaline.launcher.ui

import android.app.role.RoleManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.opaline.launcher.BuildConfig
import com.opaline.launcher.LauncherViewModel
import com.opaline.launcher.data.GlassQuality
import com.opaline.launcher.data.IconShapeStyle
import com.opaline.launcher.data.OpalinePrefs
import com.opaline.launcher.notifications.hasNotificationAccess
import com.opaline.launcher.system.canWriteSystemSettings
import com.opaline.launcher.system.isDndAccessGranted
import com.opaline.launcher.system.isDefaultLauncher
import com.opaline.launcher.system.openHomeSettings
import com.opaline.launcher.system.openNotificationListenerSettings
import com.opaline.launcher.system.openNotificationPolicySettings
import com.opaline.launcher.system.openUrl
import com.opaline.launcher.system.openWriteSettings
import com.opaline.launcher.ui.glass.GlassIconButton
import com.opaline.launcher.ui.glass.GlassPillButton
import com.opaline.launcher.ui.glass.GlassSlider
import com.opaline.launcher.ui.glass.GlassSurface
import com.opaline.launcher.ui.glass.GlassToggle
import com.opaline.launcher.ui.glass.SegmentedControl
import com.opaline.launcher.ui.theme.LocalOpalinePalette
import kotlin.math.roundToInt

private const val REPO_URL = "https://github.com/obitoo2005/opaline-launcher"

@Composable
fun SettingsSheet(
    prefs: OpalinePrefs,
    viewModel: LauncherViewModel,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val palette = LocalOpalinePalette.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var roleHeld by remember { mutableStateOf(isDefaultLauncher(context)) }
    var notifAccess by remember { mutableStateOf(hasNotificationAccess(context)) }
    var writeAccess by remember { mutableStateOf(canWriteSystemSettings(context)) }
    var policyAccess by remember { mutableStateOf(isDndAccessGranted(context)) }
    var calm by remember { mutableStateOf((prefs.wallpaperDim / 0.35f).coerceIn(0f, 1f)) }

    fun refreshPermissions() {
        roleHeld = isDefaultLauncher(context)
        notifAccess = hasNotificationAccess(context)
        writeAccess = canWriteSystemSettings(context)
        policyAccess = isDndAccessGranted(context)
    }

    val homeRoleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { refreshPermissions() }

    fun requestDefaultLauncher() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
                runCatching { homeRoleLauncher.launch(intent) }.onFailure { openHomeSettings(context) }
                return
            }
        }
        openHomeSettings(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshPermissions()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    SheetPanel(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(top = 18.dp, bottom = 28.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Settings",
                        color = palette.ink,
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        text = "Make Opaline yours",
                        color = palette.inkSecondary,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                GlassIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close settings",
                    onClick = onDismiss,
                )
            }

            Spacer(Modifier.height(16.dp))
            SectionLabel("Glass")
            SettingsCard {
                Text("Glass quality", color = palette.ink, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = when (prefs.glassQuality) {
                        GlassQuality.FULL -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            "Layered tint, gloss and strong blur of the home behind open sheets. Needs Android 12+."
                        } else {
                            "Full glass needs Android 12+. Opaline falls back to solid frosted surfaces on this device."
                        }
                        GlassQuality.REDUCED -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            "The same glass with a lighter blur, easier on the battery. Needs Android 12+."
                        } else {
                            "Blur needs Android 12+. Opaline falls back to solid frosted surfaces on this device."
                        }
                        GlassQuality.SOLID -> "Opaque frosted surfaces. Fastest, and works on every device."
                    },
                    color = palette.inkSecondary,
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(10.dp))
                SegmentedControl(
                    options = listOf(GlassQuality.FULL, GlassQuality.REDUCED, GlassQuality.SOLID),
                    selected = prefs.glassQuality,
                    onSelect = viewModel::setGlassQuality,
                    label = {
                        when (it) {
                            GlassQuality.FULL -> "Full"
                            GlassQuality.REDUCED -> "Lite"
                            GlassQuality.SOLID -> "Solid"
                        }
                    },
                )
            }

            Spacer(Modifier.height(10.dp))
            SettingsCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Show app labels", color = palette.ink, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Names under home and drawer icons",
                            color = palette.inkSecondary,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    GlassToggle(checked = prefs.showLabels, onCheckedChange = viewModel::setShowLabels)
                }
                Spacer(Modifier.height(14.dp))
                Text("Home grid", color = palette.ink, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                SegmentedControl(
                    options = listOf(4, 5),
                    selected = prefs.columns,
                    onSelect = viewModel::setColumns,
                    label = { "$it columns" },
                )
                Spacer(Modifier.height(14.dp))
                Text("Icon shape", color = palette.ink, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                SegmentedControl(
                    options = listOf(IconShapeStyle.SQUIRCLE, IconShapeStyle.CIRCLE, IconShapeStyle.ROUNDED),
                    selected = prefs.iconShape,
                    onSelect = viewModel::setIconShape,
                    label = {
                        when (it) {
                            IconShapeStyle.SQUIRCLE -> "Squircle"
                            IconShapeStyle.CIRCLE -> "Circle"
                            IconShapeStyle.ROUNDED -> "Soft"
                        }
                    },
                )
            }

            Spacer(Modifier.height(10.dp))
            SettingsCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Wallpaper calm", color = palette.ink, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Subtle dimming for legibility",
                            color = palette.inkSecondary,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    Text(
                        text = "${(calm * 100f).roundToInt()}%",
                        color = palette.inkSecondary,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                Spacer(Modifier.height(4.dp))
                GlassSlider(
                    value = calm,
                    onValueChange = { value ->
                        calm = value
                        viewModel.setWallpaperDim(value * 0.35f)
                    },
                )
            }

            Spacer(Modifier.height(16.dp))
            SectionLabel("Dock")
            SettingsCard {
                Text("Home dock", color = palette.ink, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(2.dp))
                Text(
                    "Long-press any app to pin or unpin it. Up to four apps live in the glass dock.",
                    color = palette.inkSecondary,
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    GlassPillButton(text = "Reset dock", onClick = viewModel::resetDock)
                }
            }

            Spacer(Modifier.height(16.dp))
            SectionLabel("Permissions")
            SettingsCard {
                PermissionRow(
                    title = "Default launcher",
                    subtitle = if (roleHeld) "Opaline is your home" else "Make Opaline the home screen",
                    granted = roleHeld,
                    actionText = if (roleHeld) "Manage" else "Set default",
                    onClick = { if (roleHeld) openHomeSettings(context) else requestDefaultLauncher() },
                )
                SoftDivider()
                PermissionRow(
                    title = "Notification access",
                    subtitle = "Mirror alerts into the glass feed",
                    granted = notifAccess,
                    actionText = if (notifAccess) "Manage" else "Enable",
                    onClick = { openNotificationListenerSettings(context) },
                )
                SoftDivider()
                PermissionRow(
                    title = "Do Not Disturb toggle",
                    subtitle = "Lets Control Center flip DND",
                    granted = policyAccess,
                    actionText = if (policyAccess) "Manage" else "Allow",
                    onClick = { openNotificationPolicySettings(context) },
                )
                SoftDivider()
                PermissionRow(
                    title = "Brightness & auto-rotate",
                    subtitle = "System controls from Control Center",
                    granted = writeAccess,
                    actionText = if (writeAccess) "Manage" else "Allow",
                    onClick = { openWriteSettings(context) },
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Opaline never asks for root, accessibility, or overlay permissions.",
                    color = palette.inkTertiary,
                    style = MaterialTheme.typography.labelMedium,
                )
            }

            Spacer(Modifier.height(16.dp))
            SectionLabel("About")
            SettingsCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OpalineMark(size = 50.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Opaline",
                            color = palette.ink,
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = "Version ${BuildConfig.VERSION_NAME} · unrooted launcher",
                            color = palette.inkSecondary,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "A glass-first home for Android. Opaline floats over your real wallpaper and layers frosted tint, gloss and a luminous rim. On Android 12+ open sheets blur the home behind them; older devices fall back to solid frosted surfaces.",
                    color = palette.inkSecondary,
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassPillButton(text = "Source code", onClick = { openUrl(context, REPO_URL) })
                    GlassPillButton(text = "Releases", onClick = { openUrl(context, "$REPO_URL/releases") })
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(30.dp),
        elevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            content()
        }
    }
}

@Composable
private fun SoftDivider() {
    val palette = LocalOpalinePalette.current
    Box(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 13.dp)
            .height(1.dp)
            .background(palette.ink.copy(alpha = 0.08f))
    )
}

@Composable
private fun PermissionRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    actionText: String,
    onClick: () -> Unit,
) {
    val palette = LocalOpalinePalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(if (granted) palette.accent else palette.inkTertiary)
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                color = palette.ink,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            )
            Text(
                text = subtitle,
                color = palette.inkSecondary,
                style = MaterialTheme.typography.labelMedium,
            )
        }
        Spacer(Modifier.width(8.dp))
        GlassPillButton(text = actionText, onClick = onClick)
    }
}
