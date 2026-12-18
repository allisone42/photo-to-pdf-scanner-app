package com.photopdf.converter.data.tour

import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch

/** The short tours that explain the overview's buttons. */
enum class Tour {
    /** For an empty document: camera, gallery and the About screen. */
    Start,

    /** Once the document has pages: editing and moving them, adding more, the PDF and a new document. */
    Pages,
}

/** Remembers which tours the user has finished or skipped, in the app's private preferences. */
class TourProgress(
    private val preferences: SharedPreferences,
    scope: CoroutineScope,
    ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val _seen = MutableStateFlow<Set<Tour>?>(null)

    /** The tours already seen, or null until they have been read from storage. */
    val seen: StateFlow<Set<Tour>?> = _seen.asStateFlow()

    init {
        scope.launch(ioDispatcher) { _seen.compareAndSet(null, read()) }
    }

    fun markSeen(tours: Set<Tour>) = write { it + tours }

    /** Makes every tour show again. */
    fun reset() = write { emptySet() }

    private fun read(): Set<Tour> {
        val names = preferences.getStringSet(KEY_SEEN, null).orEmpty()
        return Tour.entries.filterTo(mutableSetOf()) { it.name in names }
    }

    private fun write(transform: (Set<Tour>) -> Set<Tour>) {
        val updated = _seen.updateAndGet { transform(it.orEmpty()) }.orEmpty()
        preferences.edit { putStringSet(KEY_SEEN, updated.mapTo(mutableSetOf()) { it.name }) }
    }

    private companion object {
        const val KEY_SEEN = "seen_tours"
    }
}
