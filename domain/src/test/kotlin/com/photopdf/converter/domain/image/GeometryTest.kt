package com.photopdf.converter.domain.image

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeometryTest {

    @Test
    fun `convex hull drops inner and collinear points`() {
        val square = listOf(Vec2(0.0, 0.0), Vec2(4.0, 0.0), Vec2(4.0, 4.0), Vec2(0.0, 4.0))
        val inner = listOf(Vec2(2.0, 2.0), Vec2(1.0, 3.0), Vec2(2.0, 0.0), Vec2(4.0, 2.0))

        val hull = ConvexHull.of(square + inner)

        assertEquals(square.toSet(), hull.toSet())
    }

    @Test
    fun `largest quadrilateral of a polygon with cut corners keeps the long edges`() {
        // An octagon: a 10x10 square with small cut corners. The best quad uses four of its vertices.
        val octagon = listOf(
            Vec2(1.0, 0.0), Vec2(9.0, 0.0), Vec2(10.0, 1.0), Vec2(10.0, 9.0),
            Vec2(9.0, 10.0), Vec2(1.0, 10.0), Vec2(0.0, 9.0), Vec2(0.0, 1.0),
        )

        val quad = LargestQuadrilateral.inscribedIn(octagon)

        val area = kotlin.math.abs(signedArea(quad))
        assertEquals(4, quad.size)
        assertTrue("Area $area should be close to the full 98", area >= 80.0)
    }

    @Test
    fun `signed area is positive for clockwise screen order`() {
        val clockwise = listOf(Vec2(0.0, 0.0), Vec2(1.0, 0.0), Vec2(1.0, 1.0), Vec2(0.0, 1.0))

        assertEquals(1.0, signedArea(clockwise), 1e-9)
        assertEquals(-1.0, signedArea(clockwise.reversed()), 1e-9)
    }

    @Test
    fun `otsu threshold separates two brightness groups`() {
        val values = IntArray(100) { if (it < 50) 40 else 200 }

        val threshold = OtsuThreshold.of(values)

        assertTrue("Threshold $threshold should lie between the groups", threshold in 40 until 200)
    }
}
