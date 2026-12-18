package com.photopdf.converter.ui.tour

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateRectAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.photopdf.converter.R
import kotlinx.coroutines.delay
import kotlin.math.min
import kotlin.math.roundToInt

/** One stop of a tour: the element it highlights and what it says about it. */
@Immutable
data class TourStep<K : Any>(
    val target: K,
    @StringRes val title: Int,
    @StringRes val text: Int,
    val highlight: TourHighlight = TourHighlight.Pill,
)

/** The outline of a highlight, following the shape of the element. */
sealed interface TourHighlight {
    /** Fully rounded ends, for buttons and icon buttons. */
    data object Pill : TourHighlight

    /** Corners rounded like the element's own, for cards and floating buttons. */
    data class Rounded(val cornerRadius: Dp) : TourHighlight
}

/**
 * Walks through [steps]: dims the screen except for one highlighted element, and explains it in a card beside it.
 * Next, or a tap anywhere, moves on; Skip or Back ends the tour early. It appears shortly after the screen does,
 * so the screen is seen first. An element that is scrolled out of sight is scrolled into view; a step whose
 * element is not on the screen at all is passed over.
 */
@Composable
fun <K : Any> TourOverlay(
    steps: List<TourStep<K>>,
    targets: TourTargets<K>,
    onFinish: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var stepIndex by rememberSaveable(steps) { mutableIntStateOf(0) }
    var isShown by remember { mutableStateOf(false) }
    var area by remember { mutableStateOf<Rect?>(null) }
    val step = steps[stepIndex.coerceIn(steps.indices)]
    val isLastStep = stepIndex >= steps.lastIndex
    val advance by rememberUpdatedState { if (isLastStep) onFinish() else stepIndex++ }

    LaunchedEffect(Unit) {
        delay(APPEAR_DELAY_MILLIS)
        isShown = true
    }
    LaunchedEffect(stepIndex) {
        // A frame later, once the screen is laid out, the element of a new step is surely there.
        withFrameNanos {}
        targets.bringIntoView(step.target)
    }
    val isTargetMissing = targets[step.target] == null
    LaunchedEffect(stepIndex, isTargetMissing) {
        if (isTargetMissing) {
            delay(MISSING_TARGET_TIMEOUT_MILLIS)
            advance()
        }
    }
    if (isShown) BackHandler(onBack = onSkip)

    val density = LocalDensity.current
    // The hole around a target, in the overlay's own coordinates. It stays just inside the overlay,
    // so the ring around an element at the edge of the screen is not cut off.
    fun holeAround(target: K): Rect? {
        val overlay = area ?: return null
        val bounds = targets[target] ?: return null
        val inside = overlay.deflate(with(density) { RingWidth.toPx() })
        return bounds.inflate(with(density) { HighlightPadding.toPx() }).intersect(inside).translate(-overlay.topLeft)
    }

    Box(
        modifier
            .fillMaxSize()
            .onPlaced { area = Rect(it.positionInRoot(), it.size.toSize()) },
    ) {
        AnimatedVisibility(visible = isShown, enter = fadeIn(tween(FADE_MILLIS)), exit = fadeOut()) {
            Box(Modifier.fillMaxSize()) {
                val hole = holeAround(step.target)
                if (hole != null) {
                    Spotlight(hole = hole, highlight = step.highlight, onTap = { advance() })
                }
                StepCards(stepIndex, steps, ::holeAround, advance = { advance() }, onSkip = onSkip)
            }
        }
    }
}

/** The card of the current step, crossfading into the next one's. */
@Composable
private fun <K : Any> StepCards(
    stepIndex: Int,
    steps: List<TourStep<K>>,
    holeAround: (K) -> Rect?,
    advance: () -> Unit,
    onSkip: () -> Unit,
) {
    Crossfade(targetState = stepIndex, animationSpec = tween(FADE_MILLIS), label = "tour step") { index ->
        val shownStep = steps[index.coerceIn(steps.indices)]
        val hole = holeAround(shownStep.target) ?: return@Crossfade
        // The card that is fading out no longer reacts.
        val isCurrent = index == stepIndex
        CardBeside(hole) {
            TourCard(
                step = shownStep,
                number = index + 1,
                count = steps.size,
                onNext = { if (isCurrent) advance() },
                onSkip = { if (isCurrent) onSkip() },
            )
        }
    }
}

/** Dims everything but [hole], rings it with a gently pulsing outline, and catches every touch. */
@Composable
private fun Spotlight(hole: Rect, highlight: TourHighlight, onTap: () -> Unit) {
    val animatedHole = animateRectAsState(hole, label = "highlight")
    val pulse = rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(PULSE_MILLIS, easing = LinearOutSlowInEasing), RepeatMode.Restart),
        label = "pulse",
    )
    // A light green in both light and dark mode, so the ring stands out on the dimmed screen.
    val ringColor = MaterialTheme.colorScheme.primaryFixedDim
    val currentOnTap by rememberUpdatedState(onTap)

    Canvas(
        Modifier
            .fillMaxSize()
            // Offscreen, so that clearing the hole leaves the screen beneath visible.
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .pointerInput(Unit) { detectTapGestures { currentOnTap() } },
    ) {
        val area = animatedHole.value
        val ringWidth = RingWidth.toPx()
        drawRect(ScrimColor)
        drawHighlight(area, highlight, Color.Black, blendMode = BlendMode.Clear)
        drawHighlight(area, highlight, ringColor, style = Stroke(ringWidth))
        val progress = pulse.value
        drawHighlight(
            area.inflate(PulseGrowth.toPx() * progress),
            highlight,
            ringColor.copy(alpha = PULSE_ALPHA * (1f - progress)),
            style = Stroke(ringWidth),
        )
    }
}

private fun DrawScope.drawHighlight(
    area: Rect,
    highlight: TourHighlight,
    color: Color,
    style: DrawStyle = Fill,
    blendMode: BlendMode = BlendMode.SrcOver,
) {
    val radius = when (highlight) {
        TourHighlight.Pill -> min(area.width, area.height) / 2
        is TourHighlight.Rounded -> highlight.cornerRadius.toPx() + HighlightPadding.toPx()
    }
    drawRoundRect(color, area.topLeft, area.size, CornerRadius(radius), style = style, blendMode = blendMode)
}

/**
 * Places the card below [hole], or above it where there is no room below, centred on it as far as the
 * screen allows. The card keeps clear of the status and navigation bars.
 */
@Composable
private fun CardBeside(hole: Rect, card: @Composable () -> Unit) {
    val insets = WindowInsets.safeDrawing
    Layout(content = card, modifier = Modifier.fillMaxSize()) { measurables, constraints ->
        val margin = CardMargin.roundToPx()
        val gap = CardGap.roundToPx()
        val left = insets.getLeft(this, layoutDirection) + margin
        val right = constraints.maxWidth - insets.getRight(this, layoutDirection) - margin
        val top = insets.getTop(this) + margin
        val bottom = constraints.maxHeight - insets.getBottom(this) - margin
        val width = min(right - left, CardMaxWidth.roundToPx()).coerceAtLeast(0)
        val placeable = measurables.single().measure(Constraints.fixedWidth(width))

        val below = hole.bottom.roundToInt() + gap
        val above = hole.top.roundToInt() - gap - placeable.height
        val y = when {
            below + placeable.height <= bottom -> below
            above >= top -> above
            // Neither side has room: the side with more of it, even if the card then covers part of the element.
            bottom - below >= hole.top.roundToInt() - top -> bottom - placeable.height
            else -> top
        }
        val x = (hole.center.x.roundToInt() - placeable.width / 2)
            .coerceIn(left, (right - placeable.width).coerceAtLeast(left))
        layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(x, y) }
    }
}

@Composable
private fun TourCard(step: TourStep<*>, number: Int, count: Int, onNext: () -> Unit, onSkip: () -> Unit) {
    val isLastStep = number == count
    // A surface takes the touches on it, so a tap on the card's text does not move on.
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 6.dp,
    ) {
        Column(Modifier.padding(start = 20.dp, top = 18.dp, end = 12.dp, bottom = 8.dp)) {
            Column(
                modifier = Modifier
                    .padding(end = 8.dp)
                    // A screen reader reads each new step out when it appears.
                    .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.tour_progress, number, count),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(stringResource(step.title), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = stringResource(step.text),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!isLastStep) {
                    TextButton(onClick = onSkip) { Text(stringResource(R.string.tour_skip)) }
                }
                Spacer(Modifier.weight(1f))
                Button(onClick = onNext) {
                    Text(stringResource(if (isLastStep) R.string.tour_done else R.string.action_next))
                }
            }
        }
    }
}

private val ScrimColor = Color.Black.copy(alpha = 0.66f)
private val HighlightPadding = 6.dp
private val RingWidth = 2.dp
private val PulseGrowth = 10.dp
private const val PULSE_ALPHA = 0.8f
private const val PULSE_MILLIS = 1_600

private val CardMaxWidth = 360.dp
private val CardMargin = 16.dp
private val CardGap = 12.dp

private const val APPEAR_DELAY_MILLIS = 450L
private const val FADE_MILLIS = 250
private const val MISSING_TARGET_TIMEOUT_MILLIS = 1_500L
