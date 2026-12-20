package com.opaline.launcher.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Wifi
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.opaline.launcher.system.canWriteSystemSettings
import com.opaline.launcher.system.findFlashCameraId
import com.opaline.launcher.system.isAutoRotateOn
import com.opaline.launcher.system.isDndAccessGranted
import com.opaline.launcher.system.isDndOn
import com.opaline.launcher.system.openBluetoothPanel
import com.opaline.launcher.system.openNotificationPolicySettings
import com.opaline.launcher.system.openWifiPanel
import com.opaline.launcher.system.openWriteSettings
import com.opaline.launcher.system.readBrightnessFraction
import com.opaline.launcher.system.setAutoRotate
import com.opaline.launcher.system.setDnd
import com.opaline.launcher.system.setTorch
import com.opaline.launcher.system.setWindowBrightness
import com.opaline.launcher.system.writeBrightnessFraction
import com.opaline.launcher.ui.glass.GlassIconButton
import com.opaline.launcher.ui.glass.GlassPillButton
import com.opaline.launcher.ui.glass.GlassSlider
import com.opaline.launcher.ui.glass.GlassSurface
import com.opaline.launcher.ui.glass.GlassToggle
import com.opaline.launcher.ui.glass.OpalineButton
import com.opaline.launcher.ui.theme.LocalOpalinePalette
import kotlin.math.roundToInt

@Composable
fun ControlCenterSheet(
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val context = LocalContext.current
    val palette = LocalOpalinePalette.current
    val now = rememberNow()
    val snapshot = rememberSystemSnapshot()

    var dndAccess by remember { mutableStateOf(isDndAccessGranted(context)) }
    var dnd by remember { mutableStateOf(isDndOn(context)) }
    var canWrite by remember { mutableStateOf(canWriteSystemSettings(context)) }
    var autoRotate by remember { mutableStateOf(isAutoRotateOn(context)) }
    var brightness by remember { mutableStateOf(readBrightnessFraction(context)) }

    val flashId = remember { findFlashCameraId(context) }
    var torchOn by remember { mutableStateOf(false) }
    var pendingTorch by remember { mutableStateOf<Boolean?>(null) }

    val cameraPermission = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            pendingTorch?.let { target ->
                if (setTorch(context, target)) torchOn = target
            }
        }
        pendingTorch = null
    }

    DisposableEffect(flashId) {
        val cameraId = flashId
        if (cameraId == null) {
            onDispose { }
        } else {
            val manager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            val callback = object : CameraManager.TorchCallback() {
                override fun onTorchModeChanged(id: String, enabled: Boolean) {
                    if (id == cameraId) torchOn = enabled
                }

                override fun onTorchModeUnavailable(id: String) {
                    if (id == cameraId) torchOn = false
                }
            }
            if (manager != null) {
                runCatching { manager.registerTorchCallback(callback, Handler(Looper.getMainLooper())) }
            }
            onDispose {
                if (manager != null) runCatching { manager.unregisterTorchCallback(callback) }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose { setWindowBrightness(context, null) }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                dndAccess = isDndAccessGranted(context)
                dnd = isDndOn(context)
                canWrite = canWriteSystemSettings(context)
                autoRotate = isAutoRotateOn(context)
                if (canWrite) brightness = readBrightnessFraction(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun toggleTorch() {
        val target = !torchOn
        if (setTorch(context, target)) {
            torchOn = target
            return
        }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            pendingTorch = target
            runCatching { cameraPermission.launch(Manifest.permission.CAMERA) }
        }
    }

    SheetPanel(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(top = 18.dp, bottom = 24.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Control Center",
                        color = palette.ink,
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        text = "${formatClockTime(now)}  ·  ${snapshot.batteryPercent}% battery",
                        color = palette.inkSecondary,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                GlassIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close control center",
                    onClick = onDismiss,
                )
            }

            Spacer(Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ControlTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.Wifi,
                    title = "Wi-Fi",
                    subtitle = "Choose a network",
                    onClick = { openWifiPanel(context) },
                )
                ControlTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.Bluetooth,
                    title = "Bluetooth",
                    subtitle = "Pair & connect",
                    onClick = { openBluetoothPanel(context) },
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ControlTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.DoNotDisturbOn,
                    title = "Do Not Disturb",
                    subtitle = when {
                        !dndAccess -> "Tap to allow"
                        dnd -> "On · Priority only"
                        else -> "Off"
                    },
                    active = dndAccess && dnd,
                    onClick = {
                        if (!dndAccess) {
                            openNotificationPolicySettings(context)
                        } else {
                            val next = !dnd
                            if (setDnd(context, next)) dnd = next
                        }
                    },
                )
                ControlTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.FlashlightOn,
                    title = "Flashlight",
                    subtitle = when {
                        flashId == null -> "No flash on this device"
                        torchOn -> "On"
                        else -> "Off"
                    },
                    active = torchOn,
                    enabled = flashId != null,
                    onClick = { toggleTorch() },
                )
            }

            Spacer(Modifier.height(10.dp))

            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                elevation = 0.dp,
                lensCornerDp = 28f,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(palette.ink.copy(alpha = 0.10f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Brightness6,
                                contentDescription = null,
                                tint = palette.ink,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "Brightness",
                                color = palette.ink,
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = "${(brightness * 100f).roundToInt()}%" + if (canWrite) "" else "  ·  preview only",
                                color = palette.inkSecondary,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    GlassSlider(
                        value = brightness,
                        onValueChange = { value ->
                            brightness = value
                            setWindowBrightness(context, value)
                            if (canWrite) writeBrightnessFraction(context, value)
                        },
                    )
                    if (!canWrite) {
                        OpalineButton(
                            text = "Allow brightness & rotation",
                            onClick = { openWriteSettings(context) },
                            primary = false,
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                elevation = 0.dp,
                lensCornerDp = 28f,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(palette.ink.copy(alpha = 0.10f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ScreenRotation,
                            contentDescription = null,
                            tint = palette.ink,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(Modifier.width(11.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Auto-rotate",
                            color = palette.ink,
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = when {
                                !canWrite -> "Allow system control to change"
                                autoRotate -> "On"
                                else -> "Locked"
                            },
                            color = palette.inkSecondary,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    GlassToggle(
                        checked = canWrite && autoRotate,
                        onCheckedChange = { next ->
                            if (!canWrite) {
                                openWriteSettings(context)
                            } else if (setAutoRotate(context, next)) {
                                autoRotate = next
                            }
                        },
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                GlassPillButton(
                    text = "Launcher settings",
                    icon = Icons.Rounded.Settings,
                    onClick = onOpenSettings,
                )
            }
        }
    }
}

@Composable
private fun ControlTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    enabled: Boolean = true,
) {
    val palette = LocalOpalinePalette.current
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(28.dp)
    GlassSurface(
        modifier = modifier
            .height(114.dp)
            .clip(shape)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            ),
        shape = shape,
        elevation = 0.dp,
        lensCornerDp = 28f,
        highlight = if (active) 1f else 0f,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(if (active) palette.accent else palette.ink.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (active) palette.onAccent else palette.ink.copy(alpha = if (enabled) 1f else 0.4f),
                    modifier = Modifier.size(19.dp),
                )
            }
            Column {
                Text(
                    text = title,
                    color = palette.ink.copy(alpha = if (enabled) 1f else 0.45f),
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    color = palette.inkSecondary,
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
