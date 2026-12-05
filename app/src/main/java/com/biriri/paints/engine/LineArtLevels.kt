package com.biriri.paints.engine

import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Tonal controls for converting a photographed sketch into transparent line art.
 * White areas become transparent; darker pixels become progressively more opaque.
 */
data class LineArtLevels(
    val blackPoint: Int = 38,
    val whitePoint: Int = 238,
    val midpoint: Int = 150
) {
    init {
        require(blackPoint in 0..254) { "Black point must be between 0 and 254." }
        require(whitePoint in 1..255) { "White point must be between 1 and 255." }
        require(whitePoint > blackPoint) { "White point must be brighter than black point." }
        require(midpoint in 0..255) { "Midpoint must be between 0 and 255." }
    }

    fun alphaForLuminance(luminance: Int): Int {
        val span = (whitePoint - blackPoint).coerceAtLeast(1).toFloat()
        val value = ((whitePoint - luminance.coerceIn(0, 255)) / span).coerceIn(0f, 1f)
        val midpointValue = if (whitePoint - blackPoint <= 1) {
            0.5f
        } else {
            val safeMidpoint = midpoint.coerceIn(blackPoint + 1, whitePoint - 1)
            ((whitePoint - safeMidpoint) / span).coerceIn(0.05f, 0.95f)
        }
        val gamma = (ln(0.5f) / ln(midpointValue)).coerceIn(0.12f, 8f)
        return (value.pow(gamma) * 255f).roundToInt().coerceIn(0, 255)
    }
}
