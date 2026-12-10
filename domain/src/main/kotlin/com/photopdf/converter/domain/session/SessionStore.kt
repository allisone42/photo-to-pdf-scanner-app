package com.photopdf.converter.domain.session

import com.photopdf.converter.domain.model.ScanDocument

/** Keeps the document that is being scanned, so work survives an app restart. */
interface SessionStore {

    /** Returns the saved document, or an empty one if nothing was saved yet. */
    suspend fun load(): ScanDocument

    suspend fun save(document: ScanDocument)
}
