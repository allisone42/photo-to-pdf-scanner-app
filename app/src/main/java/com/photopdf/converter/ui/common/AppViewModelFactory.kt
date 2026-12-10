package com.photopdf.converter.ui.common

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.CreationExtras
import com.photopdf.converter.PhotoPdfApplication
import com.photopdf.converter.di.AppContainer

/** Gives ViewModel factories access to the app's dependencies. */
fun CreationExtras.appContainer(): AppContainer =
    (checkNotNull(this[APPLICATION_KEY]) { "Application is missing" } as PhotoPdfApplication).container
