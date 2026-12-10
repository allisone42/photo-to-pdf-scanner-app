package com.photopdf.converter.domain.pdf

import com.photopdf.converter.domain.model.ImageSize
import com.photopdf.converter.domain.model.PageFormat
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.time.Instant
import java.util.Locale

class PdfWriterTest {

    private val originalLocale = Locale.getDefault()

    @After
    fun restoreLocale() = Locale.setDefault(originalLocale)

    @Test
    fun `file starts with the PDF header and ends with the end marker`() {
        val pdf = writePdf(pageCount = 1)

        assertTrue(pdf.startsWith("%PDF-1.4\n"))
        assertTrue(pdf.endsWith("%%EOF\n"))
    }

    @Test
    fun `page tree lists every page`() {
        val pdf = writePdf(pageCount = 3)

        assertTrue(pdf.contains("/Type /Pages /Kids [5 0 R 8 0 R 11 0 R] /Count 3"))
        assertEquals(3, Regex("/Type /Page ").findAll(pdf).count())
    }

    @Test
    fun `every cross reference entry points at the start of its object`() {
        val pdf = writePdf(pageCount = 2)

        val tableStart = pdf.substringAfter("startxref\n").substringBefore("\n").toInt()
        val entries = pdf.substring(tableStart).lines().drop(3).takeWhile { it.endsWith(" n ") }
        // Catalog, page tree, three objects per page and the document info.
        assertEquals(2 + 2 * 3 + 1, entries.size)
        entries.forEachIndexed { index, entry ->
            val offset = entry.substring(0, 10).toInt()
            val objectId = index + 1
            assertTrue("Object $objectId not at $offset", pdf.startsWith("$objectId 0 obj\n", offset))
        }
    }

    @Test
    fun `startxref points at the cross reference table`() {
        val pdf = writePdf(pageCount = 1)

        val offset = pdf.substringAfter("startxref\n").substringBefore("\n").toInt()
        assertTrue(pdf.startsWith("xref\n", offset))
    }

    @Test
    fun `jpeg bytes are embedded unchanged with their length`() {
        val jpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 1, 2, 3, 0xFF.toByte(), 0xD9.toByte())
        val output = ByteArrayOutputStream()
        PdfWriter(output, createdAt = FIXED_TIME).use { it.addPage(JpegImage(jpeg, ImageSize(10, 20)), A4_LAYOUT) }
        val bytes = output.toByteArray()
        val pdf = String(bytes, Charsets.ISO_8859_1)

        assertTrue(pdf.contains("/Width 10 /Height 20 /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length 7 >>"))
        val dataStart = pdf.indexOf("stream\n") + "stream\n".length
        assertTrue(bytes.copyOfRange(dataStart, dataStart + jpeg.size).contentEquals(jpeg))
    }

    @Test
    fun `numbers use a decimal point whatever the device language`() {
        Locale.setDefault(Locale.GERMANY)

        val pdf = writePdf(pageCount = 1)

        assertTrue(pdf.contains("/MediaBox [0 0 595.28 841.89]"))
    }

    @Test
    fun `document info records the producer and creation date`() {
        val pdf = writePdf(pageCount = 1)

        assertTrue(pdf.contains("/Producer (Photo to PDF) /CreationDate (D:20261210143000Z)"))
    }

    @Test
    fun `special characters in strings are escaped`() {
        assertEquals("""(a\(b\)c\\d)""", PdfSyntax.string("""a(b)c\d"""))
    }

    private fun writePdf(pageCount: Int): String {
        val output = ByteArrayOutputStream()
        PdfWriter(output, createdAt = FIXED_TIME).use { writer ->
            repeat(pageCount) { writer.addPage(FAKE_JPEG, A4_LAYOUT) }
        }
        return String(output.toByteArray(), Charsets.ISO_8859_1)
    }

    private companion object {
        val FIXED_TIME: Instant = Instant.parse("2026-12-10T14:30:00Z")
        val FAKE_JPEG = JpegImage(ByteArray(64) { it.toByte() }, ImageSize(1654, 2339))
        val A4_LAYOUT = PageLayout.fit(ImageSize(1654, 2339), PageFormat.A4)
    }
}
