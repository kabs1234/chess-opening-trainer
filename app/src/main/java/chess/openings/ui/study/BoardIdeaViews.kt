package chess.openings.ui.study

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import chess.openings.R
import chess.openings.data.notes.BoardIdea
import chess.openings.ui.components.ArrowKind
import chess.openings.ui.components.BoardArrow
import chess.openings.ui.components.SquareHighlight

private const val SQUARE_NAME_LENGTH = 2
private val LEGEND_LINE_SIZE = DpSize(width = 20.dp, height = 4.dp)

fun BoardIdea?.toArrows(): List<BoardArrow> =
    this?.let { idea ->
        idea.plans.flatMap { it.toArrows(ArrowKind.PLAN) } + idea.controls.flatMap { it.toArrows(ArrowKind.CONTROL) }
    }.orEmpty()

private fun String.toArrows(kind: ArrowKind): List<BoardArrow> =
    chunked(SQUARE_NAME_LENGTH).zipWithNext { from, to -> BoardArrow(from, to, kind) }

fun keySquareHighlights(idea: BoardIdea?): Map<String, SquareHighlight> =
    idea?.keySquares.orEmpty().associateWith { SquareHighlight.KEY }

@Composable
fun IdeasToggle(areIdeasVisible: Boolean, onToggle: () -> Unit) {
    IconToggleButton(checked = areIdeasVisible, onCheckedChange = { onToggle() }) {
        Icon(
            painterResource(R.drawable.ic_arrows),
            contentDescription = if (areIdeasVisible) "Hide arrows" else "Show arrows",
            tint = if (areIdeasVisible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ArrowLegend(idea: BoardIdea?) {
    if (idea == null) return

    FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        if (idea.controls.isNotEmpty()) LegendItem("Controls now") { LegendLine(ArrowKind.CONTROL) }
        if (idea.plans.isNotEmpty()) LegendItem("Plan") { LegendLine(ArrowKind.PLAN) }
        if (idea.keySquares.isNotEmpty()) {
            LegendItem("Key square") {
                Box(Modifier.size(12.dp).background(SquareHighlight.KEY.color, RoundedCornerShape(2.dp)))
            }
        }
    }
}

@Composable
private fun LegendItem(label: String, marker: @Composable () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        marker()
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun LegendLine(kind: ArrowKind) {
    Canvas(Modifier.size(LEGEND_LINE_SIZE)) {
        drawLine(
            color = kind.color,
            start = Offset(x = 0f, y = center.y),
            end = Offset(x = size.width, y = center.y),
            strokeWidth = size.height,
        )
    }
}
