package com.opaline.launcher.data

/** A launcher entry reduced to what the dock algorithm needs. Pure Kotlin for unit tests. */
data class DockCandidate(
    val key: String,
    val packageName: String,
)

/**
 * Pure dock resolution logic. Keys are flattened ComponentName strings in production and any
 * unique strings in tests.
 */
object DockEngine {
    const val LIMIT = 4

    private val preferred: List<List<String>> = listOf(
        listOf(
            "com.google.android.dialer", "com.android.dialer", "com.samsung.android.dialer",
            "com.oneplus.dialer", "com.oplus.dialer",
        ),
        listOf(
            "com.google.android.apps.messaging", "com.android.mms", "com.samsung.android.messaging",
            "com.coloros.mms", "com.oneplus.mms",
        ),
        listOf(
            "com.android.chrome", "org.mozilla.firefox", "com.sec.android.app.sbrowser",
            "com.brave.browser", "com.microsoft.emmx", "com.opera.browser",
        ),
        listOf(
            "com.android.camera2", "com.google.android.GoogleCamera", "com.sec.android.app.camera",
            "com.oneplus.camera", "com.oplus.camera", "com.google.android.apps.photos",
        ),
    )

    private val settingsPackages = listOf("com.android.settings", "com.google.android.settings")

    fun autoDock(candidates: List<DockCandidate>): List<String> {
        if (candidates.isEmpty()) return emptyList()
        val picked = mutableListOf<DockCandidate>()
        for (group in preferred) {
            val app = group.firstNotNullOfOrNull { pkg -> candidates.firstOrNull { it.packageName == pkg } }
            if (app != null && picked.none { it.key == app.key }) picked += app
        }
        if (picked.size < LIMIT) {
            val extra = candidates.firstOrNull { it.packageName in settingsPackages }
            if (extra != null && picked.none { it.key == extra.key }) picked += extra
        }
        for (app in candidates) {
            if (picked.size >= LIMIT) break
            if (picked.none { it.key == app.key }) picked += app
        }
        return picked.take(LIMIT).map { it.key }
    }

    fun resolve(candidates: List<DockCandidate>, saved: List<String>, customized: Boolean): List<String> {
        if (!customized) return autoDock(candidates)
        if (candidates.isEmpty()) return emptyList()
        val available = candidates.map { it.key }.toSet()
        val result = mutableListOf<String>()
        for (key in saved) {
            if (key in available && key !in result) result += key
            if (result.size >= LIMIT) break
        }
        return result
    }

    /** Adds [key] to the dock, or removes it when already present. Oldest pinned app leaves when full. */
    fun toggle(currentKeys: List<String>, key: String): List<String> {
        val keys = currentKeys.toMutableList()
        if (key in keys) {
            keys.remove(key)
        } else {
            while (keys.size >= LIMIT) keys.removeAt(0)
            keys.add(key)
        }
        return keys
    }

    fun pageCount(itemCount: Int, pageSize: Int): Int {
        if (itemCount <= 0 || pageSize <= 0) return 0
        return (itemCount + pageSize - 1) / pageSize
    }
}
