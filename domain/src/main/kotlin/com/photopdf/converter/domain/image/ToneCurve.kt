package com.photopdf.converter.domain.image

/** A brightness mapping for values 0..255, precomputed as a lookup table. */
internal class ToneCurve private constructor(private val table: IntArray) {

    operator fun invoke(value: Int): Int = table[value]

    companion object {
        private const val MAX_VALUE = 255

        /**
         * Classic "levels" adjustment: everything at or below [blackPoint] becomes black,
         * everything at or above [whitePoint] becomes white, and values in between are stretched linearly.
         */
        fun levels(blackPoint: Int, whitePoint: Int): ToneCurve {
            require(blackPoint in 0 until whitePoint && whitePoint <= MAX_VALUE) {
                "Invalid levels: black $blackPoint, white $whitePoint"
            }
            val range = whitePoint - blackPoint
            return ToneCurve(IntArray(MAX_VALUE + 1) { value -> ((value - blackPoint) * MAX_VALUE / range).coerceIn(0, MAX_VALUE) })
        }
    }
}
