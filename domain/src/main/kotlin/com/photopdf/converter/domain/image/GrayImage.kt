package com.photopdf.converter.domain.image

/** A single-channel image with brightness values 0..255, used for analysis. */
internal class GrayImage(val width: Int, val height: Int, val values: IntArray) {

    init {
        require(values.size == width * height) { "Expected ${width * height} values, got ${values.size}" }
    }

    val size: Int get() = values.size

    /**
     * Shrinks the image by averaging blocks of pixels until its longer side is at most [maxDimension].
     * Analysis does not need full resolution, and smaller images are much faster to process.
     */
    fun downscaledToFit(maxDimension: Int): GrayImage {
        val factor = ceilDiv(maxOf(width, height), maxDimension)
        if (factor <= 1) return this
        val targetWidth = width / factor
        val targetHeight = height / factor
        val target = IntArray(targetWidth * targetHeight)
        val blockArea = factor * factor
        for (ty in 0 until targetHeight) {
            for (tx in 0 until targetWidth) {
                var sum = 0
                for (dy in 0 until factor) {
                    val rowStart = (ty * factor + dy) * width + tx * factor
                    for (dx in 0 until factor) sum += values[rowStart + dx]
                }
                target[ty * targetWidth + tx] = sum / blockArea
            }
        }
        return GrayImage(targetWidth, targetHeight, target)
    }

    companion object {
        fun luminanceOf(image: RgbImage): GrayImage =
            GrayImage(image.width, image.height, IntArray(image.pixels.size) { Argb.luminance(image.pixels[it]) })
    }
}

internal fun ceilDiv(dividend: Int, divisor: Int): Int = (dividend + divisor - 1) / divisor
