package com.photopdf.converter.ui.editor

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.RotateLeft
import androidx.compose.material.icons.automirrored.outlined.RotateRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.photopdf.converter.R
import com.photopdf.converter.domain.model.PageFilter

/** Second editor step: shows the finished page and lets the user pick a filter and rotate it. */
@Composable
fun EnhanceStep(
    preview: Bitmap?,
    isLoading: Boolean,
    filter: PageFilter,
    onAction: (EditorAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (preview != null) PagePreview(preview)
            if (isLoading) CircularProgressIndicator()
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            FilledTonalIconButton(onClick = { onAction(EditorAction.RotateLeft) }) {
                Icon(Icons.AutoMirrored.Outlined.RotateLeft, contentDescription = stringResource(R.string.action_rotate_left))
            }
            FilledTonalIconButton(onClick = { onAction(EditorAction.RotateRight) }) {
                Icon(Icons.AutoMirrored.Outlined.RotateRight, contentDescription = stringResource(R.string.action_rotate_right))
            }
        }
        FilterSelector(
            selected = filter,
            onSelected = { onAction(EditorAction.SelectFilter(it)) },
            modifier = Modifier.padding(vertical = 12.dp),
        )
    }
}

@Composable
private fun PagePreview(preview: Bitmap) {
    val image = remember(preview) { preview.asImageBitmap() }
    Box(
        modifier = Modifier
            .aspectRatio(preview.width.toFloat() / preview.height)
            .shadow(elevation = 6.dp, shape = RoundedCornerShape(2.dp)),
    ) {
        Image(
            bitmap = image,
            contentDescription = stringResource(R.string.page_preview),
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/** All filters are always visible: on narrow screens or with long labels the chips wrap onto a second line. */
@Composable
private fun FilterSelector(selected: PageFilter, onSelected: (PageFilter) -> Unit, modifier: Modifier = Modifier) {
    FlowRow(
        modifier = modifier.padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        PageFilter.entries.forEach { filter ->
            FilterChip(
                selected = filter == selected,
                onClick = { onSelected(filter) },
                label = { Text(stringResource(filter.label)) },
            )
        }
    }
}

private val PageFilter.label: Int
    get() = when (this) {
        PageFilter.ORIGINAL -> R.string.filter_original
        PageFilter.ENHANCED -> R.string.filter_enhanced
        PageFilter.GRAYSCALE -> R.string.filter_grayscale
        PageFilter.BLACK_AND_WHITE -> R.string.filter_black_and_white
    }
