package com.photopdf.converter.ui.home

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.photopdf.converter.R

/** The pages of the document as cards, in PDF order. */
@Composable
fun PageGrid(pages: List<PageItem>, onAction: (HomeAction) -> Unit, modifier: Modifier = Modifier) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = MinCardWidth),
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text(
                text = stringResource(R.string.home_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        items(pages, key = { it.id }) { page ->
            PageCard(page = page, onAction = onAction, modifier = Modifier.animateItem())
        }
    }
}

@Composable
private fun PageCard(page: PageItem, onAction: (HomeAction) -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.page_label, page.number)
    Card(onClick = { onAction(HomeAction.EditPage(page.id)) }, modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(PAGE_ASPECT_RATIO)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            if (page.thumbnail != null) {
                Thumbnail(page.thumbnail, contentDescription = label)
            } else {
                CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
            }
        }
        Row(
            modifier = Modifier.padding(start = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            PageMenu(page, onAction)
        }
    }
}

@Composable
private fun Thumbnail(bitmap: Bitmap, contentDescription: String) {
    val image = remember(bitmap) { bitmap.asImageBitmap() }
    Image(
        bitmap = image,
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        modifier = Modifier
            .fillMaxSize()
            .padding(10.dp),
    )
}

@Composable
private fun PageMenu(page: PageItem, onAction: (HomeAction) -> Unit) {
    var isExpanded by remember { mutableStateOf(false) }
    fun select(action: HomeAction) {
        isExpanded = false
        onAction(action)
    }

    Box {
        IconButton(onClick = { isExpanded = true }) {
            Icon(Icons.Outlined.MoreVert, contentDescription = stringResource(R.string.page_options, page.number))
        }
        DropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            MenuItem(Icons.Outlined.Edit, stringResource(R.string.action_edit)) {
                select(HomeAction.EditPage(page.id))
            }
            MenuItem(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.action_move_earlier), page.canMoveEarlier) {
                select(HomeAction.MovePage(page.id, offset = -1))
            }
            MenuItem(Icons.AutoMirrored.Outlined.ArrowForward, stringResource(R.string.action_move_later), page.canMoveLater) {
                select(HomeAction.MovePage(page.id, offset = 1))
            }
            MenuItem(Icons.Outlined.Delete, stringResource(R.string.action_delete)) {
                select(HomeAction.DeletePage(page.id))
            }
        }
    }
}

@Composable
private fun MenuItem(icon: ImageVector, text: String, enabled: Boolean = true, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(text) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        enabled = enabled,
        onClick = onClick,
    )
}

/** Cards have the proportions of an A4 sheet, the most common document shape. */
private const val PAGE_ASPECT_RATIO = 0.707f
private val MinCardWidth = 150.dp
