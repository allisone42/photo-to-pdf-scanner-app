package com.photopdf.converter.domain.image

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * The area of a photo covered by the sheet of paper, stored as the leftmost and rightmost pixel of every row.
 *
 * It is found in two stages:
 * 1. The largest connected area brighter than the threshold. Paper is usually the brightest large area,
 *    but parts of it that lie in a shadow can fall below the threshold.
 * 2. That area is grown into pixels where the brightness changes only gently. Shadows fade softly across
 *    the paper, while the paper's edge is a steep step, so growing stops at the edge. The steepness is measured
 *    over both axes at every pixel: comparing only neighbouring pixels would let the growth creep down a slanted
 *    edge in many tiny steps. The image must not be blurred: blur would widen the edge into a gentle slope.
 *    If growing leaks into the background anyway (when the edge is weak), the result of stage 1 is used.
 *    A leak shows itself by reaching photo borders that the bright area did not touch.
 */
internal class PaperRegion private constructor(private val rows: List<RowSpan>) {

    private class RowSpan(val y: Int, val minX: Int, val maxX: Int)

    /** The corners of the outermost pixels of every row. Their convex hull encloses the whole region. */
    fun outlinePoints(): List<Vec2> = rows.flatMap { row ->
        val left = row.minX.toDouble()
        val right = (row.maxX + 1).toDouble()
        val top = row.y.toDouble()
        val bottom = (row.y + 1).toDouble()
        listOf(Vec2(left, top), Vec2(left, bottom), Vec2(right, top), Vec2(right, bottom))
    }

    companion object {
        private const val NO_LABEL = 0

        /** The largest brightness change per pixel that still counts as gentle (shadow) rather than an edge. */
        private const val MAX_GENTLE_SLOPE = 4

        /** Returns the paper region, or null if it covers less than [minAreaFraction] of the photo. */
        fun find(image: GrayImage, threshold: Int, minAreaFraction: Double): PaperRegion? {
            val labels = IntArray(image.size)
            val seed = largestBrightArea(image, threshold, labels) ?: return null
            if (seed.area < image.size * minAreaFraction) return null

            val grownLabels = labels.copyOf()
            growGently(image, grownLabels, seed)
            val leaked = bordersTouched(grownLabels, seed.label, image) > bordersTouched(labels, seed.label, image)
            return PaperRegion(rowSpans(if (leaked) labels else grownLabels, seed.label, image))
        }

        private class LabeledArea(val label: Int, val area: Int)

        /** Labels all 4-connected areas of pixels brighter than [threshold] and returns the largest one. */
        private fun largestBrightArea(image: GrayImage, threshold: Int, labels: IntArray): LabeledArea? {
            val stack = IntArray(image.size)
            var nextLabel = NO_LABEL
            var largest: LabeledArea? = null
            for (start in 0 until image.size) {
                if (labels[start] != NO_LABEL || image.values[start] <= threshold) continue
                nextLabel++
                val label = nextLabel
                val area = floodFill(image, labels, stack, start, label) { image.values[it] > threshold }
                if (area > (largest?.area ?: 0)) largest = LabeledArea(label, area)
            }
            return largest
        }

        /** Extends [seed] into neighbouring pixels reachable through areas of gentle brightness changes only. */
        private fun growGently(image: GrayImage, labels: IntArray, seed: LabeledArea) {
            val stack = IntArray(image.size)
            var stackSize = 0
            for (index in labels.indices) {
                if (labels[index] == seed.label) stack[stackSize++] = index
            }
            spread(image, labels, stack, stackSize, seed.label) { isGentle(image, it) }
        }

        /** True if the brightness around the pixel changes slowly in both directions (central differences). */
        private fun isGentle(image: GrayImage, index: Int): Boolean {
            val width = image.width
            val x = index % width
            val y = index / width
            val values = image.values
            val horizontal = values[y * width + min(x + 1, width - 1)] - values[y * width + max(x - 1, 0)]
            val vertical = values[min(y + 1, image.height - 1) * width + x] - values[max(y - 1, 0) * width + x]
            return abs(horizontal) <= 2 * MAX_GENTLE_SLOPE && abs(vertical) <= 2 * MAX_GENTLE_SLOPE
        }

        private inline fun floodFill(
            image: GrayImage,
            labels: IntArray,
            stack: IntArray,
            start: Int,
            label: Int,
            canEnter: (pixel: Int) -> Boolean,
        ): Int {
            labels[start] = label
            stack[0] = start
            return 1 + spread(image, labels, stack, stackSize = 1, label = label, canEnter = canEnter)
        }

        /**
         * Depth-first spreading from the pixels on [stack]: every 4-neighbour not yet labelled [label]
         * that [canEnter] accepts gets the label. Returns how many pixels were added.
         */
        private inline fun spread(
            image: GrayImage,
            labels: IntArray,
            stack: IntArray,
            stackSize: Int,
            label: Int,
            canEnter: (pixel: Int) -> Boolean,
        ): Int {
            val width = image.width
            var size = stackSize
            var added = 0
            while (size > 0) {
                val index = stack[--size]
                val x = index % width
                for (neighbour in intArrayOf(
                    if (x > 0) index - 1 else -1,
                    if (x < width - 1) index + 1 else -1,
                    if (index >= width) index - width else -1,
                    if (index < image.size - width) index + width else -1,
                )) {
                    if (neighbour < 0 || labels[neighbour] == label || !canEnter(neighbour)) continue
                    labels[neighbour] = label
                    stack[size++] = neighbour
                    added++
                }
            }
            return added
        }

        /** How many of the four photo borders the area with [label] reaches. */
        private fun bordersTouched(labels: IntArray, label: Int, image: GrayImage): Int {
            val width = image.width
            val height = image.height
            fun has(x: Int, y: Int) = labels[y * width + x] == label
            return listOf(
                (0 until width).any { has(it, 0) },
                (0 until width).any { has(it, height - 1) },
                (0 until height).any { has(0, it) },
                (0 until height).any { has(width - 1, it) },
            ).count { it }
        }

        private fun rowSpans(labels: IntArray, label: Int, image: GrayImage): List<RowSpan> {
            val rows = mutableListOf<RowSpan>()
            for (y in 0 until image.height) {
                val rowStart = y * image.width
                var minX = -1
                var maxX = -1
                for (x in 0 until image.width) {
                    if (labels[rowStart + x] == label) {
                        if (minX < 0) minX = x
                        maxX = x
                    }
                }
                if (minX >= 0) rows += RowSpan(y, minX, maxX)
            }
            return rows
        }
    }
}
