package com.opaline.launcher

import com.opaline.launcher.data.GlassQuality
import com.opaline.launcher.ui.glass.resolveGlassQuality
import org.junit.Assert.assertEquals
import org.junit.Test

class GlassQualityTest {

    @Test
    fun fullGlassIsUsedOnlyFromAndroid12() {
        assertEquals(GlassQuality.SOLID, resolveGlassQuality(GlassQuality.FULL, 26))
        assertEquals(GlassQuality.SOLID, resolveGlassQuality(GlassQuality.FULL, 30))
        assertEquals(GlassQuality.FULL, resolveGlassQuality(GlassQuality.FULL, 31))
        assertEquals(GlassQuality.FULL, resolveGlassQuality(GlassQuality.FULL, 35))
    }

    @Test
    fun reducedGlassIsUsedOnlyFromAndroid12() {
        assertEquals(GlassQuality.SOLID, resolveGlassQuality(GlassQuality.REDUCED, 26))
        assertEquals(GlassQuality.SOLID, resolveGlassQuality(GlassQuality.REDUCED, 30))
        assertEquals(GlassQuality.REDUCED, resolveGlassQuality(GlassQuality.REDUCED, 31))
        assertEquals(GlassQuality.REDUCED, resolveGlassQuality(GlassQuality.REDUCED, 35))
    }

    @Test
    fun solidAlwaysStaysSolid() {
        assertEquals(GlassQuality.SOLID, resolveGlassQuality(GlassQuality.SOLID, 26))
        assertEquals(GlassQuality.SOLID, resolveGlassQuality(GlassQuality.SOLID, 31))
        assertEquals(GlassQuality.SOLID, resolveGlassQuality(GlassQuality.SOLID, 35))
    }
}
