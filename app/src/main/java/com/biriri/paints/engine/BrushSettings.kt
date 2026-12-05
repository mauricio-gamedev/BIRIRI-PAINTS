package com.biriri.paints.engine

data class BrushSettings(
    val sizeDp: Float = 7f,
    val colorArgb: Int = 0xFF17121F.toInt(),
    val opacity: Float = 1f,
    val pressureEnabled: Boolean = false
) {
    init {
        require(sizeDp in 1f..96f) { "Brush size must be between 1dp and 96dp." }
        require(opacity in 0f..1f) { "Brush opacity must be between 0 and 1." }
    }
}
