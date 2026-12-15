package to.wim.snoozer.ui.home

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toPath
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.graphics.shapes.Morph

/**
 * The toggle's shapes from the Material 3 Expressive shape set ([MaterialShapes]): the 9-sided
 * cookie at rest and the soft 8-leaf clover while snoozing. The polygons fill the unit square (0..1).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
object ExpressiveShapes {
    val CookieToFlower: Morph by lazy { Morph(MaterialShapes.Cookie9Sided, MaterialShapes.Clover8Leaf) }

    /** Degrees between identical orientations of the cookie; used to settle rotation nicely. */
    const val COOKIE_SYMMETRY_DEGREES = 360f / 9
}

/**
 * A [Shape] that draws [morph] at [progress] (0 = start, 1 = end), rotated by [rotation] degrees
 * around the centre and scaled to fill the layout bounds.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
class MorphShape(
    private val morph: Morph,
    private val progress: Float,
    private val rotation: Float = 0f,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val path = morph.toPath(progress.coerceIn(0f, 1f))
        val matrix =
            Matrix().apply {
                translate(size.width / 2f, size.height / 2f)
                rotateZ(rotation)
                scale(size.width, size.height)
                translate(-0.5f, -0.5f)
            }
        path.transform(matrix)
        return Outline.Generic(path)
    }
}
