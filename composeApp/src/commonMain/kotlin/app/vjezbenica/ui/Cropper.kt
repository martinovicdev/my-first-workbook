package app.vjezbenica.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.vjezbenica.geometry.Path
import app.vjezbenica.photo.CropState
import app.vjezbenica.photo.MAX_ZOOM
import app.vjezbenica.ui.photo.OpenedPhoto
import app.vjezbenica.workbook.eggPath
import kotlin.math.abs
import kotlin.math.exp

// Drag and zoom the photo under the egg-shaped photo slot. The viewport is
// 100 × 110 units; the egg is 82% of its height, centred.
private const val VIEW_WIDTH = 100.0
private const val VIEW_HEIGHT = 110.0
private const val EGG_HEIGHT = VIEW_HEIGHT * 0.82
private val EGG: Path = eggPath(VIEW_WIDTH / 2, VIEW_HEIGHT / 2, EGG_HEIGHT, steps = 120)
private val SHADE = Color(red = 20, green = 18, blue = 16, alpha = 158)

/** Ctrl + wheel (and trackpad pinch, which browsers report that way) zooms by this per unit. */
private const val WHEEL_ZOOM_RATE = 0.0015

@Composable
fun Cropper(
    photo: OpenedPhoto,
    value: CropState,
    onChange: (CropState) -> Unit,
    description: String,
    zoomLabel: String,
    modifier: Modifier = Modifier,
) {
    // Several gesture events can arrive before the next recomposition; they build on this.
    val latest = remember { CropHolder(value) }
    SideEffect { latest.state = value }
    fun update(next: CropState) {
        latest.state = next.clamped(photo.width, photo.height)
        onChange(latest.state)
    }

    val eggPath = remember { EGG.toComposePath() }
    val shadePath = remember {
        Path.rect(0.0, 0.0, VIEW_WIDTH, VIEW_HEIGHT).plus(EGG).toComposePath().apply { fillType = PathFillType.EvenOdd }
    }

    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(
            Modifier
                .widthIn(max = 384.dp)
                .fillMaxWidth()
                .aspectRatio((VIEW_WIDTH / VIEW_HEIGHT).toFloat())
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF171717))
                .semantics { contentDescription = description }
                .pointerInput(photo) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val s = latest.state
                        val k = pixelsPerSourcePixel(size.width.toDouble(), photo, s)
                        update(
                            CropState(
                                zoom = s.zoom * zoom,
                                centerX = s.centerX - pan.x / k,
                                centerY = s.centerY - pan.y / k,
                            ),
                        )
                    }
                }
                .pointerInput(photo) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.type != PointerEventType.Scroll ||
                                !event.keyboardModifiers.isCtrlPressed
                            ) {
                                continue
                            }
                            val delta = event.changes.sumOf { it.scrollDelta.y.toDouble() }
                            event.changes.forEach { it.consume() }
                            val s = latest.state
                            // Wheel deltas differ per platform: about 1 per notch on desktop, 100 in a browser.
                            val units = if (abs(delta) < 10) delta * 100 else delta
                            update(s.copy(zoom = s.zoom * exp(-units * WHEEL_ZOOM_RATE)))
                        }
                    }
                },
        ) {
            val unit = size.width / VIEW_WIDTH.toFloat()
            val k = pixelsPerSourcePixel(size.width.toDouble(), photo, value)
            val eggCenter = Offset(size.width / 2, size.height / 2)
            val displayScale = photo.display.width.toDouble() / photo.width
            translate(
                (eggCenter.x - value.centerX * k).toFloat(),
                (eggCenter.y - value.centerY * k).toFloat(),
            ) {
                scale((k / displayScale).toFloat(), pivot = Offset.Zero) {
                    drawImage(photo.display, filterQuality = FilterQuality.High)
                }
            }
            scale(unit, pivot = Offset.Zero) {
                drawPath(shadePath, SHADE)
                drawPath(
                    eggPath,
                    Color.White,
                    style = Stroke(width = 0.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(1.6f, 1.2f))),
                )
            }
        }
        Row(
            Modifier.widthIn(max = 384.dp).fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("−", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Slider(
                value = value.zoom.toFloat(),
                onValueChange = { update(latest.state.copy(zoom = it.toDouble())) },
                valueRange = 1f..MAX_ZOOM.toFloat(),
                modifier = Modifier.weight(1f).semantics { contentDescription = zoomLabel },
            )
            Text("+", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private class CropHolder(var state: CropState)

/** Screen pixels per source pixel: the crop box's height fills the egg's height. */
private fun pixelsPerSourcePixel(viewWidthPx: Double, photo: OpenedPhoto, crop: CropState): Double {
    val unit = viewWidthPx / VIEW_WIDTH
    return EGG_HEIGHT * unit / crop.size(photo.width, photo.height).height
}
