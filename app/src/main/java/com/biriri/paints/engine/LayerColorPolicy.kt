package com.biriri.paints.engine

/**
 * Selection layers store a monochrome alpha mask, not artwork.
 * The blue shown in the editor is only a visualization of that mask.
 */
internal object LayerColorPolicy {
    const val SELECTION_MASK_WHITE: Int = -1
    const val SELECTION_OVERLAY_BLUE: Int = -14059009

    fun resolveColor(selectedColor: Int, isSelectionLayer: Boolean): Int =
        if (isSelectionLayer) SELECTION_MASK_WHITE else selectedColor
}
