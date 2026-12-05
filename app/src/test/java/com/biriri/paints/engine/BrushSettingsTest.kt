package com.biriri.paints.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class BrushSettingsTest {
    @Test
    fun defaultSettingsAreUsable() {
        val settings = BrushSettings()
        assertEquals(7f, settings.sizeDp, 0f)
        assertEquals(1f, settings.opacity, 0f)
        assertEquals(18f, settings.stabilizer, 0f)
        assertEquals(BrushKind.PEN, settings.kind)
    }

    @Test
    fun acceptsValidBrushRanges() {
        val settings = BrushSettings(
            sizeDp = 120f,
            opacity = 0f,
            stabilizer = 100f,
            kind = BrushKind.MARKER
        )
        assertEquals(120f, settings.sizeDp, 0f)
        assertEquals(0f, settings.opacity, 0f)
    }

    @Test
    fun rejectsOutOfRangeStabilizer() {
        assertThrows(IllegalArgumentException::class.java) {
            BrushSettings(stabilizer = 101f)
        }
    }
}
