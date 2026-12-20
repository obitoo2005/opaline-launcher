package com.opaline.launcher.ui

import android.app.role.RoleManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.opaline.launcher.system.openHomeSettings
import com.opaline.launcher.system.openNotificationListenerSettings
import com.opaline.launcher.ui.glass.GlassPillButton
import com.opaline.launcher.ui.glass.GlassSurface
import com.opaline.launcher.ui.glass.OpalineButton
import com.opaline.launcher.ui.theme.LocalOpalinePalette

@Composable
fun OnboardingScreen(onPreview: () -> Unit) {
    val context = LocalContext.current
    val palette = LocalOpalinePalette.current

    val roleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { }

    fun requestHome() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
                runCatching { roleLauncher.launch(intent) }
                    .onFailure { openHomeSettings(context) }
                return
            }
        }
        openHomeSettings(context)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(10.dp),
    ) {
        GlassSurface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(40.dp),
            strong = true,
            elevation = 26.dp,
            lensCornerDp = 40f,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp)
                    .padding(top = 34.dp, bottom = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                OpalineMark(size = 92.dp)
                Spacer(Modifier.height(18.dp))
                Text(
                    text = "Home, in glass.",
                    color = palette.ink,
                    style = MaterialTheme.typography.displaySmall,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Opaline is a calm, glass-first home screen for Android. " +
                        "Your wallpaper glows through every surface, refracted at the edges like real opal.",
                    color = palette.inkSecondary,
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(24.dp))
                FeatureRow(
                    icon = Icons.Rounded.Home,
                    title = "A home that breathes",
                    body = "App icons on a squircle grid, a floating glass dock and a searchable drawer. Long-press any app to pin it.",
                )
                FeatureRow(
                    icon = Icons.Rounded.Notifications,
                    title = "Glass notification feed",
                    body = "Alerts gather in one translucent feed you can style, open or clear with a tap.",
                )
                FeatureRow(
                    icon = Icons.Rounded.Tune,
                    title = "Control Center",
                    body = "Flashlight, DND, brightness, rotation, Wi-Fi and Bluetooth in one soft panel.",
                )

                Spacer(Modifier.height(22.dp))
                OpalineButton(
                    text = "Make Opaline your home",
                    onClick = { requestHome() },
                    icon = Icons.Rounded.Home,
                    primary = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                OpalineButton(
                    text = "Preview first",
                    onClick = onPreview,
                    primary = false,
                )
                Spacer(Modifier.height(14.dp))
                GlassPillButton(
                    text = "Notification access (optional)",
                    icon = Icons.Rounded.Notifications,
                    onClick = { openNotificationListenerSettings(context) },
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "No root, no accessibility service and no overlay tricks. " +
                        "You can switch back to your old launcher any time in system settings.",
                    color = palette.inkTertiary,
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun FeatureRow(
    icon: ImageVector,
    title: String,
    body: String,
) {
    val palette = LocalOpalinePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(palette.accentSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(21.dp),
            )
        }
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                color = palette.ink,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = body,
                color = palette.inkSecondary,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
