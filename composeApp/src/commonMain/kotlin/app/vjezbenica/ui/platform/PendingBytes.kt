package app.vjezbenica.ui.platform

/** Holds the PDF while a save dialog is open; the dialog's result callback writes it. */
internal class PendingBytes {
    var bytes: ByteArray? = null
}
