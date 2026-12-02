package app.vjezbenica.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.vjezbenica.geometry.Path
import app.vjezbenica.geometry.PathCommand
import app.vjezbenica.workbook.Mark
import app.vjezbenica.workbook.Page
import app.vjezbenica.workbook.Rgb
import androidx.compose.ui.graphics.Path as ComposePath

/**
 * Draws one workbook page from the same marks the PDF is written from, scaled to the width it
 * is given. The template is in pt; the canvas just scales pt to pixels.
 */
@Composable
fun PageCanvas(page: Page, crop: ImageBitmap?, description: String, modifier: Modifier = Modifier) {
    val marks = remember(page) { page.marks.map { it.toDrawable() } }
    Canvas(
        modifier
            .aspectRatio((Page.WIDTH / Page.HEIGHT).toFloat())
            .semantics { contentDescription = description },
    ) {
        val k = (size.width / Page.WIDTH).toFloat()
        scale(k, k, pivot = Offset.Zero) {
            drawRect(page.background.toColor(), size = PAGE_SIZE)
            for (mark in marks) mark.draw(this, crop)
        }
    }
}

private val PAGE_SIZE = Size(Page.WIDTH.toFloat(), Page.HEIGHT.toFloat())

private sealed interface DrawableMark {
    fun draw(scope: DrawScope, crop: ImageBitmap?)
}

private class FillMark(val path: ComposePath, val color: Color) : DrawableMark {
    override fun draw(scope: DrawScope, crop: ImageBitmap?) = scope.drawPath(path, color)
}

private class StrokeMark(val path: ComposePath, val color: Color, val stroke: Stroke) : DrawableMark {
    override fun draw(scope: DrawScope, crop: ImageBitmap?) = scope.drawPath(path, color, style = stroke)
}

private class PhotoMark(val clip: ComposePath, val mark: Mark.Photo) : DrawableMark {
    override fun draw(scope: DrawScope, crop: ImageBitmap?) {
        val image = crop ?: return
        val box = mark.box
        scope.clipPath(clip) {
            translate(box.left.toFloat(), box.top.toFloat()) {
                scale(
                    (box.width / image.width).toFloat(),
                    (box.height / image.height).toFloat(),
                    pivot = Offset.Zero,
                ) {
                    drawImage(image, filterQuality = FilterQuality.High)
                }
            }
        }
    }
}

private fun Mark.toDrawable(): DrawableMark = when (this) {
    is Mark.Fill -> FillMark(path.toComposePath(), color.toColor(opacity))
    is Mark.Stroke -> StrokeMark(
        path.toComposePath(),
        color.toColor(opacity),
        Stroke(
            width = width.toFloat(),
            miter = 4f,
            cap = StrokeCap.Butt,
            join = StrokeJoin.Miter,
            pathEffect = dash?.let { PathEffect.dashPathEffect(it.map(Double::toFloat).toFloatArray(), 0f) },
        ),
    )
    is Mark.Photo -> PhotoMark(clip.toComposePath(), this)
}

internal fun Rgb.toColor(opacity: Double = 1.0): Color = Color(red, green, blue, (opacity * 255).toInt())

internal fun Path.toComposePath(): ComposePath = ComposePath().also { out ->
    for (c in commands) {
        when (c) {
            is PathCommand.MoveTo -> out.moveTo(c.x.toFloat(), c.y.toFloat())
            is PathCommand.LineTo -> out.lineTo(c.x.toFloat(), c.y.toFloat())
            is PathCommand.QuadTo -> out.quadraticTo(c.x1.toFloat(), c.y1.toFloat(), c.x.toFloat(), c.y.toFloat())
            is PathCommand.CubicTo -> out.cubicTo(
                c.x1.toFloat(),
                c.y1.toFloat(),
                c.x2.toFloat(),
                c.y2.toFloat(),
                c.x.toFloat(),
                c.y.toFloat(),
            )
            PathCommand.Close -> out.close()
        }
    }
}
