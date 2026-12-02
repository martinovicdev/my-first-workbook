package app.vjezbenica.font

/** The `cmap` table: Unicode code point to glyph index. */
internal object CharacterMap {

    fun read(data: ByteReader, cmap: Int): Map<Int, Int> {
        val count = data.u16(cmap + 2)
        var format4 = -1
        var format12 = -1
        for (i in 0 until count) {
            val record = cmap + 4 + 8 * i
            val platform = data.u16(record)
            val encoding = data.u16(record + 2)
            val subtable = cmap + data.u32(record + 4).toInt()
            val unicode = platform == 0 || (platform == 3 && (encoding == 1 || encoding == 10))
            if (!unicode) continue
            when (data.u16(subtable)) {
                4 -> if (format4 < 0) format4 = subtable
                12 -> if (format12 < 0) format12 = subtable
            }
        }
        return when {
            format12 >= 0 -> readFormat12(data, format12)
            format4 >= 0 -> readFormat4(data, format4)
            else -> throw FontFormatException("No Unicode cmap")
        }
    }

    private fun readFormat4(data: ByteReader, t: Int): Map<Int, Int> {
        val segments = data.u16(t + 6) / 2
        val ends = t + 14
        val starts = ends + 2 * segments + 2
        val deltas = starts + 2 * segments
        val rangeOffsets = deltas + 2 * segments
        val map = HashMap<Int, Int>()
        for (s in 0 until segments) {
            val start = data.u16(starts + 2 * s)
            val end = data.u16(ends + 2 * s)
            val delta = data.i16(deltas + 2 * s)
            val rangeOffsetAt = rangeOffsets + 2 * s
            val rangeOffset = data.u16(rangeOffsetAt)
            if (start == 0xFFFF) continue
            for (c in start..end) {
                val gid = if (rangeOffset == 0) {
                    (c + delta) and 0xFFFF
                } else {
                    val raw = data.u16(rangeOffsetAt + rangeOffset + 2 * (c - start))
                    if (raw == 0) 0 else (raw + delta) and 0xFFFF
                }
                if (gid != 0) map[c] = gid
            }
        }
        return map
    }

    private fun readFormat12(data: ByteReader, t: Int): Map<Int, Int> {
        val groups = data.u32(t + 12).toInt()
        val map = HashMap<Int, Int>()
        for (g in 0 until groups) {
            val group = t + 16 + 12 * g
            val start = data.u32(group).toInt()
            val end = data.u32(group + 4).toInt()
            val firstGlyph = data.u32(group + 8).toInt()
            for (c in start..end) map[c] = firstGlyph + (c - start)
        }
        return map
    }
}
