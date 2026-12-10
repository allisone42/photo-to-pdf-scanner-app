package com.photopdf.converter.data.export

import com.photopdf.converter.data.image.PageProcessor
import com.photopdf.converter.data.image.toJpeg
import com.photopdf.converter.domain.model.PageFormat
import com.photopdf.converter.domain.model.ScanPage
import com.photopdf.converter.domain.pdf.JpegImage
import com.photopdf.converter.domain.pdf.PageLayout
import com.photopdf.converter.domain.pdf.PdfWriter
import com.photopdf.converter.domain.util.FileNames
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File

/** Renders all pages at print quality and writes them into one PDF file, page by page. */
class PdfExporter(
    private val processor: PageProcessor,
    private val exportDirectory: File,
) {

    /**
     * Creates the PDF and reports each finished page through [onPageExported] (1-based count).
     * Only the most recent export is kept; older files are removed first.
     */
    suspend fun export(
        pages: List<ScanPage>,
        baseFileName: String,
        format: PageFormat,
        onPageExported: (Int) -> Unit,
    ): ExportedPdf = withContext(Dispatchers.IO) {
        require(pages.isNotEmpty()) { "A PDF needs at least one page" }
        val target = prepareTarget(baseFileName)
        try {
            PdfWriter(target.outputStream().buffered()).use { writer ->
                pages.forEachIndexed { index, page ->
                    ensureActive()
                    val image = renderJpeg(page)
                    writer.addPage(image, PageLayout.fit(image.size, format))
                    onPageExported(index + 1)
                }
            }
            ExportedPdf(target, pages.size, target.length())
        } catch (failure: Throwable) {
            target.delete()
            throw failure
        }
    }

    private suspend fun renderJpeg(page: ScanPage): JpegImage {
        val bitmap = processor.render(page, EXPORT_MAX_DIMENSION)
        return try {
            bitmap.toJpeg(EXPORT_JPEG_QUALITY)
        } finally {
            bitmap.recycle()
        }
    }

    private fun prepareTarget(baseFileName: String): File {
        exportDirectory.mkdirs()
        exportDirectory.listFiles()?.forEach { it.delete() }
        return File(exportDirectory, FileNames.withPdfExtension(baseFileName))
    }

    private companion object {
        /** About 200 dpi on A4: sharp in print and on screen, while files stay small. */
        const val EXPORT_MAX_DIMENSION = 2400
        const val EXPORT_JPEG_QUALITY = 85
    }
}
