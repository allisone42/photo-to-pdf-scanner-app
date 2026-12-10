package com.photopdf.converter.domain.model

/**
 * A position inside an image in normalized coordinates: (0, 0) is the top-left corner
 * and (1, 1) the bottom-right corner, independent of the image's pixel size.
 */
data class Point(val x: Float, val y: Float) {

    fun coerceInUnitSquare(): Point = Point(x.coerceIn(0f, 1f), y.coerceIn(0f, 1f))
}
