package app.vjezbenica.workbook

import app.vjezbenica.geometry.Path

// Line drawings shared by the templates, in their own units (roughly 0–100). Place them with
// PageBuilder.drawing and a Transform; strokes scale with the drawing.

/** An apple, coloured in by the child; about 76 × 80 units with its top-left near (12, 12). */
internal fun DrawingBuilder.apple() {
    fillAndStroke(
        "M50 30 C30 18 12 32 16 56 C20 82 38 92 50 86 C62 92 80 82 84 56 C88 32 70 18 50 30 Z",
        width = 2.5,
    )
    stroke("M50 30 Q52 18 58 12", width = 2.5)
    fill("M54 22 Q66 12 72 20 Q62 26 54 22 Z", Palette.leaf)
}

/** A cat's face, about 52 × 59 units with its top-left near (20, 18). */
internal fun DrawingBuilder.cat() {
    fillAndStroke(
        "M28 40 L30 18 L44 32 Q50 30 56 32 L70 18 L72 40 Q80 56 72 70 Q50 84 28 70 Q20 56 28 40 Z",
        width = 2.5,
    )
    fill(Path.circle(40.0, 50.0, 3.0), Palette.dark)
    fill(Path.circle(60.0, 50.0, 3.0), Palette.dark)
    fill("M47 60 L53 60 L50 64 L47 60 Z", Palette.dark)
}

/** A five-pointed star, 16 × 16 units centred on (10, 10). */
internal const val STAR = "M10 2 L12 8 L18 8 L13 12 L15 18 L10 14 L5 18 L7 12 L2 8 L8 8 L10 2 Z"

/** A balloon 26 × 32 units centred on ([cx], [cy]), with its string hanging 14 units below. */
internal fun DrawingBuilder.balloon(cx: Double, cy: Double) {
    fillAndStroke(Path.ellipse(cx, cy, 13.0, 16.0), width = 2.5)
    stroke(
        Path.build {
            moveTo(cx, cy + 16)
            quadTo(cx - 2, cy + 24, cx + 2, cy + 30)
        },
        width = 1.5,
    )
}
