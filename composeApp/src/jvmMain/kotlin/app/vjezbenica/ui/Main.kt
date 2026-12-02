package app.vjezbenica.ui

import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import org.jetbrains.skia.Image

fun main() = application {
    val icon = loadWindowIcon()
    Window(
        onCloseRequest = ::exitApplication,
        title = "My first workbook",
        icon = icon,
        state = rememberWindowState(width = 1280.dp, height = 900.dp),
    ) {
        App()
    }
}

private fun loadWindowIcon(): BitmapPainter? {
    val bytes = Thread.currentThread().contextClassLoader.getResourceAsStream("icons/icon.png")?.use { it.readBytes() }
        ?: return null
    return BitmapPainter(Image.makeFromEncoded(bytes).toComposeImageBitmap())
}
