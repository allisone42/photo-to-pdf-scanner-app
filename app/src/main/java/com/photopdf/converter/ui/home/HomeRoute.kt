package com.photopdf.converter.ui.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.photopdf.converter.R
import com.photopdf.converter.ui.common.BusyDialog
import com.photopdf.converter.ui.common.PDF_MIME_TYPE
import com.photopdf.converter.ui.common.UserMessageEffect
import com.photopdf.converter.ui.common.rememberPickImagesLauncher
import com.photopdf.converter.ui.common.rememberTakePhotoLauncher
import com.photopdf.converter.ui.common.sharePdf
import com.photopdf.converter.ui.export.ExportAction
import com.photopdf.converter.ui.export.ExportSheet
import com.photopdf.converter.ui.export.ExportUiState
import com.photopdf.converter.ui.export.ExportViewModel
import kotlinx.coroutines.launch

/**
 * Connects the home screen and the export sheet to their ViewModels and to the system
 * (camera, photo picker, file dialog, share sheet).
 */
@Composable
fun HomeRoute(
    onOpenEditor: (pageId: String, isNewPage: Boolean) -> Unit,
    homeViewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory),
    exportViewModel: ExportViewModel = viewModel(factory = ExportViewModel.Factory),
) {
    val state by homeViewModel.uiState.collectAsStateWithLifecycle()
    val exportState by exportViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val noCameraMessage = stringResource(R.string.message_no_camera)

    val takePhoto = rememberTakePhotoLauncher(
        createTarget = homeViewModel::createCaptureFile,
        onResult = homeViewModel::onPhotoCaptured,
        onCameraUnavailable = { scope.launch { snackbarHostState.showSnackbar(noCameraMessage) } },
    )
    val pickImages = rememberPickImagesLauncher(onPicked = homeViewModel::onImagesPicked)
    val chooseSaveLocation = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(PDF_MIME_TYPE),
    ) { target -> target?.let(exportViewModel::saveTo) }

    LaunchedEffect(state.newPageToEdit) {
        state.newPageToEdit?.let { pageId ->
            onOpenEditor(pageId, true)
            homeViewModel.onEditorOpened()
        }
    }
    UserMessageEffect(state.message, snackbarHostState, homeViewModel::onMessageShown)

    HomeScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onAction = { action ->
            when (action) {
                HomeAction.TakePhoto -> takePhoto()
                HomeAction.PickImages -> pickImages()
                HomeAction.CreatePdf -> exportViewModel.open()
                HomeAction.StartNewDocument -> homeViewModel.startNewDocument()
                is HomeAction.EditPage -> onOpenEditor(action.pageId, false)
                is HomeAction.MovePage -> homeViewModel.movePage(action.pageId, action.offset)
                is HomeAction.DeletePage -> homeViewModel.deletePage(action.pageId)
            }
        },
    )

    val exportStep = exportState
    if (exportStep !is ExportUiState.Hidden) {
        ExportSheet(
            state = exportStep,
            onAction = { action ->
                when (action) {
                    is ExportAction.ChangeFileName -> exportViewModel.changeFileName(action.fileName)
                    is ExportAction.ChangePageFormat -> exportViewModel.changePageFormat(action.format)
                    ExportAction.Create -> exportViewModel.create()
                    is ExportAction.SaveToDevice -> chooseSaveLocation.launch(action.suggestedName)
                    is ExportAction.Share -> context.sharePdf(action.file)
                    ExportAction.Dismiss -> exportViewModel.dismiss()
                }
            },
        )
    }

    if (state.isImporting) {
        BusyDialog(text = stringResource(R.string.preparing_photos))
    }
}
