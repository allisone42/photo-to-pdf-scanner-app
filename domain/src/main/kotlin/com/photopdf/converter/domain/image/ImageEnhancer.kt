package com.photopdf.converter.domain.image

import com.photopdf.converter.domain.model.PageFilter

/** Cleans up a cropped page photo so it looks like a scan. */
class ImageEnhancer {

    fun enhance(image: RgbImage, filter: PageFilter): RgbImage {
        if (filter == PageFilter.ORIGINAL) return image
        val evenlyLit = PaperBackground.estimate(image).normalize(image)
        return when (filter) {
            PageFilter.ORIGINAL -> image
            PageFilter.ENHANCED -> evenlyLit.withColorCurve(COLOR_CURVE)
            PageFilter.GRAYSCALE -> evenlyLit.toGray(GRAY_CURVE)
            PageFilter.BLACK_AND_WHITE -> evenlyLit.toGray(BLACK_AND_WHITE_CURVE)
        }
    }

    private fun RgbImage.withColorCurve(curve: ToneCurve): RgbImage = map { color ->
        Argb.opaque(curve(Argb.red(color)), curve(Argb.green(color)), curve(Argb.blue(color)))
    }

    private fun RgbImage.toGray(curve: ToneCurve): RgbImage = map { color ->
        Argb.gray(curve(Argb.luminance(color)))
    }

    private companion object {
        /** Deepens ink slightly and turns the faint texture left on the paper into clean white. */
        val COLOR_CURVE = ToneCurve.levels(blackPoint = 25, whitePoint = 235)
        val GRAY_CURVE = ToneCurve.levels(blackPoint = 35, whitePoint = 230)

        /**
         * A very steep curve instead of a hard threshold: text becomes solid black and paper white,
         * but the few pixels on letter edges keep a grey value, which keeps text smooth and readable.
         */
        val BLACK_AND_WHITE_CURVE = ToneCurve.levels(blackPoint = 100, whitePoint = 190)
    }
}
