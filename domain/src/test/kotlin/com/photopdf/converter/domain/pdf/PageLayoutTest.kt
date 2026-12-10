package com.photopdf.converter.domain.pdf

import com.photopdf.converter.domain.model.ImageSize
import com.photopdf.converter.domain.model.PageFormat
import org.junit.Assert.assertEquals
import org.junit.Test

class PageLayoutTest {

    @Test
    fun `a portrait image with A4 proportions fills an A4 page`() {
        val layout = PageLayout.fit(ImageSize(1654, 2339), PageFormat.A4)

        assertEquals(595.28f, layout.pageWidth, DELTA)
        assertEquals(841.89f, layout.pageHeight, DELTA)
        assertEquals(layout.pageWidth, layout.imageWidth, 0.5f)
        assertEquals(layout.pageHeight, layout.imageHeight, 0.5f)
    }

    @Test
    fun `a landscape image gets a landscape page`() {
        val layout = PageLayout.fit(ImageSize(3000, 2000), PageFormat.LETTER)

        assertEquals(792f, layout.pageWidth, DELTA)
        assertEquals(612f, layout.pageHeight, DELTA)
    }

    @Test
    fun `a narrow image is centred horizontally without distortion`() {
        val layout = PageLayout.fit(ImageSize(500, 2000), PageFormat.A4)

        assertEquals(841.89f, layout.imageHeight, DELTA)
        assertEquals(841.89f / 4f, layout.imageWidth, DELTA)
        assertEquals((layout.pageWidth - layout.imageWidth) / 2f, layout.imageX, DELTA)
        assertEquals(0f, layout.imageY, DELTA)
    }

    @Test
    fun `fit to image gives a page with the image's proportions`() {
        val layout = PageLayout.fit(ImageSize(1000, 2500), PageFormat.FIT_TO_IMAGE)

        assertEquals(841.89f, layout.pageHeight, DELTA)
        assertEquals(841.89f * 1000 / 2500, layout.pageWidth, DELTA)
        assertEquals(layout.pageWidth, layout.imageWidth, DELTA)
        assertEquals(0f, layout.imageX, DELTA)
    }

    private companion object {
        const val DELTA = 0.01f
    }
}
