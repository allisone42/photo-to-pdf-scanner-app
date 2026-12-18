package com.photopdf.converter.ui.tour

import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.requireDensity
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.relocation.bringIntoView
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize

/**
 * Where the elements that a tour can highlight are on the screen, in the coordinates of the app's root layout.
 * [K] names the elements, usually an enum.
 */
@Stable
class TourTargets<K : Any> {
    private val bounds = mutableStateMapOf<K, Rect>()
    private val nodes = mutableMapOf<K, TourTargetNode<K>>()

    /** The visible bounds of [target], or null while it is not on the screen or scrolled out of sight. */
    operator fun get(target: K): Rect? = bounds[target]

    /** Scrolls [target] into view where it is cut off, with some room around it for the highlight. */
    suspend fun bringIntoView(target: K) {
        nodes[target]?.scrollIntoView()
    }

    internal fun attach(target: K, node: TourTargetNode<K>) {
        nodes[target] = node
    }

    internal fun place(target: K, rect: Rect) {
        when {
            rect.isEmpty -> bounds.remove(target)
            bounds[target] != rect -> bounds[target] = rect
        }
    }

    /** Forgets [target], unless another element has taken its name in the meantime. */
    internal fun detach(target: K, node: TourTargetNode<K>) {
        if (nodes[target] !== node) return
        nodes.remove(target)
        bounds.remove(target)
    }
}

/** Marks this element as [target], so a tour can highlight it. */
fun <K : Any> Modifier.tourTarget(targets: TourTargets<K>, target: K): Modifier =
    this then TourTargetElement(targets, target)

private data class TourTargetElement<K : Any>(
    val targets: TourTargets<K>,
    val target: K,
) : ModifierNodeElement<TourTargetNode<K>>() {
    override fun create() = TourTargetNode(targets, target)

    override fun update(node: TourTargetNode<K>) = node.retarget(targets, target)

    override fun InspectorInfo.inspectableProperties() {
        name = "tourTarget"
        properties["target"] = target
    }
}

/** Reports the element's bounds whenever it moves, and forgets them once it leaves the screen. */
internal class TourTargetNode<K : Any>(
    private var targets: TourTargets<K>,
    private var target: K,
) : Modifier.Node(), GlobalPositionAwareModifierNode {

    private var size = IntSize.Zero

    override fun onAttach() {
        targets.attach(target, this)
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        size = coordinates.size
        targets.place(target, coordinates.boundsInRoot())
    }

    override fun onDetach() {
        targets.detach(target, this)
    }

    suspend fun scrollIntoView() {
        if (!isAttached) return
        val margin = with(requireDensity()) { ViewMargin.toPx() }
        bringIntoView { size.toSize().toRect().inflate(margin) }
    }

    fun retarget(targets: TourTargets<K>, target: K) {
        if (isAttached) this.targets.detach(this.target, this)
        this.targets = targets
        this.target = target
        if (isAttached) targets.attach(target, this)
    }
}

private val ViewMargin = 16.dp
