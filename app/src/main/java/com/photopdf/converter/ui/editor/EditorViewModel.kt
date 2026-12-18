package com.photopdf.converter.ui.editor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.toRoute
import com.photopdf.converter.data.document.DocumentRepository
import com.photopdf.converter.data.image.PageProcessor
import com.photopdf.converter.domain.model.Quad
import com.photopdf.converter.domain.model.ScanPage
import com.photopdf.converter.ui.common.appContainer
import com.photopdf.converter.ui.navigation.EditorDestination
import com.photopdf.converter.util.catchingFailures
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Edits one page on a working copy. The document only changes when the user confirms;
 * cancelling a page that was just added removes it again.
 */
class EditorViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: DocumentRepository,
    private val processor: PageProcessor,
) : ViewModel() {

    private val destination = savedStateHandle.toRoute<EditorDestination>()
    private val _uiState = MutableStateFlow(
        EditorUiState(
            isNewPage = destination.isNewPage,
            canTakeNextPhoto = destination.isNewPage && destination.isFromCamera,
        ),
    )
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    /** The page with all edits made so far; null until it has been loaded. */
    private var workingCopy: ScanPage? = null
    private var previewJob: Job? = null

    init {
        viewModelScope.launch { loadPage() }
    }

    fun onAction(action: EditorAction) {
        if (workingCopy == null) return
        when (action) {
            is EditorAction.ChangeCrop -> changeCrop(action.crop)
            EditorAction.DetectCrop -> detectCrop()
            EditorAction.UseWholePhoto -> changeCrop(Quad.FULL_IMAGE)
            is EditorAction.SelectFilter -> editAndRender { it.copy(filter = action.filter) }
            EditorAction.RotateLeft -> editAndRender { it.copy(rotation = it.rotation.rotatedCounterclockwise()) }
            EditorAction.RotateRight -> editAndRender { it.copy(rotation = it.rotation.rotatedClockwise()) }
            EditorAction.Next -> showEnhanceStep()
            EditorAction.Back -> goBack()
            EditorAction.Confirm -> confirm(takeNextPhoto = false)
            EditorAction.ConfirmAndTakeNextPhoto -> confirm(takeNextPhoto = true)
            EditorAction.Cancel -> cancel()
        }
    }

    private suspend fun loadPage() {
        repository.awaitRestored()
        val page = repository.document.value.page(destination.pageId)
        val photo = page?.let { catchingFailures { processor.loadPhoto(it.imageFile, PHOTO_MAX_DIMENSION) }.getOrNull() }
        if (page == null || photo == null) {
            _uiState.update { it.copy(isFinished = true) }
            return
        }
        workingCopy = page
        _uiState.update { it.copy(crop = page.crop, filter = page.filter, photo = photo) }
    }

    /** Ignores outlines that cannot be straightened, e.g. a corner dragged across another. */
    private fun changeCrop(crop: Quad) {
        if (!crop.isValidCrop()) return
        edit { it.copy(crop = crop) }
    }

    private fun detectCrop() {
        val page = workingCopy ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isDetecting = true) }
            val crop = catchingFailures { processor.detectCrop(page.imageFile) }.getOrDefault(Quad.FULL_IMAGE)
            _uiState.update { it.copy(isDetecting = false) }
            changeCrop(crop)
        }
    }

    private fun showEnhanceStep() {
        _uiState.update { it.copy(step = EditorStep.ENHANCE) }
        renderPreview()
    }

    private fun goBack() {
        when (_uiState.value.step) {
            EditorStep.ENHANCE -> _uiState.update { it.copy(step = EditorStep.CROP) }
            EditorStep.CROP -> cancel()
        }
    }

    private fun confirm(takeNextPhoto: Boolean) {
        val page = workingCopy ?: return
        viewModelScope.launch {
            repository.save(page)
            _uiState.update { it.copy(isFinished = true, isNextPhotoRequested = takeNextPhoto) }
        }
    }

    private fun cancel() {
        viewModelScope.launch {
            if (destination.isNewPage) repository.remove(destination.pageId)
            _uiState.update { it.copy(isFinished = true) }
        }
    }

    private fun edit(transform: (ScanPage) -> ScanPage) {
        val updated = transform(workingCopy ?: return)
        workingCopy = updated
        _uiState.update { it.copy(crop = updated.crop, filter = updated.filter) }
    }

    private fun editAndRender(transform: (ScanPage) -> ScanPage) {
        edit(transform)
        renderPreview()
    }

    /** Renders the page as it will look in the PDF. A newer request replaces an unfinished one. */
    private fun renderPreview() {
        val page = workingCopy ?: return
        previewJob?.cancel()
        _uiState.update { it.copy(isPreviewLoading = true) }
        previewJob = viewModelScope.launch {
            val preview = catchingFailures { processor.render(page, PREVIEW_MAX_DIMENSION) }.getOrNull()
            _uiState.update { it.copy(preview = preview ?: it.preview, isPreviewLoading = false) }
        }
    }

    companion object {
        private const val PHOTO_MAX_DIMENSION = 2048
        private const val PREVIEW_MAX_DIMENSION = 1400

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = appContainer()
                EditorViewModel(createSavedStateHandle(), container.documentRepository, container.pageProcessor)
            }
        }
    }
}
