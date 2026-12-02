package app.vjezbenica.workbook

/**
 * Colour accent theme for the workbook cover, certificate, name ink, frames and tiles.
 * Every theme stays print-friendly with high contrast on white and warm-tinted A4 paper.
 */
enum class WorkbookTheme(
    val label: String,
    val nameColor: Rgb,
    val frameColor: Rgb,
    val coverColor: Rgb,
    val onCoverColor: Rgb,
) {
    TERRACOTTA(
        label = "Terracotta",
        nameColor = Rgb.hex(0x993C1D),
        frameColor = Rgb.hex(0xD85A30),
        coverColor = Rgb.hex(0xFAEEDA),
        onCoverColor = Rgb.hex(0x5A2210),
    ),
    FOREST(
        label = "Forest",
        nameColor = Rgb.hex(0x255C3A),
        frameColor = Rgb.hex(0x4E8E63),
        coverColor = Rgb.hex(0xEAF4ED),
        onCoverColor = Rgb.hex(0x173B25),
    ),
    OCEAN(
        label = "Ocean",
        nameColor = Rgb.hex(0x1D4F7A),
        frameColor = Rgb.hex(0x3B82B8),
        coverColor = Rgb.hex(0xE8F2FA),
        onCoverColor = Rgb.hex(0x12324F),
    ),
    BERRY(
        label = "Berry",
        nameColor = Rgb.hex(0x7A2859),
        frameColor = Rgb.hex(0xBD4B87),
        coverColor = Rgb.hex(0xF9EAF3),
        onCoverColor = Rgb.hex(0x4F1739),
    ),
}
