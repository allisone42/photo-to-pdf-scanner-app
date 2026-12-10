package com.photopdf.converter.data.document

import android.net.Uri
import com.photopdf.converter.data.image.PageImageStore
import com.photopdf.converter.data.image.PageProcessor
import com.photopdf.converter.domain.model.PageFilter
import com.photopdf.converter.domain.model.Quad
import com.photopdf.converter.domain.model.ScanPage
import com.photopdf.converter.util.catchingFailures
import java.io.File
import java.util.UUID

/** Turns a new photo into a page: stores a copy of it and detects the document outline. */
class PageImporter(
    private val imageStore: PageImageStore,
    private val processor: PageProcessor,
) {

    fun createCaptureFile(): File = imageStore.createCaptureFile()

    suspend fun importImage(source: Uri, filter: PageFilter): ScanPage = createPage(imageStore.store(source), filter)

    /** Imports a photo taken with the camera app and removes the temporary capture file. */
    suspend fun importCapture(capture: File, filter: PageFilter): ScanPage =
        try {
            createPage(imageStore.store(capture), filter)
        } finally {
            discardCapture(capture)
        }

    suspend fun discardCapture(capture: File) = imageStore.delete(listOf(capture))

    private suspend fun createPage(imageFile: File, filter: PageFilter): ScanPage {
        val crop = catchingFailures { processor.detectCrop(imageFile) }.getOrDefault(Quad.FULL_IMAGE)
        return ScanPage(
            id = UUID.randomUUID().toString(),
            imageFile = imageFile,
            crop = crop,
            filter = filter,
        )
    }
}
