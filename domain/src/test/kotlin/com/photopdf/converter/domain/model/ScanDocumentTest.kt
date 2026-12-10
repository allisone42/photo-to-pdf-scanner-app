package com.photopdf.converter.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import java.io.File

class ScanDocumentTest {

    private val first = page("first")
    private val second = page("second")
    private val third = page("third")
    private val document = ScanDocument(listOf(first, second, third))

    @Test
    fun `a new page is appended`() {
        val fourth = page("fourth")

        assertEquals(listOf(first, second, third, fourth), document.withPage(fourth).pages)
    }

    @Test
    fun `a page with a known id replaces the old version in place`() {
        val edited = second.copy(rotation = Rotation.CLOCKWISE)

        assertEquals(listOf(first, edited, third), document.withPage(edited).pages)
    }

    @Test
    fun `a page can be removed`() {
        assertEquals(listOf(first, third), document.withoutPage("second").pages)
    }

    @Test
    fun `a page moves by the given offset`() {
        assertEquals(listOf(second, first, third), document.withPageMoved("first", 1).pages)
        assertEquals(listOf(third, first, second), document.withPageMoved("third", -2).pages)
    }

    @Test
    fun `moving beyond either end stops at the end`() {
        assertEquals(listOf(second, third, first), document.withPageMoved("first", 10).pages)
        assertSame(document, document.withPageMoved("first", -1))
    }

    @Test
    fun `moving an unknown page changes nothing`() {
        assertSame(document, document.withPageMoved("unknown", 1))
    }

    @Test
    fun `pages are found by id`() {
        assertEquals(second, document.page("second"))
        assertNull(document.page("unknown"))
    }

    @Test
    fun `new pages use the filter of the last page`() {
        assertEquals(PageFilter.DEFAULT, ScanDocument().preferredFilter)
        val blackAndWhite = document.withPage(page("fourth").copy(filter = PageFilter.BLACK_AND_WHITE))
        assertEquals(PageFilter.BLACK_AND_WHITE, blackAndWhite.preferredFilter)
    }

    private fun page(id: String) = ScanPage(id = id, imageFile = File("$id.jpg"), crop = Quad.FULL_IMAGE)
}
