package com.photopdf.converter.ui.editor

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CropFree
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.photopdf.converter.R

@Composable
fun EditorRoute(
    onFinished: (takeNextPhoto: Boolean) -> Unit,
    viewModel: EditorViewModel = viewModel(factory = EditorViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.isFinished) {
        if (state.isFinished) onFinished(state.isNextPhotoRequested)
    }
    EditorScreen(state = state, onAction = viewModel::onAction)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(state: EditorUiState, onAction: (EditorAction) -> Unit) {
    BackHandler { onAction(EditorAction.Back) }
    val isCropStep = state.step == EditorStep.CROP

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(if (isCropStep) R.string.editor_crop_title else R.string.editor_enhance_title))
                        Text(
                            text = stringResource(R.string.editor_step, state.step.ordinal + 1, EditorStep.entries.size),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    if (isCropStep) {
                        IconButton(onClick = { onAction(EditorAction.Cancel) }) {
                            Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.action_close))
                        }
                    } else {
                        IconButton(onClick = { onAction(EditorAction.Back) }) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.action_back))
                        }
                    }
                },
            )
        },
        bottomBar = { EditorBottomBar(state, onAction) },
    ) { innerPadding ->
        val contentModifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
        when (state.step) {
            EditorStep.CROP -> CropStep(state, onAction, contentModifier)
            EditorStep.ENHANCE -> EnhanceStep(
                preview = state.preview,
                isLoading = state.isPreviewLoading,
                filter = state.filter,
                onAction = onAction,
                modifier = contentModifier,
            )
        }
    }
}

@Composable
private fun CropStep(state: EditorUiState, onAction: (EditorAction) -> Unit, modifier: Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = stringResource(R.string.editor_crop_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            val photo = state.photo
            val crop = state.crop
            if (photo != null && crop != null) {
                val image = remember(photo) { photo.asImageBitmap() }
                CropEditor(
                    photo = image,
                    crop = crop,
                    onCropChange = { onAction(EditorAction.ChangeCrop(it)) },
                    contentDescription = stringResource(R.string.photo_with_crop),
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                CircularProgressIndicator()
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(vertical = 12.dp),
        ) {
            FilledTonalButton(onClick = { onAction(EditorAction.DetectCrop) }, enabled = !state.isDetecting) {
                ButtonContent(Icons.Outlined.AutoFixHigh, stringResource(R.string.action_auto_detect))
            }
            FilledTonalButton(onClick = { onAction(EditorAction.UseWholePhoto) }) {
                ButtonContent(Icons.Outlined.CropFree, stringResource(R.string.action_whole_photo))
            }
        }
    }
}

@Composable
private fun EditorBottomBar(state: EditorUiState, onAction: (EditorAction) -> Unit) {
    val isCropStep = state.step == EditorStep.CROP
    Surface(tonalElevation = 3.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val buttonModifier = Modifier
                .weight(1f)
                .heightIn(min = 52.dp)
            if (isCropStep) {
                OutlinedButton(onClick = { onAction(EditorAction.Cancel) }, modifier = buttonModifier) {
                    Text(stringResource(R.string.action_cancel))
                }
                Button(onClick = { onAction(EditorAction.Next) }, enabled = state.photo != null, modifier = buttonModifier) {
                    Text(stringResource(R.string.action_next))
                }
            } else if (state.canTakeNextPhoto) {
                // Photographing a multi-page document: going back stays possible with the arrow at the top.
                FilledTonalButton(onClick = { onAction(EditorAction.ConfirmAndTakeNextPhoto) }, modifier = buttonModifier) {
                    ButtonContent(Icons.Outlined.PhotoCamera, stringResource(R.string.action_next_photo))
                }
                Button(onClick = { onAction(EditorAction.Confirm) }, modifier = buttonModifier) {
                    ButtonContent(Icons.Outlined.Check, stringResource(R.string.action_add_page))
                }
            } else {
                OutlinedButton(onClick = { onAction(EditorAction.Back) }, modifier = buttonModifier) {
                    Text(stringResource(R.string.action_back))
                }
                Button(onClick = { onAction(EditorAction.Confirm) }, modifier = buttonModifier) {
                    val label = if (state.isNewPage) R.string.action_add_page else R.string.action_save_changes
                    ButtonContent(Icons.Outlined.Check, stringResource(label))
                }
            }
        }
    }
}

@Composable
private fun ButtonContent(icon: ImageVector, text: String) {
    Icon(icon, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
    Spacer(Modifier.size(ButtonDefaults.IconSpacing))
    Text(text)
}
