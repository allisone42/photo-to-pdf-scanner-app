package com.photopdf.converter.ui.home

import com.photopdf.converter.data.tour.Tour
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeToursTest {

    @Test
    fun `a first start shows the tour of the empty overview`() {
        assertEquals(Tour.Start, tourToShow(hasPages = false, seen = emptySet()))
    }

    @Test
    fun `the first page brings the tour of the pages`() {
        assertEquals(Tour.Pages, tourToShow(hasPages = true, seen = setOf(Tour.Start)))
    }

    @Test
    fun `the tour of the pages also comes when the first one was never shown`() {
        // For example when the very first start came from sharing photos with the app.
        assertEquals(Tour.Pages, tourToShow(hasPages = true, seen = emptySet()))
    }

    @Test
    fun `a tour that was seen does not come again`() {
        assertNull(tourToShow(hasPages = false, seen = setOf(Tour.Start)))
        assertNull(tourToShow(hasPages = true, seen = setOf(Tour.Pages)))
    }

    @Test
    fun `finishing the tour of the pages settles both tours`() {
        val seen = Tour.Pages.settledByFinishing()

        assertEquals(Tour.entries.toSet(), seen)
        // A new, empty document later does not start the first tour.
        assertNull(tourToShow(hasPages = false, seen = seen))
    }

    @Test
    fun `finishing the first tour leaves the tour of the pages to come`() {
        assertEquals(setOf(Tour.Start), Tour.Start.settledByFinishing())
    }

    @Test
    fun `every tour has steps, each highlighting a different element`() {
        for (tour in Tour.entries) {
            val targets = tour.steps().map { it.target }
            assertTrue("$tour has no steps", targets.isNotEmpty())
            assertEquals("$tour highlights an element twice", targets.size, targets.toSet().size)
        }
    }
}
