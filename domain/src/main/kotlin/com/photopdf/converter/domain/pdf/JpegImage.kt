package com.photopdf.converter.domain.pdf

import com.photopdf.converter.domain.model.ImageSize

/**
 * An encoded JPEG with three colour components (the format Android's `Bitmap.compress` produces).
 * The bytes are embedded into the PDF unchanged.
 */
class JpegImage(val bytes: ByteArray, val size: ImageSize)
