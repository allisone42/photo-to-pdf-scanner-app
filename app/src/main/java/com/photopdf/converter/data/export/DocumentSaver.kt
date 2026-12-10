package com.photopdf.converter.data.export

import android.content.ContentResolver
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileNotFoundException

/** Copies a finished PDF to a location the user picked with the system file dialog. */
class DocumentSaver(private val contentResolver: ContentResolver) {

    suspend fun copy(file: File, target: Uri) {
        withContext(Dispatchers.IO) {
            val output = contentResolver.openOutputStream(target) ?: throw FileNotFoundException("Cannot write to $target")
            output.use { destination ->
                file.inputStream().use { source -> source.copyTo(destination) }
            }
        }
    }
}
