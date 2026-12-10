package com.photopdf.converter.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuadTest {

    @Test
    fun `full image is a valid crop covering everything`() {
        assertTrue(Quad.FULL_IMAGE.isValidCrop())
        assertEquals(1f, Quad.FULL_IMAGE.area(), 1e-6f)
    }

    @Test
    fun `moving one corner changes only that corner`() {
        val moved = Quad.FULL_IMAGE.withCorner(Corner.BOTTOM_RIGHT, Point(0.8f, 0.9f))

        assertEquals(Point(0.8f, 0.9f), moved[Corner.BOTTOM_RIGHT])
        assertEquals(Quad.FULL_IMAGE.topLeft, moved.topLeft)
        assertEquals(Quad.FULL_IMAGE.topRight, moved.topRight)
        assertEquals(Quad.FULL_IMAGE.bottomLeft, moved.bottomLeft)
    }

    @Test
    fun `a corner dragged across the opposite edge makes the quad twisted`() {
        val twisted = Quad.FULL_IMAGE.withCorner(Corner.TOP_LEFT, Point(1f, 0.9f))

        assertFalse(twisted.isConvex())
        assertFalse(twisted.isValidCrop())
    }

    @Test
    fun `a corner pushed inwards makes the quad concave`() {
        val concave = Quad.FULL_IMAGE.withCorner(Corner.TOP_RIGHT, Point(0.4f, 0.6f))

        assertFalse(concave.isConvex())
    }

    @Test
    fun `a tiny quad is not a valid crop`() {
        val tiny = Quad(Point(0.5f, 0.5f), Point(0.55f, 0.5f), Point(0.55f, 0.55f), Point(0.5f, 0.55f))

        assertTrue(tiny.isConvex())
        assertFalse(tiny.isValidCrop())
    }

    @Test
    fun `points are kept inside the image`() {
        assertEquals(Point(0f, 1f), Point(-0.2f, 1.5f).coerceInUnitSquare())
    }
}
