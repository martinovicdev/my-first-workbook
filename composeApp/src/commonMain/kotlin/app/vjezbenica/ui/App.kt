package app.vjezbenica.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import app.vjezbenica.ui.resources.Res
import app.vjezbenica.ui.resources.titan_one
import app.vjezbenica.workbook.WorkbookTheme
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.Font

/** Builds the UI colour scheme straight from the chosen workbook print theme. */
private fun colorSchemeFor(theme: WorkbookTheme): ColorScheme = lightColorScheme(
    primary = theme.nameColor.toColor(),
    onPrimary = Color.White,
    primaryContainer = theme.coverColor.toColor(),
    onPrimaryContainer = theme.onCoverColor.toColor(),
    secondary = theme.frameColor.toColor(),
    secondaryContainer = theme.coverColor.toColor(),
    onSecondaryContainer = theme.onCoverColor.toColor(),
    tertiary = Color(0xFFEF9F27),
    background = Color(0xFFFFFCF7),
    surface = Color(0xFFFFFCF7),
    surfaceVariant = Color(0xFFF3EDE4),
    onSurface = Color(0xFF2C2C2A),
    onSurfaceVariant = Color(0xFF5F5A52),
    error = Color(0xFFB3261E),
)

/** Semantic notice colours that sit alongside the theme colour scheme. */
internal object WorkbookColors {
    val warningBackground = Color(0xFFFFFBEB)
    val warningBorder = Color(0xFFFCD34D)
    val warningIcon = Color(0xFFB45309)
    val warningText = Color(0xFF78350F)
    val errorBackground = Color(0xFFFEF2F2)
    val errorBorder = Color(0xFFFCA5A5)
}

/** The app: one screen, the same on a phone, a desktop window and a browser tab. */
@Composable
fun App(state: WorkbookState = rememberWorkbookState()) {
    LaunchedEffect(state) {
        launch { state.loadFonts() }
        state.run()
    }
    val titan = FontFamily(Font(Res.font.titan_one))
    val base = Typography()
    MaterialTheme(
        colorScheme = colorSchemeFor(state.theme),
        typography = base.copy(
            headlineLarge = base.headlineLarge.copy(fontFamily = titan),
            titleLarge = base.titleLarge.copy(fontFamily = titan),
        ),
    ) {
        WorkbookScreen(state)
    }
}
