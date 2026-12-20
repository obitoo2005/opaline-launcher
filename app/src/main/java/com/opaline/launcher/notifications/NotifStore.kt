package com.opaline.launcher.notifications

import android.app.Notification
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class NotifItem(
    val key: String,
    val packageName: String,
    val appLabel: String,
    val appIcon: ImageBitmap?,
    val title: String,
    val text: String,
    val time: Long,
    val pendingIntent: PendingIntent?,
)

object NotifStore {
    private val _items = MutableStateFlow<List<NotifItem>>(emptyList())
    val items: StateFlow<List<NotifItem>> = _items.asStateFlow()

    private val _connected = MutableStateFlow(false)
    val connected: StateFlow<Boolean> = _connected.asStateFlow()

    private val iconCache = HashMap<String, ImageBitmap?>()
    private val labelCache = HashMap<String, String>()

    fun setConnected(value: Boolean) {
        _connected.value = value
    }

    @Synchronized
    fun iconFor(context: Context, packageName: String): ImageBitmap? {
        if (iconCache.containsKey(packageName)) return iconCache[packageName]
        val bitmap = runCatching {
            context.packageManager.getApplicationIcon(packageName)
                .toBitmap(width = 96, height = 96, config = Bitmap.Config.ARGB_8888)
                .asImageBitmap()
        }.getOrNull()
        iconCache[packageName] = bitmap
        return bitmap
    }

    @Synchronized
    fun labelFor(context: Context, packageName: String): String {
        labelCache[packageName]?.let { return it }
        val label = runCatching {
            val pm = context.packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
        }.getOrNull().orEmpty().ifEmpty { packageName }
        labelCache[packageName] = label
        return label
    }

    fun upsert(item: NotifItem) {
        _items.update { list ->
            (list.filterNot { it.key == item.key } + item).sortedByDescending { it.time }
        }
    }

    fun remove(key: String) {
        _items.update { list -> list.filterNot { it.key == key } }
    }

    fun clear() {
        _items.value = emptyList()
    }
}

class OpalineNotificationListener : NotificationListenerService() {

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        NotifStore.setConnected(true)
        runCatching { activeNotifications?.forEach { upsert(it) } }
    }

    override fun onListenerDisconnected() {
        NotifStore.setConnected(false)
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        runCatching { upsert(sbn) }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn == null) return
        NotifStore.remove(sbn.key)
    }

    private fun upsert(sbn: StatusBarNotification) {
        val notification = sbn.notification ?: return
        if (sbn.packageName == packageName) return
        if (notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return

        val extras = notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val lines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            ?.mapNotNull { it?.toString()?.trim()?.takeIf(String::isNotEmpty) }
            ?.joinToString(" · ")
            .orEmpty()
        val body = listOf(bigText, text, lines).firstOrNull { it.isNotEmpty() }.orEmpty()
        val appLabel = NotifStore.labelFor(this, sbn.packageName)
        if (title.isEmpty() && body.isEmpty()) return

        NotifStore.upsert(
            NotifItem(
                key = sbn.key,
                packageName = sbn.packageName,
                appLabel = appLabel,
                appIcon = NotifStore.iconFor(this, sbn.packageName),
                title = title.ifEmpty { appLabel },
                text = body,
                time = if (sbn.postTime > 0L) sbn.postTime else System.currentTimeMillis(),
                pendingIntent = notification.contentIntent,
            )
        )
    }

    companion object {
        @Volatile
        private var instance: OpalineNotificationListener? = null

        fun dismiss(key: String) {
            instance?.let { service -> runCatching { service.cancelNotification(key) } }
            NotifStore.remove(key)
        }

        fun dismissAll() {
            val keys = NotifStore.items.value.map { it.key }
            instance?.let { service ->
                keys.forEach { key -> runCatching { service.cancelNotification(key) } }
            }
            NotifStore.clear()
        }
    }
}

fun hasNotificationAccess(context: Context): Boolean {
    val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
        ?: return false
    val expected = ComponentName(context, OpalineNotificationListener::class.java)
    return flat.split(':').any { entry ->
        val parsed = ComponentName.unflattenFromString(entry)
        parsed != null && parsed.packageName == expected.packageName && parsed.className == expected.className
    }
}
