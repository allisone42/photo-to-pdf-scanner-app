package com.photopdf.converter.domain.image

/**
 * Otsu's method: finds the brightness that best splits the pixels into a dark and a bright group.
 * Pixels brighter than the returned value belong to the bright group.
 */
internal object OtsuThreshold {

    private const val LEVELS = 256
    private const val FALLBACK = LEVELS / 2 - 1

    fun of(values: IntArray): Int {
        val histogram = IntArray(LEVELS)
        for (value in values) histogram[value]++

        val total = values.size
        val totalSum = histogram.indices.sumOf { level -> level.toDouble() * histogram[level] }

        var darkCount = 0
        var darkSum = 0.0
        var bestSeparation = -1.0
        var threshold = FALLBACK
        for (level in 0 until LEVELS) {
            darkCount += histogram[level]
            if (darkCount == 0) continue
            val brightCount = total - darkCount
            if (brightCount == 0) break

            darkSum += level.toDouble() * histogram[level]
            val darkMean = darkSum / darkCount
            val brightMean = (totalSum - darkSum) / brightCount
            val meanDifference = darkMean - brightMean
            val separation = darkCount.toDouble() * brightCount * meanDifference * meanDifference
            if (separation > bestSeparation) {
                bestSeparation = separation
                threshold = level
            }
        }
        return threshold
    }
}
