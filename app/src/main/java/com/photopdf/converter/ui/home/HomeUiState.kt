package com.photopdf.converter.ui.home

import android.graphics.Bitmap
import com.photopdf.converter.data.tour.Tour
import com.photopdf.converter.ui.common.UserMessage

data class HomeUiState(
    val pages: List<PageItem> = emptyList(),
    val isLoading: Boolean = true,
    val isImporting: Boolean = false,
    /** A page that was just added and should be opened in the editor right away. */
    val newPageToEdit: NewPage? = null,
    val message: UserMessage? = null,
    /** The tour to show, once the document is loaded and nothing else is going on. */
    val tour: Tour? = null,
)

/** A page that was just imported, and whether it was photographed with the camera. */
data class NewPage(val id: String, val isFromCamera: Boolean)

/** One page as shown in the page grid. [thumbnail] is null while it is still being rendered. */
data class PageItem(
    val id: String,
    val number: Int,
    val thumbnail: Bitmap?,
    val canMoveEarlier: Boolean,
    val canMoveLater: Boolean,
)

/** Everything the user can do on the home screen. */
sealed interface HomeAction {
    data object TakePhoto : HomeAction
    data object PickImages : HomeAction
    data object CreatePdf : HomeAction
    data object StartNewDocument : HomeAction
    data object OpenAbout : HomeAction
    data class EditPage(val pageId: String) : HomeAction
    data class MovePage(val pageId: String, val offset: Int) : HomeAction
    data class DeletePage(val pageId: String) : HomeAction
    data class FinishTour(val tour: Tour) : HomeAction
    data object SkipTours : HomeAction
}
