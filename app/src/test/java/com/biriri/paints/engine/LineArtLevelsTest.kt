package com.biriri.paints.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LineArtLevelsTest {
    @Test
    fun blackBecomesOpaqueInkAndWhiteBecomesTransparent() {
        val levels = LineArtLevels(blackPoint = 35, whitePoint = 240, midpoint = 150)
        assertEquals(255, levels.alphaForLuminance(0))
        assertEquals(0, levels.alphaForLuminance(255))
    }

    @Test
    fun midpointControlsTheStrengthOfGrayPencilMarks() {
        val darkerMidpoint = LineArtLevels(35, 240, 125)
        val lighterMidpoint = LineArtLevels(35, 240, 175)
        assertTrue(darkerMidpoint.alphaForLuminance(150) < lighterMidpoint.alphaForLuminance(150))
    }

    @Test
    fun narrowBlackAndWhiteRangeDoesNotCrash() {
        val levels = LineArtLevels(blackPoint = 254, whitePoint = 255, midpoint = 0)
        assertTrue(levels.alphaForLuminance(254) in 0..255)
        assertEquals(0, levels.alphaForLuminance(255))
    }

    @Test
    fun outputAlphaAlwaysStaysWithinByteRange() {
        val levels = LineArtLevels()
        for (luminance in -10..265) {
            assertTrue(levels.alphaForLuminance(luminance) in 0..255)
        }
    }
}
