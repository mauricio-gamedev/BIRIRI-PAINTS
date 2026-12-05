package com.biriri.paints.engine

data class StrokePoint(
    val x: Float,
    val y: Float,
    val pressure: Float,
    val eventTimeMillis: Long
) {
    fun widthScale(pressureEnabled: Boolean): Float {
        if (!pressureEnabled) return 1f
        return pressure.coerceIn(0.12f, 1f)
    }
}
