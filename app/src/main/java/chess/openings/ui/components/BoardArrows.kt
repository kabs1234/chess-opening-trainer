package chess.openings.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer

private const val BOARD_SIZE = 8
private const val ARROW_OPACITY = 0.85f
private const val FADE_IN_MILLIS = 250
private const val SHAFT_WIDTH_RATIO = 0.15f
private const val HEAD_LENGTH_RATIO = 0.36f
private const val HEAD_WIDTH_RATIO = 0.44f
private const val START_OFFSET_RATIO = 0.25f

enum class ArrowKind(val color: Color) {
    CONTROL(Color(0xFFE06C1B)),
    PLAN(Color(0xFF2B73C4)),
}

data class BoardArrow(val from: String, val to: String, val kind: ArrowKind)

@Composable
fun BoardArrows(arrows: List<BoardArrow>, isFlipped: Boolean, modifier: Modifier = Modifier) {
    val visibility = remember(arrows) { Animatable(initialValue = 0f) }
    LaunchedEffect(arrows) { visibility.animateTo(targetValue = 1f, animationSpec = tween(FADE_IN_MILLIS)) }

    Canvas(
        modifier.graphicsLayer {
            alpha = ARROW_OPACITY * visibility.value
            compositingStrategy = CompositingStrategy.Offscreen
        },
    ) {
        val grid = BoardGrid(squareSize = size.width / BOARD_SIZE, isFlipped = isFlipped)
        arrows.forEach { arrow -> drawArrow(arrow, grid) }
    }
}

private data class BoardGrid(val squareSize: Float, val isFlipped: Boolean) {
    fun centerOf(square: String): Offset {
        val file = square[0] - 'a'
        val rank = square[1] - '1'
        val column = if (isFlipped) BOARD_SIZE - 1 - file else file
        val row = if (isFlipped) rank else BOARD_SIZE - 1 - rank
        return Offset((column + 0.5f) * squareSize, (row + 0.5f) * squareSize)
    }
}

private fun DrawScope.drawArrow(arrow: BoardArrow, grid: BoardGrid) {
    val start = grid.centerOf(arrow.from)
    val tip = grid.centerOf(arrow.to)
    val direction = (tip - start).let { it / it.getDistance() }
    val headBase = tip - direction * (grid.squareSize * HEAD_LENGTH_RATIO)

    drawLine(
        color = arrow.kind.color,
        start = start + direction * (grid.squareSize * START_OFFSET_RATIO),
        end = headBase + direction,
        strokeWidth = grid.squareSize * SHAFT_WIDTH_RATIO,
        cap = StrokeCap.Round,
    )
    drawPath(arrowHead(tip, headBase), arrow.kind.color)
}

private fun arrowHead(tip: Offset, base: Offset): Path {
    val length = tip - base
    val side = Offset(-length.y, length.x) * (HEAD_WIDTH_RATIO / HEAD_LENGTH_RATIO / 2)
    return Path().apply {
        moveTo(tip.x, tip.y)
        lineTo(base.x + side.x, base.y + side.y)
        lineTo(base.x - side.x, base.y - side.y)
        close()
    }
}
