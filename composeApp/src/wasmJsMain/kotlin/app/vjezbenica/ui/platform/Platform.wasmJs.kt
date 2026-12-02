@file:OptIn(ExperimentalWasmJsInterop::class)

package app.vjezbenica.ui.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.await
import kotlinx.coroutines.launch
import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.JsAny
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
            // Typed as a PDF, so phones open it in their PDF viewer instead of as text.
            save = { bytes, fileName -> downloadPdf(bytes.toUint8Array(), fileName) },
            share = if (canShareFiles()) {
                { bytes, fileName ->
                    // navigator.share needs the tap that asked for it, so it is called right away.
                    val sharing = sharePdf(bytes.toUint8Array(), fileName, "My first workbook")
                    scope.launch { runCatching { sharing.await<JsAny?>() } }
                }
            } else {
                null
            },
        )
    }
}

private fun ByteArray.toUint8Array(): JsAny {
    val array = newUint8Array(size)
    for (i in indices) setByte(array, i, this[i].toInt() and 0xFF)
    return array
}

private fun newUint8Array(size: Int): JsAny = js("new Uint8Array(size)")

private fun setByte(array: JsAny, index: Int, value: Int): Unit = js("{ array[index] = value; }")

private fun canShareFiles(): Boolean = js(
    """(() => {
        try {
            const probe = new File([new Uint8Array(1)], 'x.pdf', { type: 'application/pdf' });
            return typeof navigator.share === 'function' && !!navigator.canShare && navigator.canShare({ files: [probe] });
        } catch (e) {
            return false;
        }
    })()""",
)

private fun downloadPdf(data: JsAny, fileName: String): Unit = js(
    """{
        const url = URL.createObjectURL(new Blob([data], { type: 'application/pdf' }));
        const link = document.createElement('a');
        link.href = url;
        link.download = fileName;
        link.click();
        setTimeout(() => URL.revokeObjectURL(url), 60000);
    }""",
)

private fun sharePdf(data: JsAny, fileName: String, title: String): Promise<JsAny?> =
    js("navigator.share({ files: [new File([data], fileName, { type: 'application/pdf' })], title: title })")
