package com.photopdf.converter.domain.image

import com.photopdf.converter.domain.model.Point
import kotlin.math.exp

/** Builds artificial "photos" of a sheet of paper, so detection and enhancement can be tested without real images. */
internal object SyntheticPhotos {

    private const val TABLE_GRAY = 70
    private const val PAPER_GRAY = 225
    private const val INK_GRAY = 60
    private const val SHADOW_START = 0.2
    private const val SHADOW_FADE = 0.4

    /**
     * A light sheet on a dark table. [paper] gives the sheet's corners (normalized, clockwise from top-left).
     * Dark horizontal "text lines" are drawn in the middle of the sheet.
     * With a [shadowDepth] above 0, a soft shadow darkens the bottom-left of the photo by up to that share.
     */
    fun paperOnTable(width: Int, height: Int, paper: List<Point>, shadowDepth: Double = 0.0): RgbImage {
        val corners = paper.map { Vec2(it.x.toDouble() * width, it.y.toDouble() * height) }
        val pixels = IntArray(width * height) { index ->
            val x = index % width + 0.5
            val y = index / width + 0.5
            val gray = when {
                !isInside(Vec2(x, y), corners) -> TABLE_GRAY
                isTextLine(x / width, y / height) -> INK_GRAY
                else -> PAPER_GRAY
            }
            Argb.gray((gray * shadowFactor(x / width, y / height, shadowDepth)).toInt())
        }
        return RgbImage(width, height, pixels)
    }

    /** The shadow fades in along the diagonal towards the bottom-left corner. */
    private fun shadowFactor(relativeX: Double, relativeY: Double, depth: Double): Double {
        val strength = ((relativeY - relativeX - SHADOW_START) / SHADOW_FADE).coerceIn(0.0, 1.0)
        return 1 - depth * strength
    }

    /**
     * A sheet filling the whole photo, lit from the right: the paper brightness falls from [brightPaper]
     * on the right to [darkPaper] on the left. Text is [inkRatio] times as bright as the paper around it.
     */
    fun unevenlyLitPage(width: Int, height: Int, darkPaper: Int = 120, brightPaper: Int = 220, inkRatio: Double = 0.3): RgbImage {
        val pixels = IntArray(width * height) { index ->
            val x = index % width
            val y = index / width
            val paper = darkPaper + (brightPaper - darkPaper) * x / (width - 1).toDouble()
            val gray = if (isTextPixel(x, y)) paper * inkRatio else paper
            Argb.gray(gray.toInt())
        }
        return RgbImage(width, height, pixels)
    }

    /**
     * A sheet filling the whole photo whose left edge lies in a deep shadow: the paper brightness drops
     * steeply from [brightPaper] to [darkPaper] at the very edge, like the shadow of a hand or a page curl.
     */
    fun pageWithShadowAtLeftEdge(width: Int, height: Int, darkPaper: Int = 95, brightPaper: Int = 225): RgbImage {
        val falloff = width * 0.12
        val pixels = IntArray(width * height) { index ->
            val x = index % width
            val y = index / width
            val paper = brightPaper - (brightPaper - darkPaper) * exp(-(x + 0.5) / falloff)
            val gray = if (isTextPixel(x, y)) paper * 0.3 else paper
            Argb.gray(gray.toInt())
        }
        return RgbImage(width, height, pixels)
    }

    /** Text is drawn in rows of short strokes, like words in lines. */
    fun isTextPixel(x: Int, y: Int): Boolean = (y / 4) % 4 == 1 && (x / 6) % 3 != 2

    /** Kept to the centre of the photo, so text lines never cut a sheet in two. */
    private fun isTextLine(relativeX: Double, relativeY: Double): Boolean =
        relativeX in 0.4..0.6 && relativeY in 0.4..0.6 && (relativeY * 100).toInt() % 6 == 0

    /** For a convex polygon in clockwise screen order, a point is inside if it lies right of every edge. */
    private fun isInside(point: Vec2, polygon: List<Vec2>): Boolean =
        polygon.indices.all { index -> cross(polygon[index], polygon[(index + 1) % polygon.size], point) >= 0 }
}
