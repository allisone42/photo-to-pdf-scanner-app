package com.photopdf.converter.ui.common

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import com.photopdf.converter.R
import java.io.File

const val PDF_MIME_TYPE = "application/pdf"
private const val MAX_PICKED_IMAGES = 50

private fun Context.contentUriFor(file: File): Uri =
    FileProvider.getUriForFile(this, "$packageName.fileprovider", file)

/**
 * Returns a function that opens the camera app to take one photo.
 * The target path survives configuration changes and process death, which can happen while the camera is open.
 */
@Composable
fun rememberTakePhotoLauncher(
    createTarget: () -> File,
    onResult: (photo: File, success: Boolean) -> Unit,
    onCameraUnavailable: () -> Unit,
): () -> Unit {
    val context = LocalContext.current
    var pendingPhotoPath by rememberSaveable { mutableStateOf<String?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        pendingPhotoPath?.let { path -> onResult(File(path), success) }
        pendingPhotoPath = null
    }
    return {
        val target = createTarget()
        pendingPhotoPath = target.absolutePath
        try {
            launcher.launch(context.contentUriFor(target))
        } catch (_: ActivityNotFoundException) {
            pendingPhotoPath = null
            onCameraUnavailable()
        }
    }
}

/** Returns a function that opens the system photo picker; no storage permission is needed. */
@Composable
fun rememberPickImagesLauncher(onPicked: (List<Uri>) -> Unit): () -> Unit {
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(MAX_PICKED_IMAGES),
    ) { uris ->
        if (uris.isNotEmpty()) onPicked(uris)
    }
    return { launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
}

/** Opens the share sheet for a PDF in the app's cache. */
fun Context.sharePdf(file: File) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = PDF_MIME_TYPE
        putExtra(Intent.EXTRA_STREAM, contentUriFor(file))
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    startActivity(Intent.createChooser(send, getString(R.string.share_title)))
}
