package app.vjezbenica.font

/** Big-endian reads from a font file, as every OpenType table is laid out. */
internal class ByteReader(private val bytes: ByteArray) {

    val size: Int get() = bytes.size

    fun u8(offset: Int): Int = bytes[offset].toInt() and 0xFF

    fun i8(offset: Int): Int = bytes[offset].toInt()

    fun u16(offset: Int): Int = (u8(offset) shl 8) or u8(offset + 1)

    fun i16(offset: Int): Int = u16(offset).toShort().toInt()

    fun u32(offset: Int): Long = (u16(offset).toLong() shl 16) or u16(offset + 2).toLong()

    /** A 2.14 fixed-point number, used by composite glyph scales. */
    fun f2dot14(offset: Int): Double = i16(offset) / 16384.0

    fun tag(offset: Int): String = buildString { for (i in 0 until 4) append(u8(offset + i).toChar()) }
}
