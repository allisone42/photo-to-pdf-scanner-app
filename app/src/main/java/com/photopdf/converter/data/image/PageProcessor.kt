package com.photopdf.converter.data.image

import android.graphics.Bitmap
import com.photopdf.converter.domain.image.DocumentDetector
import com.photopdf.converter.domain.image.ImageEnhancer
import com.photopdf.converter.domain.model.Quad
import com.photopdf.converter.domain.model.ScanPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

/** Turns stored page photos into finished page images: detect, straighten, enhance, rotate. */
class PageProcessor(
    private val imageStore: PageImageStore,
    private val detector: DocumentDetector,
    private val corrector: PerspectiveCorrector,
    private val enhancer: ImageEnhancer,
) {

    /** The unprocessed photo, for showing it while the user adjusts the corners. */
    suspend fun loadPhoto(imageFile: File, maxDimension: Int): Bitmap = imageStore.load(imageFile, maxDimension)

    /** Finds the document in the photo; falls back to the whole photo if none is found. */
    suspend fun detectCrop(imageFile: File): Quad {
        val photo = imageStore.load(imageFile, DETECTION_MAX_DIMENSION)
        return withContext(Dispatchers.Default) {
            val pixels = photo.toRgbImage()
            photo.recycle()
            detector.detect(pixels) ?: Quad.FULL_IMAGE
        }
    }

    /** Renders the finished page with all edits applied; its longer side is at most [maxDimension]. */
    suspend fun render(page: ScanPage, maxDimension: Int): Bitmap {
        val photo = imageStore.load(page.imageFile, (maxDimension * SOURCE_OVERSAMPLING).roundToInt())
        return withContext(Dispatchers.Default) {
            val straightened = corrector.straighten(photo, page.crop, maxDimension)
            photo.recycle()
            val pixels = straightened.toRgbImage()
            straightened.recycle()
            enhancer.enhance(pixels, page.filter)
                .rotated(page.rotation)
                .toBitmap()
        }
    }

    private companion object {
        const val DETECTION_MAX_DIMENSION = 800

        /** The crop is only part of the photo, so the photo is loaded larger than the result. */
        const val SOURCE_OVERSAMPLING = 1.5f
    }
}
