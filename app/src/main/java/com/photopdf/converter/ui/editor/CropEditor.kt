package com.photopdf.converter.ui.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.magnifier
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.photopdf.converter.domain.model.Corner
import com.photopdf.converter.domain.model.Point
import com.photopdf.converter.domain.model.Quad
import kotlin.math.roundToInt

/**
 * Shows the photo with the page outline on top. The four corners can be dragged;
 * while dragging, a magnifier above the finger shows exactly where the corner sits.
 */
@Composable
fun CropEditor(
    photo: ImageBitmap,
    crop: Quad,
    onCropChange: (Quad) -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val edgePaddingPx = with(density) { EdgePadding.toPx() }
    val touchRadiusPx = with(density) { TouchRadius.toPx() }
    val magnifierLiftPx = with(density) { MagnifierLift.toPx() }
    val colors = CropColors(
        outline = MaterialTheme.colorScheme.primary,
        handle = MaterialTheme.colorScheme.primary,
        handleBorder = Color.White,
        scrim = Color.Black.copy(alpha = SCRIM_ALPHA),
    )

    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val photoBounds = remember(canvasSize, photo) { fitPhoto(photo, canvasSize, edgePaddingPx) }
    var activeDrag by remember { mutableStateOf<CornerDrag?>(null) }

    val currentCrop by rememberUpdatedState(crop)
    val currentPhotoBounds by rememberUpdatedState(photoBounds)
    val currentOnCropChange by rememberUpdatedState(onCropChange)

    Canvas(
        modifier = modifier
            .semantics { this.contentDescription = contentDescription }
            .onSizeChanged { canvasSize = it }
            .pointerInput(Unit) {
                // The corner follows the finger's absolute position, so it ends up exactly where the finger stops.
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val grabbed = grabCorner(currentCrop, currentPhotoBounds, down.position, touchRadiusPx)
                        ?: return@awaitEachGesture
                    down.consume()
                    activeDrag = grabbed
                    try {
                        drag(down.id) { change ->
                            change.consume()
                            val newPosition = grabbed.cornerPositionFor(change.position).toPoint(currentPhotoBounds)
                            currentOnCropChange(currentCrop.withCorner(grabbed.corner, newPosition))
                        }
                    } finally {
                        activeDrag = null
                    }
                }
            }
            .magnifier(
                sourceCenter = { activeCornerOffset(activeDrag, currentCrop, currentPhotoBounds) },
                magnifierCenter = {
                    val corner = activeCornerOffset(activeDrag, currentCrop, currentPhotoBounds)
                    if (corner.isSpecified) corner - Offset(0f, magnifierLiftPx) else Offset.Unspecified
                },
                zoom = MAGNIFIER_ZOOM,
                size = MagnifierSize,
                cornerRadius = MagnifierSize.width / 2,
            ),
    ) {
        if (photoBounds.isEmpty) return@Canvas
        drawImage(
            image = photo,
            dstOffset = IntOffset(photoBounds.left.roundToInt(), photoBounds.top.roundToInt()),
            dstSize = IntSize(photoBounds.width.roundToInt(), photoBounds.height.roundToInt()),
            filterQuality = FilterQuality.Medium,
        )
        drawCropOverlay(crop, photoBounds, activeDrag?.corner, colors)
    }
}

/** A corner being dragged. The grab offset keeps the corner from jumping to the exact finger position. */
private data class CornerDrag(val corner: Corner, val grabOffset: Offset) {
    fun cornerPositionFor(fingerPosition: Offset): Offset = fingerPosition + grabOffset
}

private data class CropColors(val outline: Color, val handle: Color, val handleBorder: Color, val scrim: Color)

private fun grabCorner(crop: Quad, photoBounds: Rect, touch: Offset, touchRadius: Float): CornerDrag? {
    val nearest = Corner.entries.minBy { (crop[it].toOffset(photoBounds) - touch).getDistance() }
    val cornerPosition = crop[nearest].toOffset(photoBounds)
    if ((cornerPosition - touch).getDistance() > touchRadius) return null
    return CornerDrag(nearest, grabOffset = cornerPosition - touch)
}

private fun activeCornerOffset(drag: CornerDrag?, crop: Quad, photoBounds: Rect): Offset =
    drag?.let { crop[it.corner].toOffset(photoBounds) } ?: Offset.Unspecified

/** The largest rectangle with the photo's aspect ratio that fits the canvas, leaving room for the corner handles. */
private fun fitPhoto(photo: ImageBitmap, canvas: IntSize, padding: Float): Rect {
    val availableWidth = canvas.width - 2 * padding
    val availableHeight = canvas.height - 2 * padding
    if (availableWidth <= 0f || availableHeight <= 0f) return Rect.Zero
    val scale = minOf(availableWidth / photo.width, availableHeight / photo.height)
    val width = photo.width * scale
    val height = photo.height * scale
    val left = (canvas.width - width) / 2f
    val top = (canvas.height - height) / 2f
    return Rect(left, top, left + width, top + height)
}

private fun Point.toOffset(bounds: Rect): Offset = Offset(bounds.left + x * bounds.width, bounds.top + y * bounds.height)

private fun Offset.toPoint(bounds: Rect): Point =
    Point((x - bounds.left) / bounds.width, (y - bounds.top) / bounds.height).coerceInUnitSquare()

private fun DrawScope.drawCropOverlay(crop: Quad, photoBounds: Rect, activeCorner: Corner?, colors: CropColors) {
    val corners = crop.corners.map { it.toOffset(photoBounds) }
    val outline = Path().apply {
        moveTo(corners.first().x, corners.first().y)
        corners.drop(1).forEach { lineTo(it.x, it.y) }
        close()
    }
    clipPath(outline, clipOp = ClipOp.Difference) {
        drawRect(colors.scrim, topLeft = photoBounds.topLeft, size = photoBounds.size)
    }
    drawPath(outline, colors.outline, style = Stroke(width = OutlineWidth.toPx()))
    Corner.entries.forEach { corner ->
        val center = crop[corner].toOffset(photoBounds)
        if (corner == activeCorner) drawActiveHandle(center, colors) else drawHandle(center, colors)
    }
}

/** A filled dot with a light border, easy to see and to grab. */
private fun DrawScope.drawHandle(center: Offset, colors: CropColors) {
    drawCircle(colors.handleBorder, radius = (HandleRadius + HandleBorderWidth).toPx(), center = center)
    drawCircle(colors.handle, radius = HandleRadius.toPx(), center = center)
}

/** A hollow ring, so the magnifier shows the photo right under the corner while it is dragged. */
private fun DrawScope.drawActiveHandle(center: Offset, colors: CropColors) {
    val radius = ActiveHandleRadius.toPx()
    drawCircle(colors.handleBorder, radius, center, style = Stroke(width = (ActiveRingWidth + HandleBorderWidth * 2).toPx()))
    drawCircle(colors.handle, radius, center, style = Stroke(width = ActiveRingWidth.toPx()))
}

private val EdgePadding = 24.dp
private val TouchRadius = 48.dp
private val HandleRadius = 10.dp
private val ActiveHandleRadius = 18.dp
private val ActiveRingWidth = 3.dp
private val HandleBorderWidth = 3.dp
private val OutlineWidth = 2.dp
private val MagnifierLift = 96.dp
private val MagnifierSize = DpSize(110.dp, 110.dp)
private const val MAGNIFIER_ZOOM = 2f
private const val SCRIM_ALPHA = 0.5f
