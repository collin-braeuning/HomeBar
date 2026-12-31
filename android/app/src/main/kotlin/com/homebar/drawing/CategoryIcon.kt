package com.homebar.drawing

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.homebar.catalog.Look
import com.homebar.ingredients.IngredientCategory
import com.homebar.theme.DarkNeutral
import com.homebar.theme.HomeBarTheme
import com.homebar.theme.IngredientTileSize
import com.homebar.theme.LocalNeutralColors
import com.homebar.theme.bareInk
import com.homebar.theme.iconEdge
import com.homebar.theme.ingredientInk
import com.homebar.theme.rgb

// The shapes and pictures are those of design/screens/android-ingredients.html and the states
// beside it: a scalloped shape in a 100 by 100 box, with a 24 by 24 picture on it.

/**
 * A category's picture on its scalloped shape, which is the ingredient's own [color] with an edge inside
 * it (PAN-076). With [bareOn], the color behind it, there is no shape and the picture fills the whole
 * size, as a compact buy suggestion draws it (REC-076). Decoration: assistive technology skips it.
 */
@Composable
internal fun CategoryIcon(
  category: IngredientCategory,
  color: Int,
  modifier: Modifier = Modifier,
  bareOn: Color? = null,
) {
  val fill = rgb(color)
  val dark = LocalNeutralColors.current == DarkNeutral
  val ink = remember(color, bareOn == null, dark) { if (bareOn != null) bareInk(color, dark) else ingredientInk(color) }
  val edge = remember(color) { iconEdge(color) }
  // What shows through a cut: the shape the picture sits on, or what is behind a bare one.
  val gap = bareOn ?: fill
  val drawing = remember(category) { drawings.getValue(category) }
  val shape = remember(category) { path(drawing.shape) }
  val layers = remember(category) { drawing.layers.map { it to path(it.path) } }
  Canvas(modifier) {
    fun DrawScope.picture() {
      layers.forEach { (layer, path) ->
        val paint = if (layer.cut) gap else ink
        if (layer.stroke > 0f) {
          drawPath(path, paint, style = Stroke(layer.stroke, cap = StrokeCap.Round))
        } else {
          drawPath(path, paint)
        }
      }
    }
    if (bareOn != null) {
      scale(size.minDimension / PICTURE_BOX, pivot = Offset.Zero) { picture() }
    } else {
      val fit = size.minDimension / SHAPE_BOX
      // Twice as wide as it shows, since the half outside the shape is clipped away.
      val outline = Stroke(EDGE_WIDTH.toPx() * 2 / fit)
      scale(fit, pivot = Offset.Zero) {
        drawPath(shape, fill)
        clipPath(shape) { drawPath(shape, edge, style = outline) }
        translate(PICTURE_OFFSET, PICTURE_OFFSET) {
          scale(PICTURE_SCALE, pivot = Offset.Zero) { picture() }
        }
      }
    }
  }
}

private fun path(data: String): Path = PathParser().parsePathString(data).toPath()

private const val SHAPE_BOX = 100f

/** How wide the edge inside the shape shows (PAN-076). */
private val EDGE_WIDTH = 1.5.dp

/** The shape an icon's placeholder takes: one of the categories' scallops, whichever tile it stands for. */
internal val CATEGORY_SCALLOP: String get() = SCALLOP_1
private const val PICTURE_BOX = 24f
private const val PICTURE_OFFSET = 25f
private const val PICTURE_SCALE = 2.1f

private class Layer(val path: String, val cut: Boolean = false, val stroke: Float = 0f)

private class Drawing(val shape: String, val layers: List<Layer>)

private const val SCALLOP_1 =
  "M99.0 50.0C99.0 51.4 98.6 52.9 98.0 54.2C97.5 55.5 96.5 56.8 95.6 58.0C94.7 59.3 93.7 60.3 92.9" +
    " 61.5C92.1 62.6 91.4 63.7 91.0 64.9C90.5 66.1 90.4 67.4 90.2 68.8C90.1 70.1 90.2 71.7 90.1 73.2" +
    "C90.0 74.6 89.9 76.3 89.5 77.7C89.1 79.0 88.4 80.4 87.5 81.5C86.6 82.6 85.4 83.4 84.1 84.1C82.8" +
    " 84.8 81.2 85.1 79.8 85.5C78.3 85.9 76.8 86.0 75.5 86.4C74.1 86.8 72.9 87.1 71.8 87.8C70.7 88.4" +
    " 69.8 89.3 68.8 90.2C67.8 91.2 66.9 92.5 65.8 93.5C64.8 94.6 63.7 95.8 62.5 96.6C61.3 97.4 59.9" +
    " 98.0 58.5 98.3C57.1 98.5 55.6 98.4 54.2 98.0C52.8 97.7 51.3 96.9 50.0 96.3C48.7 95.7 47.4 94.8" +
    " 46.1 94.2C44.9 93.7 43.7 93.2 42.4 92.9C41.2 92.7 39.9 92.8 38.5 92.9C37.1 93.0 35.6 93.4 34.2" +
    " 93.5C32.7 93.6 31.1 93.9 29.6 93.7C28.2 93.5 26.7 93.1 25.5 92.4C24.3 91.7 23.2 90.7 22.3 89.5" +
    "C21.5 88.3 20.9 86.8 20.2 85.5C19.6 84.1 19.2 82.6 18.6 81.4C18.0 80.2 17.4 79.0 16.6 78.0C15.8" +
    " 77.0 14.7 76.3 13.6 75.5C12.5 74.7 11.1 74.0 9.9 73.2C8.7 72.3 7.3 71.4 6.3 70.4C5.3 69.3 4.4" +
    " 68.1 4.0 66.8C3.5 65.4 3.4 63.9 3.4 62.5C3.5 61.0 4.0 59.5 4.4 58.0C4.8 56.6 5.4 55.2 5.8 53.9" +
    "C6.1 52.5 6.4 51.3 6.4 50.0C6.4 48.7 6.1 47.5 5.8 46.1C5.4 44.8 4.8 43.4 4.4 42.0C4.0 40.5 3.5" +
    " 39.0 3.4 37.5C3.4 36.1 3.5 34.6 4.0 33.2C4.4 31.9 5.3 30.7 6.3 29.6C7.3 28.6 8.7 27.7 9.9 26.8" +
    "C11.1 26.0 12.5 25.3 13.6 24.5C14.7 23.7 15.8 23.0 16.6 22.0C17.4 21.0 18.0 19.8 18.6 18.6C19.2" +
    " 17.4 19.6 15.9 20.2 14.5C20.9 13.2 21.5 11.7 22.3 10.5C23.2 9.3 24.3 8.3 25.5 7.6C26.7 6.9 28.2" +
    " 6.5 29.6 6.3C31.1 6.1 32.7 6.4 34.2 6.5C35.6 6.6 37.1 7.0 38.5 7.1C39.9 7.2 41.2 7.3 42.4 7.1" +
    "C43.7 6.8 44.9 6.3 46.1 5.8C47.4 5.2 48.7 4.3 50.0 3.7C51.3 3.1 52.8 2.3 54.2 2.0C55.6 1.6 57.1" +
    " 1.5 58.5 1.7C59.9 2.0 61.3 2.6 62.5 3.4C63.7 4.2 64.8 5.4 65.8 6.5C66.9 7.5 67.8 8.8 68.8 9.8" +
    "C69.8 10.7 70.7 11.6 71.8 12.2C72.9 12.9 74.1 13.2 75.5 13.6C76.8 14.0 78.3 14.1 79.8 14.5C81.2" +
    " 14.9 82.8 15.2 84.1 15.9C85.4 16.6 86.6 17.4 87.5 18.5C88.4 19.6 89.1 21.0 89.5 22.3C89.9 23.7" +
    " 90.0 25.4 90.1 26.8C90.2 28.3 90.1 29.9 90.2 31.2C90.4 32.6 90.5 33.9 91.0 35.1C91.4 36.3 92.1" +
    " 37.4 92.9 38.5C93.7 39.7 94.7 40.7 95.6 42.0C96.5 43.2 97.5 44.5 98.0 45.8C98.6 47.1 99.0 48.6" +
    " 99.0 50.0z"

private const val SCALLOP_2 =
  "M84.6 84.6C82.5 86.8 79.3 88.4 76.3 89.3C73.2 90.2 69.6 90.0 66.5 89.8C63.4 89.7 60.4 88.6 57.6" +
    " 88.2C54.9 87.8 52.5 87.2 50.0 87.2C47.5 87.2 45.1 87.8 42.4 88.2C39.6 88.6 36.6 89.7 33.5 89.8" +
    "C30.4 90.0 26.8 90.2 23.7 89.3C20.7 88.4 17.5 86.8 15.4 84.6C13.2 82.5 11.6 79.3 10.7 76.3C9.8" +
    " 73.2 10.0 69.6 10.2 66.5C10.3 63.4 11.4 60.4 11.8 57.6C12.2 54.9 12.8 52.5 12.8 50.0C12.8 47.5" +
    " 12.2 45.1 11.8 42.4C11.4 39.6 10.3 36.6 10.2 33.5C10.0 30.4 9.8 26.8 10.7 23.7C11.6 20.7 13.2" +
    " 17.5 15.4 15.4C17.5 13.2 20.7 11.6 23.7 10.7C26.8 9.8 30.4 10.0 33.5 10.2C36.6 10.3 39.6 11.4" +
    " 42.4 11.8C45.1 12.2 47.5 12.8 50.0 12.8C52.5 12.8 54.9 12.2 57.6 11.8C60.4 11.4 63.4 10.3 66.5" +
    " 10.2C69.6 10.0 73.2 9.8 76.3 10.7C79.3 11.6 82.5 13.2 84.6 15.4C86.8 17.5 88.4 20.7 89.3 23.7" +
    "C90.2 26.8 90.0 30.4 89.8 33.5C89.7 36.6 88.6 39.6 88.2 42.4C87.8 45.1 87.2 47.5 87.2 50.0C87.2" +
    " 52.5 87.8 54.9 88.2 57.6C88.6 60.4 89.7 63.4 89.8 66.5C90.0 69.6 90.2 73.2 89.3 76.3C88.4 79.3" +
    " 86.8 82.5 84.6 84.6z"

private const val SCALLOP_3 =
  "M99.0 50.0C99.0 51.1 98.7 52.1 98.3 53.2C97.8 54.2 97.0 55.2 96.4 56.1C95.7 57.1 94.9 57.9 94.4" +
    " 58.8C93.8 59.7 93.3 60.6 93.1 61.5C92.8 62.5 92.8 63.5 92.8 64.5C92.9 65.6 93.1 66.8 93.2 67.9" +
    "C93.3 69.0 93.5 70.3 93.4 71.4C93.2 72.5 93.0 73.6 92.4 74.5C91.9 75.4 91.1 76.2 90.2 76.9C89.3" +
    " 77.5 88.2 78.0 87.1 78.5C86.1 79.0 84.9 79.3 84.0 79.8C83.1 80.3 82.2 80.8 81.5 81.5C80.8 82.2" +
    " 80.3 83.1 79.8 84.0C79.3 84.9 79.0 86.1 78.5 87.1C78.0 88.2 77.5 89.3 76.9 90.2C76.2 91.1 75.4" +
    " 91.9 74.5 92.4C73.6 93.0 72.5 93.2 71.4 93.4C70.3 93.5 69.0 93.3 67.9 93.2C66.8 93.1 65.6 92.9" +
    " 64.5 92.8C63.5 92.8 62.5 92.8 61.5 93.1C60.6 93.3 59.7 93.8 58.8 94.4C57.9 94.9 57.1 95.7 56.1" +
    " 96.4C55.2 97.0 54.2 97.8 53.2 98.3C52.1 98.7 51.1 99.0 50.0 99.0C48.9 99.0 47.9 98.7 46.8 98.3" +
    "C45.8 97.8 44.8 97.0 43.9 96.4C42.9 95.7 42.1 94.9 41.2 94.4C40.3 93.8 39.4 93.3 38.5 93.1C37.5" +
    " 92.8 36.5 92.8 35.5 92.8C34.4 92.9 33.2 93.1 32.1 93.2C31.0 93.3 29.7 93.5 28.6 93.4C27.5 93.2" +
    " 26.4 93.0 25.5 92.4C24.6 91.9 23.8 91.1 23.1 90.2C22.5 89.3 22.0 88.2 21.5 87.1C21.0 86.1 20.7" +
    " 84.9 20.2 84.0C19.7 83.1 19.2 82.2 18.5 81.5C17.8 80.8 16.9 80.3 16.0 79.8C15.1 79.3 13.9 79.0" +
    " 12.9 78.5C11.8 78.0 10.7 77.5 9.8 76.9C8.9 76.2 8.1 75.4 7.6 74.5C7.0 73.6 6.8 72.5 6.6 71.4" +
    "C6.5 70.3 6.7 69.0 6.8 67.9C6.9 66.8 7.1 65.6 7.2 64.5C7.2 63.5 7.2 62.5 6.9 61.5C6.7 60.6 6.2" +
    " 59.7 5.6 58.8C5.1 57.9 4.3 57.1 3.6 56.1C3.0 55.2 2.2 54.2 1.7 53.2C1.3 52.1 1.0 51.1 1.0 50.0" +
    "C1.0 48.9 1.3 47.9 1.7 46.8C2.2 45.8 3.0 44.8 3.6 43.9C4.3 42.9 5.1 42.1 5.6 41.2C6.2 40.3 6.7" +
    " 39.4 6.9 38.5C7.2 37.5 7.2 36.5 7.2 35.5C7.1 34.4 6.9 33.2 6.8 32.1C6.7 31.0 6.5 29.7 6.6 28.6" +
    "C6.8 27.5 7.0 26.4 7.6 25.5C8.1 24.6 8.9 23.8 9.8 23.1C10.7 22.5 11.8 22.0 12.9 21.5C13.9 21.0" +
    " 15.1 20.7 16.0 20.2C16.9 19.7 17.8 19.2 18.5 18.5C19.2 17.8 19.7 16.9 20.2 16.0C20.7 15.1 21.0" +
    " 13.9 21.5 12.9C22.0 11.8 22.5 10.7 23.1 9.8C23.8 8.9 24.6 8.1 25.5 7.6C26.4 7.0 27.5 6.8 28.6" +
    " 6.6C29.7 6.5 31.0 6.7 32.1 6.8C33.2 6.9 34.4 7.1 35.5 7.2C36.5 7.2 37.5 7.2 38.5 6.9C39.4 6.7" +
    " 40.3 6.2 41.2 5.6C42.1 5.1 42.9 4.3 43.9 3.6C44.8 3.0 45.8 2.2 46.8 1.7C47.9 1.3 48.9 1.0 50.0" +
    " 1.0C51.1 1.0 52.1 1.3 53.2 1.7C54.2 2.2 55.2 3.0 56.1 3.6C57.1 4.3 57.9 5.1 58.8 5.6C59.7 6.2" +
    " 60.6 6.7 61.5 6.9C62.5 7.2 63.5 7.2 64.5 7.2C65.6 7.1 66.8 6.9 67.9 6.8C69.0 6.7 70.3 6.5 71.4" +
    " 6.6C72.5 6.8 73.6 7.0 74.5 7.6C75.4 8.1 76.2 8.9 76.9 9.8C77.5 10.7 78.0 11.8 78.5 12.9C79.0" +
    " 13.9 79.3 15.1 79.8 16.0C80.3 16.9 80.8 17.8 81.5 18.5C82.2 19.2 83.1 19.7 84.0 20.2C84.9 20.7" +
    " 86.1 21.0 87.1 21.5C88.2 22.0 89.3 22.5 90.2 23.1C91.1 23.8 91.9 24.6 92.4 25.5C93.0 26.4 93.2" +
    " 27.5 93.4 28.6C93.5 29.7 93.3 31.0 93.2 32.1C93.1 33.2 92.9 34.4 92.8 35.5C92.8 36.5 92.8 37.5" +
    " 93.1 38.5C93.3 39.4 93.8 40.3 94.4 41.2C94.9 42.1 95.7 42.9 96.4 43.9C97.0 44.8 97.8 45.8 98.3" +
    " 46.8C98.7 47.9 99.0 48.9 99.0 50.0z"

private const val SCALLOP_4 =
  "M99.0 50.0C99.0 51.6 98.5 53.2 97.8 54.7C97.0 56.2 95.8 57.6 94.7 58.9C93.6 60.2 92.2 61.3 91.3" +
    " 62.5C90.3 63.7 89.5 64.8 88.9 66.1C88.4 67.4 88.2 68.8 88.1 70.3C87.9 71.9 88.0 73.6 87.9 75.3" +
    "C87.7 77.0 87.6 78.9 87.1 80.4C86.6 82.0 85.8 83.5 84.6 84.6C83.5 85.8 82.0 86.6 80.4 87.1C78.9" +
    " 87.6 77.0 87.7 75.3 87.9C73.6 88.0 71.9 87.9 70.3 88.1C68.8 88.2 67.4 88.4 66.1 88.9C64.8 89.5" +
    " 63.7 90.3 62.5 91.3C61.3 92.2 60.2 93.6 58.9 94.7C57.6 95.8 56.2 97.0 54.7 97.8C53.2 98.5 51.6" +
    " 99.0 50.0 99.0C48.4 99.0 46.8 98.5 45.3 97.8C43.8 97.0 42.4 95.8 41.1 94.7C39.8 93.6 38.7 92.2" +
    " 37.5 91.3C36.3 90.3 35.2 89.5 33.9 88.9C32.6 88.4 31.2 88.2 29.7 88.1C28.1 87.9 26.4 88.0 24.7" +
    " 87.9C23.0 87.7 21.1 87.6 19.6 87.1C18.0 86.6 16.5 85.8 15.4 84.6C14.2 83.5 13.4 82.0 12.9 80.4" +
    "C12.4 78.9 12.3 77.0 12.1 75.3C12.0 73.6 12.1 71.9 11.9 70.3C11.8 68.8 11.6 67.4 11.1 66.1C10.5" +
    " 64.8 9.7 63.7 8.7 62.5C7.8 61.3 6.4 60.2 5.3 58.9C4.2 57.6 3.0 56.2 2.2 54.7C1.5 53.2 1.0 51.6" +
    " 1.0 50.0C1.0 48.4 1.5 46.8 2.2 45.3C3.0 43.8 4.2 42.4 5.3 41.1C6.4 39.8 7.8 38.7 8.7 37.5C9.7" +
    " 36.3 10.5 35.2 11.1 33.9C11.6 32.6 11.8 31.2 11.9 29.7C12.1 28.1 12.0 26.4 12.1 24.7C12.3 23.0" +
    " 12.4 21.1 12.9 19.6C13.4 18.0 14.2 16.5 15.4 15.4C16.5 14.2 18.0 13.4 19.6 12.9C21.1 12.4 23.0" +
    " 12.3 24.7 12.1C26.4 12.0 28.1 12.1 29.7 11.9C31.2 11.8 32.6 11.6 33.9 11.1C35.2 10.5 36.3 9.7" +
    " 37.5 8.7C38.7 7.8 39.8 6.4 41.1 5.3C42.4 4.2 43.8 3.0 45.3 2.2C46.8 1.5 48.4 1.0 50.0 1.0C51.6" +
    " 1.0 53.2 1.5 54.7 2.2C56.2 3.0 57.6 4.2 58.9 5.3C60.2 6.4 61.3 7.8 62.5 8.7C63.7 9.7 64.8 10.5" +
    " 66.1 11.1C67.4 11.6 68.8 11.8 70.3 11.9C71.9 12.1 73.6 12.0 75.3 12.1C77.0 12.3 78.9 12.4 80.4" +
    " 12.9C82.0 13.4 83.5 14.2 84.6 15.4C85.8 16.5 86.6 18.0 87.1 19.6C87.6 21.1 87.7 23.0 87.9 24.7" +
    "C88.0 26.4 87.9 28.1 88.1 29.7C88.2 31.2 88.4 32.6 88.9 33.9C89.5 35.2 90.3 36.3 91.3 37.5C92.2" +
    " 38.7 93.6 39.8 94.7 41.1C95.8 42.4 97.0 43.8 97.8 45.3C98.5 46.8 99.0 48.4 99.0 50.0z"

private const val SCALLOP_5 =
  "M99.0 50.0C99.0 52.1 98.4 54.3 97.4 56.2C96.5 58.2 94.9 60.0 93.5 61.7C92.2 63.3 90.4 64.7 89.1" +
    " 66.2C87.8 67.7 86.6 69.0 85.6 70.6C84.7 72.2 84.2 73.9 83.6 75.8C82.9 77.6 82.6 79.8 81.9 81.9" +
    "C81.1 83.9 80.4 86.2 79.1 88.0C77.9 89.7 76.3 91.4 74.5 92.4C72.7 93.5 70.5 94.0 68.3 94.2C66.2" +
    " 94.4 63.8 93.9 61.7 93.5C59.5 93.2 57.5 92.3 55.5 91.9C53.6 91.5 51.8 91.2 50.0 91.2C48.2 91.2" +
    " 46.4 91.5 44.5 91.9C42.5 92.3 40.5 93.2 38.3 93.5C36.2 93.9 33.8 94.4 31.7 94.2C29.5 94.0 27.3" +
    " 93.5 25.5 92.4C23.7 91.4 22.1 89.7 20.9 88.0C19.6 86.2 18.9 83.9 18.1 81.9C17.4 79.8 17.1 77.6" +
    " 16.4 75.8C15.8 73.9 15.3 72.2 14.4 70.6C13.4 69.0 12.2 67.7 10.9 66.2C9.6 64.7 7.8 63.3 6.5" +
    " 61.7C5.1 60.0 3.5 58.2 2.6 56.2C1.6 54.3 1.0 52.1 1.0 50.0C1.0 47.9 1.6 45.7 2.6 43.8C3.5 41.8" +
    " 5.1 40.0 6.5 38.3C7.8 36.7 9.6 35.3 10.9 33.8C12.2 32.3 13.4 31.0 14.4 29.4C15.3 27.8 15.8 26.1" +
    " 16.4 24.2C17.1 22.4 17.4 20.2 18.1 18.1C18.9 16.1 19.6 13.8 20.9 12.0C22.1 10.3 23.7 8.6 25.5" +
    " 7.6C27.3 6.5 29.5 6.0 31.7 5.8C33.8 5.6 36.2 6.1 38.3 6.5C40.5 6.8 42.5 7.7 44.5 8.1C46.4 8.5" +
    " 48.2 8.8 50.0 8.8C51.8 8.8 53.6 8.5 55.5 8.1C57.5 7.7 59.5 6.8 61.7 6.5C63.8 6.1 66.2 5.6 68.3" +
    " 5.8C70.5 6.0 72.7 6.5 74.5 7.6C76.3 8.6 77.9 10.3 79.1 12.0C80.4 13.8 81.1 16.1 81.9 18.1C82.6" +
    " 20.2 82.9 22.4 83.6 24.2C84.2 26.1 84.7 27.8 85.6 29.4C86.6 31.0 87.8 32.3 89.1 33.8C90.4 35.3" +
    " 92.2 36.7 93.5 38.3C94.9 40.0 96.5 41.8 97.4 43.8C98.4 45.7 99.0 47.9 99.0 50.0z"

private const val SCALLOP_6 =
  "M99.0 50.0C99.0 51.8 98.5 53.7 97.8 55.4C97.0 57.1 95.8 58.7 94.7 60.2C93.6 61.7 92.2 63.0 91.1" +
    " 64.4C90.1 65.8 89.1 67.0 88.4 68.5C87.7 70.0 87.3 71.5 86.9 73.2C86.5 74.9 86.3 76.8 85.8 78.6" +
    "C85.3 80.4 84.9 82.4 84.0 84.0C83.1 85.6 82.0 87.2 80.6 88.3C79.1 89.4 77.4 90.2 75.6 90.7C73.8" +
    " 91.2 71.7 91.2 69.9 91.3C68.0 91.3 66.1 91.1 64.4 91.1C62.7 91.2 61.1 91.2 59.5 91.6C57.9 91.9" +
    " 56.5 92.6 54.9 93.3C53.3 94.0 51.7 95.1 50.0 95.8C48.3 96.6 46.4 97.4 44.6 97.8C42.8 98.1 40.8" +
    " 98.2 39.1 97.8C37.3 97.4 35.6 96.5 34.1 95.4C32.6 94.3 31.3 92.7 30.1 91.3C28.9 89.9 27.9 88.2" +
    " 26.8 86.9C25.7 85.6 24.7 84.3 23.4 83.3C22.1 82.3 20.7 81.6 19.2 80.8C17.7 80.0 15.8 79.4 14.2" +
    " 78.6C12.5 77.7 10.7 76.8 9.3 75.6C7.9 74.4 6.6 72.9 5.9 71.3C5.1 69.6 4.7 67.7 4.6 65.9C4.5" +
    " 64.0 5.0 62.0 5.3 60.2C5.7 58.4 6.4 56.6 6.7 54.9C7.1 53.2 7.4 51.6 7.4 50.0C7.4 48.4 7.1 46.8" +
    " 6.7 45.1C6.4 43.4 5.7 41.6 5.3 39.8C5.0 38.0 4.5 36.0 4.6 34.1C4.7 32.3 5.1 30.4 5.9 28.7C6.6" +
    " 27.1 7.9 25.6 9.3 24.4C10.7 23.2 12.5 22.3 14.2 21.4C15.8 20.6 17.7 20.0 19.2 19.2C20.7 18.4" +
    " 22.1 17.7 23.4 16.7C24.7 15.7 25.7 14.4 26.8 13.1C27.9 11.8 28.9 10.1 30.1 8.7C31.3 7.3 32.6" +
    " 5.7 34.1 4.6C35.6 3.5 37.3 2.6 39.1 2.2C40.8 1.8 42.8 1.9 44.6 2.2C46.4 2.6 48.3 3.4 50.0 4.2" +
    "C51.7 4.9 53.3 6.0 54.9 6.7C56.5 7.4 57.9 8.1 59.5 8.4C61.1 8.8 62.7 8.8 64.4 8.9C66.1 8.9 68.0" +
    " 8.7 69.9 8.7C71.7 8.8 73.8 8.8 75.6 9.3C77.4 9.8 79.1 10.6 80.6 11.7C82.0 12.8 83.1 14.4 84.0" +
    " 16.0C84.9 17.6 85.3 19.6 85.8 21.4C86.3 23.2 86.5 25.1 86.9 26.8C87.3 28.5 87.7 30.0 88.4 31.5" +
    "C89.1 33.0 90.1 34.2 91.1 35.6C92.2 37.0 93.6 38.3 94.7 39.8C95.8 41.3 97.0 42.9 97.8 44.6C98.5" +
    " 46.3 99.0 48.2 99.0 50.0z"

/** The shape behind the drawing in a recipe's header, and the one behind a step's number. */
internal const val HEADER_SCALLOP = SCALLOP_3
internal const val STEP_SCALLOP = SCALLOP_6

private val drawings: Map<IngredientCategory, Drawing> =
  mapOf(
    IngredientCategory.SPIRIT to
      Drawing(
        SCALLOP_1,
        listOf(
          Layer(
            "M9.2 2h5.6v5.2l2.7 3.6V20.5a1.5 1.5 0 0 1-1.5 1.5H8a1.5 1.5 0 0 1-1.5-1.5V10.8l2.7-3.6z",
          ),
          Layer(
            "M6.5 13h11v4.5h-11z",
            cut = true,
          ),
        ),
      ),
    IngredientCategory.LIQUEUR to
      Drawing(
        SCALLOP_2,
        listOf(
          Layer(
            "M10 2h4v5.5c3.7 1.2 6 4 6 7.5 0 4.2-3 7-8 7s-8-2.8-8-7c0-3.5 2.3-6.3 6-7.5z",
          ),
          Layer(
            "M9 14.8a3 3 0 1 0 6 0a3 3 0 1 0 -6 0z",
            cut = true,
          ),
        ),
      ),
    IngredientCategory.MIXER to
      Drawing(
        SCALLOP_3,
        listOf(
          Layer(
            "M3 15a6 6 0 1 0 12 0a6 6 0 1 0 -12 0z",
          ),
          Layer(
            "M14 9a3.5 3.5 0 1 0 7 0a3.5 3.5 0 1 0 -7 0z",
          ),
          Layer(
            "M8.3 4.5a2.2 2.2 0 1 0 4.4 0a2.2 2.2 0 1 0 -4.4 0z",
          ),
        ),
      ),
    IngredientCategory.JUICE to
      Drawing(
        SCALLOP_4,
        listOf(
          Layer(
            "M1.5 8h21a10.5 10.5 0 0 1-21 0z",
          ),
          Layer(
            "M12 9.8v6.2M10.3 9.8l-5 4.2M13.7 9.8l5 4.2",
            cut = true,
            stroke = 1.7f,
          ),
        ),
      ),
    IngredientCategory.SYRUP to
      Drawing(
        SCALLOP_5,
        listOf(
          Layer(
            "M12 2s7.2 7.8 7.2 13a7.2 7.2 0 0 1-14.4 0C4.8 9.8 12 2 12 2z",
          ),
        ),
      ),
    IngredientCategory.BITTERS to
      Drawing(
        SCALLOP_6,
        listOf(
          Layer(
            "M12 1.5h0a2.3 2.3 0 0 1 2.3 2.3v0.4a2.3 2.3 0 0 1 -2.3 2.3h-0a2.3 2.3 0 0 1 -2.3 -2.3v-0.4a2.3" +
              " 2.3 0 0 1 2.3 -2.3z",
          ),
          Layer(
            "M8 7.5h8v2.5h-8z",
          ),
          Layer(
            "M7 11h10v9.5a1.5 1.5 0 0 1-1.5 1.5h-7A1.5 1.5 0 0 1 7 20.5z",
          ),
          Layer(
            "M7 13.8h10v4h-10z",
            cut = true,
          ),
        ),
      ),
    IngredientCategory.GARNISH to
      Drawing(
        SCALLOP_1,
        listOf(
          Layer(
            "M3.5 20.5C2 9 9 2.5 21 3c.5 12-6 19-17.5 17.5z",
          ),
          Layer(
            "M4 20L14.5 9.5",
            cut = true,
            stroke = 1.7f,
          ),
        ),
      ),
    IngredientCategory.OTHER to
      Drawing(
        SCALLOP_2,
        listOf(
          Layer(
            "M7 2h10a1 1 0 0 1 1 1v2a1 1 0 0 1 -1 1h-10a1 1 0 0 1 -1 -1v-2a1 1 0 0 1 1 -1z",
          ),
          Layer(
            "M5 7.5h14v12a2.5 2.5 0 0 1-2.5 2.5h-9A2.5 2.5 0 0 1 5 19.5z",
          ),
        ),
      ),
  )

@Composable
private fun CategoryIcons() {
  Surface {
    Row {
      IngredientCategory.entries.forEach {
        CategoryIcon(it, Look.DEFAULT.color, Modifier.size(IngredientTileSize.Icon))
      }
    }
  }
}

@Preview
@Composable
private fun CategoryIconsLightPreview() {
  HomeBarTheme(darkTheme = false) { CategoryIcons() }
}

@Preview
@Composable
private fun CategoryIconsDarkPreview() {
  HomeBarTheme(darkTheme = true) { CategoryIcons() }
}
