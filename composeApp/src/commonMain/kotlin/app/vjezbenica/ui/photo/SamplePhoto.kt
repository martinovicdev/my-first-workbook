package app.vjezbenica.ui.photo

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap

private const val SAMPLE_WIDTH = 1200
private const val SAMPLE_HEIGHT = 1450

/**
 * Draws a friendly illustrated portrait in pure common code so anyone trying the app can test
 * cropping, previewing and PDF export in one click without supplying a real photo.
 */
fun createSamplePhoto(): OpenedPhoto {
    val bitmap = ImageBitmap(SAMPLE_WIDTH, SAMPLE_HEIGHT)
    val canvas = Canvas(bitmap)
    val w = SAMPLE_WIDTH.toFloat()
    val h = SAMPLE_HEIGHT.toFloat()
    val cx = w / 2f

    fun fill(color: Color) = Paint().apply {
        this.color = color
        isAntiAlias = true
    }

    // Soft sky background with a warm light halo behind the portrait.
    canvas.drawRect(0f, 0f, w, h, fill(Color(0xFF9AC8E8)))
    canvas.drawCircle(Offset(cx, h * 0.48f), w * 0.44f, fill(Color(0xFFBCE0F5)))

    // Shoulders and sweater.
    canvas.drawOval(Rect(cx - 430f, h * 0.72f, cx + 430f, h * 1.18f), fill(Color(0xFFE07A4B)))
    canvas.drawOval(Rect(cx - 125f, h * 0.70f, cx + 125f, h * 0.82f), fill(Color(0xFFFAF2E4)))

    // Neck.
    canvas.drawOval(Rect(cx - 82f, h * 0.61f, cx + 82f, h * 0.78f), fill(Color(0xFFEBB991)))

    // Hair back layer.
    canvas.drawOval(Rect(cx - 315f, h * 0.16f, cx + 315f, h * 0.65f), fill(Color(0xFF5D3A24)))

    // Ears.
    canvas.drawCircle(Offset(cx - 268f, h * 0.46f), 58f, fill(Color(0xFFF3C39C)))
    canvas.drawCircle(Offset(cx + 268f, h * 0.46f), 58f, fill(Color(0xFFF3C39C)))

    // Face.
    canvas.drawOval(Rect(cx - 265f, h * 0.22f, cx + 265f, h * 0.68f), fill(Color(0xFFF8CCA8)))

    // Rounded hair bangs.
    val bangs = Path().apply {
        moveTo(cx - 275f, h * 0.36f)
        cubicTo(cx - 250f, h * 0.17f, cx + 250f, h * 0.17f, cx + 275f, h * 0.36f)
        cubicTo(cx + 180f, h * 0.30f, cx + 55f, h * 0.34f, cx - 20f, h * 0.31f)
        cubicTo(cx - 110f, h * 0.28f, cx - 200f, h * 0.33f, cx - 275f, h * 0.36f)
        close()
    }
    canvas.drawPath(bangs, fill(Color(0xFF5D3A24)))

    // Rosy cheeks.
    val cheek = fill(Color(0x66EE867A))
    canvas.drawOval(Rect(cx - 205f, h * 0.48f, cx - 95f, h * 0.54f), cheek)
    canvas.drawOval(Rect(cx + 95f, h * 0.48f, cx + 205f, h * 0.54f), cheek)

    // Eyes with bright catchlights.
    val eye = fill(Color(0xFF2C2420))
    val glint = fill(Color.White)
    canvas.drawCircle(Offset(cx - 102f, h * 0.44f), 28f, eye)
    canvas.drawCircle(Offset(cx + 102f, h * 0.44f), 28f, eye)
    canvas.drawCircle(Offset(cx - 110f, h * 0.432f), 9f, glint)
    canvas.drawCircle(Offset(cx + 94f, h * 0.432f), 9f, glint)

    // Cheerful smile.
    val smile = Path().apply {
        moveTo(cx - 95f, h * 0.545f)
        quadraticTo(cx, h * 0.625f, cx + 95f, h * 0.545f)
    }
    val smilePaint = Paint().apply {
        color = Color(0xFFC4493C)
        style = PaintingStyle.Stroke
        strokeWidth = 18f
        strokeCap = StrokeCap.Round
        isAntiAlias = true
    }
    canvas.drawPath(smile, smilePaint)

    return OpenedPhoto(source = bitmap, display = bitmap)
}
