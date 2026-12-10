package com.photopdf.converter.domain.model

/** A size in pixels. */
data class ImageSize(val width: Int, val height: Int) {
    init {
        require(width > 0 && height > 0) { "Image size must be positive: ${width}x$height" }
    }

    val longSide: Int get() = maxOf(width, height)

    val isLandscape: Boolean get() = width > height
}
