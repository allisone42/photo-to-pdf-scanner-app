package com.photopdf.converter.domain.util

/** Turns user input into file names that are valid on every common file system. */
object FileNames {

    private const val MAX_LENGTH = 100
    private const val PDF_EXTENSION = ".pdf"
    private const val REPLACEMENT = "_"
    private val FORBIDDEN_CHARACTERS = Regex("""[\\/:*?"<>|\p{Cntrl}]""")

    /**
     * Replaces characters that are not allowed in file names and trims the result.
     * Returns null if nothing usable is left.
     */
    fun sanitize(name: String): String? =
        name.replace(FORBIDDEN_CHARACTERS, REPLACEMENT)
            .trim()
            .removeSuffix(PDF_EXTENSION)
            .trim('.', ' ')
            .take(MAX_LENGTH)
            .trim()
            .ifEmpty { null }

    fun withPdfExtension(baseName: String): String =
        if (baseName.endsWith(PDF_EXTENSION, ignoreCase = true)) baseName else baseName + PDF_EXTENSION
}
