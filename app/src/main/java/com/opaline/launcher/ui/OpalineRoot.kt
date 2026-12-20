package com.opaline.launcher.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.opaline.launcher.LauncherViewModel
import com.opaline.launcher.Overlay
import com.opaline.launcher.data.GlassQuality
import com.opaline.launcher.system.isDefaultLauncher
import com.opaline.launcher.system.openAppInfo
import com.opaline.launcher.system.openNotificationListenerSettings
import com.opaline.launcher.ui.glass.LocalGlassQuality
import com.opaline.launcher.ui.glass.resolveGlassQuality
import com.opaline.launcher.ui.theme.OpalineTheme
import com.opaline.launcher.ui.theme.paletteFor

@Composable
fun OpalineRoot(
    viewModel: LauncherViewModel,
    launchedAsHome: Boolean,
) {
    val context = LocalContext.current
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val dockApps by viewModel.dockApps.collectAsStateWithLifecycle()
    val overlay by viewModel.overlay.collectAsStateWithLifecycle()
    val appMenu by viewModel.appMenu.collectAsStateWithLifecycle()
    val notifItems by viewModel.notifItems.collectAsStateWithLifecycle()
    val notifConnected by viewModel.notifConnected.collectAsStateWithLifecycle()

    // The real wallpaper is visible through the transparent window; we only need its
    // dominant colors to derive ink/accent. Fall back to the system light/dark mode if
    // the device cannot report wallpaper colors (e.g. Android 8.0).
    val wallpaperAverage = rememberWallpaperAverage()
    val systemDark = isSystemInDarkTheme()
    val average = wallpaperAverage ?: if (systemDark) Color(0xFF1A1622) else Color(0xFFEDE7F0)
    val palette = remember(average) { paletteFor(average) }
    val quality = remember(prefs.glassQuality) { resolveGlassQuality(prefs.glassQuality) }

    var isDefault by remember { mutableStateOf(isDefaultLauncher(context)) }
    var previewHome by rememberSaveable { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isDefault = isDefaultLauncher(context)
                viewModel.refreshApps()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(isDefault) {
        if (isDefault) previewHome = false
    }

    BackHandler(enabled = overlay != Overlay.None || appMenu != null) {
        viewModel.dismissTop()
    }

    // Keep status and navigation bar icons readable against the wallpaper-derived palette.
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(window, view)
        val lightIcons = !palette.dark
        controller.isAppearanceLightStatusBars = lightIcons
        controller.isAppearanceLightNavigationBars = lightIcons
    }

    // Blur the home content behind any open sheet or app menu (RenderEffect on Android 12+).
    val sheetOpen = overlay != Overlay.None || appMenu != null
    val blurTarget = when {
        !sheetOpen -> 0.dp
        quality == GlassQuality.FULL -> 28.dp
        quality == GlassQuality.REDUCED -> 18.dp
        else -> 0.dp
    }
    val homeBlur by animateDpAsState(
        targetValue = blurTarget,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "homeBlur",
    )

    OpalineTheme(palette) {
        CompositionLocalProvider(LocalGlassQuality provides quality) {
            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(homeBlur, BlurredEdgeTreatment.Rectangle)
                ) {
                    val showOnboarding = !isDefault && !launchedAsHome && !previewHome
                    if (showOnboarding) {
                        OnboardingScreen(onPreview = { previewHome = true })
                    } else {
                        HomeScreen(
                            prefs = prefs,
                            apps = apps,
                            dockApps = dockApps,
                            notificationCount = notifItems.size,
                            onOpenDrawer = { viewModel.openOverlay(Overlay.Drawer()) },
                            onOpenSearch = { viewModel.openOverlay(Overlay.Drawer(focusSearch = true)) },
                            onOpenNotifications = { viewModel.openOverlay(Overlay.Notifications) },
                            onOpenControlCenter = { viewModel.openOverlay(Overlay.ControlCenter) },
                            onLaunch = viewModel::openApp,
                            onLongPress = viewModel::openAppMenu,
                        )
                    }
                }

                AnimatedContent(
                    targetState = overlay,
                    modifier = Modifier.fillMaxSize(),
                    transitionSpec = {
                        if (targetState != Overlay.None) {
                            (
                                slideInVertically(
                                    animationSpec = spring(dampingRatio = 0.88f, stiffness = 380f)
                                ) { full -> full / 7 } + fadeIn(tween(180))
                                ) togetherWith fadeOut(tween(140))
                        } else {
                            fadeIn(tween(140)) togetherWith (
                                slideOutVertically(animationSpec = tween(220)) { full -> full / 7 } +
                                    fadeOut(tween(160))
                                )
                        }
                    },
                    label = "overlay",
                ) { target ->
                    when (target) {
                        Overlay.None -> Box(Modifier.fillMaxSize())
                        is Overlay.Drawer -> DrawerSheet(
                            prefs = prefs,
                            apps = apps,
                            focusSearch = target.focusSearch,
                            onDismiss = viewModel::closeOverlay,
                            onOpenSettings = viewModel::openSettings,
                            onLaunch = viewModel::openApp,
                            onLongPress = viewModel::openAppMenu,
                        )
                        Overlay.Notifications -> NotificationCenterSheet(
                            items = notifItems,
                            connected = notifConnected,
                            onDismiss = viewModel::closeOverlay,
                            onEnableAccess = { openNotificationListenerSettings(context) },
                            onOpenPending = viewModel::openPending,
                            onDismissNotification = viewModel::dismissNotification,
                            onClearAll = viewModel::clearNotifications,
                        )
                        Overlay.ControlCenter -> ControlCenterSheet(
                            onDismiss = viewModel::closeOverlay,
                            onOpenSettings = viewModel::openSettings,
                        )
                        Overlay.Settings -> SettingsSheet(
                            prefs = prefs,
                            viewModel = viewModel,
                            onDismiss = viewModel::closeOverlay,
                        )
                    }
                }

                AnimatedContent(
                    targetState = appMenu,
                    modifier = Modifier.fillMaxSize(),
                    transitionSpec = {
                        if (targetState != null) {
                            (
                                fadeIn(tween(180)) + scaleIn(
                                    initialScale = 0.92f,
                                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f),
                                )
                                ) togetherWith fadeOut(tween(120))
                        } else {
                            fadeIn(tween(120)) togetherWith (
                                fadeOut(tween(150)) + scaleOut(
                                    targetScale = 0.94f,
                                    animationSpec = tween(150),
                                )
                                )
                        }
                    },
                    label = "appMenu",
                ) { target ->
                    if (target != null) {
                        AppMenuOverlay(
                            app = target,
                            inDock = dockApps.any { it.component == target.component },
                            dockFull = dockApps.size >= 4,
                            onOpen = { viewModel.openApp(target) },
                            onToggleDock = {
                                viewModel.toggleDock(target)
                                viewModel.dismissAppMenu()
                            },
                            onAppInfo = {
                                openAppInfo(context, target.packageName)
                                viewModel.dismissAppMenu()
                            },
                            onDismiss = viewModel::dismissAppMenu,
                        )
                    }
                }
            }
        }
    }
}
