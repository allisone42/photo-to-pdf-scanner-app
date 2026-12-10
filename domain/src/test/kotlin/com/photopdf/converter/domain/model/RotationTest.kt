package com.photopdf.converter.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class RotationTest {

    @Test
    fun `rotating clockwise cycles through all rotations`() {
        assertEquals(Rotation.CLOCKWISE, Rotation.NONE.rotatedClockwise())
        assertEquals(Rotation.UPSIDE_DOWN, Rotation.CLOCKWISE.rotatedClockwise())
        assertEquals(Rotation.COUNTERCLOCKWISE, Rotation.UPSIDE_DOWN.rotatedClockwise())
        assertEquals(Rotation.NONE, Rotation.COUNTERCLOCKWISE.rotatedClockwise())
    }

    @Test
    fun `rotating counterclockwise from none wraps around`() {
        assertEquals(Rotation.COUNTERCLOCKWISE, Rotation.NONE.rotatedCounterclockwise())
    }

    @Test
    fun `degrees are normalized`() {
        assertEquals(Rotation.COUNTERCLOCKWISE, Rotation.fromDegrees(-90))
        assertEquals(Rotation.CLOCKWISE, Rotation.fromDegrees(450))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `only quarter turns are allowed`() {
        Rotation.fromDegrees(45)
    }
}
