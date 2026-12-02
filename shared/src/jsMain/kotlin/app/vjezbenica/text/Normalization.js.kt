package app.vjezbenica.text

actual fun String.toNfc(): String = asDynamic().normalize("NFC") as String
