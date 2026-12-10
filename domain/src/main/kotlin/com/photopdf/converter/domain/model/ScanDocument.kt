package com.photopdf.converter.domain.model

/** The ordered pages that will become one PDF. Immutable: every change returns a new document. */
data class ScanDocument(val pages: List<ScanPage> = emptyList()) {

    val isEmpty: Boolean get() = pages.isEmpty()

    /** New pages reuse the filter of the most recent page, so a document looks consistent. */
    val preferredFilter: PageFilter get() = pages.lastOrNull()?.filter ?: PageFilter.DEFAULT

    fun page(id: String): ScanPage? = pages.firstOrNull { it.id == id }

    /** Replaces the page with the same id, or appends the page if it is new. */
    fun withPage(page: ScanPage): ScanDocument {
        val index = indexOf(page.id)
        val updatedPages = if (index < 0) {
            pages + page
        } else {
            pages.toMutableList().apply { set(index, page) }
        }
        return copy(pages = updatedPages)
    }

    fun withPages(newPages: List<ScanPage>): ScanDocument =
        newPages.fold(this) { document, page -> document.withPage(page) }

    fun withoutPage(id: String): ScanDocument = copy(pages = pages.filterNot { it.id == id })

    /** Moves a page by [offset] positions (negative = towards the start), stopping at either end. */
    fun withPageMoved(id: String, offset: Int): ScanDocument {
        val from = indexOf(id)
        if (from < 0) return this
        val to = (from + offset).coerceIn(0, pages.lastIndex)
        if (to == from) return this
        val reordered = pages.toMutableList().apply { add(to, removeAt(from)) }
        return copy(pages = reordered)
    }

    private fun indexOf(id: String): Int = pages.indexOfFirst { it.id == id }
}
