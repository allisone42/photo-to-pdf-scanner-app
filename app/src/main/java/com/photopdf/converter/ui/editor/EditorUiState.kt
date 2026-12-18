package com.photopdf.converter.ui.editor

import android.graphics.Bitmap
import com.photopdf.converter.domain.model.PageFilter
import com.photopdf.converter.domain.model.Quad

/** Editing a page happens in two steps: first the outline, then the look. */
enum class EditorStep { CROP, ENHANCE }

data class EditorUiState(
    val isNewPage: Boolean,
    /** True for a new page from the camera: it can be added and the next page photographed in one go. */
    val canTakeNextPhoto: Boolean = false,
    val step: EditorStep = EditorStep.CROP,
    val crop: Quad? = null,
    val filter: PageFilter = PageFilter.DEFAULT,
    /** The unprocessed photo shown while adjusting the corners; null while loading. */
    val photo: Bitmap? = null,
    /** The finished page shown in the enhance step; the previous preview stays visible while a new one renders. */
    val preview: Bitmap? = null,
    val isPreviewLoading: Boolean = false,
    val isDetecting: Boolean = false,
    /** True once the editor should close, after saving or cancelling. */
    val isFinished: Boolean = false,
    /** True if the camera should open for the next page once the editor has closed. */
    val isNextPhotoRequested: Boolean = false,
)

/** Everything the user can do in the editor. */
sealed interface EditorAction {
    data class ChangeCrop(val crop: Quad) : EditorAction
    data object DetectCrop : EditorAction
    data object UseWholePhoto : EditorAction
    data class SelectFilter(val filter: PageFilter) : EditorAction
    data object RotateLeft : EditorAction
    data object RotateRight : EditorAction
    data object Next : EditorAction
    data object Back : EditorAction
    data object Confirm : EditorAction
    data object ConfirmAndTakeNextPhoto : EditorAction
    data object Cancel : EditorAction
}
