package com.photopdf.converter.domain.pdf

import java.io.Closeable
import java.io.OutputStream
import java.time.Instant
import java.util.Locale

/**
 * Writes a PDF in which every page shows one JPEG image.
 *
 * The JPEG data is embedded as it is (the PDF `DCTDecode` filter), so pages are not re-encoded and
 * files stay small. Pages are written as soon as they are added, so only one page has to be in memory
 * at a time. [close] completes the file and closes [output].
 *
 * Object numbering: 1 is the catalog, 2 the page tree; each page then uses three objects
 * (image, drawing instructions, page) and the document info comes last.
 */
class PdfWriter(
    output: OutputStream,
    private val producer: String = DEFAULT_PRODUCER,
    private val createdAt: Instant = Instant.now(),
) : Closeable {

    private val out = CountingOutputStream(output)
    private val objectOffsets = mutableMapOf<Int, Long>()
    private val pageIds = mutableListOf<Int>()
    private var nextObjectId = FIRST_FREE_ID
    private var isClosed = false

    val pageCount: Int get() = pageIds.size

    init {
        out.write(HEADER)
        writeObject(CATALOG_ID, "<< /Type /Catalog /Pages ${PdfSyntax.reference(PAGE_TREE_ID)} >>")
    }

    fun addPage(image: JpegImage, layout: PageLayout) {
        check(!isClosed) { "The PDF has already been closed" }
        val imageId = nextObjectId++
        val contentId = nextObjectId++
        val pageId = nextObjectId++

        writeStream(imageId, imageDictionary(image), image.bytes)
        writeStream(contentId, dictionary = "", data = drawImageInstructions(layout).toByteArray(Charsets.US_ASCII))
        writeObject(pageId, pageDictionary(layout, imageId, contentId))
        pageIds += pageId
    }

    override fun close() {
        if (isClosed) return
        isClosed = true
        out.use {
            val kids = pageIds.joinToString(" ") { PdfSyntax.reference(it) }
            writeObject(PAGE_TREE_ID, "<< /Type /Pages /Kids [$kids] /Count ${pageIds.size} >>")
            val infoId = nextObjectId++
            writeObject(
                infoId,
                "<< /Producer ${PdfSyntax.string(producer)} /CreationDate ${PdfSyntax.string(PdfSyntax.date(createdAt))} >>",
            )
            writeCrossReferenceTable(infoId)
            it.flush()
        }
    }

    private fun imageDictionary(image: JpegImage): String =
        "/Type /XObject /Subtype /Image /Width ${image.size.width} /Height ${image.size.height} " +
            "/ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode"

    /** Scales the unit square, in which PDF draws images, to the image's place on the page. */
    private fun drawImageInstructions(layout: PageLayout): String = with(PdfSyntax) {
        "q\n${number(layout.imageWidth)} 0 0 ${number(layout.imageHeight)} " +
            "${number(layout.imageX)} ${number(layout.imageY)} cm\n/$IMAGE_NAME Do\nQ\n"
    }

    private fun pageDictionary(layout: PageLayout, imageId: Int, contentId: Int): String = with(PdfSyntax) {
        "<< /Type /Page /Parent ${reference(PAGE_TREE_ID)} " +
            "/MediaBox [0 0 ${number(layout.pageWidth)} ${number(layout.pageHeight)}] " +
            "/Resources << /XObject << /$IMAGE_NAME ${reference(imageId)} >> >> " +
            "/Contents ${reference(contentId)} >>"
    }

    private fun writeObject(id: Int, body: String) {
        beginObject(id)
        writeText("$body\nendobj\n")
    }

    private fun writeStream(id: Int, dictionary: String, data: ByteArray) {
        beginObject(id)
        val entries = if (dictionary.isEmpty()) "" else "$dictionary "
        writeText("<< $entries/Length ${data.size} >>\nstream\n")
        out.write(data)
        writeText("\nendstream\nendobj\n")
    }

    private fun beginObject(id: Int) {
        objectOffsets[id] = out.bytesWritten
        writeText("$id 0 obj\n")
    }

    /** The table of object offsets a reader uses to find objects, followed by the trailer. */
    private fun writeCrossReferenceTable(infoId: Int) {
        val tableOffset = out.bytesWritten
        val objectCount = nextObjectId
        val table = buildString {
            append("xref\n0 $objectCount\n")
            append("0000000000 65535 f \n")
            for (id in 1 until objectCount) {
                append(String.format(Locale.ROOT, "%010d 00000 n \n", objectOffsets.getValue(id)))
            }
            append("trailer\n")
            append("<< /Size $objectCount /Root ${PdfSyntax.reference(CATALOG_ID)} /Info ${PdfSyntax.reference(infoId)} >>\n")
            append("startxref\n$tableOffset\n%%EOF\n")
        }
        writeText(table)
    }

    private fun writeText(text: String) = out.write(text.toByteArray(Charsets.US_ASCII))

    private companion object {
        const val DEFAULT_PRODUCER = "Photo to PDF"
        const val CATALOG_ID = 1
        const val PAGE_TREE_ID = 2
        const val FIRST_FREE_ID = 3
        const val IMAGE_NAME = "Im0"

        /** Version line plus a comment with bytes above 127, which tells tools that the file is binary. */
        val HEADER = "%PDF-1.4\n%".toByteArray(Charsets.US_ASCII) +
            byteArrayOf(0xE2.toByte(), 0xE3.toByte(), 0xCF.toByte(), 0xD3.toByte(), '\n'.code.toByte())
    }
}
