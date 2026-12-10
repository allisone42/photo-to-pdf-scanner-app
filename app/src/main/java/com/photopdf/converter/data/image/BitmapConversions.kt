package com.photopdf.converter.data.image

import android.graphics.Bitmap
import com.photopdf.converter.domain.image.RgbImage
import com.photopdf.converter.domain.model.ImageSize
import com.photopdf.converter.domain.pdf.JpegImage
import java.io.ByteArrayOutputStream
import java.io.IOException

/** Copies the pixels into a platform-independent image for the processing code in the domain module. */
fun Bitmap.toRgbImage(): RgbImage {
    val pixels = IntArray(width * height)
    getPixels(pixels, 0, width, 0, 0, width, height)
    return RgbImage(width, height, pixels)
}

fun RgbImage.toBitmap(): Bitmap = Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)

fun Bitmap.toJpeg(quality: Int): JpegImage {
    val output = ByteArrayOutputStream()
    if (!compress(Bitmap.CompressFormat.JPEG, quality, output)) throw IOException("JPEG encoding failed")
    return JpegImage(output.toByteArray(), ImageSize(width, height))
}

val Bitmap.imageSize: ImageSize get() = ImageSize(width, height)
