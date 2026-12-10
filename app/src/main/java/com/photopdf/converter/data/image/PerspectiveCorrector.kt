package com.photopdf.converter.data.image

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import androidx.core.graphics.createBitmap
import com.photopdf.converter.domain.image.CropGeometry
import com.photopdf.converter.domain.model.Quad

/**
 * Cuts the cropped area out of a photo and straightens it into a rectangle,
 * undoing the perspective distortion of a photo taken at an angle.
 */
class PerspectiveCorrector {

    fun straighten(source: Bitmap, crop: Quad, maxDimension: Int): Bitmap {
        val size = CropGeometry.straightenedSize(crop, source.imageSize, maxDimension)
        val sourceCorners = CropGeometry.pixelCorners(crop, source.imageSize)
        val targetCorners = floatArrayOf(
            0f, 0f,
            size.width.toFloat(), 0f,
            size.width.toFloat(), size.height.toFloat(),
            0f, size.height.toFloat(),
        )
        val transform = Matrix()
        check(transform.setPolyToPoly(sourceCorners, 0, targetCorners, 0, CORNER_COUNT)) {
            "The crop area cannot be straightened"
        }

        val target = createBitmap(size.width, size.height)
        Canvas(target).apply {
            drawColor(Color.WHITE)
            drawBitmap(source, transform, Paint(Paint.FILTER_BITMAP_FLAG))
        }
        return target
    }

    private companion object {
        const val CORNER_COUNT = 4
    }
}
