package com.photopdf.converter.ui.home

import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.photopdf.converter.data.document.DocumentRepository
import com.photopdf.converter.data.document.PageImporter
import com.photopdf.converter.data.image.PageProcessor
import com.photopdf.converter.data.tour.Tour
import com.photopdf.converter.data.tour.TourProgress
import com.photopdf.converter.domain.model.PageFilter
import com.photopdf.converter.domain.model.ScanDocument
import com.photopdf.converter.domain.model.ScanPage
import com.photopdf.converter.ui.common.UserMessage
import com.photopdf.converter.ui.common.appContainer
import com.photopdf.converter.util.catchingFailures
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

class HomeViewModel(
    private val repository: DocumentRepository,
    private val importer: PageImporter,
    private val processor: PageProcessor,
    private val tours: TourProgress,
) : ViewModel() {

    /** State that only exists while this screen is shown, unlike the document itself. */
    private data class ScreenState(
        val isImporting: Boolean = false,
        val newPageToEdit: NewPage? = null,
        val message: UserMessage? = null,
    )

    private val screenState = MutableStateFlow(ScreenState())
    private val thumbnails = MutableStateFlow<Map<ScanPage, Bitmap>>(emptyMap())
    private val thumbnailsInProgress = mutableSetOf<ScanPage>()

    val uiState: StateFlow<HomeUiState> = combine(
        repository.document,
        repository.isRestored,
        thumbnails,
        screenState,
        tours.seen,
    ) { document, isRestored, thumbnails, screen, seenTours ->
        HomeUiState(
            pages = document.toPageItems(thumbnails),
            isLoading = !isRestored,
            isImporting = screen.isImporting,
            newPageToEdit = screen.newPageToEdit,
            message = screen.message,
            tour = tourFor(document, isRestored, screen, seenTours),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), HomeUiState())

    init {
        viewModelScope.launch {
            repository.document.collect { document -> refreshThumbnails(document.pages) }
        }
    }

    fun createCaptureFile(): File = importer.createCaptureFile()

    fun onPhotoCaptured(photo: File, success: Boolean) {
        if (!success) {
            viewModelScope.launch { importer.discardCapture(photo) }
            return
        }
        importPages(requestedCount = 1, isFromCamera = true) { filter ->
            listOfNotNull(catchingFailures { importer.importCapture(photo, filter) }.getOrNull())
        }
    }

    /** Adds images picked in the photo picker or shared by another app. */
    fun importImages(uris: List<Uri>) {
        importPages(requestedCount = uris.size, isFromCamera = false) { filter ->
            uris.mapNotNull { uri -> catchingFailures { importer.importImage(uri, filter) }.getOrNull() }
        }
    }

    fun onEditorOpened() = screenState.update { it.copy(newPageToEdit = null) }

    fun onMessageShown() = screenState.update { it.copy(message = null) }

    fun movePage(pageId: String, offset: Int) {
        viewModelScope.launch { repository.move(pageId, offset) }
    }

    fun deletePage(pageId: String) {
        viewModelScope.launch { repository.remove(pageId) }
    }

    fun startNewDocument() {
        viewModelScope.launch { repository.clear() }
    }

    fun finishTour(tour: Tour) = tours.markSeen(tour.settledByFinishing())

    /** Skipping one tour skips them all: whoever skips one does not want to be shown around. */
    fun skipTours() = tours.markSeen(Tour.entries.toSet())

    fun showToursAgain() = tours.reset()

    /** A tour waits until the document is loaded and nothing else is happening on the screen. */
    private fun tourFor(document: ScanDocument, isRestored: Boolean, screen: ScreenState, seen: Set<Tour>?): Tour? {
        if (!isRestored || seen == null || screen.isImporting || screen.newPageToEdit != null) return null
        return tourToShow(hasPages = document.pages.isNotEmpty(), seen = seen)
    }

    /**
     * Adds the imported pages to the document. A single new page is opened in the editor right away;
     * several pages are added directly, with their automatically detected outline.
     */
    private fun importPages(
        requestedCount: Int,
        isFromCamera: Boolean,
        importAll: suspend (PageFilter) -> List<ScanPage>,
    ) {
        viewModelScope.launch {
            screenState.update { it.copy(isImporting = true) }
            repository.awaitRestored()
            val pages = importAll(repository.document.value.preferredFilter)
            repository.saveAll(pages)
            screenState.update {
                it.copy(
                    isImporting = false,
                    newPageToEdit = pages.singleOrNull()
                        ?.takeIf { requestedCount == 1 }
                        ?.let { page -> NewPage(page.id, isFromCamera) },
                    message = importMessage(requestedCount, pages.size),
                )
            }
        }
    }

    private fun importMessage(requestedCount: Int, importedCount: Int): UserMessage? = when {
        importedCount == 0 -> UserMessage.ImportFailed
        importedCount < requestedCount -> UserMessage.SomeImportsFailed(requestedCount - importedCount)
        requestedCount > 1 -> UserMessage.PagesAdded(importedCount)
        else -> null
    }

    /** Drops thumbnails of pages that changed or were removed, and renders the missing ones. */
    private fun refreshThumbnails(pages: List<ScanPage>) {
        val currentPages = pages.toSet()
        thumbnails.update { rendered -> rendered.filterKeys { it in currentPages } }
        for (page in pages) {
            if (page in thumbnails.value || !thumbnailsInProgress.add(page)) continue
            viewModelScope.launch {
                val thumbnail = catchingFailures { processor.render(page, THUMBNAIL_MAX_DIMENSION) }.getOrNull()
                thumbnailsInProgress.remove(page)
                if (thumbnail != null && page in repository.document.value.pages) {
                    thumbnails.update { it + (page to thumbnail) }
                }
            }
        }
    }

    private fun ScanDocument.toPageItems(thumbnails: Map<ScanPage, Bitmap>): List<PageItem> =
        pages.mapIndexed { index, page ->
            PageItem(
                id = page.id,
                number = index + 1,
                thumbnail = thumbnails[page],
                canMoveEarlier = index > 0,
                canMoveLater = index < pages.lastIndex,
            )
        }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L
        private const val THUMBNAIL_MAX_DIMENSION = 480

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = appContainer()
                HomeViewModel(
                    repository = container.documentRepository,
                    importer = container.pageImporter,
                    processor = container.pageProcessor,
                    tours = container.tourProgress,
                )
            }
        }
    }
}
