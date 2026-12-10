package com.photopdf.converter.ui.navigation

import kotlinx.serialization.Serializable

/** The list of pages: the app's start screen. */
@Serializable
data object HomeDestination

/** Editing one page. [isNewPage] pages are removed again if the user cancels. */
@Serializable
data class EditorDestination(val pageId: String, val isNewPage: Boolean)
