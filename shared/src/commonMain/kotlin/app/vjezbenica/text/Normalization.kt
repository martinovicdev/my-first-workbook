package app.vjezbenica.text

/**
 * Unicode NFC, so "C" followed by a combining caron becomes the single letter "Č". Each platform
 * already ships a normaliser, so this is the one piece of text handling that stays native.
 */
expect fun String.toNfc(): String
