package com.photopdf.converter.ui.common

import android.content.res.Resources
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalResources
import com.photopdf.converter.R

/** A short notice for the user, shown as a snackbar. */
sealed interface UserMessage {
    data object ImportFailed : UserMessage
    data class SomeImportsFailed(val failedCount: Int) : UserMessage
    data class PagesAdded(val count: Int) : UserMessage

    fun text(resources: Resources): String = when (this) {
        ImportFailed -> resources.getString(R.string.message_import_failed)
        is SomeImportsFailed -> resources.getQuantityString(R.plurals.message_some_imports_failed, failedCount, failedCount)
        is PagesAdded -> resources.getQuantityString(R.plurals.message_pages_added, count, count)
    }
}

/** Shows [message] once and then reports it as shown, so it does not reappear. */
@Composable
fun UserMessageEffect(message: UserMessage?, snackbarHostState: SnackbarHostState, onShown: () -> Unit) {
    val resources = LocalResources.current
    val currentOnShown by rememberUpdatedState(onShown)
    LaunchedEffect(message) {
        if (message != null) {
            snackbarHostState.showSnackbar(message.text(resources))
            currentOnShown()
        }
    }
}
