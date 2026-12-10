package com.photopdf.converter.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FileNamesTest {

    @Test
    fun `characters that file systems reject are replaced`() {
        assertEquals("Invoice 03_2026 _draft_", FileNames.sanitize("Invoice 03/2026 <draft>"))
    }

    @Test
    fun `surrounding spaces, dots and a pdf extension are removed`() {
        assertEquals("Contract", FileNames.sanitize("  Contract.pdf  "))
        assertEquals("notes", FileNames.sanitize("...notes..."))
    }

    @Test
    fun `nothing usable left gives null`() {
        assertNull(FileNames.sanitize("   "))
        assertNull(FileNames.sanitize(".pdf"))
    }

    @Test
    fun `very long names are shortened`() {
        assertEquals(100, FileNames.sanitize("a".repeat(300))?.length)
    }

    @Test
    fun `pdf extension is added once`() {
        assertEquals("Scan.pdf", FileNames.withPdfExtension("Scan"))
        assertEquals("Scan.PDF", FileNames.withPdfExtension("Scan.PDF"))
    }
}
