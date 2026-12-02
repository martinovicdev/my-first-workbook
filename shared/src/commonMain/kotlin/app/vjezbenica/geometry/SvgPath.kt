package app.vjezbenica.geometry

private val TOKEN = Regex("[MLHVQCZ]|-?(?:\\d+\\.?\\d*|\\.\\d+)(?:[eE][-+]?\\d+)?")

/**
 * Reads the subset of SVG path data the template's drawings use: absolute M, L, H, V, Q, C and Z.
 */
fun parseSvgPath(d: String): Path {
    val tokens = TOKEN.findAll(d).map { it.value }.toList()
    val builder = PathBuilder()
    var i = 0
    var command = 'M'
    var x = 0.0
    var y = 0.0
    fun number(): Double = tokens[i++].toDouble()

    while (i < tokens.size) {
        val token = tokens[i]
        if (token.length == 1 && token[0].isLetter()) {
            command = token[0]
            i++
            if (command == 'Z') {
                builder.close()
                continue
            }
        }
        when (command) {
            'M' -> {
                x = number()
                y = number()
                builder.moveTo(x, y)
                command = 'L' // more pairs after an M are implicit line-tos
            }
            'L' -> {
                x = number()
                y = number()
                builder.lineTo(x, y)
            }
            'H' -> {
                x = number()
                builder.lineTo(x, y)
            }
            'V' -> {
                y = number()
                builder.lineTo(x, y)
            }
            'Q' -> {
                val x1 = number()
                val y1 = number()
                x = number()
                y = number()
                builder.quadTo(x1, y1, x, y)
            }
            'C' -> {
                val x1 = number()
                val y1 = number()
                val x2 = number()
                val y2 = number()
                x = number()
                y = number()
                builder.cubicTo(x1, y1, x2, y2, x, y)
            }
            else -> error("Unsupported path command $command")
        }
    }
    return builder.build()
}
