package app.vjezbenica.pdf

import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * The bare bones of a PDF 1.4 file: numbered objects, streams and the cross-reference table.
 * Objects are written in the order they are added; references may point forwards.
 */
internal class PdfWriter {
    private val out = ByteSink()
    private val offsets = mutableListOf<Int>()
    private var reserved = 0

    init {
        out.write("%PDF-1.4\n")
        // Four bytes above 127 mark the file as binary for transfer tools (PDF 32000, 7.5.2).
        out.write(byteArrayOf(0x25, 0xE2.toByte(), 0xE3.toByte(), 0xCF.toByte(), 0xD3.toByte(), 0x0A))
    }

    /** Claims an object number now, for an object written later with [writeObject]. */
    fun reserve(): Int = ++reserved

    fun writeObject(number: Int, body: String) {
        startObject(number)
        out.write(body)
        out.write("\nendobj\n")
    }

    fun writeStream(number: Int, dictionary: String, data: ByteArray) {
        startObject(number)
        out.write("<< $dictionary /Length ${data.size} >>\nstream\n")
        out.write(data)
        out.write("\nendstream\nendobj\n")
    }

    private fun startObject(number: Int) {
        while (offsets.size < number) offsets += -1
        offsets[number - 1] = out.size
        out.write("$number 0 obj\n")
    }

    fun finish(root: Int, info: Int): ByteArray {
        check(offsets.none { it < 0 }) { "An object was reserved but never written" }
        val xref = out.size
        out.write("xref\n0 ${offsets.size + 1}\n0000000000 65535 f \n")
        for (offset in offsets) out.write("${offset.toString().padStart(10, '0')} 00000 n \n")
        out.write("trailer\n<< /Size ${offsets.size + 1} /Root $root 0 R /Info $info 0 R >>\n")
        out.write("startxref\n$xref\n%%EOF\n")
        return out.toByteArray()
    }
}

/** A growable byte buffer; PDF syntax is ASCII, so strings are written byte for byte. */
internal class ByteSink(capacity: Int = 64 * 1024) {
    private var buffer = ByteArray(capacity)
    var size = 0
        private set

    fun write(bytes: ByteArray) {
        ensure(bytes.size)
        bytes.copyInto(buffer, size)
        size += bytes.size
    }

    fun write(text: String) {
        ensure(text.length)
        for (c in text) {
            require(c.code < 128) { "PDF syntax must be ASCII" }
            buffer[size++] = c.code.toByte()
        }
    }

    private fun ensure(extra: Int) {
        if (size + extra > buffer.size) buffer = buffer.copyOf(maxOf(buffer.size * 2, size + extra))
    }

    fun toByteArray(): ByteArray = buffer.copyOf(size)
}

/** A number as PDF wants it: at most three decimals, no exponent, no trailing zeros. */
internal fun pdfNumber(value: Double): String {
    val thousandths = (value * 1000).roundToLong()
    val sign = if (thousandths < 0) "-" else ""
    val whole = abs(thousandths) / 1000
    val fraction = abs(thousandths) % 1000
    if (fraction == 0L) return if (whole == 0L) "0" else "$sign$whole"
    return "$sign$whole." + fraction.toString().padStart(3, '0').trimEnd('0')
}

/** Text outside ASCII as a UTF-16 hex string, which every reader accepts in the Info dictionary. */
internal fun pdfTextString(text: String): String = buildString {
    append("<FEFF")
    for (c in text) append(c.code.toString(16).uppercase().padStart(4, '0'))
    append('>')
}
