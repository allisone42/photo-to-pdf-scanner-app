package com.photopdf.converter.domain.image

import com.photopdf.converter.domain.model.ImageSize
import com.photopdf.converter.domain.model.Rotation

/**
 * A colour image as a plain array of ARGB pixels, row by row.
 * It uses the same layout as Android's `Bitmap.getPixels`, but needs no Android classes.
 * Treat it as immutable: operations return new images.
 */
class RgbImage(val width: Int, val height: Int, val pixels: IntArray) {

    init {
        require(width > 0 && height > 0) { "Image size must be positive: ${width}x$height" }
        require(pixels.size == width * height) { "Expected ${width * height} pixels, got ${pixels.size}" }
    }

    val size: ImageSize get() = ImageSize(width, height)

    operator fun get(x: Int, y: Int): Int = pixels[y * width + x]

    fun rotated(rotation: Rotation): RgbImage = when (rotation) {
        Rotation.NONE -> this
        Rotation.UPSIDE_DOWN -> RgbImage(width, height, pixels.reversedArray())
        Rotation.CLOCKWISE -> transposed { x, y -> this[y, height - 1 - x] }
        Rotation.COUNTERCLOCKWISE -> transposed { x, y -> this[width - 1 - y, x] }
    }

    /** Builds an image with swapped width and height, reading each target pixel from [source]. */
    private inline fun transposed(source: (x: Int, y: Int) -> Int): RgbImage {
        val targetWidth = height
        val targetHeight = width
        val target = IntArray(pixels.size)
        for (y in 0 until targetHeight) {
            for (x in 0 until targetWidth) {
                target[y * targetWidth + x] = source(x, y)
            }
        }
        return RgbImage(targetWidth, targetHeight, target)
    }

    /** Applies [transform] to every pixel. */
    internal inline fun map(transform: (color: Int) -> Int): RgbImage =
        RgbImage(width, height, IntArray(pixels.size) { index -> transform(pixels[index]) })
}
