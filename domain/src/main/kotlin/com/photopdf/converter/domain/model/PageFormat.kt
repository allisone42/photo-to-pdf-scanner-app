package com.photopdf.converter.domain.model

/** The paper size of the pages in an exported PDF. */
enum class PageFormat {
    A4,
    LETTER,

    /** Every page gets the aspect ratio of its scanned image. */
    FIT_TO_IMAGE,
}
