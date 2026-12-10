package com.photopdf.converter.ui.export

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.photopdf.converter.data.document.DocumentRepository
import com.photopdf.converter.data.export.DocumentSaver
import com.photopdf.converter.data.export.PdfExporter
import com.photopdf.converter.domain.model.PageFormat
import com.photopdf.converter.domain.util.FileNames
import com.photopdf.converter.ui.common.appContainer
import com.photopdf.converter.util.catchingFailures
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class ExportViewModel(
    private val repository: DocumentRepository,
    private val exporter: PdfExporter,
    private val saver: DocumentSaver,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {

    private val _uiState = MutableStateFlow<ExportUiState>(ExportUiState.Hidden)
    val uiState: StateFlow<ExportUiState> = _uiState.asStateFlow()

    /** Remembered for the next export, since most people always use the same paper size. */
    private var lastPageFormat = PageFormat.A4
    private var exportJob: Job? = null

    fun open() {
        if (repository.document.value.isEmpty) return
        _uiState.value = ExportUiState.Setup(fileName = defaultFileName(), pageFormat = lastPageFormat)
    }

    fun changeFileName(fileName: String) = updateSetup { it.copy(fileName = fileName) }

    fun changePageFormat(format: PageFormat) {
        lastPageFormat = format
        updateSetup { it.copy(pageFormat = format) }
    }

    fun create() {
        val setup = _uiState.value as? ExportUiState.Setup ?: return
        val pages = repository.document.value.pages
        if (pages.isEmpty()) return
        val fileName = FileNames.sanitize(setup.fileName) ?: defaultFileName()

        exportJob = viewModelScope.launch {
            _uiState.value = ExportUiState.InProgress(exportedPages = 0, totalPages = pages.size)
            val result = catchingFailures {
                exporter.export(pages, fileName, setup.pageFormat) { exportedPages ->
                    // Only while still exporting: a late progress report must not reopen a dismissed sheet.
                    _uiState.update { state ->
                        if (state is ExportUiState.InProgress) ExportUiState.InProgress(exportedPages, pages.size) else state
                    }
                }
            }
            _uiState.value = result.fold(
                onSuccess = { pdf -> ExportUiState.Finished(pdf) },
                onFailure = { setup.copy(hasFailed = true) },
            )
        }
    }

    fun saveTo(target: Uri) {
        val finished = _uiState.value as? ExportUiState.Finished ?: return
        viewModelScope.launch {
            updateSaveStatus(SaveStatus.SAVING)
            val result = catchingFailures { saver.copy(finished.pdf.file, target) }
            updateSaveStatus(if (result.isSuccess) SaveStatus.SAVED else SaveStatus.FAILED)
        }
    }

    fun dismiss() {
        exportJob?.cancel()
        _uiState.value = ExportUiState.Hidden
    }

    private fun updateSetup(transform: (ExportUiState.Setup) -> ExportUiState.Setup) =
        _uiState.update { state -> if (state is ExportUiState.Setup) transform(state) else state }

    private fun updateSaveStatus(status: SaveStatus) =
        _uiState.update { state -> if (state is ExportUiState.Finished) state.copy(saveStatus = status) else state }

    private fun defaultFileName(): String = "Scan " + LocalDateTime.now(clock).format(FILE_NAME_DATE_FORMAT)

    companion object {
        private val FILE_NAME_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH-mm", Locale.ROOT)

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = appContainer()
                ExportViewModel(container.documentRepository, container.pdfExporter, container.documentSaver)
            }
        }
    }
}
