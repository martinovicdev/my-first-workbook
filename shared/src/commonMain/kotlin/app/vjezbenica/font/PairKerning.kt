package app.vjezbenica.font

/**
 * Pair kerning from the `GPOS` table: every lookup a `kern` feature points to, of type 2
 * (pair adjustment, formats 1 and 2), possibly wrapped in a type 9 extension.
 * Only the horizontal advance of the first glyph is used, as for any left-to-right text.
 */
internal class PairKerning private constructor(private val data: ByteReader, private val subtables: List<Int>) {

    fun value(left: Int, right: Int): Int {
        for (subtable in subtables) {
            val coverageIndex = coverageIndex(subtable + data.u16(subtable + 2), left)
            if (coverageIndex < 0) continue
            val format1 = data.u16(subtable + 4)
            val format2 = data.u16(subtable + 6)
            val record1Size = 2 * format1.countOneBits()
            val record2Size = 2 * format2.countOneBits()
            val xAdvanceAt = 2 * (format1 and 0x3).countOneBits()
            val hasXAdvance = format1 and 0x4 != 0
            when (data.u16(subtable)) {
                1 -> {
                    val pairSet = subtable + data.u16(subtable + 10 + 2 * coverageIndex)
                    val count = data.u16(pairSet)
                    val recordSize = 2 + record1Size + record2Size
                    for (i in 0 until count) {
                        val record = pairSet + 2 + i * recordSize
                        if (data.u16(record) == right) {
                            return if (hasXAdvance) data.i16(record + 2 + xAdvanceAt) else 0
                        }
                    }
                }
                2 -> {
                    val class1 = classOf(subtable + data.u16(subtable + 8), left)
                    val class2 = classOf(subtable + data.u16(subtable + 10), right)
                    val class2Count = data.u16(subtable + 14)
                    val record = subtable + 16 + (class1 * class2Count + class2) * (record1Size + record2Size)
                    return if (hasXAdvance) data.i16(record + xAdvanceAt) else 0
                }
            }
        }
        return 0
    }

    private fun coverageIndex(coverage: Int, glyph: Int): Int {
        when (data.u16(coverage)) {
            1 -> {
                val count = data.u16(coverage + 2)
                var lo = 0
                var hi = count - 1
                while (lo <= hi) {
                    val mid = (lo + hi) ushr 1
                    val g = data.u16(coverage + 4 + 2 * mid)
                    when {
                        g < glyph -> lo = mid + 1
                        g > glyph -> hi = mid - 1
                        else -> return mid
                    }
                }
            }
            2 -> {
                val count = data.u16(coverage + 2)
                for (i in 0 until count) {
                    val range = coverage + 4 + 6 * i
                    val start = data.u16(range)
                    if (glyph in start..data.u16(range + 2)) return data.u16(range + 4) + glyph - start
                }
            }
        }
        return -1
    }

    private fun classOf(classDef: Int, glyph: Int): Int {
        when (data.u16(classDef)) {
            1 -> {
                val start = data.u16(classDef + 2)
                val count = data.u16(classDef + 4)
                if (glyph in start until start + count) return data.u16(classDef + 6 + 2 * (glyph - start))
            }
            2 -> {
                val count = data.u16(classDef + 2)
                for (i in 0 until count) {
                    val range = classDef + 4 + 6 * i
                    if (glyph in data.u16(range)..data.u16(range + 2)) return data.u16(range + 4)
                }
            }
        }
        return 0
    }

    companion object {
        private const val PAIR_ADJUSTMENT = 2
        private const val EXTENSION = 9

        fun read(data: ByteReader, gpos: Int): PairKerning? {
            val featureList = gpos + data.u16(gpos + 6)
            val lookupList = gpos + data.u16(gpos + 8)
            val lookupIndices = mutableSetOf<Int>()
            for (i in 0 until data.u16(featureList)) {
                val record = featureList + 2 + 6 * i
                if (data.tag(record) != "kern") continue
                val feature = featureList + data.u16(record + 4)
                for (k in 0 until data.u16(feature + 2)) lookupIndices += data.u16(feature + 4 + 2 * k)
            }
            val subtables = mutableListOf<Int>()
            for (index in lookupIndices.sorted()) {
                val lookup = lookupList + data.u16(lookupList + 2 + 2 * index)
                val type = data.u16(lookup)
                for (s in 0 until data.u16(lookup + 4)) {
                    val subtable = lookup + data.u16(lookup + 6 + 2 * s)
                    when {
                        type == PAIR_ADJUSTMENT -> subtables += subtable
                        type == EXTENSION && data.u16(subtable + 2) == PAIR_ADJUSTMENT ->
                            subtables += subtable + data.u32(subtable + 4).toInt()
                    }
                }
            }
            return if (subtables.isEmpty()) null else PairKerning(data, subtables)
        }
    }
}
