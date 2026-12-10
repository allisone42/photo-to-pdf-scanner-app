package com.photopdf.converter.data.document

import com.photopdf.converter.domain.model.PageFilter
import com.photopdf.converter.domain.model.Point
import com.photopdf.converter.domain.model.Quad
import com.photopdf.converter.domain.model.Rotation
import com.photopdf.converter.domain.model.ScanDocument
import com.photopdf.converter.domain.model.ScanPage
import kotlinx.serialization.Serializable
import java.io.File

/** The stored form of a [ScanDocument]. Kept separate so the domain model stays free of storage details. */
@Serializable
internal data class SessionDto(
    val version: Int = CURRENT_VERSION,
    val pages: List<PageDto> = emptyList(),
) {
    companion object {
        const val CURRENT_VERSION = 1
    }
}

@Serializable
internal data class PageDto(
    val id: String,
    val imageFileName: String,
    /** The crop corners as x, y pairs in clockwise order starting top-left. */
    val corners: List<Float>,
    val rotationDegrees: Int,
    val filter: String,
)

private const val COORDINATES_PER_QUAD = 8

internal fun ScanDocument.toDto(): SessionDto = SessionDto(pages = pages.map { it.toDto() })

private fun ScanPage.toDto(): PageDto = PageDto(
    id = id,
    imageFileName = imageFile.name,
    corners = crop.corners.flatMap { listOf(it.x, it.y) },
    rotationDegrees = rotation.degrees,
    filter = filter.name,
)

/** Restores the document, skipping pages whose photo is missing or whose data is damaged. */
internal fun SessionDto.toDocument(imageDirectory: File): ScanDocument =
    ScanDocument(pages.mapNotNull { it.toPageOrNull(imageDirectory) })

private fun PageDto.toPageOrNull(imageDirectory: File): ScanPage? {
    val imageFile = File(imageDirectory, imageFileName)
    if (!imageFile.exists() || corners.size != COORDINATES_PER_QUAD) return null
    val points = corners.chunked(2) { (x, y) -> Point(x, y) }
    return ScanPage(
        id = id,
        imageFile = imageFile,
        crop = Quad(points[0], points[1], points[2], points[3]),
        rotation = runCatching { Rotation.fromDegrees(rotationDegrees) }.getOrDefault(Rotation.NONE),
        filter = PageFilter.entries.firstOrNull { it.name == filter } ?: PageFilter.DEFAULT,
    )
}
