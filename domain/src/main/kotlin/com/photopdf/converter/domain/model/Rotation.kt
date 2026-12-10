package com.photopdf.converter.domain.model

/** Clockwise rotation applied to a page after it has been cropped. */
enum class Rotation(val degrees: Int) {
    NONE(0),
    CLOCKWISE(90),
    UPSIDE_DOWN(180),
    COUNTERCLOCKWISE(270);

    fun rotatedClockwise(): Rotation = fromDegrees(degrees + QUARTER_TURN)

    fun rotatedCounterclockwise(): Rotation = fromDegrees(degrees - QUARTER_TURN)

    companion object {
        private const val QUARTER_TURN = 90
        private const val FULL_TURN = 360

        /** Maps any multiple of 90 degrees (also negative ones) to a rotation. */
        fun fromDegrees(degrees: Int): Rotation {
            val normalized = ((degrees % FULL_TURN) + FULL_TURN) % FULL_TURN
            return entries.firstOrNull { it.degrees == normalized }
                ?: throw IllegalArgumentException("Rotation must be a multiple of 90 degrees: $degrees")
        }
    }
}
