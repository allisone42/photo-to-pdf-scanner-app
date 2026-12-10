package com.photopdf.converter.domain.image

import com.photopdf.converter.domain.model.Rotation
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class RgbImageTest {

    // 3 pixels wide, 2 high:
    // 1 2 3
    // 4 5 6
    private val image = RgbImage(width = 3, height = 2, pixels = intArrayOf(1, 2, 3, 4, 5, 6))

    @Test
    fun `no rotation returns the same image`() {
        assertSame(image, image.rotated(Rotation.NONE))
    }

    @Test
    fun `clockwise rotation turns the top row into the right column`() {
        val rotated = image.rotated(Rotation.CLOCKWISE)

        assertEquals(2, rotated.width)
        assertEquals(3, rotated.height)
        assertArrayEquals(intArrayOf(4, 1, 5, 2, 6, 3), rotated.pixels)
    }

    @Test
    fun `counterclockwise rotation turns the top row into the left column`() {
        val rotated = image.rotated(Rotation.COUNTERCLOCKWISE)

        assertEquals(2, rotated.width)
        assertEquals(3, rotated.height)
        assertArrayEquals(intArrayOf(3, 6, 2, 5, 1, 4), rotated.pixels)
    }

    @Test
    fun `upside down rotation reverses the pixels`() {
        assertArrayEquals(intArrayOf(6, 5, 4, 3, 2, 1), image.rotated(Rotation.UPSIDE_DOWN).pixels)
    }

    @Test
    fun `four clockwise turns restore the image`() {
        var turned = image
        repeat(4) { turned = turned.rotated(Rotation.CLOCKWISE) }

        assertArrayEquals(image.pixels, turned.pixels)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `pixel count must match the size`() {
        RgbImage(width = 2, height = 2, pixels = IntArray(3))
    }
}
