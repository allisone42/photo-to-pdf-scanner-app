package com.photopdf.converter.domain.pdf

import com.photopdf.converter.domain.model.ImageSize
import com.photopdf.converter.domain.model.PageFormat

/** Where an image is placed on a PDF page. All values are PDF points (1/72 inch), origin bottom-left. */
data class PageLayout(
    val pageWidth: Float,
    val pageHeight: Float,
    val imageX: Float,
    val imageY: Float,
    val imageWidth: Float,
    val imageHeight: Float,
) {
    companion object {
        private const val A4_SHORT_SIDE = 595.28f
        private const val A4_LONG_SIDE = 841.89f
        private const val LETTER_SHORT_SIDE = 612f
        private const val LETTER_LONG_SIDE = 792f

        /**
         * Fits the image as large as possible onto a page of [format], centred and without distortion.
         * The page is turned to landscape for landscape images.
         */
        fun fit(image: ImageSize, format: PageFormat): PageLayout {
            val (pageWidth, pageHeight) = pageSize(image, format)
            val scale = minOf(pageWidth / image.width, pageHeight / image.height)
            val imageWidth = image.width * scale
            val imageHeight = image.height * scale
            return PageLayout(
                pageWidth = pageWidth,
                pageHeight = pageHeight,
                imageX = (pageWidth - imageWidth) / 2f,
                imageY = (pageHeight - imageHeight) / 2f,
                imageWidth = imageWidth,
                imageHeight = imageHeight,
            )
        }

        private fun pageSize(image: ImageSize, format: PageFormat): Pair<Float, Float> {
            val (shortSide, longSide) = when (format) {
                PageFormat.A4 -> A4_SHORT_SIDE to A4_LONG_SIDE
                PageFormat.LETTER -> LETTER_SHORT_SIDE to LETTER_LONG_SIDE
                PageFormat.FIT_TO_IMAGE -> return imageShapedPage(image)
            }
            return if (image.isLandscape) longSide to shortSide else shortSide to longSide
        }

        /** A page with the image's aspect ratio whose longer side matches the longer side of A4. */
        private fun imageShapedPage(image: ImageSize): Pair<Float, Float> {
            val scale = A4_LONG_SIDE / image.longSide
            return image.width * scale to image.height * scale
        }
    }
}
