package com.tencent.kuiklybase.markdown.compose.elements

import androidx.compose.runtime.mutableIntStateOf
import com.tencent.kuikly.compose.ui.Alignment
import com.tencent.kuikly.compose.ui.layout.IntrinsicMeasurable
import com.tencent.kuikly.compose.ui.layout.IntrinsicMeasureScope
import com.tencent.kuikly.compose.ui.layout.Measurable
import com.tencent.kuikly.compose.ui.layout.MeasurePolicy
import com.tencent.kuikly.compose.ui.layout.MeasureResult
import com.tencent.kuikly.compose.ui.layout.MeasureScope
import com.tencent.kuikly.compose.ui.unit.Constraints
import com.tencent.kuikly.compose.ui.unit.Density
import com.tencent.kuikly.compose.ui.unit.Dp
import com.tencent.kuikly.compose.ui.unit.constrainHeight
import com.tencent.kuikly.compose.ui.unit.constrainWidth
import com.tencent.kuikly.compose.ui.unit.isSpecified
import com.tencent.kuiklybase.markdown.model.MarkdownTableColumnWidth

/** Keeps the sum of the columns within what [Constraints] can represent, however long a cell line is. */
private const val MAX_COLUMN_WIDTH_PX = 30_000

/** A [MarkdownTableColumnWidth] in pixels. */
internal data class ColumnSizing(val min: Int, val max: Int, val shrinks: Boolean) {
    val dependsOnContent: Boolean get() = min != max
}

internal fun MarkdownTableColumnWidth.toSizing(density: Density): ColumnSizing = with(density) {
    fun Dp.toMax() = if (isSpecified) roundToPx().coerceAtMost(MAX_COLUMN_WIDTH_PX) else MAX_COLUMN_WIDTH_PX
    fun Dp.toMin() = if (isSpecified) roundToPx().coerceIn(0, MAX_COLUMN_WIDTH_PX) else 0
    when (val width = this@toSizing) {
        is MarkdownTableColumnWidth.Fixed -> width.width.toMin().let { ColumnSizing(it, it, shrinks = false) }
        is MarkdownTableColumnWidth.Content -> ColumnSizing(width.min.toMin(), width.max.toMax(), shrinks = false)
        is MarkdownTableColumnWidth.Fit -> ColumnSizing(width.min.toMin(), width.max.toMax(), shrinks = true)
    }
}

/**
 * Resolves the width of each column from the width of its widest cell.
 *
 * Columns which shrink share what the others leave of [available]: each gets its content width, up
 * to a common limit which is as high as the space allows, but never less than its minimum.
 */
internal fun resolveColumnWidths(columns: List<ColumnSizing>, content: IntArray, available: Int): IntArray {
    val widths = IntArray(columns.size) { content[it].coerceAtMost(columns[it].max).coerceAtLeast(columns[it].min) }
    if (available == Constraints.Infinity) return widths

    val shrinking = columns.indices.filter { columns[it].shrinks }
    val space = available - columns.indices.filterNot { columns[it].shrinks }.sumOf { widths[it] }
    if (shrinking.isEmpty() || shrinking.sumOf { widths[it] } <= space) return widths

    fun limited(column: Int, limit: Int) = widths[column].coerceAtMost(maxOf(limit, columns[column].min))

    var low = 0
    var high = shrinking.maxOf { widths[it] }
    while (low < high) {
        val limit = (low + high + 1) / 2
        if (shrinking.sumOf { limited(it, limit) } <= space) low = limit else high = limit - 1
    }

    var remainder = space - shrinking.sumOf { limited(it, low) }
    shrinking.forEach { column ->
        var width = limited(column, low)
        if (remainder > 0 && width == low && widths[column] > width) {
            width++
            remainder--
        }
        widths[column] = width
    }
    return widths
}

/**
 * The column widths shared by the rows of one table.
 *
 * The table asks each row for its intrinsic width, which makes the row report the width of its
 * cells to [report]. The table then resolves [widths] and measures the rows with them.
 */
internal class TableColumns(val specs: List<MarkdownTableColumnWidth>) {
    val content = IntArray(specs.size)
    var sizings = emptyList<ColumnSizing>()
    var widths = IntArray(specs.size)
        private set

    private var tableWidth = -1
    private var changes = 0
    private val remeasureRows = mutableIntStateOf(0)

    fun report(column: Int, width: Int) {
        if (column in content.indices) {
            content[column] = maxOf(content[column], width.coerceAtMost(MAX_COLUMN_WIDTH_PX))
        }
    }

    fun update(newWidths: IntArray, newTableWidth: Int) {
        if (tableWidth == newTableWidth && !widths.contentEquals(newWidths)) {
            remeasureRows.intValue = ++changes
        }
        widths = newWidths
        tableWidth = newTableWidth
    }

    fun observeChanges() {
        remeasureRows.intValue
    }
}

/** Stacks the rows and dividers of a table and sizes its [columns]. */
internal class TableMeasurePolicy(
    private val columns: TableColumns,
    private val available: Int,
) : MeasurePolicy {
    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val sizings = columns.specs.map { it.toSizing(this) }
        columns.sizings = sizings
        columns.content.fill(0)
        if (sizings.any { it.dependsOnContent }) {
            measurables.forEach { it.maxIntrinsicWidth(Constraints.Infinity) }
        }

        val widths = resolveColumnWidths(sizings, columns.content, available)
        val width = maxOf(widths.sum(), if (available == Constraints.Infinity) 0 else available)
        columns.update(widths, width)

        val rowConstraints = Constraints(minWidth = width, maxWidth = width, minHeight = 0, maxHeight = Constraints.Infinity)
        val placeables = measurables.map { it.measure(rowConstraints) }
        return layout(width, placeables.sumOf { it.height }) {
            var y = 0
            placeables.forEach {
                it.placeRelative(0, y)
                y += it.height
            }
        }
    }
}

/** Lays out the cells of a row with the widths of [columns]. Cells beyond the last column are dropped. */
internal class TableRowMeasurePolicy(
    private val columns: TableColumns,
    private val verticalAlignment: Alignment.Vertical,
) : MeasurePolicy {
    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        columns.observeChanges()
        val widths = columns.widths
        val placeables = measurables.take(widths.size).mapIndexed { column, cell ->
            cell.measure(Constraints(minWidth = widths[column], maxWidth = widths[column], minHeight = 0, maxHeight = Constraints.Infinity))
        }
        val width = constraints.constrainWidth(widths.sum())
        val height = constraints.constrainHeight(placeables.maxOfOrNull { it.height } ?: 0)
        return layout(width, height) {
            var x = 0
            placeables.forEachIndexed { column, cell ->
                cell.placeRelative(x, verticalAlignment.align(cell.height, height))
                x += widths[column]
            }
        }
    }

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int {
        var total = 0
        measurables.take(columns.specs.size).forEachIndexed { column, cell ->
            val sizing = columns.sizings.getOrNull(column)
            val width = if (sizing?.dependsOnContent == false) sizing.min else cell.maxIntrinsicWidth(Constraints.Infinity)
            columns.report(column, width)
            total += width
        }
        return total
    }
}
