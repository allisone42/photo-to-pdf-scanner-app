package com.photopdf.converter.data.image

import android.graphics.Bitmap
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.UUID

/**
 * Keeps the photos of the scanned pages in app-private storage.
 *
 * Imported photos are copied, turned upright and limited in size once, so everything afterwards
 * works with predictable files and never depends on access to the gallery or camera app.
 */
class PageImageStore(
    private val pagesDirectory: File,
    private val capturesDirectory: File,
    private val decoder: BitmapDecoder,
) {

    /** A new file for the camera app to write a photo into. */
    fun createCaptureFile(): File {
        capturesDirectory.mkdirs()
        return File(capturesDirectory, "capture-${UUID.randomUUID()}.jpg")
    }

    suspend fun store(source: Uri): File = storeDecoded { decoder.decode(source, MAX_STORED_DIMENSION) }

    suspend fun store(source: File): File = storeDecoded { decoder.decode(source, MAX_STORED_DIMENSION) }

    suspend fun load(file: File, maxDimension: Int): Bitmap =
        withContext(Dispatchers.IO) { decoder.decode(file, maxDimension) }

    suspend fun delete(files: Collection<File>) {
        withContext(Dispatchers.IO) { files.forEach { it.delete() } }
    }

    /** Removes page photos that no page refers to any more, e.g. left over after the app was closed mid-edit. */
    suspend fun deleteAllExcept(filesToKeep: Collection<File>) {
        withContext(Dispatchers.IO) {
            val namesToKeep = filesToKeep.map { it.name }.toSet()
            pagesDirectory.listFiles()
                ?.filterNot { it.name in namesToKeep }
                ?.forEach { it.delete() }
        }
    }

    private suspend fun storeDecoded(decode: () -> Bitmap): File = withContext(Dispatchers.IO) {
        val bitmap = decode()
        try {
            pagesDirectory.mkdirs()
            val target = File(pagesDirectory, "${UUID.randomUUID()}.jpg")
            val written = target.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, STORED_JPEG_QUALITY, it) }
            if (!written) {
                target.delete()
                throw IOException("The photo could not be saved")
            }
            target
        } finally {
            bitmap.recycle()
        }
    }

    private companion object {
        /** Enough for a sharp A4 page at about 270 dpi, while keeping memory use moderate. */
        const val MAX_STORED_DIMENSION = 3200
        const val STORED_JPEG_QUALITY = 92
    }
}
