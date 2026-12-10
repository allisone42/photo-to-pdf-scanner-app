package com.photopdf.converter.ui.export

import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.photopdf.converter.R
import com.photopdf.converter.domain.model.PageFormat
import kotlinx.coroutines.launch

/** Bottom sheet that guides through creating a PDF: choose name and size, wait, then save or share. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportSheet(state: ExportUiState, onAction: (ExportAction) -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val closeSheet: () -> Unit = {
        scope.launch { sheetState.hide() }.invokeOnCompletion { onAction(ExportAction.Dismiss) }
    }

    ModalBottomSheet(onDismissRequest = { onAction(ExportAction.Dismiss) }, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when (state) {
                is ExportUiState.Setup -> SetupContent(state, onAction)
                is ExportUiState.InProgress -> ProgressContent(state, onCancel = closeSheet)
                is ExportUiState.Finished -> FinishedContent(state, onAction, onDone = closeSheet)
                ExportUiState.Hidden -> Unit
            }
        }
    }
}

@Composable
private fun ColumnScope.SetupContent(state: ExportUiState.Setup, onAction: (ExportAction) -> Unit) {
    Text(stringResource(R.string.export_title), style = MaterialTheme.typography.headlineSmall)
    OutlinedTextField(
        value = state.fileName,
        onValueChange = { onAction(ExportAction.ChangeFileName(it)) },
        label = { Text(stringResource(R.string.export_file_name)) },
        suffix = { Text(".pdf") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        modifier = Modifier.fillMaxWidth(),
    )
    Text(stringResource(R.string.export_page_size), style = MaterialTheme.typography.titleSmall)
    PageFormatSelector(selected = state.pageFormat, onSelected = { onAction(ExportAction.ChangePageFormat(it)) })
    if (state.hasFailed) {
        Text(
            text = stringResource(R.string.export_failed),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
    WideButton(
        icon = Icons.Outlined.PictureAsPdf,
        text = stringResource(R.string.action_create_pdf),
        onClick = { onAction(ExportAction.Create) },
    )
}

@Composable
private fun PageFormatSelector(selected: PageFormat, onSelected: (PageFormat) -> Unit) {
    val formats = PageFormat.entries
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        formats.forEachIndexed { index, format ->
            SegmentedButton(
                selected = format == selected,
                onClick = { onSelected(format) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = formats.size),
                label = { Text(stringResource(format.label)) },
            )
        }
    }
}

@Composable
private fun ColumnScope.ProgressContent(state: ExportUiState.InProgress, onCancel: () -> Unit) {
    Text(stringResource(R.string.export_in_progress), style = MaterialTheme.typography.headlineSmall)
    LinearProgressIndicator(progress = { state.progress }, modifier = Modifier.fillMaxWidth())
    Text(
        text = stringResource(R.string.export_progress, state.exportedPages, state.totalPages),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    TextButton(onClick = onCancel, modifier = Modifier.align(Alignment.End)) {
        Text(stringResource(R.string.action_cancel))
    }
}

@Composable
private fun ColumnScope.FinishedContent(state: ExportUiState.Finished, onAction: (ExportAction) -> Unit, onDone: () -> Unit) {
    val pdf = state.pdf
    val context = LocalContext.current
    val pages = pluralStringResource(R.plurals.page_count, pdf.pageCount, pdf.pageCount)
    val size = Formatter.formatShortFileSize(context, pdf.sizeBytes)

    Icon(
        imageVector = Icons.Outlined.CheckCircle,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .size(48.dp)
            .align(Alignment.CenterHorizontally),
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.export_ready), style = MaterialTheme.typography.headlineSmall)
        Text(
            text = pdf.file.name,
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            text = stringResource(R.string.export_summary, pages, size),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    WideButton(
        icon = Icons.Outlined.SaveAlt,
        text = stringResource(R.string.action_save_to_device),
        enabled = state.saveStatus != SaveStatus.SAVING,
        onClick = { onAction(ExportAction.SaveToDevice(pdf.file.name)) },
    )
    SaveStatusText(state.saveStatus)
    FilledTonalButton(
        onClick = { onAction(ExportAction.Share(pdf.file)) },
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ButtonHeight),
    ) {
        Icon(Icons.Outlined.Share, contentDescription = null)
        Spacer(Modifier.size(ButtonDefaults.IconSpacing))
        Text(stringResource(R.string.action_share))
    }
    TextButton(onClick = onDone, modifier = Modifier.align(Alignment.End)) {
        Text(stringResource(R.string.action_done))
    }
}

@Composable
private fun SaveStatusText(status: SaveStatus) {
    val (text, color) = when (status) {
        SaveStatus.NOT_SAVED -> return
        SaveStatus.SAVING -> R.string.save_status_saving to MaterialTheme.colorScheme.onSurfaceVariant
        SaveStatus.SAVED -> R.string.save_status_saved to MaterialTheme.colorScheme.primary
        SaveStatus.FAILED -> R.string.save_status_failed to MaterialTheme.colorScheme.error
    }
    Text(text = stringResource(text), color = color, style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun WideButton(icon: ImageVector, text: String, onClick: () -> Unit, enabled: Boolean = true) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ButtonHeight),
    ) {
        Icon(icon, contentDescription = null)
        Spacer(Modifier.size(ButtonDefaults.IconSpacing))
        Text(text)
    }
}

private val PageFormat.label: Int
    get() = when (this) {
        PageFormat.A4 -> R.string.format_a4
        PageFormat.LETTER -> R.string.format_letter
        PageFormat.FIT_TO_IMAGE -> R.string.format_fit_to_image
    }

private val ButtonHeight = 52.dp
