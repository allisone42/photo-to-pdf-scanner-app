package com.photopdf.converter

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.photopdf.converter.ui.PhotoPdfApp
import com.photopdf.converter.ui.navigation.HomeRequests
import com.photopdf.converter.ui.navigation.toHomeRequest
import com.photopdf.converter.ui.theme.PhotoPdfTheme

class MainActivity : ComponentActivity() {

    private val homeRequests = HomeRequests()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // When the activity is recreated, for example after a rotation, its intent has already been handled.
        if (savedInstanceState == null) intent.toHomeRequest()?.let(homeRequests::send)
        setContent {
            PhotoPdfTheme {
                PhotoPdfApp(homeRequests)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.toHomeRequest()?.let(homeRequests::send)
    }
}
