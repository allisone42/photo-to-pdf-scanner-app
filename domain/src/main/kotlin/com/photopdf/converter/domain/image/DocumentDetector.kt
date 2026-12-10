package com.photopdf.converter.domain.image

import com.photopdf.converter.domain.model.Point
import com.photopdf.converter.domain.model.Quad

/**
 * Finds the outline of a sheet of paper in a photo.
 *
 * Paper is normally brighter than the surface it lies on, so the detector
 * 1. separates bright from dark pixels with an automatically chosen threshold,
 * 2. takes the largest bright area as the paper, extended into softly shadowed parts (see [PaperRegion]),
 * 3. fits the largest possible quadrilateral into that area's convex hull.
 *
 * The result is a starting point that the user can fine-tune.
 */
class DocumentDetector {

    /** Returns the document outline, or null if no plausible document was found. */
    fun detect(image: RgbImage): Quad? {
        val gray = GrayImage.luminanceOf(image).downscaledToFit(ANALYSIS_MAX_DIMENSION)
        val threshold = OtsuThreshold.of(gray.values)
        val paper = PaperRegion.find(gray, threshold, MIN_DOCUMENT_AREA) ?: return null

        val hull = ConvexHull.of(paper.outlinePoints())
        if (hull.size < QUAD_CORNERS) return null

        val corners = LargestQuadrilateral.inscribedIn(hull)
        val outline = corners.toClockwiseQuad(gray.width, gray.height).pulledInwards()
        return outline.takeIf { it.isConvex() && it.area() >= MIN_DOCUMENT_AREA }
    }

    /** Orders four corners clockwise starting with the top-left one and normalizes them to 0..1. */
    private fun List<Vec2>.toClockwiseQuad(width: Int, height: Int): Quad {
        val clockwise = if (signedArea(this) < 0) asReversed() else this
        val topLeftIndex = clockwise.indices.minBy { clockwise[it].x + clockwise[it].y }
        val ordered = List(QUAD_CORNERS) { clockwise[(topLeftIndex + it) % QUAD_CORNERS] }
        val points = ordered.map { Point((it.x / width).toFloat(), (it.y / height).toFloat()).coerceInUnitSquare() }
        return Quad(points[0], points[1], points[2], points[3])
    }

    /** Moves the corners slightly towards the centre, so no thin strip of background shows at the page edges. */
    private fun Quad.pulledInwards(): Quad {
        val centerX = corners.map { it.x }.average().toFloat()
        val centerY = corners.map { it.y }.average().toFloat()
        fun Point.pulled() = Point(x + (centerX - x) * EDGE_INSET, y + (centerY - y) * EDGE_INSET)
        return Quad(topLeft.pulled(), topRight.pulled(), bottomRight.pulled(), bottomLeft.pulled())
    }

    private companion object {
        const val ANALYSIS_MAX_DIMENSION = 400
        const val QUAD_CORNERS = 4

        /** A document must cover at least this share of the photo to count as found. */
        const val MIN_DOCUMENT_AREA = 0.15

        /** Share of each corner's distance to the centre by which it is pulled in. */
        const val EDGE_INSET = 0.01f
    }
}
