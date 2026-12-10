package com.photopdf.converter

import android.app.Application
import com.photopdf.converter.di.AppContainer

class PhotoPdfApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
