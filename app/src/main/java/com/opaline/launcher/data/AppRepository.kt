package com.opaline.launcher.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Collator

data class AppEntry(
    val component: ComponentName,
    val label: String,
    val packageName: String,
    val icon: ImageBitmap,
)

class AppRepository(private val context: Context) {

    suspend fun loadApps(): List<AppEntry> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = runCatching {
            if (Build.VERSION.SDK_INT >= 33) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }
        }.getOrDefault(emptyList())

        val collator = Collator.getInstance()
        resolved.asSequence().mapNotNull { ri ->
            val ai = ri.activityInfo ?: return@mapNotNull null
            if (ai.packageName == context.packageName) return@mapNotNull null
            val label = runCatching { ri.loadLabel(pm)?.toString()?.trim() }
                .getOrNull().orEmpty().ifEmpty { ai.packageName }
            val icon = runCatching {
                ri.loadIcon(pm)
                    .toBitmap(width = 192, height = 192, config = Bitmap.Config.ARGB_8888)
                    .asImageBitmap()
            }.getOrNull() ?: return@mapNotNull null
            AppEntry(ComponentName(ai.packageName, ai.name), label, ai.packageName, icon)
        }
            .distinctBy { it.component.flattenToString() }
            .sortedWith { a, b -> collator.compare(a.label, b.label) }
            .toList()
    }
}

object DockLogic {
    private fun AppEntry.toCandidate() = DockCandidate(component.flattenToString(), packageName)

    fun autoDock(apps: List<AppEntry>): List<AppEntry> {
        val keys = DockEngine.autoDock(apps.map { it.toCandidate() }).toSet()
        return apps.filter { it.component.flattenToString() in keys }
    }

    fun resolveDock(apps: List<AppEntry>, saved: List<String>, customized: Boolean): List<AppEntry> {
        val keys = DockEngine.resolve(apps.map { it.toCandidate() }, saved, customized)
        val byKey = apps.associateBy { it.component.flattenToString() }
        return keys.mapNotNull { byKey[it] }
    }

    fun toggle(dock: List<AppEntry>, app: AppEntry): List<String> =
        DockEngine.toggle(dock.map { it.component.flattenToString() }, app.component.flattenToString())
}

fun launchApp(context: Context, component: ComponentName) {
    val intent = Intent.makeMainActivity(component)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
    runCatching { context.startActivity(intent) }
}
