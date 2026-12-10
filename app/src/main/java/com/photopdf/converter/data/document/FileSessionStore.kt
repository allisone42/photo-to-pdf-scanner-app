package com.photopdf.converter.data.document

import com.photopdf.converter.domain.model.ScanDocument
import com.photopdf.converter.domain.session.SessionStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** Stores the current document as a small JSON file in app-private storage. */
class FileSessionStore(
    private val sessionFile: File,
    private val imageDirectory: File,
) : SessionStore {

    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun load(): ScanDocument = withContext(Dispatchers.IO) {
        if (!sessionFile.exists()) return@withContext ScanDocument()
        try {
            json.decodeFromString(SessionDto.serializer(), sessionFile.readText()).toDocument(imageDirectory)
        } catch (_: SerializationException) {
            ScanDocument()
        } catch (_: IllegalArgumentException) {
            ScanDocument()
        }
    }

    /** Writes to a temporary file first and then swaps it in, so a crash never leaves a half-written file. */
    override suspend fun save(document: ScanDocument) {
        withContext(Dispatchers.IO) {
            sessionFile.parentFile?.mkdirs()
            val temporaryFile = File(sessionFile.path + TEMPORARY_SUFFIX)
            temporaryFile.writeText(json.encodeToString(SessionDto.serializer(), document.toDto()))
            Files.move(
                temporaryFile.toPath(),
                sessionFile.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE,
            )
        }
    }

    private companion object {
        const val TEMPORARY_SUFFIX = ".tmp"
    }
}
