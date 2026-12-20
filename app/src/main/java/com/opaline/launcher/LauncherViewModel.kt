package com.opaline.launcher

import android.app.Application
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.opaline.launcher.data.AppEntry
import com.opaline.launcher.data.AppRepository
import com.opaline.launcher.data.DockLogic
import com.opaline.launcher.data.GlassQuality
import com.opaline.launcher.data.IconShapeStyle
import com.opaline.launcher.data.OpalinePrefs
import com.opaline.launcher.data.PrefsStore
import com.opaline.launcher.data.launchApp
import com.opaline.launcher.notifications.NotifStore
import com.opaline.launcher.notifications.OpalineNotificationListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface Overlay {
    data object None : Overlay
    data class Drawer(val focusSearch: Boolean = false) : Overlay
    data object Notifications : Overlay
    data object ControlCenter : Overlay
    data object Settings : Overlay
}

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsStore = PrefsStore(application)
    private val repository = AppRepository(application)

    val prefs: StateFlow<OpalinePrefs> =
        prefsStore.prefs.stateIn(viewModelScope, SharingStarted.Eagerly, OpalinePrefs())

    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    val apps: StateFlow<List<AppEntry>> = _apps.asStateFlow()

    private val _overlay = MutableStateFlow<Overlay>(Overlay.None)
    val overlay: StateFlow<Overlay> = _overlay.asStateFlow()

    private val _appMenu = MutableStateFlow<AppEntry?>(null)
    val appMenu: StateFlow<AppEntry?> = _appMenu.asStateFlow()

    val dockApps: StateFlow<List<AppEntry>> = combine(_apps, prefs) { apps, p ->
        DockLogic.resolveDock(apps, p.dock, p.dockCustomized)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val notifItems: StateFlow<List<com.opaline.launcher.notifications.NotifItem>> = NotifStore.items
    val notifConnected: StateFlow<Boolean> = NotifStore.connected

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_PACKAGE_ADDED,
                Intent.ACTION_PACKAGE_REMOVED,
                Intent.ACTION_PACKAGE_CHANGED,
                Intent.ACTION_PACKAGE_REPLACED,
                -> refreshApps()
            }
        }
    }

    init {
        refreshApps()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        runCatching {
            ContextCompat.registerReceiver(
                application,
                packageReceiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED,
            )
        }
    }

    override fun onCleared() {
        runCatching { getApplication<Application>().unregisterReceiver(packageReceiver) }
        super.onCleared()
    }

    fun refreshApps() {
        viewModelScope.launch {
            _apps.value = repository.loadApps()
        }
    }

    fun openOverlay(target: Overlay) {
        _appMenu.value = null
        _overlay.value = target
    }

    fun closeOverlay() {
        _overlay.value = Overlay.None
    }

    fun openAppMenu(app: AppEntry) {
        _appMenu.value = app
    }

    fun dismissAppMenu() {
        _appMenu.value = null
    }

    /** Handles system back: closes the app menu first, then any open sheet. */
    fun dismissTop() {
        if (_appMenu.value != null) {
            _appMenu.value = null
        } else {
            _overlay.value = Overlay.None
        }
    }

    fun openSettings() {
        openOverlay(Overlay.Settings)
    }

    fun openApp(app: AppEntry) {
        _appMenu.value = null
        _overlay.value = Overlay.None
        launchApp(getApplication(), app.component)
    }

    fun openPending(pendingIntent: PendingIntent?) {
        if (pendingIntent == null) return
        _appMenu.value = null
        _overlay.value = Overlay.None
        runCatching { pendingIntent.send() }
    }

    fun toggleDock(app: AppEntry) {
        val keys = DockLogic.toggle(dockApps.value, app)
        viewModelScope.launch { prefsStore.setDock(keys, customized = true) }
    }

    fun resetDock() {
        viewModelScope.launch { prefsStore.setDock(emptyList(), customized = false) }
    }

    fun setGlassQuality(value: GlassQuality) = viewModelScope.launch { prefsStore.setGlassQuality(value) }
    fun setShowLabels(value: Boolean) = viewModelScope.launch { prefsStore.setShowLabels(value) }
    fun setIconShape(value: IconShapeStyle) = viewModelScope.launch { prefsStore.setIconShape(value) }
    fun setColumns(value: Int) = viewModelScope.launch { prefsStore.setColumns(value) }
    fun setWallpaperDim(value: Float) = viewModelScope.launch { prefsStore.setWallpaperDim(value) }

    fun dismissNotification(key: String) = OpalineNotificationListener.dismiss(key)
    fun clearNotifications() = OpalineNotificationListener.dismissAll()
}
