package com.biriri.paints.engine

/**
 * Resolves the color used to record a stroke or a fill on a given layer.
 *
 * Sketch layers always use the fixed BIRIRI blue. Normal layers keep the
 * color selected by the artist.
 */
internal object LayerColorPolicy {
    const val SKETCH_BLUE: Int = 0xFF2979FF.toInt()

    fun resolveColor(selectedColor: Int, isSketchLayer: Boolean): Int =
        if (isSketchLayer) SKETCH_BLUE else selectedColor
}
