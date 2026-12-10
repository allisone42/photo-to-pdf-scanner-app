package com.photopdf.converter.domain.image

import com.photopdf.converter.domain.model.PageFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageEnhancerTest {

    private val enhancer = ImageEnhancer()
    private val page = SyntheticPhotos.unevenlyLitPage(width = 240, height = 320)

    @Test
    fun `original filter keeps the photo unchanged`() {
        assertSame(page, enhancer.enhance(page, PageFilter.ORIGINAL))
    }

    @Test
    fun `every filter keeps the image size`() {
        PageFilter.entries.forEach { filter ->
            val result = enhancer.enhance(page, filter)
            assertEquals(page.width, result.width)
            assertEquals(page.height, result.height)
        }
    }

    @Test
    fun `enhanced filter turns unevenly lit paper white`() {
        val result = enhancer.enhance(page, PageFilter.ENHANCED)

        val darkestPaper = paperPixels(result).minOf { Argb.luminance(it) }
        assertTrue("Paper should be near white, darkest was $darkestPaper", darkestPaper >= 240)
    }

    @Test
    fun `paper stays white right up to a page edge that lies in a deep shadow`() {
        val shadowed = SyntheticPhotos.pageWithShadowAtLeftEdge(width = 240, height = 320)

        val normalized = PaperBackground.estimate(shadowed).normalize(shadowed)

        val edgePaper = pixelsWhere(normalized) { x, y -> x < EDGE_WIDTH && !isNearText(x, y) }
        val darkestPaper = edgePaper.minOf { Argb.luminance(it) }
        assertTrue("Paper at the edge should be near white, darkest was $darkestPaper", darkestPaper >= 240)
    }

    @Test
    fun `enhanced filter keeps text dark even in the shadow`() {
        val result = enhancer.enhance(page, PageFilter.ENHANCED)

        val brightestInk = textPixels(result).maxOf { Argb.luminance(it) }
        assertTrue("Text should stay dark, brightest was $brightestInk", brightestInk <= 100)
    }

    @Test
    fun `black and white filter produces gray pixels with black text on white paper`() {
        val result = enhancer.enhance(page, PageFilter.BLACK_AND_WHITE)

        assertTrue(result.pixels.all { Argb.red(it) == Argb.green(it) && Argb.green(it) == Argb.blue(it) })
        assertTrue(paperPixels(result).all { Argb.luminance(it) == 255 })
        assertTrue(textPixels(result).all { Argb.luminance(it) == 0 })
    }

    @Test
    fun `grayscale filter removes colour`() {
        val colourful = RgbImage(64, 64, IntArray(64 * 64) { Argb.opaque(230, 200, 120) })

        val result = enhancer.enhance(colourful, PageFilter.GRAYSCALE)

        assertTrue(result.pixels.all { Argb.red(it) == Argb.green(it) && Argb.green(it) == Argb.blue(it) })
    }

    @Test
    fun `enhanced filter removes a yellowish colour cast from the paper`() {
        val yellowish = RgbImage(64, 64, IntArray(64 * 64) { Argb.opaque(230, 215, 170) })

        val result = enhancer.enhance(yellowish, PageFilter.ENHANCED)

        assertTrue(result.pixels.all { it == Argb.opaque(255, 255, 255) })
    }

    private fun paperPixels(image: RgbImage): List<Int> = pixelsWhere(image) { x, y -> !isNearText(x, y) }

    private fun textPixels(image: RgbImage): List<Int> = pixelsWhere(image) { x, y -> SyntheticPhotos.isTextPixel(x, y) }

    private fun pixelsWhere(image: RgbImage, predicate: (x: Int, y: Int) -> Boolean): List<Int> =
        image.pixels.filterIndexed { index, _ -> predicate(index % image.width, index / image.width) }

    /** Pixels at the edge of a text stroke may be mixed by the background estimate, so they are left out. */
    private fun isNearText(x: Int, y: Int): Boolean =
        (-1..1).any { dy -> (-1..1).any { dx -> SyntheticPhotos.isTextPixel(x + dx, y + dy) } }

    private companion object {
        /** The strip along the page edge that is checked: one and a half cells of the background grid. */
        const val EDGE_WIDTH = 12
    }
}
