package com.photopdf.converter.data.document

import com.photopdf.converter.domain.model.PageFilter
import com.photopdf.converter.domain.model.Point
import com.photopdf.converter.domain.model.Quad
import com.photopdf.converter.domain.model.Rotation
import com.photopdf.converter.domain.model.ScanDocument
import com.photopdf.converter.domain.model.ScanPage
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class FileSessionStoreTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val imageDirectory: File by lazy { folder.newFolder("pages") }
    private val sessionFile: File by lazy { File(folder.root, "session.json") }
    private val store by lazy { FileSessionStore(sessionFile, imageDirectory) }

    @Test
    fun `nothing saved yet gives an empty document`() = runBlocking {
        assertTrue(store.load().isEmpty)
    }

    @Test
    fun `a saved document is restored with all edits`() = runBlocking {
        val document = ScanDocument(
            listOf(
                page("a", Quad(Point(0.1f, 0.2f), Point(0.9f, 0.1f), Point(0.95f, 0.9f), Point(0.05f, 0.85f))),
                page("b", Quad.FULL_IMAGE).copy(rotation = Rotation.CLOCKWISE, filter = PageFilter.BLACK_AND_WHITE),
            ),
        )

        store.save(document)

        assertEquals(document, store.load())
    }

    @Test
    fun `saving again replaces the previous document`() = runBlocking {
        store.save(ScanDocument(listOf(page("a", Quad.FULL_IMAGE))))
        val newer = ScanDocument(listOf(page("b", Quad.FULL_IMAGE)))

        store.save(newer)

        assertEquals(newer, store.load())
    }

    @Test
    fun `pages whose photo is gone are skipped`() = runBlocking {
        val kept = page("kept", Quad.FULL_IMAGE)
        val lost = page("lost", Quad.FULL_IMAGE)
        store.save(ScanDocument(listOf(kept, lost)))
        lost.imageFile.delete()

        assertEquals(listOf(kept), store.load().pages)
    }

    @Test
    fun `a damaged file gives an empty document instead of a crash`() = runBlocking {
        sessionFile.writeText("{ this is not json")

        assertTrue(store.load().isEmpty)
    }

    private fun page(id: String, crop: Quad): ScanPage {
        val photo = File(imageDirectory, "$id.jpg").apply { writeText("photo") }
        return ScanPage(id = id, imageFile = photo, crop = crop)
    }
}
