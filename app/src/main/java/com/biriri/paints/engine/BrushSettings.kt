package com.biriri.paints.engine

enum class BrushKind {
    PEN,
    PENCIL,
    MARKER,
    DIP_PEN_SOFT,
    FELT_TIP,
    AIRBRUSH
}

data class BrushSettings(
    val sizeDp: Float = 7f,
    val colorArgb: Int = 0xFF17121F.toInt(),
    val opacity: Float = 1f,
    val pressureEnabled: Boolean = false,
    val stabilizer: Float = 18f,
    val kind: BrushKind = BrushKind.PEN,
    val fastStrokeCorrection: Float = 18f
) {
    init {
        require(sizeDp in 1f..120f) { "Brush size must be between 1dp and 120dp." }
        require(opacity in 0f..1f) { "Brush opacity must be between 0 and 1." }
        require(stabilizer in 0f..100f) { "Stabilizer must be between 0 and 100." }
        require(fastStrokeCorrection in 0f..100f) {
            "Fast-stroke correction must be between 0 and 100."
        }
    }
}
