package to.wim.snoozer.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp

/** Width and height of the drawing, in the units its shapes are given in. */
private const val ArtWidth = 280f
private const val ArtHeight = 160f

/**
 * The picture at the top of a page about a Quick Settings tile: the top of a phone with Android's
 * Quick Settings open, the brightness bar and four tiles, the [highlighted] ones in the primary
 * colour with [icon]. It only shows what the page is about, so screen readers skip it. Drawn with
 * the theme's colour roles, so it follows light and dark theme and dynamic color.
 */
@Composable
fun QuickSettingsIllustration(
    icon: Painter,
    modifier: Modifier = Modifier,
    highlighted: Set<Int> = setOf(1),
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(start = TileDefaults.Margin, end = TileDefaults.Margin, top = 12.dp)
                .clearAndSetSemantics {},
        shape = TileDefaults.GroupShape,
        color = TileDefaults.color,
    ) {
        // No larger than on a phone held upright; on its side it would fill the screen.
        Canvas(Modifier.readableWidth(max = 380.dp).aspectRatio(ArtWidth / ArtHeight)) {
            val s = size.width / ArtWidth
            clipRect {
                scale(s, pivot = Offset.Zero) {
                    // The phone, cut off by the bottom edge, with its side button.
                    roundRect(230f, 92f, 4f, 37f, 2f, colors.onSurface)
                    drawRoundRect(colors.surfaceContainerLowest, Offset(56f, 18f), Size(170f, 356f), CornerRadius(25f))
                    drawRoundRect(colors.onSurface, Offset(56f, 18f), Size(170f, 356f), CornerRadius(25f), style = Stroke(6f))
                    // Status bar: the clock and a status icon.
                    roundRect(69f, 34f, 39f, 14f, 7f, colors.surfaceContainerHigh)
                    drawCircle(colors.tertiaryContainer, 7f, Offset(202f, 41f))
                    // Brightness bar, then two rows of two tiles.
                    roundRect(69f, 71f, 140f, 18f, 9f, colors.surfaceContainerHigh)
                    val tiles = listOf(Offset(69f, 98f), Offset(141f, 98f), Offset(69f, 128f), Offset(141f, 128f))
                    tiles.forEachIndexed { index, at ->
                        val on = index in highlighted
                        roundRect(at.x, at.y, 68f, 26f, 13f, if (on) colors.primary else colors.surfaceContainerHigh)
                        if (on) tileIcon(icon, Offset(at.x + 8f, at.y + 5f), colors.onPrimary)
                    }
                }
            }
        }
    }
}

private fun DrawScope.roundRect(
    x: Float,
    y: Float,
    width: Float,
    height: Float,
    radius: Float,
    color: Color,
) = drawRoundRect(color, Offset(x, y), Size(width, height), CornerRadius(radius))

/** A tile's 16-unit icon, the way Android draws it at the start of a tile. */
private fun DrawScope.tileIcon(
    icon: Painter,
    at: Offset,
    tint: Color,
) = translate(at.x, at.y) {
    with(icon) { draw(Size(16f, 16f), colorFilter = ColorFilter.tint(tint)) }
}
