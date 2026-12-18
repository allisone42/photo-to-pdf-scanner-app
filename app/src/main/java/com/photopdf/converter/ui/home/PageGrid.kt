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
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.photopdf.converter.R
import com.photopdf.converter.ui.tour.TourTargets
import com.photopdf.converter.ui.tour.tourTarget

/**
 * The pages of the document as cards, in PDF order. A page is moved by touching and holding it, then dragging it;
 * the page menu offers the same as single steps, which also works with a screen reader.
 */
@Composable
fun PageGrid(
    pages: List<PageItem>,
    tourTargets: TourTargets<HomeTourTarget>,
    onAction: (HomeAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val gridState = rememberLazyGridState()
    val haptics = LocalHapticFeedback.current
    val dragState = rememberPageDragState(gridState, firstPageIndex = FIRST_PAGE_INDEX) { pageId, offset ->
        onAction(HomeAction.MovePage(pageId, offset))
    }
    val pageIds = pages.map { it.id }
    LaunchedEffect(pageIds) { dragState.onPagesChanged(pageIds) }
    // While a page is being dragged, taps and the page menus do nothing.
    val onCardAction: (HomeAction) -> Unit = { action -> if (dragState.draggedPageId == null) onAction(action) }
    val cardShape = CardDefaults.shape

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = MinCardWidth),
        state = gridState,
        modifier = modifier.pageDragging(dragState) { haptics.performHapticFeedback(HapticFeedbackType.LongPress) },
        // While a page is dragged, the finger moves the page, not the grid; the grid scrolls by itself near its edges.
        userScrollEnabled = dragState.draggedPageId == null,
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = HINT_KEY, span = { GridItemSpan(maxLineSpan) }) {
            Text(
                text = stringResource(if (pages.size > 1) R.string.home_hint_reorder else R.string.home_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        items(dragState.arranged(pages), key = { it.id }) { page ->
            DisposableEffect(page.id) {
                onDispose { dragState.onCardRemoved(page.id) }
            }
            val placement = if (page.id == dragState.draggedPageId) {
                Modifier
                    .zIndex(1f)
                    .graphicsLayer {
                        val translation = dragState.translationOf(page.id)
                        translationX = translation.x
                        translationY = translation.y
                        scaleX = DRAGGED_SCALE
                        scaleY = DRAGGED_SCALE
                        shadowElevation = DraggedElevation.toPx()
                        shape = cardShape
                    }
            } else {
                Modifier.animateItem()
            }
            PageCard(
                page = page,
                onAction = onCardAction,
                modifier = Modifier
                    .draggablePage(dragState, page.id)
                    .then(placement)
                    .then(if (page.number == 1) Modifier.tourTarget(tourTargets, HomeTourTarget.FirstPage) else Modifier),
            )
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

/** The hint above the pages is the grid's first item, so the pages start at the second. */
private const val HINT_KEY = "hint"
private const val FIRST_PAGE_INDEX = 1

/** A picked-up page is drawn slightly larger and raised, like a sheet lifted off the table. */
private const val DRAGGED_SCALE = 1.05f
private val DraggedElevation = 8.dp
