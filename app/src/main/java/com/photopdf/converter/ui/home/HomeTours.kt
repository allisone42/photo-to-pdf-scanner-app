package com.photopdf.converter.ui.home

import androidx.compose.ui.unit.dp
import com.photopdf.converter.R
import com.photopdf.converter.data.tour.Tour
import com.photopdf.converter.ui.tour.TourHighlight
import com.photopdf.converter.ui.tour.TourStep

/** The elements of the overview that a tour highlights. */
enum class HomeTourTarget { TakePhoto, PickImages, About, FirstPage, AddPages, CreatePdf, NewDocument }

/**
 * The tour the overview shows now, if any. Each tour is shown once, as soon as its buttons are on the screen:
 * the first one for an empty document, the second one once it has pages.
 */
internal fun tourToShow(hasPages: Boolean, seen: Set<Tour>): Tour? =
    (if (hasPages) Tour.Pages else Tour.Start).takeUnless { it in seen }

/**
 * The tours that are done once this one is finished. Whoever has seen the second tour has added pages,
 * so the first one, about adding pages, would tell them nothing new.
 */
internal fun Tour.settledByFinishing(): Set<Tour> = when (this) {
    Tour.Start -> setOf(Tour.Start)
    Tour.Pages -> setOf(Tour.Start, Tour.Pages)
}

/** The stops of each tour, in the order the user goes through the app. */
internal fun Tour.steps(): List<TourStep<HomeTourTarget>> = when (this) {
    Tour.Start -> listOf(
        TourStep(HomeTourTarget.TakePhoto, R.string.tour_take_photo_title, R.string.tour_take_photo_text),
        TourStep(HomeTourTarget.PickImages, R.string.tour_pick_images_title, R.string.tour_pick_images_text),
        TourStep(HomeTourTarget.About, R.string.about_title, R.string.tour_about_text),
    )
    Tour.Pages -> listOf(
        TourStep(
            HomeTourTarget.FirstPage,
            R.string.tour_page_title,
            R.string.tour_page_text,
            TourHighlight.Rounded(cornerRadius = 12.dp),
        ),
        TourStep(
            HomeTourTarget.AddPages,
            R.string.tour_add_pages_title,
            R.string.tour_add_pages_text,
            TourHighlight.Rounded(cornerRadius = 24.dp),
        ),
        TourStep(
            HomeTourTarget.CreatePdf,
            R.string.action_create_pdf,
            R.string.tour_create_pdf_text,
            TourHighlight.Rounded(cornerRadius = 16.dp),
        ),
        TourStep(HomeTourTarget.NewDocument, R.string.action_new_document, R.string.tour_new_document_text),
    )
}
