package com.photopdf.converter.data.image

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.io.InputStream
import kotlin.math.max
import kotlin.math.min

/**
 * Decodes photos into bitmaps that are upright and no larger than needed.
 *
 * Camera apps often store photos sideways and only note the intended orientation in the EXIF data,
 * so that orientation is applied here. Large photos are subsampled while decoding to save memory.
 */
class BitmapDecoder(private val contentResolver: ContentResolver) {

    fun decode(uri: Uri, maxDimension: Int): Bitmap =
        decode(maxDimension) { contentResolver.openInputStream(uri) ?: throw FileNotFoundException("Cannot open $uri") }

    fun decode(file: File, maxDimension: Int): Bitmap = decode(maxDimension) { file.inputStream() }

    private fun decode(maxDimension: Int, open: () -> InputStream): Bitmap {
        val longSide = open().use { readLongSide(it) }
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize(longSide, maxDimension) }
        val sampled = open().use { BitmapFactory.decodeStream(it, null, options) }
            ?: throw IOException("The image could not be decoded")
        val orientation = open().use { readOrientation(it) }
        return sampled.scaledAndOriented(maxDimension, orientation)
    }

    private fun readLongSide(input: InputStream): Int {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeStream(input, null, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw IOException("Unsupported image format")
        return max(bounds.outWidth, bounds.outHeight)
    }

    private fun readOrientation(input: InputStream): Orientation =
        try {
            val exif = ExifInterface(input)
            Orientation(exif.rotationDegrees, exif.isFlipped)
        } catch (_: IOException) {
            Orientation.UPRIGHT
        }

    private fun Bitmap.scaledAndOriented(maxDimension: Int, orientation: Orientation): Bitmap {
        val scale = min(1f, maxDimension.toFloat() / max(width, height))
        val matrix = Matrix().apply {
            if (orientation.isFlipped) postScale(-1f, 1f)
            postScale(scale, scale)
            postRotate(orientation.rotationDegrees.toFloat())
        }
        if (matrix.isIdentity) return this
        val transformed = Bitmap.createBitmap(this, 0, 0, width, height, matrix, true)
        if (transformed !== this) recycle()
        return transformed
    }

    private data class Orientation(val rotationDegrees: Int, val isFlipped: Boolean) {
        companion object {
            val UPRIGHT = Orientation(rotationDegrees = 0, isFlipped = false)
        }
    }

    private companion object {
        /** The largest power of two that still leaves the long side at least [maxDimension] pixels. */
        fun sampleSize(longSide: Int, maxDimension: Int): Int {
            var sampleSize = 1
            while (longSide / (sampleSize * 2) >= maxDimension) sampleSize *= 2
            return sampleSize
        }
    }
}
