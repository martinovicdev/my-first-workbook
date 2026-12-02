package app.vjezbenica.text

import java.text.Normalizer

actual fun String.toNfc(): String = Normalizer.normalize(this, Normalizer.Form.NFC)
