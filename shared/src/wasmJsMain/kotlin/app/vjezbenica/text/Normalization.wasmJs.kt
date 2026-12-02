@file:OptIn(ExperimentalWasmJsInterop::class)

package app.vjezbenica.text

import kotlin.js.ExperimentalWasmJsInterop

private fun normalizeNfc(value: String): String = js("value.normalize('NFC')")

actual fun String.toNfc(): String = normalizeNfc(this)
