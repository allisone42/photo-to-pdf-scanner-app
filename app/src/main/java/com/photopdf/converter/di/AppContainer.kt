package com.photopdf.converter.di

import android.content.Context
import com.photopdf.converter.data.document.DocumentRepository
import com.photopdf.converter.data.document.FileSessionStore
import com.photopdf.converter.data.document.PageImporter
import com.photopdf.converter.data.export.DocumentSaver
import com.photopdf.converter.data.export.PdfExporter
import com.photopdf.converter.data.image.BitmapDecoder
import com.photopdf.converter.data.image.PageImageStore
import com.photopdf.converter.data.image.PageProcessor
import com.photopdf.converter.data.image.PerspectiveCorrector
import com.photopdf.converter.data.tour.TourProgress
import com.photopdf.converter.domain.image.DocumentDetector
import com.photopdf.converter.domain.image.ImageEnhancer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.io.File

/**
 * Creates the app's long-lived objects and wires them together (manual dependency injection).
 * Everything stays in app-private storage; nothing is sent anywhere.
 */
class AppContainer(context: Context) {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val pagesDirectory = File(context.filesDir, "pages")

    private val imageStore = PageImageStore(
        pagesDirectory = pagesDirectory,
        capturesDirectory = File(context.cacheDir, "captures"),
        decoder = BitmapDecoder(context.contentResolver),
    )

    val pageProcessor = PageProcessor(
        imageStore = imageStore,
        detector = DocumentDetector(),
        corrector = PerspectiveCorrector(),
        enhancer = ImageEnhancer(),
    )

    val pageImporter = PageImporter(imageStore, pageProcessor)

    val documentRepository = DocumentRepository(
        sessionStore = FileSessionStore(File(context.filesDir, "session.json"), pagesDirectory),
        imageStore = imageStore,
        applicationScope = applicationScope,
    )

    val pdfExporter = PdfExporter(pageProcessor, File(context.cacheDir, "exports"))

    val documentSaver = DocumentSaver(context.contentResolver)

    val tourProgress = TourProgress(
        preferences = context.getSharedPreferences("tours", Context.MODE_PRIVATE),
        scope = applicationScope,
    )
}
