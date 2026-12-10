package com.photopdf.converter.ui.export

import com.photopdf.converter.data.export.ExportedPdf
import com.photopdf.converter.domain.model.PageFormat
import java.io.File

/** The steps of creating a PDF, shown in a bottom sheet. */
sealed interface ExportUiState {

    data object Hidden : ExportUiState

    data class Setup(
        val fileName: String,
        val pageFormat: PageFormat,
        val hasFailed: Boolean = false,
    ) : ExportUiState

    data class InProgress(val exportedPages: Int, val totalPages: Int) : ExportUiState {
        val progress: Float get() = exportedPages.toFloat() / totalPages
    }

    data class Finished(
        val pdf: ExportedPdf,
        val saveStatus: SaveStatus = SaveStatus.NOT_SAVED,
    ) : ExportUiState
}

enum class SaveStatus { NOT_SAVED, SAVING, SAVED, FAILED }

/** Everything the user can do in the export sheet. */
sealed interface ExportAction {
    data class ChangeFileName(val fileName: String) : ExportAction
    data class ChangePageFormat(val format: PageFormat) : ExportAction
    data object Create : ExportAction
    data class SaveToDevice(val suggestedName: String) : ExportAction
    data class Share(val file: File) : ExportAction
    data object Dismiss : ExportAction
}
