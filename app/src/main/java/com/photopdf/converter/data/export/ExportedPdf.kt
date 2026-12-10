package com.photopdf.converter.data.export

import java.io.File

/** A finished PDF in the app's cache, ready to be saved or shared. */
data class ExportedPdf(
    val file: File,
    val pageCount: Int,
    val sizeBytes: Long,
)
