package com.photopdf.converter.domain.model

/** How a cropped page is cleaned up before it goes into the PDF. */
enum class PageFilter {
    /** Keeps the photo exactly as taken. */
    ORIGINAL,

    /** Removes shadows and uneven lighting, whitens the paper and keeps colours. */
    ENHANCED,

    /** Like [ENHANCED], but in shades of grey. */
    GRAYSCALE,

    /** High-contrast black text on white paper. */
    BLACK_AND_WHITE;

    companion object {
        val DEFAULT = ENHANCED
    }
}
