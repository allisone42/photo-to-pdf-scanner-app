package com.photopdf.converter.domain.image

import kotlin.math.abs
import kotlin.math.hypot

/** A point in pixel space, used by the geometry algorithms. */
internal data class Vec2(val x: Double, val y: Double) {

    fun distanceTo(other: Vec2): Double = hypot(other.x - x, other.y - y)
}

/** Twice the signed area of the triangle (origin, a, b); the sign tells which way the corner turns. */
internal fun cross(origin: Vec2, a: Vec2, b: Vec2): Double =
    (a.x - origin.x) * (b.y - origin.y) - (a.y - origin.y) * (b.x - origin.x)

internal fun triangleArea(a: Vec2, b: Vec2, c: Vec2): Double = abs(cross(a, b, c)) / 2.0

/** Signed area by the shoelace formula. Positive means clockwise on screen, where y grows downwards. */
internal fun signedArea(polygon: List<Vec2>): Double {
    var doubledArea = 0.0
    for (index in polygon.indices) {
        val current = polygon[index]
        val next = polygon[(index + 1) % polygon.size]
        doubledArea += current.x * next.y - next.x * current.y
    }
    return doubledArea / 2.0
}

internal object ConvexHull {

    /** Andrew's monotone chain algorithm. Returns the hull without collinear points. */
    fun of(points: List<Vec2>): List<Vec2> {
        val sorted = points.distinct().sortedWith(compareBy<Vec2>({ it.x }, { it.y }))
        if (sorted.size < 3) return sorted
        val lower = halfHull(sorted)
        val upper = halfHull(sorted.asReversed())
        return lower.dropLast(1) + upper.dropLast(1)
    }

    private fun halfHull(points: List<Vec2>): List<Vec2> {
        val hull = mutableListOf<Vec2>()
        for (point in points) {
            while (hull.size >= 2 && cross(hull[hull.size - 2], hull[hull.size - 1], point) <= 0.0) {
                hull.removeAt(hull.lastIndex)
            }
            hull.add(point)
        }
        return hull
    }
}

internal object LargestQuadrilateral {

    /** Bounds the cubic search below; a document outline never needs more vertices than this. */
    private const val MAX_VERTICES = 120

    /**
     * Returns the four vertices of [convexPolygon] that span the largest quadrilateral, in polygon order.
     * For each diagonal (i, k) the best third and fourth corner are the vertices farthest from it on either side.
     */
    fun inscribedIn(convexPolygon: List<Vec2>): List<Vec2> {
        require(convexPolygon.size >= 4) { "Need at least 4 vertices, got ${convexPolygon.size}" }
        val vertices = convexPolygon.thinnedTo(MAX_VERTICES)
        val count = vertices.size
        var bestArea = -1.0
        var best = vertices.take(4)

        for (i in 0 until count) {
            for (k in i + 2 until minOf(count, i + count - 1)) {
                val j = farthestVertex(vertices, from = i, to = k)
                val l = farthestVertex(vertices, from = k, to = i + count)
                val area = triangleArea(vertices[i], vertices[j], vertices[k]) +
                    triangleArea(vertices[k], vertices[l], vertices[i])
                if (area > bestArea) {
                    bestArea = area
                    best = listOf(vertices[i], vertices[j], vertices[k], vertices[l])
                }
            }
        }
        return best
    }

    /** The vertex strictly between [from] and [to] (indices wrap around) farthest from the line through them. */
    private fun farthestVertex(vertices: List<Vec2>, from: Int, to: Int): Int {
        val count = vertices.size
        val start = vertices[from % count]
        val end = vertices[to % count]
        var bestIndex = (from + 1) % count
        var bestArea = -1.0
        for (step in from + 1 until to) {
            val index = step % count
            val area = triangleArea(start, vertices[index], end)
            if (area > bestArea) {
                bestArea = area
                bestIndex = index
            }
        }
        return bestIndex
    }

    private fun List<Vec2>.thinnedTo(maxSize: Int): List<Vec2> {
        if (size <= maxSize) return this
        val step = ceilDiv(size, maxSize)
        return filterIndexed { index, _ -> index % step == 0 }
    }
}
