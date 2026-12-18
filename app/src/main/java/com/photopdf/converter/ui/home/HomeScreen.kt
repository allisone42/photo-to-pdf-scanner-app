package com.photopdf.converter.ui.home

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.BottomAppBarDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.photopdf.converter.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: HomeUiState,
    snackbarHostState: SnackbarHostState,
    onAction: (HomeAction) -> Unit,
) {
    var isNewDocumentDialogOpen by rememberSaveable { mutableStateOf(false) }
    val hasPages = state.pages.isNotEmpty()

    Scaffold(
        topBar = {
            HomeTopBar(
                pageCount = state.pages.size,
                onNewDocument = { isNewDocumentDialogOpen = true },
                onOpenAbout = { onAction(HomeAction.OpenAbout) },
            )
        },
        bottomBar = {
            if (hasPages) HomeBottomBar(onAction)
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
            hasPages -> PageGrid(pages = state.pages, onAction = onAction, modifier = contentModifier)
            else -> EmptyState(
                onTakePhoto = { onAction(HomeAction.TakePhoto) },
                onPickImages = { onAction(HomeAction.PickImages) },
                modifier = contentModifier,
            )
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeTopBar(pageCount: Int, onNewDocument: () -> Unit, onOpenAbout: () -> Unit) {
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
                IconButton(onClick = onNewDocument) {
                    Icon(Icons.AutoMirrored.Outlined.NoteAdd, contentDescription = stringResource(R.string.action_new_document))
                }
            }
            IconButton(onClick = onOpenAbout) {
                Icon(Icons.Outlined.Info, contentDescription = stringResource(R.string.about_title))
            }
        },
    )
}

@Composable
private fun HomeBottomBar(onAction: (HomeAction) -> Unit) {
    BottomAppBar(
        actions = {
            LabeledAction(Icons.Outlined.PhotoCamera, R.string.action_camera) { onAction(HomeAction.TakePhoto) }
            LabeledAction(Icons.Outlined.PhotoLibrary, R.string.action_gallery) { onAction(HomeAction.PickImages) }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onAction(HomeAction.CreatePdf) },
                icon = { Icon(Icons.Outlined.PictureAsPdf, contentDescription = null) },
                text = { Text(stringResource(R.string.action_create_pdf)) },
                containerColor = BottomAppBarDefaults.bottomAppBarFabColor,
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
