package com.photopdf.converter.ui.navigation

import kotlinx.serialization.Serializable

/** The list of pages: the app's start screen. */
@Serializable
data object HomeDestination

/**
 * Editing one page. [isNewPage] pages are removed again if the user cancels.
 * New pages [isFromCamera] offer to photograph the next page right away.
 */
@Serializable
data class EditorDestination(val pageId: String, val isNewPage: Boolean, val isFromCamera: Boolean = false)

/** Privacy information, version and open-source licenses. */
@Serializable
data object AboutDestination
