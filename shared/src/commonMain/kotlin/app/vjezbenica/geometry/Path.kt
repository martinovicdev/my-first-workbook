package app.vjezbenica.geometry

import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** A point in pt. The page origin is the top-left corner and y grows downwards. */
data class Point(val x: Double, val y: Double)

data class Rect(val left: Double, val top: Double, val right: Double, val bottom: Double) {
    val width: Double get() = right - left
    val height: Double get() = bottom - top
}

/** One drawing command, always in absolute coordinates. */
sealed interface PathCommand {
    data class MoveTo(val x: Double, val y: Double) : PathCommand
    data class LineTo(val x: Double, val y: Double) : PathCommand
    data class QuadTo(val x1: Double, val y1: Double, val x: Double, val y: Double) : PathCommand
    data class CubicTo(val x1: Double, val y1: Double, val x2: Double, val y2: Double, val x: Double, val y: Double) :
        PathCommand

    data object Close : PathCommand
}

/** Uniform scale followed by a translation, the only transform the template needs. */
data class Transform(val dx: Double = 0.0, val dy: Double = 0.0, val scale: Double = 1.0) {
    fun x(x: Double): Double = dx + x * scale
    fun y(y: Double): Double = dy + y * scale
}

/**
 * A vector outline that every renderer understands: the Compose preview and the PDF writer draw
 * the very same commands, so the screen and the printed page cannot drift apart.
 */
class Path(val commands: List<PathCommand>) {

    val isEmpty: Boolean get() = commands.isEmpty()

    operator fun plus(other: Path): Path = Path(commands + other.commands)

    fun transformed(t: Transform): Path = Path(
        commands.map { c ->
            when (c) {
                is PathCommand.MoveTo -> PathCommand.MoveTo(t.x(c.x), t.y(c.y))
                is PathCommand.LineTo -> PathCommand.LineTo(t.x(c.x), t.y(c.y))
                is PathCommand.QuadTo -> PathCommand.QuadTo(t.x(c.x1), t.y(c.y1), t.x(c.x), t.y(c.y))
                is PathCommand.CubicTo -> PathCommand.CubicTo(
                    t.x(c.x1),
                    t.y(c.y1),
                    t.x(c.x2),
                    t.y(c.y2),
                    t.x(c.x),
                    t.y(c.y),
                )
                PathCommand.Close -> PathCommand.Close
            }
        },
    )

    /** The exact box of the ink, curve extremes included (not just the control points). */
    fun bounds(): Rect? {
        val box = BoundsBuilder()
        var current = Point(0.0, 0.0)
        var start = current
        for (c in commands) {
            when (c) {
                is PathCommand.MoveTo -> {
                    current = Point(c.x, c.y)
                    start = current
                    box.add(current)
                }
                is PathCommand.LineTo -> {
                    current = Point(c.x, c.y)
                    box.add(current)
                }
                is PathCommand.QuadTo -> {
                    val end = Point(c.x, c.y)
                    box.addQuad(current, Point(c.x1, c.y1), end)
                    current = end
                }
                is PathCommand.CubicTo -> {
                    val end = Point(c.x, c.y)
                    box.addCubic(current, Point(c.x1, c.y1), Point(c.x2, c.y2), end)
                    current = end
                }
                PathCommand.Close -> current = start
            }
        }
        return box.build()
    }

    companion object {
        val EMPTY = Path(emptyList())

        /** How far the control points of a quarter-circle Bézier sit from its ends, as a share of r. */
        const val KAPPA = 0.5522847498

        fun build(block: PathBuilder.() -> Unit): Path = PathBuilder().apply(block).build()

        /** A closed polygon through [points]. */
        fun polygon(points: List<Point>): Path = build {
            points.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
            close()
        }

        fun rect(x: Double, y: Double, w: Double, h: Double): Path = build {
            moveTo(x, y)
            lineTo(x + w, y)
            lineTo(x + w, y + h)
            lineTo(x, y + h)
            close()
        }

        /** An ellipse as four cubic Bézier arcs, starting at the right and running clockwise. */
        fun ellipse(cx: Double, cy: Double, rx: Double, ry: Double): Path = build {
            val kx = rx * KAPPA
            val ky = ry * KAPPA
            moveTo(cx + rx, cy)
            cubicTo(cx + rx, cy + ky, cx + kx, cy + ry, cx, cy + ry)
            cubicTo(cx - kx, cy + ry, cx - rx, cy + ky, cx - rx, cy)
            cubicTo(cx - rx, cy - ky, cx - kx, cy - ry, cx, cy - ry)
            cubicTo(cx + kx, cy - ry, cx + rx, cy - ky, cx + rx, cy)
            close()
        }

        fun circle(cx: Double, cy: Double, r: Double): Path = ellipse(cx, cy, r, r)

        /** A rectangle with corners of radius [r], starting just after the top-left corner. */
        fun roundRect(x: Double, y: Double, w: Double, h: Double, r: Double): Path = build {
            val k = r * KAPPA
            moveTo(x + r, y)
            lineTo(x + w - r, y)
            cubicTo(x + w - r + k, y, x + w, y + r - k, x + w, y + r)
            lineTo(x + w, y + h - r)
            cubicTo(x + w, y + h - r + k, x + w - r + k, y + h, x + w - r, y + h)
            lineTo(x + r, y + h)
            cubicTo(x + r - k, y + h, x, y + h - r + k, x, y + h - r)
            lineTo(x, y + r)
            cubicTo(x, y + r - k, x + r - k, y, x + r, y)
            close()
        }
    }
}

class PathBuilder {
    private val commands = mutableListOf<PathCommand>()

    fun moveTo(x: Double, y: Double) {
        commands += PathCommand.MoveTo(x, y)
    }

    fun lineTo(x: Double, y: Double) {
        commands += PathCommand.LineTo(x, y)
    }

    fun quadTo(x1: Double, y1: Double, x: Double, y: Double) {
        commands += PathCommand.QuadTo(x1, y1, x, y)
    }

    fun cubicTo(x1: Double, y1: Double, x2: Double, y2: Double, x: Double, y: Double) {
        commands += PathCommand.CubicTo(x1, y1, x2, y2, x, y)
    }

    fun close() {
        commands += PathCommand.Close
    }

    fun build(): Path = Path(commands.toList())
}

private class BoundsBuilder {
    private var minX = Double.POSITIVE_INFINITY
    private var minY = Double.POSITIVE_INFINITY
    private var maxX = Double.NEGATIVE_INFINITY
    private var maxY = Double.NEGATIVE_INFINITY

    fun add(p: Point) {
        minX = min(minX, p.x)
        maxX = max(maxX, p.x)
        minY = min(minY, p.y)
        maxY = max(maxY, p.y)
    }

    fun addQuad(p0: Point, p1: Point, p2: Point) {
        add(p0)
        add(p2)
        quadExtreme(p0.x, p1.x, p2.x)?.let { add(quadAt(p0, p1, p2, it)) }
        quadExtreme(p0.y, p1.y, p2.y)?.let { add(quadAt(p0, p1, p2, it)) }
    }

    fun addCubic(p0: Point, p1: Point, p2: Point, p3: Point) {
        add(p0)
        add(p3)
        for (t in cubicExtremes(p0.x, p1.x, p2.x, p3.x) + cubicExtremes(p0.y, p1.y, p2.y, p3.y)) {
            add(cubicAt(p0, p1, p2, p3, t))
        }
    }

    fun build(): Rect? = if (minX > maxX) null else Rect(minX, minY, maxX, maxY)

    private fun quadExtreme(a: Double, b: Double, c: Double): Double? {
        val d = a - 2 * b + c
        if (d == 0.0) return null
        return ((a - b) / d).takeIf { it > 0 && it < 1 }
    }

    private fun quadAt(p0: Point, p1: Point, p2: Point, t: Double): Point {
        val u = 1 - t
        return Point(
            u * u * p0.x + 2 * u * t * p1.x + t * t * p2.x,
            u * u * p0.y + 2 * u * t * p1.y + t * t * p2.y,
        )
    }

    /** Where the derivative of a cubic is zero: the roots of a quadratic in t. */
    private fun cubicExtremes(a: Double, b: Double, c: Double, d: Double): List<Double> {
        val qa = -a + 3 * b - 3 * c + d
        val qb = 2 * (a - 2 * b + c)
        val qc = b - a
        val roots = when {
            qa != 0.0 -> {
                val disc = qb * qb - 4 * qa * qc
                if (disc < 0) {
                    emptyList()
                } else {
                    val s = sqrt(disc)
                    listOf((-qb + s) / (2 * qa), (-qb - s) / (2 * qa))
                }
            }
            qb != 0.0 -> listOf(-qc / qb)
            else -> emptyList()
        }
        return roots.filter { it > 0 && it < 1 }
    }

    private fun cubicAt(p0: Point, p1: Point, p2: Point, p3: Point, t: Double): Point {
        val u = 1 - t
        val a = u * u * u
        val b = 3 * u * u * t
        val c = 3 * u * t * t
        val d = t * t * t
        return Point(a * p0.x + b * p1.x + c * p2.x + d * p3.x, a * p0.y + b * p1.y + c * p2.y + d * p3.y)
    }
}
