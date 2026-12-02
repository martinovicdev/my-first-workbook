package app.vjezbenica.pdf

/**
 * A small zlib (RFC 1950/1951) compressor: LZ77 with hash chains and the fixed Huffman code.
 * The page content streams are long runs of path operators, which this shrinks about five-fold;
 * the JPEG is already compressed and is stored as it is.
 */
internal object Deflate {

    private const val WINDOW = 32 * 1024
    private const val MIN_MATCH = 3
    private const val MAX_MATCH = 258
    private const val MAX_CHAIN = 64
    private const val HASH_BITS = 15
    private const val HASH_SIZE = 1 shl HASH_BITS

    private val LENGTH_BASE = intArrayOf(
        3, 4, 5, 6, 7, 8, 9, 10, 11, 13, 15, 17, 19, 23, 27, 31,
        35, 43, 51, 59, 67, 83, 99, 115, 131, 163, 195, 227, 258,
    )
    private val LENGTH_EXTRA = intArrayOf(
        0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 1, 2, 2, 2, 2,
        3, 3, 3, 3, 4, 4, 4, 4, 5, 5, 5, 5, 0,
    )
    private val DISTANCE_BASE = intArrayOf(
        1, 2, 3, 4, 5, 7, 9, 13, 17, 25, 33, 49, 65, 97, 129, 193,
        257, 385, 513, 769, 1025, 1537, 2049, 3073, 4097, 6145, 8193, 12289, 16385, 24577,
    )
    private val DISTANCE_EXTRA = intArrayOf(
        0, 0, 0, 0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 6, 6,
        7, 7, 8, 8, 9, 9, 10, 10, 11, 11, 12, 12, 13, 13,
    )

    fun zlib(input: ByteArray): ByteArray {
        val out = BitWriter(input.size / 3 + 64)
        out.writeByte(0x78) // deflate, 32 KiB window
        out.writeByte(0x01) // fastest-level hint; header checksum makes 0x7801 divisible by 31
        out.writeBits(1, 1) // final block
        out.writeBits(1, 2) // fixed Huffman codes
        compress(input, out)
        writeSymbol(out, 256) // end of block
        out.alignToByte()
        val adler = adler32(input)
        for (shift in intArrayOf(24, 16, 8, 0)) out.writeByte((adler ushr shift) and 0xFF)
        return out.toByteArray()
    }

    private fun compress(input: ByteArray, out: BitWriter) {
        val head = IntArray(HASH_SIZE) { -1 }
        val previous = IntArray(WINDOW)
        fun hash(i: Int): Int {
            val v = ((input[i].toInt() and 0xFF) shl 16) or
                ((input[i + 1].toInt() and 0xFF) shl 8) or
                (input[i + 2].toInt() and 0xFF)
            return (v * -0x61c88647 ushr (32 - HASH_BITS)) and (HASH_SIZE - 1)
        }
        fun insert(i: Int) {
            if (i + MIN_MATCH > input.size) return
            val h = hash(i)
            previous[i and (WINDOW - 1)] = head[h]
            head[h] = i
        }

        var i = 0
        while (i < input.size) {
            var bestLength = 0
            var bestDistance = 0
            if (i + MIN_MATCH <= input.size) {
                var candidate = head[hash(i)]
                var chain = MAX_CHAIN
                val limit = minOf(MAX_MATCH, input.size - i)
                while (candidate >= 0 && i - candidate <= WINDOW && chain-- > 0) {
                    var length = 0
                    while (length < limit && input[candidate + length] == input[i + length]) length++
                    if (length > bestLength) {
                        bestLength = length
                        bestDistance = i - candidate
                        if (length == limit) break
                    }
                    val next = previous[candidate and (WINDOW - 1)]
                    if (next >= candidate) break
                    candidate = next
                }
            }
            if (bestLength >= MIN_MATCH) {
                writeLength(out, bestLength)
                writeDistance(out, bestDistance)
                repeat(bestLength) { insert(i + it) }
                i += bestLength
            } else {
                writeSymbol(out, input[i].toInt() and 0xFF)
                insert(i)
                i++
            }
        }
    }

    private fun writeLength(out: BitWriter, length: Int) {
        var code = LENGTH_BASE.size - 1
        while (LENGTH_BASE[code] > length) code--
        writeSymbol(out, 257 + code)
        out.writeBits(length - LENGTH_BASE[code], LENGTH_EXTRA[code])
    }

    private fun writeDistance(out: BitWriter, distance: Int) {
        var code = DISTANCE_BASE.size - 1
        while (DISTANCE_BASE[code] > distance) code--
        out.writeCode(code, 5)
        out.writeBits(distance - DISTANCE_BASE[code], DISTANCE_EXTRA[code])
    }

    /** A literal/length symbol in the fixed Huffman code of RFC 1951, section 3.2.6. */
    private fun writeSymbol(out: BitWriter, symbol: Int) {
        when {
            symbol < 144 -> out.writeCode(0x30 + symbol, 8)
            symbol < 256 -> out.writeCode(0x190 + symbol - 144, 9)
            symbol < 280 -> out.writeCode(symbol - 256, 7)
            else -> out.writeCode(0xC0 + symbol - 280, 8)
        }
    }

    fun adler32(input: ByteArray): Int {
        var a = 1L
        var b = 0L
        for (byte in input) {
            a = (a + (byte.toInt() and 0xFF)) % 65521
            b = (b + a) % 65521
        }
        return ((b shl 16) or a).toInt()
    }

    private class BitWriter(capacity: Int) {
        private var buffer = ByteArray(maxOf(capacity, 16))
        private var size = 0
        private var bits = 0
        private var bitCount = 0

        /** Extra bits and header fields go least-significant bit first. */
        fun writeBits(value: Int, count: Int) {
            bits = bits or (value shl bitCount)
            bitCount += count
            while (bitCount >= 8) {
                put(bits and 0xFF)
                bits = bits ushr 8
                bitCount -= 8
            }
        }

        /** Huffman codes go most-significant bit first. */
        fun writeCode(code: Int, length: Int) {
            var reversed = 0
            for (k in 0 until length) reversed = reversed or (((code shr k) and 1) shl (length - 1 - k))
            writeBits(reversed, length)
        }

        fun writeByte(value: Int) = writeBits(value, 8)

        fun alignToByte() {
            if (bitCount > 0) writeBits(0, 8 - bitCount)
        }

        private fun put(value: Int) {
            if (size == buffer.size) buffer = buffer.copyOf(buffer.size * 2)
            buffer[size++] = value.toByte()
        }

        fun toByteArray(): ByteArray = buffer.copyOf(size)
    }
}
