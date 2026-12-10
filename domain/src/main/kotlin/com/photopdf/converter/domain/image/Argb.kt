package com.photopdf.converter.domain.image

/** Helpers for colours packed as ARGB integers, the format used by Android bitmaps. */
internal object Argb {

    private const val OPAQUE = 0xFF shl 24
    private const val CHANNEL_MASK = 0xFF

    fun red(color: Int): Int = (color shr 16) and CHANNEL_MASK

    fun green(color: Int): Int = (color shr 8) and CHANNEL_MASK

    fun blue(color: Int): Int = color and CHANNEL_MASK

    /** Perceived brightness (ITU-R BT.601 weights) in the range 0..255. */
    fun luminance(color: Int): Int = luminance(red(color), green(color), blue(color))

    fun luminance(red: Int, green: Int, blue: Int): Int = (red * 77 + green * 150 + blue * 29) shr 8

    fun opaque(red: Int, green: Int, blue: Int): Int = OPAQUE or (red shl 16) or (green shl 8) or blue

    fun gray(value: Int): Int = opaque(value, value, value)
}
