package com.biriri.paints.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class LayerColorPolicyTest {
    @Test
    fun sketchLayerAlwaysUsesTheFixedBlue() {
        val selectedColors = listOf(
            0xFFFF0000.toInt(),
            0xFF00FF00.toInt(),
            0xFF000000.toInt(),
            0xFFFFFFFF.toInt(),
            0x80445566.toInt()
        )

        selectedColors.forEach { selected ->
            assertEquals(
                0xFF2979FF.toInt(),
                LayerColorPolicy.resolveColor(selected, isSketchLayer = true)
            )
        }
    }

    @Test
    fun normalLayersKeepTheSelectedColor() {
        val selectedColors = listOf(
            0xFFFF0000.toInt(),
            0xFF00FF00.toInt(),
            0x80445566.toInt()
        )

        selectedColors.forEach { selected ->
            assertEquals(
                selected,
                LayerColorPolicy.resolveColor(selected, isSketchLayer = false)
            )
        }
    }
}
