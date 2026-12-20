package com.opaline.launcher.system

import android.app.Activity
import android.app.NotificationManager
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.WindowManager
import kotlin.math.roundToInt

private fun start(context: Context, intent: Intent): Boolean = runCatching {
    context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    true
}.getOrDefault(false)

fun openNotificationListenerSettings(context: Context) =
    start(context, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))

fun openNotificationPolicySettings(context: Context) =
    start(context, Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))

fun openWriteSettings(context: Context) {
    val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${context.packageName}"))
    if (!start(context, intent)) start(context, Intent(Settings.ACTION_SETTINGS))
}

fun openAppInfo(context: Context, packageName: String) =
    start(context, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))

fun openWifiPanel(context: Context) {
    val panel = if (Build.VERSION.SDK_INT >= 29) Intent(Settings.Panel.ACTION_WIFI) else Intent(Settings.ACTION_WIFI_SETTINGS)
    if (!start(context, panel)) start(context, Intent(Settings.ACTION_WIFI_SETTINGS))
}

fun openBluetoothPanel(context: Context) =
    start(context, Intent(Settings.ACTION_BLUETOOTH_SETTINGS))

fun openHomeSettings(context: Context) {
    if (!start(context, Intent(Settings.ACTION_HOME_SETTINGS))) {
        start(context, Intent(Settings.ACTION_SETTINGS))
    }
}

fun openUrl(context: Context, url: String) {
    start(context, Intent(Intent.ACTION_VIEW, Uri.parse(url)))
}

fun isDefaultLauncher(context: Context): Boolean {
    if (Build.VERSION.SDK_INT >= 29) {
        val roleManager = context.getSystemService(RoleManager::class.java)
        if (roleManager != null && roleManager.isRoleHeld(RoleManager.ROLE_HOME)) return true
    }
    val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
    return home.resolveActivity(context.packageManager)?.packageName == context.packageName
}

fun isDndAccessGranted(context: Context): Boolean = runCatching {
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    manager.isNotificationPolicyAccessGranted
}.getOrDefault(false)

fun isDndOn(context: Context): Boolean = runCatching {
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    manager.isNotificationPolicyAccessGranted &&
        manager.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
}.getOrDefault(false)

fun setDnd(context: Context, enabled: Boolean): Boolean = runCatching {
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    if (!manager.isNotificationPolicyAccessGranted) return@runCatching false
    val filter = if (enabled) NotificationManager.INTERRUPTION_FILTER_PRIORITY else NotificationManager.INTERRUPTION_FILTER_ALL
    manager.setInterruptionFilter(filter)
    true
}.getOrDefault(false)

fun canWriteSystemSettings(context: Context): Boolean = runCatching {
    Settings.System.canWrite(context)
}.getOrDefault(false)

fun readBrightnessFraction(context: Context): Float {
    val value = runCatching {
        Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128)
    }.getOrDefault(128)
    return (value / 255f).coerceIn(0f, 1f)
}

fun writeBrightnessFraction(context: Context, fraction: Float): Boolean = runCatching {
    if (!Settings.System.canWrite(context)) return@runCatching false
    val resolver = context.contentResolver
    Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
    Settings.System.putInt(
        resolver,
        Settings.System.SCREEN_BRIGHTNESS,
        (fraction.coerceIn(0f, 1f) * 255f).roundToInt().coerceIn(1, 255),
    )
    true
}.getOrDefault(false)

fun isAutoRotateOn(context: Context): Boolean = runCatching {
    Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 1) == 1
}.getOrDefault(true)

fun setAutoRotate(context: Context, enabled: Boolean): Boolean = runCatching {
    if (!Settings.System.canWrite(context)) return@runCatching false
    Settings.System.putInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, if (enabled) 1 else 0)
    true
}.getOrDefault(false)

fun findFlashCameraId(context: Context): String? = runCatching {
    val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    val ids = manager.cameraIdList
    val withFlash = ids.filter { id ->
        runCatching {
            manager.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }.getOrDefault(false)
    }
    withFlash.firstOrNull { id ->
        runCatching {
            manager.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING) ==
                CameraCharacteristics.LENS_FACING_BACK
        }.getOrDefault(false)
    } ?: withFlash.firstOrNull()
}.getOrNull()

fun setTorch(context: Context, enabled: Boolean): Boolean = runCatching {
    val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    val id = findFlashCameraId(context) ?: return@runCatching false
    manager.setTorchMode(id, enabled)
    true
}.getOrDefault(false)

fun setWindowBrightness(context: Context, fraction: Float?) {
    val activity = context as? Activity ?: return
    val window = activity.window ?: return
    val params = window.attributes
    params.screenBrightness = if (fraction == null) {
        WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
    } else {
        fraction.coerceIn(0.01f, 1f)
    }
    window.attributes = params
}
