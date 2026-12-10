package com.photopdf.converter.domain.model

import java.io.File

/**
 * One page of a scanned document: the original photo plus every editing decision.
 * The photo itself is never modified, so all edits stay reversible.
 */
data class ScanPage(
    val id: String,
    val imageFile: File,
    val crop: Quad,
    val rotation: Rotation = Rotation.NONE,
    val filter: PageFilter = PageFilter.DEFAULT,
)
