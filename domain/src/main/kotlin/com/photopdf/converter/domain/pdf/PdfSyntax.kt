package com.photopdf.converter.domain.pdf

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Formatting rules of the PDF file format. All output is locale independent. */
internal object PdfSyntax {

    private const val DECIMAL_PLACES = 2
    private val DATE_FORMAT: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyyMMddHHmmss", Locale.ROOT).withZone(ZoneOffset.UTC)

    /** A real number such as `595.28`; always with a dot, whatever the device language is. */
    fun number(value: Float): String =
        BigDecimal(value.toDouble())
            .setScale(DECIMAL_PLACES, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toPlainString()

    /** A literal string such as `(text)`, with the characters that have a special meaning escaped. */
    fun string(text: String): String {
        val escaped = text
            .replace("\\", "\\\\")
            .replace("(", "\\(")
            .replace(")", "\\)")
        return "($escaped)"
    }

    /** A date string such as `D:20261210143000Z`, in UTC. */
    fun date(instant: Instant): String = "D:${DATE_FORMAT.format(instant)}Z"

    /** An object reference such as `5 0 R`. */
    fun reference(objectId: Int): String = "$objectId 0 R"
}
