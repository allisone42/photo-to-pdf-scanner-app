package com.photopdf.converter.ui.home

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.NoteAdd
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.photopdf.converter.R
import com.photopdf.converter.data.tour.Tour
import com.photopdf.converter.ui.tour.TourOverlay
import com.photopdf.converter.ui.tour.TourTargets
import com.photopdf.converter.ui.tour.tourTarget

/** The overview of the document's pages. [tour] is the tour to walk the user through now, if any. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: HomeUiState,
    tour: Tour?,
    snackbarHostState: SnackbarHostState,
    onAction: (HomeAction) -> Unit,
) {
    var isNewDocumentDialogOpen by rememberSaveable { mutableStateOf(false) }
    val hasPages = state.pages.isNotEmpty()
    val tourTargets = remember { TourTargets<HomeTourTarget>() }

    Box(Modifier.fillMaxSize()) {
        HomeContent(
            state = state,
            hasPages = hasPages,
            tourTargets = tourTargets,
            snackbarHostState = snackbarHostState,
            onNewDocument = { isNewDocumentDialogOpen = true },
            onAction = onAction,
            // While a tour is shown, a screen reader reads only the tour.
            modifier = if (tour != null) Modifier.clearAndSetSemantics {} else Modifier,
        )
        if (tour != null) {
            key(tour) {
                TourOverlay(
                    steps = remember { tour.steps() },
                    targets = tourTargets,
                    onFinish = { onAction(HomeAction.FinishTour(tour)) },
                    onSkip = { onAction(HomeAction.SkipTours) },
                )
            }
        }
    }

    if (isNewDocumentDialogOpen) {
        NewDocumentDialog(
            onConfirm = {
                isNewDocumentDialogOpen = false
                onAction(HomeAction.StartNewDocument)
            },
            onDismiss = { isNewDocumentDialogOpen = false },
        )
    }
}

@Composable
private fun HomeContent(
    state: HomeUiState,
    hasPages: Boolean,
    tourTargets: TourTargets<HomeTourTarget>,
    snackbarHostState: SnackbarHostState,
    onNewDocument: () -> Unit,
    onAction: (HomeAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            HomeTopBar(
                pageCount = state.pages.size,
                tourTargets = tourTargets,
                onNewDocument = onNewDocument,
                onOpenAbout = { onAction(HomeAction.OpenAbout) },
            )
        },
        bottomBar = {
            if (hasPages) HomeBottomBar(tourTargets, onAction)
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        val contentModifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
        when {
            state.isLoading -> Box(contentModifier, contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            hasPages -> PageGrid(
                pages = state.pages,
                tourTargets = tourTargets,
                onAction = onAction,
                modifier = contentModifier,
            )
            else -> EmptyState(
                onTakePhoto = { onAction(HomeAction.TakePhoto) },
                onPickImages = { onAction(HomeAction.PickImages) },
                tourTargets = tourTargets,
                modifier = contentModifier,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeTopBar(
    pageCount: Int,
    tourTargets: TourTargets<HomeTourTarget>,
    onNewDocument: () -> Unit,
    onOpenAbout: () -> Unit,
) {
    TopAppBar(
        title = {
            Column {
                Text(stringResource(R.string.app_name))
                if (pageCount > 0) {
                    Text(
                        text = pluralStringResource(R.plurals.page_count, pageCount, pageCount),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        actions = {
            if (pageCount > 0) {
                IconButton(onClick = onNewDocument, modifier = Modifier.tourTarget(tourTargets, HomeTourTarget.NewDocument)) {
                    Icon(Icons.AutoMirrored.Outlined.NoteAdd, contentDescription = stringResource(R.string.action_new_document))
                }
            }
            IconButton(onClick = onOpenAbout, modifier = Modifier.tourTarget(tourTargets, HomeTourTarget.About)) {
                Icon(Icons.Outlined.Info, contentDescription = stringResource(R.string.about_title))
            }
        },
    )
}

@Composable
private fun HomeBottomBar(tourTargets: TourTargets<HomeTourTarget>, onAction: (HomeAction) -> Unit) {
    BottomAppBar(
        actions = {
            Row(Modifier.tourTarget(tourTargets, HomeTourTarget.AddPages)) {
                LabeledAction(Icons.Outlined.PhotoCamera, R.string.action_camera) { onAction(HomeAction.TakePhoto) }
                LabeledAction(Icons.Outlined.PhotoLibrary, R.string.action_gallery) { onAction(HomeAction.PickImages) }
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onAction(HomeAction.CreatePdf) },
                modifier = Modifier.tourTarget(tourTargets, HomeTourTarget.CreatePdf),
                icon = { Icon(Icons.Outlined.PictureAsPdf, contentDescription = null) },
                text = { Text(stringResource(R.string.action_create_pdf)) },
                // The ochre of the PDF band in the app icon marks the action that makes the PDF.
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                elevation = FloatingActionButtonDefaults.bottomAppBarFabElevation(),
            )
        },
    )
}

/** An icon with a short label below it, clearer than an icon alone. */
@Composable
private fun LabeledAction(icon: ImageVector, @StringRes label: Int, onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null)
            Text(stringResource(label), style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun NewDocumentDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.clear_dialog_title)) },
        text = { Text(stringResource(R.string.clear_dialog_text)) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.clear_dialog_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}
