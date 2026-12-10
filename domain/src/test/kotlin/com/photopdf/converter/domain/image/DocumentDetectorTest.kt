package com.photopdf.converter.domain.image

import com.photopdf.converter.domain.model.Point
import com.photopdf.converter.domain.model.Quad
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class DocumentDetectorTest {

    private val detector = DocumentDetector()

    @Test
    fun `finds a straight sheet in the middle of the photo`() {
        val paper = listOf(Point(0.2f, 0.15f), Point(0.8f, 0.15f), Point(0.8f, 0.85f), Point(0.2f, 0.85f))
        val photo = SyntheticPhotos.paperOnTable(width = 300, height = 400, paper = paper)

        val outline = detector.detect(photo)

        assertCornersNear(paper, outline)
    }

    @Test
    fun `finds a sheet photographed at an angle`() {
        val paper = listOf(Point(0.3f, 0.12f), Point(0.75f, 0.2f), Point(0.85f, 0.9f), Point(0.12f, 0.8f))
        val photo = SyntheticPhotos.paperOnTable(width = 360, height = 480, paper = paper)

        val outline = detector.detect(photo)

        assertCornersNear(paper, outline)
    }

    @Test
    fun `finds a rotated sheet in a large photo`() {
        // A square turned by about 24 degrees (at exactly 45 degrees no corner would be clearly top-left).
        val paper = listOf(Point(0.35f, 0.1f), Point(0.9f, 0.35f), Point(0.65f, 0.9f), Point(0.1f, 0.65f))
        val photo = SyntheticPhotos.paperOnTable(width = 1200, height = 1200, paper = paper)

        val outline = detector.detect(photo)

        assertCornersNear(paper, outline)
    }

    @Test
    fun `includes a corner of the sheet that lies in a soft shadow`() {
        // Slanted edges matter here: growing into the shadow must not creep across them into the table.
        val paper = listOf(Point(0.3f, 0.12f), Point(0.75f, 0.2f), Point(0.85f, 0.9f), Point(0.12f, 0.8f))
        val photo = SyntheticPhotos.paperOnTable(width = 360, height = 480, paper = paper, shadowDepth = 0.55)

        val outline = detector.detect(photo)

        assertCornersNear(paper, outline)
    }

    @Test
    fun `returns the whole photo when the sheet fills it`() {
        val photo = SyntheticPhotos.paperOnTable(width = 300, height = 400, paper = Quad.FULL_IMAGE.corners)

        val outline = detector.detect(photo)

        assertCornersNear(Quad.FULL_IMAGE.corners, outline)
    }

    @Test
    fun `finds nothing in a uniformly dark photo`() {
        val photo = RgbImage(200, 200, IntArray(200 * 200) { Argb.gray(30) })

        assertNull(detector.detect(photo))
    }

    @Test
    fun `ignores bright areas that are too small to be a document`() {
        val speck = listOf(Point(0.45f, 0.45f), Point(0.55f, 0.45f), Point(0.55f, 0.55f), Point(0.45f, 0.55f))
        val photo = SyntheticPhotos.paperOnTable(width = 300, height = 300, paper = speck)

        assertNull(detector.detect(photo))
    }

    private fun assertCornersNear(expected: List<Point>, actual: Quad?) {
        assertNotNull("No document found", actual)
        expected.zip(actual!!.corners).forEach { (expectedCorner, actualCorner) ->
            assertEquals("x of $expectedCorner in $actual", expectedCorner.x, actualCorner.x, TOLERANCE)
            assertEquals("y of $expectedCorner in $actual", expectedCorner.y, actualCorner.y, TOLERANCE)
        }
    }

    private companion object {
        const val TOLERANCE = 0.02f
    }
}
