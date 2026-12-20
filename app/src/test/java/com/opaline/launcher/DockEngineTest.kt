package com.opaline.launcher

import com.opaline.launcher.data.DockCandidate
import com.opaline.launcher.data.DockEngine
import org.junit.Assert.assertEquals
import org.junit.Test

class DockEngineTest {

    private fun app(pkg: String, key: String = "$pkg/.Main") = DockCandidate(key, pkg)

    @Test
    fun autoDockPrefersDialerMessagesBrowserAndCamera() {
        val candidates = listOf(
            app("com.example.notes"),
            app("com.android.camera2"),
            app("com.android.chrome"),
            app("com.android.settings"),
            app("com.google.android.apps.messaging"),
            app("com.google.android.dialer"),
        )

        assertEquals(
            listOf(
                "com.google.android.dialer/.Main",
                "com.google.android.apps.messaging/.Main",
                "com.android.chrome/.Main",
                "com.android.camera2/.Main",
            ),
            DockEngine.autoDock(candidates),
        )
    }

    @Test
    fun autoDockFillsWithSettingsThenFirstAvailableApps() {
        val candidates = listOf(
            app("com.example.notes"),
            app("com.android.settings"),
            app("com.android.chrome"),
            app("com.example.clock"),
        )

        assertEquals(
            listOf(
                "com.android.chrome/.Main",
                "com.android.settings/.Main",
                "com.example.notes/.Main",
                "com.example.clock/.Main",
            ),
            DockEngine.autoDock(candidates),
        )
    }

    @Test
    fun autoDockHandlesEmptyAndCapsAtFour() {
        assertEquals(emptyList<String>(), DockEngine.autoDock(emptyList()))

        val many = (1..9).map { app("com.example.app$it") }
        val dock = DockEngine.autoDock(many)
        assertEquals(DockEngine.LIMIT, dock.size)
        assertEquals("com.example.app1/.Main", dock.first())
    }

    @Test
    fun autoDockDoesNotDuplicateSameComponent() {
        val candidates = listOf(
            app("com.android.chrome", "com.android.chrome/.Main"),
            app("com.android.chrome", "com.android.chrome/.Main"),
            app("com.example.notes"),
        )

        assertEquals(
            listOf("com.android.chrome/.Main", "com.example.notes/.Main"),
            DockEngine.autoDock(candidates),
        )
    }

    @Test
    fun resolveUsesSavedOrderWhenCustomized() {
        val candidates = listOf(
            app("com.android.chrome"),
            app("com.example.notes"),
            app("com.example.clock"),
        )
        val saved = listOf(
            "com.example.clock/.Main",
            "com.example.missing/.Main",
            "com.example.notes/.Main",
            "com.example.clock/.Main",
        )

        assertEquals(
            listOf("com.example.clock/.Main", "com.example.notes/.Main"),
            DockEngine.resolve(candidates, saved, customized = true),
        )
    }

    @Test
    fun resolveFallsBackToAutoDockWhenNotCustomized() {
        val candidates = listOf(app("com.android.chrome"), app("com.example.notes"))

        assertEquals(
            DockEngine.autoDock(candidates),
            DockEngine.resolve(candidates, listOf("com.example.notes/.Main"), customized = false),
        )
    }

    @Test
    fun resolveCustomizedWithNoSavedAppsIsEmpty() {
        val candidates = listOf(app("com.android.chrome"))
        assertEquals(emptyList<String>(), DockEngine.resolve(candidates, emptyList(), customized = true))
        assertEquals(emptyList<String>(), DockEngine.resolve(emptyList(), listOf("x/.Main"), customized = true))
    }

    @Test
    fun resolveCustomizedCapsAtFour() {
        val candidates = (1..6).map { app("com.example.app$it") }
        val saved = (1..6).map { "com.example.app$it/.Main" }

        val resolved = DockEngine.resolve(candidates, saved, customized = true)
        assertEquals(DockEngine.LIMIT, resolved.size)
        assertEquals("com.example.app4/.Main", resolved.last())
    }

    @Test
    fun toggleAddsRemovesAndEvictsOldestWhenFull() {
        val full = listOf("a/.Main", "b/.Main", "c/.Main", "d/.Main")

        assertEquals(listOf("a/.Main", "b/.Main", "c/.Main"), DockEngine.toggle(listOf("a/.Main", "b/.Main"), "c/.Main"))
        assertEquals(listOf("b/.Main", "c/.Main", "d/.Main", "e/.Main"), DockEngine.toggle(full, "e/.Main"))
        assertEquals(listOf("b/.Main", "c/.Main", "d/.Main"), DockEngine.toggle(full, "a/.Main"))
        assertEquals(listOf("a/.Main", "b/.Main", "d/.Main"), DockEngine.toggle(full, "c/.Main"))
    }

    @Test
    fun toggleOnFiveKeysStillCapsAtFour() {
        val odd = listOf("a/.Main", "b/.Main", "c/.Main", "d/.Main", "e/.Main")
        val toggled = DockEngine.toggle(odd, "f/.Main")
        assertEquals(DockEngine.LIMIT, toggled.size)
        assertEquals("c/.Main", toggled.first())
        assertEquals("f/.Main", toggled.last())
    }

    @Test
    fun pageCountRoundsUpAndHandlesEmpty() {
        assertEquals(0, DockEngine.pageCount(0, 20))
        assertEquals(0, DockEngine.pageCount(10, 0))
        assertEquals(1, DockEngine.pageCount(1, 20))
        assertEquals(1, DockEngine.pageCount(20, 20))
        assertEquals(2, DockEngine.pageCount(21, 20))
        assertEquals(5, DockEngine.pageCount(81, 20))
    }
}
