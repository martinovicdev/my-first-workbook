package app.vjezbenica.photo

/**
 * Inspects image file headers in common code so platform decoders make the same format decision.
 */
object ImageHeader {

    /** HEIC is recognised by its `ftyp` brand, never by a file name or MIME type. */
    fun isHeic(bytes: ByteArray): Boolean {
        if (bytes.size < 16 || ascii(bytes, 4) != "ftyp") return false
        val boxSize = minOf(bytes.size.toLong(), u32(bytes, 0), 64L).toInt()
        val brands = buildList {
            add(ascii(bytes, 8))
            var i = 16
            while (i + 4 <= boxSize) {
                add(ascii(bytes, i))
                i += 4
            }
        }
        if ("avif" in brands || "avis" in brands) return false
        return brands.any { it in HEIC_BRANDS }
    }

    private val HEIC_BRANDS = setOf("heic", "heix", "heim", "heis", "hevc", "hevx", "mif1", "msf1")

    private fun u8(b: ByteArray, i: Int) = b[i].toInt() and 0xFF

    private fun u16(b: ByteArray, i: Int): Int = (u8(b, i) shl 8) or u8(b, i + 1)

    private fun u32(b: ByteArray, i: Int): Long = (u16(b, i).toLong() shl 16) or u16(b, i + 2).toLong()

    private fun ascii(b: ByteArray, i: Int): String =
        buildString { for (k in i until minOf(i + 4, b.size)) append(u8(b, k).toChar()) }
}
