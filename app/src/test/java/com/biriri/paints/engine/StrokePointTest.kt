package com.biriri.paints.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class StrokePointTest {
    @Test
    fun pressureDisabledProducesUniformWidth() {
        val point = StrokePoint(x = 10f, y = 12f, pressure = 0.25f, eventTimeMillis = 1L)

        assertEquals(1f, point.widthScale(pressureEnabled = false), 0f)
    }

    @Test
    fun pressureEnabledUsesCapturedPressure() {
        val point = StrokePoint(x = 10f, y = 12f, pressure = 0.65f, eventTimeMillis = 1L)

        assertEquals(0.65f, point.widthScale(pressureEnabled = true), 0.0001f)
    }

    @Test
    fun zeroPressureKeepsStrokeVisible() {
        val point = StrokePoint(x = 10f, y = 12f, pressure = 0f, eventTimeMillis = 1L)

        assertEquals(0.12f, point.widthScale(pressureEnabled = true), 0f)
    }
}
