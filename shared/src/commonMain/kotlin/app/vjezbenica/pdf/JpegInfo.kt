package app.vjezbenica.pdf

/**
 * The size and colour components of a baseline or progressive JPEG, read from its frame header.
 * PDF can show a JPEG as it is (DCTDecode), so the crop is never decoded or re-encoded here.
 */
internal data class JpegInfo(val width: Int, val height: Int, val components: Int) {
    companion object {
        fun read(bytes: ByteArray): JpegInfo {
            fun u8(i: Int) = bytes[i].toInt() and 0xFF
            fun u16(i: Int) = (u8(i) shl 8) or u8(i + 1)
            require(bytes.size > 4 && u8(0) == 0xFF && u8(1) == 0xD8) { "Not a JPEG" }
            var p = 2
            while (p + 9 < bytes.size) {
                require(u8(p) == 0xFF) { "Broken JPEG marker at $p" }
                val marker = u8(p + 1)
                if (marker == 0xFF) {
                    p++ // fill byte
                    continue
                }
                if (marker == 0x01 || marker in 0xD0..0xD9) {
                    p += 2 // standalone marker with no length field
                    continue
                }
                val isFrame = marker in 0xC0..0xCF && marker != 0xC4 && marker != 0xC8 && marker != 0xCC
                if (isFrame) return JpegInfo(width = u16(p + 7), height = u16(p + 5), components = u8(p + 9))
                val length = u16(p + 2)
                require(length >= 2) { "Invalid JPEG segment length $length at $p" }
                p += 2 + length
            }
            throw IllegalArgumentException("JPEG without a frame header")
        }
    }
}
