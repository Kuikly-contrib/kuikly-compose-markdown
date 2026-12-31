package com.tencent.kuiklybase.markdown.model

import androidx.compose.runtime.Immutable
import com.tencent.kuikly.compose.ui.unit.Dp
import com.tencent.kuikly.compose.ui.unit.dp

/**
 * How one column of a table is sized. Pass it per column to
 * [com.tencent.kuiklybase.markdown.compose.elements.MarkdownTable].
 *
 * All widths include the cell padding.
 */
@Immutable
sealed interface MarkdownTableColumnWidth {

    /** Always [width] wide. */
    @Immutable
    data class Fixed(val width: Dp) : MarkdownTableColumnWidth

    /**
     * As wide as the widest cell of the column, between [min] and [max]. The column never shrinks
     * to make room, so the table scrolls horizontally if the columns are wider than the available
     * width.
     */
    @Immutable
    data class Content(val min: Dp = 0.dp, val max: Dp = Dp.Unspecified) : MarkdownTableColumnWidth

    /**
     * As wide as the widest cell of the column, but shrinks to keep the table within the available
     * width. The widest [Fit] columns shrink first, so narrow ones keep their content readable. The
     * table only scrolls once the column would get narrower than [min].
     */
    @Immutable
    data class Fit(val min: Dp = 64.dp, val max: Dp = Dp.Unspecified) : MarkdownTableColumnWidth
}
