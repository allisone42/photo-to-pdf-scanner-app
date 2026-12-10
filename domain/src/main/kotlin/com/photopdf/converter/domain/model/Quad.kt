package com.photopdf.converter.domain.model

import kotlin.math.abs

/** The corners of a [Quad], in clockwise order starting top-left. */
enum class Corner { TOP_LEFT, TOP_RIGHT, BOTTOM_RIGHT, BOTTOM_LEFT }

/**
 * The outline of a document inside a photo, given by its four corners in normalized coordinates.
 * The corners are ordered clockwise as seen on screen (y grows downwards).
 */
data class Quad(
    val topLeft: Point,
    val topRight: Point,
    val bottomRight: Point,
    val bottomLeft: Point,
) {
    /** The corners in [Corner] order. */
    val corners: List<Point> get() = listOf(topLeft, topRight, bottomRight, bottomLeft)

    operator fun get(corner: Corner): Point = when (corner) {
        Corner.TOP_LEFT -> topLeft
        Corner.TOP_RIGHT -> topRight
        Corner.BOTTOM_RIGHT -> bottomRight
        Corner.BOTTOM_LEFT -> bottomLeft
    }

    fun withCorner(corner: Corner, point: Point): Quad = when (corner) {
        Corner.TOP_LEFT -> copy(topLeft = point)
        Corner.TOP_RIGHT -> copy(topRight = point)
        Corner.BOTTOM_RIGHT -> copy(bottomRight = point)
        Corner.BOTTOM_LEFT -> copy(bottomLeft = point)
    }

    /** Area relative to the whole image (1.0 = the full image). */
    fun area(): Float {
        val points = corners
        var doubledArea = 0f
        for (index in points.indices) {
            val current = points[index]
            val next = points[(index + 1) % points.size]
            doubledArea += current.x * next.y - next.x * current.y
        }
        return abs(doubledArea) / 2f
    }

    /** True if every corner turns the same way (clockwise), i.e. the quad is convex and not twisted. */
    fun isConvex(): Boolean {
        val points = corners
        return points.indices.all { index ->
            val a = points[index]
            val b = points[(index + 1) % points.size]
            val c = points[(index + 2) % points.size]
            val turn = (b.x - a.x) * (c.y - b.y) - (b.y - a.y) * (c.x - b.x)
            turn > 0f
        }
    }

    /** True if this quad can be used to crop a page: convex and not collapsed to a sliver. */
    fun isValidCrop(): Boolean = isConvex() && area() >= MIN_CROP_AREA

    companion object {
        /** The smallest crop area accepted, relative to the image (1 %). */
        const val MIN_CROP_AREA = 0.01f

        val FULL_IMAGE = Quad(
            topLeft = Point(0f, 0f),
            topRight = Point(1f, 0f),
            bottomRight = Point(1f, 1f),
            bottomLeft = Point(0f, 1f),
        )
    }
}
