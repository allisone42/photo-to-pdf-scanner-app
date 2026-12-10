package com.photopdf.converter.data.document

import com.photopdf.converter.data.image.PageImageStore
import com.photopdf.converter.domain.model.ScanDocument
import com.photopdf.converter.domain.model.ScanPage
import com.photopdf.converter.domain.session.SessionStore
import com.photopdf.converter.util.catchingFailures
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The single source of truth for the document being scanned.
 *
 * Every change is published through [document] and saved in the background, so the pages
 * survive the app being closed. Photos of removed pages are deleted.
 */
class DocumentRepository(
    private val sessionStore: SessionStore,
    private val imageStore: PageImageStore,
    applicationScope: CoroutineScope,
) {
    private val _document = MutableStateFlow(ScanDocument())
    val document: StateFlow<ScanDocument> = _document.asStateFlow()

    private val _isRestored = MutableStateFlow(false)

    /** False until the document saved by the previous app session has been loaded. */
    val isRestored: StateFlow<Boolean> = _isRestored.asStateFlow()

    init {
        applicationScope.launch {
            val restored = restore()
            saveChangesAfter(restored)
        }
    }

    suspend fun awaitRestored() {
        isRestored.first { it }
    }

    /** Adds the page, or replaces the page with the same id. */
    suspend fun save(page: ScanPage) = mutate { it.withPage(page) }

    suspend fun saveAll(pages: List<ScanPage>) = mutate { it.withPages(pages) }

    suspend fun move(pageId: String, offset: Int) = mutate { it.withPageMoved(pageId, offset) }

    suspend fun remove(pageId: String) {
        val page = document.value.page(pageId) ?: return
        mutate { it.withoutPage(pageId) }
        imageStore.delete(listOf(page.imageFile))
    }

    suspend fun clear() {
        val photos = document.value.pages.map { it.imageFile }
        mutate { ScanDocument() }
        imageStore.delete(photos)
    }

    private suspend fun mutate(transform: (ScanDocument) -> ScanDocument) {
        awaitRestored()
        _document.update(transform)
    }

    private suspend fun restore(): ScanDocument {
        val restored = catchingFailures { sessionStore.load() }.getOrDefault(ScanDocument())
        catchingFailures { imageStore.deleteAllExcept(restored.pages.map { it.imageFile }) }
        _document.value = restored
        _isRestored.value = true
        return restored
    }

    /** Saves every change. A collector of a StateFlow always sees the latest value, so no change is lost. */
    private suspend fun saveChangesAfter(initial: ScanDocument) {
        var saved = initial
        document.collect { current ->
            if (current != saved) {
                catchingFailures { sessionStore.save(current) }
                saved = current
            }
        }
    }
}
