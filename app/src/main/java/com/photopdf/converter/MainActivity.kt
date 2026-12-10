package com.photopdf.converter

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.photopdf.converter.ui.PhotoPdfApp
import com.photopdf.converter.ui.theme.PhotoPdfTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PhotoPdfTheme {
                PhotoPdfApp()
            }
        }
    }
}
