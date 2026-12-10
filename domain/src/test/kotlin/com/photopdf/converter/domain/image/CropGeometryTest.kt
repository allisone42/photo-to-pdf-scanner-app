package com.photopdf.converter.domain.image

import com.photopdf.converter.domain.model.ImageSize
import com.photopdf.converter.domain.model.Point
import com.photopdf.converter.domain.model.Quad
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

class CropGeometryTest {

    private val photoSize = ImageSize(3000, 4000)
    private val photoDiagonal = hypot(3000.0, 4000.0)

    @Test
    fun `pixel corners scale the normalized corners to the image`() {
        val corners = CropGeometry.pixelCorners(Quad.FULL_IMAGE, ImageSize(200, 100))

        assertArrayEquals(floatArrayOf(0f, 0f, 200f, 0f, 200f, 100f, 0f, 100f), corners, 0.001f)
    }

    @Test
    fun `straightened page keeps the proportions of a sheet photographed at an angle`() {
        // The phone is tilted, so the far (top) edge of the sheet looks much shorter than the near one.
        val crop = photographA4Sheet(tiltDegreesX = 35.0, tiltDegreesY = 0.0, focalLength = 0.6 * photoDiagonal)

        val size = CropGeometry.straightenedSize(crop, photoSize, maxDimension = 10_000)

        assertEquals(A4_ASPECT_RATIO, size.width.toDouble() / size.height, 0.005)
    }

    @Test
    fun `straightened page stays close to the real proportions for other cameras`() {
        val crop = photographA4Sheet(tiltDegreesX = 25.0, tiltDegreesY = 10.0, focalLength = 0.85 * photoDiagonal)

        val size = CropGeometry.straightenedSize(crop, photoSize, maxDimension = 10_000)

        assertEquals(A4_ASPECT_RATIO, size.width.toDouble() / size.height, 0.05 * A4_ASPECT_RATIO)
    }

    @Test
    fun `straightened page is never smaller than the crop edges`() {
        val crop = photographA4Sheet(tiltDegreesX = 35.0, tiltDegreesY = 0.0, focalLength = 0.6 * photoDiagonal)
        val corners = crop.corners.map { Vec2(it.x.toDouble() * photoSize.width, it.y.toDouble() * photoSize.height) }

        val size = CropGeometry.straightenedSize(crop, photoSize, maxDimension = 10_000)

        assertTrue(size.width >= corners[2].distanceTo(corners[3]).toInt())
        assertTrue(size.height >= corners[1].distanceTo(corners[2]).toInt())
    }

    @Test
    fun `straightened size of an uncropped photo is the photo size, scaled down to the maximum`() {
        val size = CropGeometry.straightenedSize(Quad.FULL_IMAGE, ImageSize(4000, 3000), maxDimension = 2000)

        assertEquals(ImageSize(2000, 1500), size)
    }

    /**
     * Photographs an A4 sheet with a pinhole camera looking at the middle of the sheet from 45 cm,
     * after tilting the sheet by the given angles around the horizontal (x) and vertical (y) axes.
     */
    private fun photographA4Sheet(tiltDegreesX: Double, tiltDegreesY: Double, focalLength: Double): Quad {
        val a = Math.toRadians(tiltDegreesX)
        val b = Math.toRadians(tiltDegreesY)
        val corners = listOf(-1 to -1, 1 to -1, 1 to 1, -1 to 1).map { (signX, signY) ->
            val x = signX * A4_WIDTH / 2
            val y = signY * A4_HEIGHT / 2
            // Rotate around the x axis, then around the y axis, then move in front of the camera.
            val y1 = y * cos(a)
            val z1 = y * sin(a)
            val x2 = x * cos(b) + z1 * sin(b)
            val z2 = -x * sin(b) + z1 * cos(b) + DISTANCE
            Point(
                x = ((focalLength * x2 / z2 + photoSize.width / 2.0) / photoSize.width).toFloat(),
                y = ((focalLength * y1 / z2 + photoSize.height / 2.0) / photoSize.height).toFloat(),
            )
        }
        return Quad(corners[0], corners[1], corners[2], corners[3])
    }

    private companion object {
        const val A4_WIDTH = 0.21
        const val A4_HEIGHT = 0.297
        val A4_ASPECT_RATIO = 1 / sqrt(2.0)
        const val DISTANCE = 0.45
    }
}
