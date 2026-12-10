package com.photopdf.converter.domain.image

import com.photopdf.converter.domain.model.ImageSize
import com.photopdf.converter.domain.model.Quad
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Pixel geometry needed to straighten a cropped area into a rectangular page. */
object CropGeometry {

    /**
     * Focal length of a typical phone camera relative to the photo's diagonal (about 26 mm in 35 mm terms).
     * Photos from other cameras differ somewhat, but the page proportions depend only weakly on it.
     */
    private const val TYPICAL_FOCAL_LENGTH = 0.6

    /** The crop corners in pixels as x, y pairs in clockwise order starting top-left. */
    fun pixelCorners(crop: Quad, image: ImageSize): FloatArray =
        crop.corners.flatMap { listOf(it.x * image.width, it.y * image.height) }.toFloatArray()

    /**
     * The size of the straightened page.
     *
     * Its proportions are those of the photographed page, recovered from the perspective of the crop.
     * Neither side is shorter than the crop edges it comes from, so no detail is lost;
     * the result is scaled down if needed to fit [maxDimension].
     */
    fun straightenedSize(crop: Quad, image: ImageSize, maxDimension: Int): ImageSize {
        val corners = crop.corners.map { Vec2(it.x.toDouble() * image.width, it.y.toDouble() * image.height) }
        val (topLeft, topRight, bottomRight, bottomLeft) = corners
        val edgeWidth = max(topLeft.distanceTo(topRight), bottomLeft.distanceTo(bottomRight))
        val edgeHeight = max(topLeft.distanceTo(bottomLeft), topRight.distanceTo(bottomRight))

        val aspectRatio = pageAspectRatio(corners, image) ?: (edgeWidth / edgeHeight)
        val height = max(edgeHeight, edgeWidth / aspectRatio)
        val width = height * aspectRatio

        val scale = min(1.0, maxDimension / max(width, height))
        return ImageSize(
            width = max(1, (width * scale).roundToInt()),
            height = max(1, (height * scale).roundToInt()),
        )
    }

    /**
     * The width-to-height ratio of the real page, after Zhang and He, "Whiteboard scanning and image
     * enhancement" (2007). The camera is assumed to look through the centre of the photo with a
     * [TYPICAL_FOCAL_LENGTH]. Returns null for degenerate crops.
     */
    private fun pageAspectRatio(corners: List<Vec2>, image: ImageSize): Double? {
        val focalLength = TYPICAL_FOCAL_LENGTH * hypot(image.width.toDouble(), image.height.toDouble())
        val (topLeft, topRight, bottomRight, bottomLeft) = corners.map {
            Vec3(it.x - image.width / 2.0, it.y - image.height / 2.0, 1.0)
        }
        val diagonal = topLeft cross bottomRight
        val topRightScale = (diagonal dot bottomLeft) / ((topRight cross bottomRight) dot bottomLeft)
        val bottomLeftScale = (diagonal dot topRight) / ((bottomLeft cross bottomRight) dot topRight)

        // The directions of the page's top and left edges in camera space, up to a common factor.
        val top = topRight * topRightScale - topLeft
        val left = bottomLeft * bottomLeftScale - topLeft
        fun Vec3.length() = sqrt((x * x + y * y) / (focalLength * focalLength) + z * z)

        val ratio = top.length() / left.length()
        return ratio.takeIf { it.isFinite() && it > 0 }
    }

    private data class Vec3(val x: Double, val y: Double, val z: Double) {
        operator fun minus(other: Vec3) = Vec3(x - other.x, y - other.y, z - other.z)
        operator fun times(factor: Double) = Vec3(x * factor, y * factor, z * factor)
        infix fun dot(other: Vec3) = x * other.x + y * other.y + z * other.z
        infix fun cross(other: Vec3) = Vec3(
            y * other.z - z * other.y,
            z * other.x - x * other.z,
            x * other.y - y * other.x,
        )
    }
}
