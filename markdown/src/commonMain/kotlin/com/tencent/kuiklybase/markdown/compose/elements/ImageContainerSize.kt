package com.tencent.kuiklybase.markdown.compose.elements

import com.tencent.kuikly.compose.ui.Modifier
import com.tencent.kuikly.compose.ui.layout.IntrinsicMeasurable
import com.tencent.kuikly.compose.ui.layout.IntrinsicMeasureScope
import com.tencent.kuikly.compose.ui.layout.Measurable
import com.tencent.kuikly.compose.ui.layout.MeasureResult
import com.tencent.kuikly.compose.ui.layout.MeasureScope
import com.tencent.kuikly.compose.ui.node.LayoutModifierNode
import com.tencent.kuikly.compose.ui.node.ModifierNodeElement
import com.tencent.kuikly.compose.ui.platform.InspectorInfo
import com.tencent.kuikly.compose.ui.unit.Constraints
import com.tencent.kuikly.compose.ui.unit.dp
import com.tencent.kuikly.core.base.Size

/** Stands for "no height limit". Finite, so custom placeholderConfig never computes with infinity. */
private const val UNLIMITED_IMAGE_CONTAINER_HEIGHT_PX = 100_000f
private const val DEFAULT_IMAGE_SIDE_LENGTH_DP = 180

/**
 * Reports the space offered to a text, which is what its inline images have to fit into.
 *
 * The space is taken from the constraints during measurement. Reading parent coordinates during
 * placement triggers re-layout on every scroll frame whenever an ancestor moves.
 */
internal fun Modifier.imageContainerSize(
    limitHeight: Boolean = true,
    onSize: (Size) -> Unit,
): Modifier = this then ImageContainerSizeElement(limitHeight, onSize)

private data class ImageContainerSizeElement(
    val limitHeight: Boolean,
    val onSize: (Size) -> Unit,
) : ModifierNodeElement<ImageContainerSizeNode>() {
    override fun create() = ImageContainerSizeNode(limitHeight, onSize)

    override fun update(node: ImageContainerSizeNode) {
        node.limitHeight = limitHeight
        node.onSize = onSize
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "imageContainerSize"
        properties["limitHeight"] = limitHeight
    }
}

private class ImageContainerSizeNode(
    var limitHeight: Boolean,
    var onSize: (Size) -> Unit,
) : Modifier.Node(), LayoutModifierNode {
    private var lastWidth = Float.NaN
    private var lastHeight = Float.NaN

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val width = if (constraints.hasBoundedWidth) {
            constraints.maxWidth.toFloat()
        } else {
            DEFAULT_IMAGE_SIDE_LENGTH_DP.dp.toPx()
        }
        val height = if (limitHeight && constraints.hasBoundedHeight) {
            constraints.maxHeight.toFloat()
        } else {
            UNLIMITED_IMAGE_CONTAINER_HEIGHT_PX
        }
        if (width != lastWidth || height != lastHeight) {
            lastWidth = width
            lastHeight = height
            onSize(Size(width, height))
        }

        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurable: IntrinsicMeasurable, height: Int): Int =
        measurable.minIntrinsicWidth(height)

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurable: IntrinsicMeasurable, height: Int): Int =
        measurable.maxIntrinsicWidth(height)

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurable: IntrinsicMeasurable, width: Int): Int =
        measurable.minIntrinsicHeight(width)

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurable: IntrinsicMeasurable, width: Int): Int =
        measurable.maxIntrinsicHeight(width)
}
