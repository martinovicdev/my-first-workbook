package app.vjezbenica.workbook

import app.vjezbenica.geometry.Path
import app.vjezbenica.geometry.PathBuilder
import app.vjezbenica.geometry.Point
import app.vjezbenica.geometry.Transform
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Ages 5–6, before school: writing the name on handwriting lines, counting its letters, joining
 * the dots to 10, first sums and a maze. The child's photo sits in the star and at the maze start.
 */
object AgesFiveToSix : Template {

    override fun pages(input: WorkbookInput): List<Page> = listOf(
        coverPage(1, input, "5–6"),
        aboutMePage(2, input, younger = 5, older = 6),
        writeMyNamePage(input),
        countMyLettersPage(input),
        joinTheDotsPage(input),
        firstSumsPage(input),
        mazePage(input),
        wellDonePage(8, input),
    )

    // ---------- 3: write my name ----------

    private const val WRITING_TOP = 265.0
    private const val MAX_LINE_HEIGHT = 100.0
    private const val WRITING_ROW_GAP = 62.0
    private const val TRACE_OPACITY = 0.25

    /**
     * The name in its slot, then three rows of handwriting lines: the first with the name faint
     * to trace, two empty ones to copy it onto.
     */
    private fun writeMyNamePage(input: WorkbookInput) = page(3, Palette.white, input) {
        title(copy.writeNameTitle)
        val fitted = titan.fitName(input.name, BODY, CONTENT_WIDTH)
        nameSlot(fitted, CX - titan.slotWidth(fitted) / 2, 140.0)

        // The faint name fills the line height with its capitals, or the width if it is long.
        val left = MARGIN + 10
        val capPerPt = capHeight(100.0) / 100
        val size = min(MAX_LINE_HEIGHT / capPerPt, (CONTENT_WIDTH - 20) / arimo.advance(input.name, 1.0))
        val lineHeight = size * capPerPt
        for (row in 0 until 3) {
            val top = WRITING_TOP + row * (MAX_LINE_HEIGHT + WRITING_ROW_GAP)
            val baseline = top + lineHeight
            writingLines(top, baseline)
            if (row == 0) {
                fill(arimo.path(input.name, left, baseline, size), Palette.dark, TRACE_OPACITY * nameOpacity)
            }
        }
        line(copy.traceThenWriteTwice, INSTRUCTION_Y)
    }

    /** Height of Arimo's capitals at [size]. */
    private fun PageBuilder.capHeight(size: Double): Double {
        val bounds = arimo.path("H", 0.0, 0.0, size).bounds() ?: return 0.7 * size
        return bounds.bottom - bounds.top
    }

    /** A top line, a dashed middle line and a stronger baseline, across the page. */
    private fun PageBuilder.writingLines(top: Double, baseline: Double) {
        fun across(y: Double) = Path.build {
            moveTo(MARGIN, y)
            lineTo(Page.WIDTH - MARGIN, y)
        }
        stroke(across(top), 1.5, opacity = 0.5)
        stroke(across((top + baseline) / 2), 1.5, opacity = 0.5, dash = listOf(8.0, 6.0))
        stroke(across(baseline), 3.0)
    }

    // ---------- 4: count my letters ----------

    private const val TILE_GAP = 10.0
    private const val BIG_TILE = 88.0
    private const val SMALL_TILE = 64.0
    private const val BIG_TILES_UP_TO = 15
    private const val TILES_TOP = 165.0
    private const val SENTENCE_Y = 548.0
    private const val ANSWER_BOX = 76.0

    /**
     * Every letter of the name on its own tile, and "My name has [ ] letters" to fill in.
     * Rows are balanced so a 6-letter name lays out as 3 + 3 rather than 5 + 1.
     */
    private fun countMyLettersPage(input: WorkbookInput) = page(4, Palette.white, input) {
        title(copy.howManyLettersTitle)
        val letters = letters(input.name, input.language)
        val big = letters.size <= BIG_TILES_UP_TO
        val tile = if (big) BIG_TILE else SMALL_TILE
        val maxPerRow = if (big) 5 else 7
        val rowCount = (letters.size + maxPerRow - 1) / maxPerRow
        val perRow = if (rowCount == 0) 1 else (letters.size + rowCount - 1) / rowCount
        letters.chunked(perRow).forEachIndexed { row, rowLetters ->
            val rowWidth = rowLetters.size * tile + (rowLetters.size - 1) * TILE_GAP
            val top = TILES_TOP + row * (tile + TILE_GAP)
            rowLetters.forEachIndexed { i, letter ->
                val x = CX - rowWidth / 2 + i * (tile + TILE_GAP)
                val box = Path.roundRect(x, top, tile, tile, 12.0)
                fill(box, theme.coverColor)
                stroke(box, 3.0, theme.frameColor)
                // Two-character letters such as DŽ shrink so they keep a margin inside the tile.
                val fullSize = 0.62 * tile
                val fullWidth = titan.advance(letter, fullSize)
                val letterSize = if (fullWidth > 0.8 * tile) fullSize * 0.8 * tile / fullWidth else fullSize
                fill(
                    titan.pathCentred(letter, x + tile / 2, top + tile / 2 + 0.36 * letterSize, letterSize),
                    theme.nameColor,
                    nameOpacity,
                )
            }
        }

        val before = copy.myNameHasBefore
        val after = copy.myNameHasAfter
        val wordsAtBody = arimo.advance(before, BODY) + arimo.advance(after, BODY)
        val size = min(BODY, BODY * (CONTENT_WIDTH - ANSWER_BOX) / wordsAtBody)
        val beforeWidth = arimo.advance(before, size)
        val x0 = CX - (beforeWidth + ANSWER_BOX + arimo.advance(after, size)) / 2
        fill(arimo.path(before, x0, SENTENCE_Y, size), Palette.dark)
        stroke(Path.roundRect(x0 + beforeWidth, SENTENCE_Y - 58, ANSWER_BOX, ANSWER_BOX, 12.0), 4.0)
        fill(arimo.path(after, x0 + beforeWidth + ANSWER_BOX, SENTENCE_Y, size), Palette.dark)

        photoSlot(CX, 645.0, 110.0)
        line(copy.countLettersLine1, 741.75)
        line(copy.countLettersLine2, INSTRUCTION_Y)
    }

    // ---------- 5: join the dots ----------

    private const val STAR_CY = 405.0
    private const val STAR_OUTER = 210.0
    private const val STAR_INNER = 92.0
    private const val NUMBER_GAP = 30.0
    private const val DOT_NUMBER_SIZE = 30.0

    /** Ten dots, numbered round a star with the child's photo in the middle. */
    private fun joinTheDotsPage(input: WorkbookInput) = page(5, Palette.white, input) {
        title(copy.joinDotsTitle)
        photoSlot(CX, STAR_CY + 8, 120.0)
        for (i in 0 until 10) {
            // Clockwise from the top point, alternating outer and inner corners.
            val angle = -PI / 2 + i * PI / 5
            val radius = if (i % 2 == 0) STAR_OUTER else STAR_INNER
            val dot = Point(CX + radius * cos(angle), STAR_CY + radius * sin(angle))
            fill(Path.circle(dot.x, dot.y, 6.0), Palette.dark)
            val labelX = CX + (radius + NUMBER_GAP) * cos(angle)
            val labelY = STAR_CY + (radius + NUMBER_GAP) * sin(angle) + 0.36 * DOT_NUMBER_SIZE
            fill(arimo.pathCentred("${i + 1}", labelX, labelY, DOT_NUMBER_SIZE), Palette.dark)
        }
        line(copy.joinDotsLine1, 741.75)
        line(copy.joinDotsLine2, INSTRUCTION_Y)
    }

    // ---------- 6: first sums ----------

    private val sumRows = listOf(245.0, 425.0, 605.0)
    private const val SIGN_SIZE = 64.0
    private const val ITEM_GAP = 6.0
    private const val GROUP_MAX_WIDTH = 152.0

    private enum class Thing(val width: Double) { Apple(64.0), Star(58.0), Photo(60.0) }

    private val sumPairs = listOf(1 to 1, 1 to 2, 2 to 1, 2 to 2, 2 to 3, 3 to 1, 3 to 2)

    /** Three small addition problems seeded by the child's name and puzzle seed. */
    private fun firstSumsPage(input: WorkbookInput) = page(6, Palette.white, input) {
        title(copy.firstSumsTitle)
        val picked = sumPairs.shuffled(puzzleRandom(input, salt = 17)).take(3).sortedBy { (a, b) -> a + b }
        val things = listOf(Thing.Apple, Thing.Star, Thing.Photo)
        for (index in sumRows.indices) {
            val y = sumRows[index]
            val (a, b) = picked[index]
            val thing = things[index]
            val maxCount = maxOf(a, b)
            val rawWidth = maxCount * thing.width + (maxCount - 1) * ITEM_GAP
            val fit = min(1.0, GROUP_MAX_WIDTH / rawWidth)
            group(thing, a, centerX = 118.0, cy = y, fit = fit)
            sign("+", 218.0, y)
            group(thing, b, centerX = 318.0, cy = y, fit = fit)
            sign("=", 427.0, y)
            stroke(Path.roundRect(466.0, y - 38, 76.0, 76.0, 12.0), 4.0)
        }
        line(copy.countAndWriteAnswer, INSTRUCTION_Y)
    }

    /** [count] apples, stars or child photos in a row centred on ([centerX], [cy]), scaled uniformly across the row. */
    private fun PageBuilder.group(thing: Thing, count: Int, centerX: Double, cy: Double, fit: Double) {
        val itemWidth = thing.width * fit
        val gap = ITEM_GAP * fit
        val rowWidth = count * itemWidth + (count - 1) * gap
        for (i in 0 until count) {
            val cx = centerX - rowWidth / 2 + itemWidth / 2 + i * (itemWidth + gap)
            when (thing) {
                Thing.Apple -> {
                    val scale = 0.8 * fit
                    drawing(Transform(cx - 50 * scale, cy - 52 * scale, scale)) { apple() }
                }
                Thing.Star -> {
                    val scale = 3.6 * fit
                    drawing(Transform(cx - 10 * scale, cy - 10 * scale, scale)) {
                        fillAndStroke(STAR, width = 0.8)
                    }
                }
                Thing.Photo -> photoSlot(cx, cy, itemWidth / EGG_RATIO)
            }
        }
    }

    private fun PageBuilder.sign(text: String, cx: Double, cy: Double) =
        fill(titan.pathCentred(text, cx, cy + 0.36 * SIGN_SIZE, SIGN_SIZE), Palette.dark)

    // ---------- 7: maze ----------

    private const val MAZE_COLUMNS = 6
    private const val MAZE_ROWS = 8
    private const val CELL = 62.0
    private const val MAZE_LEFT = CX - MAZE_COLUMNS * CELL / 2
    private const val MAZE_TOP = 165.0
    private const val WALL = 5.0

    private const val MAZE_SEED = 56

    /** Deterministic per-child RNG so the preview and PDF match, and shuffling creates new puzzles. */
    private fun puzzleRandom(input: WorkbookInput, salt: Int = 0): Random =
        Random(MAZE_SEED xor input.name.hashCode() xor (input.puzzleSeed * 31) xor (salt * 1009))

    /** From the child's photo at the top left to the star at the bottom right. */
    private fun mazePage(input: WorkbookInput) = page(7, Palette.white, input) {
        title(copy.mazeTitle)
        val maze = Maze.generate(MAZE_COLUMNS, MAZE_ROWS, puzzleRandom(input))
        stroke(Path.build { maze.walls(this) }, WALL)
        photoSlot(MAZE_LEFT - 42, MAZE_TOP + CELL / 2, 84.0)
        val starX = MAZE_LEFT + MAZE_COLUMNS * CELL + 40
        val starY = MAZE_TOP + (MAZE_ROWS - 0.5) * CELL
        drawing(Transform(starX - 10 * 3.0, starY - 10 * 3.0, 3.0)) { fillAndStroke(STAR, width = 0.8) }
        line(copy.helpFindStar, INSTRUCTION_Y)
    }

    /**
     * A perfect maze (exactly one way between any two cells), carved by a depth-first walk. The
     * entrance is on the left of the top-left cell, the exit on the right of the bottom-right one.
     */
    private class Maze(val columns: Int, val rows: Int) {
        /** Open passages, as pairs of cell indices with the smaller first. */
        private val open = mutableSetOf<Pair<Int, Int>>()

        private fun isOpen(a: Int, b: Int) = (min(a, b) to maxOf(a, b)) in open

        /** Adds every wall to [path], each stretched by half its width so the corners close. */
        fun walls(path: PathBuilder) {
            val half = WALL / 2
            fun horizontal(column: Int, row: Int) {
                val y = MAZE_TOP + row * CELL
                path.moveTo(MAZE_LEFT + column * CELL - half, y)
                path.lineTo(MAZE_LEFT + (column + 1) * CELL + half, y)
            }
            fun vertical(column: Int, row: Int) {
                val x = MAZE_LEFT + column * CELL
                path.moveTo(x, MAZE_TOP + row * CELL - half)
                path.lineTo(x, MAZE_TOP + (row + 1) * CELL + half)
            }
            for (row in 0..rows) {
                for (column in 0 until columns) {
                    val border = row == 0 || row == rows
                    if (border || !isOpen((row - 1) * columns + column, row * columns + column)) {
                        horizontal(column, row)
                    }
                }
            }
            for (row in 0 until rows) {
                for (column in 0..columns) {
                    val entrance = column == 0 && row == 0
                    val exit = column == columns && row == rows - 1
                    val border = column == 0 || column == columns
                    if (entrance || exit) continue
                    if (border || !isOpen(row * columns + column - 1, row * columns + column)) {
                        vertical(column, row)
                    }
                }
            }
        }

        companion object {
            fun generate(columns: Int, rows: Int, random: Random): Maze {
                val maze = Maze(columns, rows)
                val visited = BooleanArray(columns * rows)
                val stack = ArrayDeque(listOf(0))
                visited[0] = true
                while (stack.isNotEmpty()) {
                    val cell = stack.last()
                    val column = cell % columns
                    val row = cell / columns
                    val next = buildList {
                        if (column > 0) add(cell - 1)
                        if (column < columns - 1) add(cell + 1)
                        if (row > 0) add(cell - columns)
                        if (row < rows - 1) add(cell + columns)
                    }.filter { !visited[it] }
                    if (next.isEmpty()) {
                        stack.removeLast()
                        continue
                    }
                    val chosen = next[random.nextInt(next.size)]
                    visited[chosen] = true
                    maze.open += min(cell, chosen) to maxOf(cell, chosen)
                    stack.addLast(chosen)
                }
                return maze
            }
        }
    }
}
