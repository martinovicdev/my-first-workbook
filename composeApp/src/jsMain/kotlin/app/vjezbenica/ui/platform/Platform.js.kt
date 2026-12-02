package app.vjezbenica.ui.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.await
import kotlinx.coroutines.launch
import org.khronos.webgl.Uint8Array
import kotlin.js.Promise

internal actual suspend fun decodePhoto(bytes: ByteArray): ImageBitmap? = skiaDecode(bytes)

/** In a browser the photo picker already offers the camera on phones. */
@Composable
internal actual fun rememberCameraLauncher(onPhoto: (suspend () -> ByteArray) -> Unit): CameraLauncher? = null

/**
 * "Download" downloads the file. "Share / Save" appears only where the browser can share a
 * file, which on phones is the easiest way to save it or send it to a printer.
 */
@Composable
internal actual fun rememberPdfOutput(): PdfOutput {
    val scope = rememberCoroutineScope()
    return remember {
        PdfOutput(
            save = { bytes, fileName -> downloadPdf(bytes.toUint8Array(), fileName) },
            share = if (canShareFiles()) {
                { bytes, fileName ->
                    val sharing = sharePdf(bytes.toUint8Array(), fileName, "My first workbook")
                    scope.launch { runCatching { sharing.await() } }
                }
            } else {
                null
            },
        )
    }
}

private fun ByteArray.toUint8Array(): Uint8Array {
    val array = Uint8Array(size)
    val dyn = array.asDynamic()
    for (i in indices) dyn[i] = this[i].toInt() and 0xFF
    return array
}

private fun canShareFiles(): Boolean = js(
    """(function() {
        try {
            var probe = new File([new Uint8Array(1)], 'x.pdf', { type: 'application/pdf' });
            return typeof navigator.share === 'function' &&
                !!navigator.canShare &&
                navigator.canShare({ files: [probe] });
        } catch (e) {
            return false;
        }
    })()""",
) as Boolean

private fun downloadPdf(data: Uint8Array, fileName: String) {
    js(
        """{
            var url = URL.createObjectURL(new Blob([data], { type: 'application/pdf' }));
            var link = document.createElement('a');
            link.href = url;
            link.download = fileName;
            link.click();
            setTimeout(function() { URL.revokeObjectURL(url); }, 60000);
        }""",
    )
}

private fun sharePdf(data: Uint8Array, fileName: String, title: String): Promise<dynamic> =
    js("navigator.share({ files: [new File([data], fileName, { type: 'application/pdf' })], title: title })")
        .unsafeCast<Promise<dynamic>>()
