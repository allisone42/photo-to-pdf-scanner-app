package com.photopdf.converter.ui.navigation

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.IntentCompat

/** Something the home screen should do as soon as it is shown, asked for from outside the screen. */
sealed interface HomeRequest {
    /** Opens the camera: from the app icon's shortcut, or to photograph the next page after the editor. */
    data object TakePhoto : HomeRequest

    /** Opens the photo picker, from the app icon's shortcut. */
    data object PickImages : HomeRequest

    /** Adds images that another app shared with this one. */
    data class ImportImages(val uris: List<Uri>) : HomeRequest

    /** Shows the tours of the overview again, from the About screen. */
    data object ShowTour : HomeRequest
}

/** Holds the request waiting for the home screen, which marks it as handled once it has acted on it. */
class HomeRequests {
    var pending: HomeRequest? by mutableStateOf(null)
        private set

    fun send(request: HomeRequest) {
        pending = request
    }

    fun markHandled() {
        pending = null
    }
}

/** Actions of the app icon's shortcuts, declared in res/xml/shortcuts.xml. */
const val ACTION_TAKE_PHOTO = "com.photopdf.converter.action.TAKE_PHOTO"
const val ACTION_PICK_IMAGES = "com.photopdf.converter.action.PICK_IMAGES"

/** The request carried by an intent that started the app, or null for a plain start. */
fun Intent.toHomeRequest(): HomeRequest? = when (action) {
    ACTION_TAKE_PHOTO -> HomeRequest.TakePhoto
    ACTION_PICK_IMAGES -> HomeRequest.PickImages
    Intent.ACTION_SEND -> sharedImages(listOfNotNull(IntentCompat.getParcelableExtra(this, Intent.EXTRA_STREAM, Uri::class.java)))
    Intent.ACTION_SEND_MULTIPLE -> sharedImages(
        IntentCompat.getParcelableArrayListExtra(this, Intent.EXTRA_STREAM, Uri::class.java).orEmpty(),
    )
    else -> null
}

/**
 * Only content URIs are accepted. A file URI could point into this app's private storage,
 * and another app must not be able to make it read its own files.
 */
private fun sharedImages(uris: List<Uri>): HomeRequest? =
    uris.filter { it.scheme == ContentResolver.SCHEME_CONTENT }
        .takeIf { it.isNotEmpty() }
        ?.let(HomeRequest::ImportImages)
