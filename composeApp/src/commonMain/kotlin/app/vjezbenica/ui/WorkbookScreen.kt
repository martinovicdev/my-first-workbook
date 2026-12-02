package app.vjezbenica.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.vjezbenica.ui.platform.rememberCameraLauncher
import app.vjezbenica.ui.platform.rememberPdfOutput
import app.vjezbenica.ui.resources.Res
import app.vjezbenica.ui.resources.age_hint
import app.vjezbenica.ui.resources.age_option
import app.vjezbenica.ui.resources.app_footer
import app.vjezbenica.ui.resources.app_intro
import app.vjezbenica.ui.resources.app_privacy
import app.vjezbenica.ui.resources.app_title
import app.vjezbenica.ui.resources.crop_area
import app.vjezbenica.ui.resources.crop_zoom
import app.vjezbenica.ui.resources.language_hint_croatian
import app.vjezbenica.ui.resources.language_hint_english
import app.vjezbenica.ui.resources.load_failed
import app.vjezbenica.ui.resources.name_bad_character
import app.vjezbenica.ui.resources.name_help
import app.vjezbenica.ui.resources.name_label
import app.vjezbenica.ui.resources.name_placeholder
import app.vjezbenica.ui.resources.name_small
import app.vjezbenica.ui.resources.name_too_long
import app.vjezbenica.ui.resources.pdf_building
import app.vjezbenica.ui.resources.pdf_download
import app.vjezbenica.ui.resources.pdf_failed
import app.vjezbenica.ui.resources.pdf_fix_name
import app.vjezbenica.ui.resources.pdf_missing_name
import app.vjezbenica.ui.resources.pdf_missing_photo
import app.vjezbenica.ui.resources.pdf_missing_photo_and_name
import app.vjezbenica.ui.resources.pdf_ready
import app.vjezbenica.ui.resources.pdf_retry
import app.vjezbenica.ui.resources.pdf_share
import app.vjezbenica.ui.resources.photo_change
import app.vjezbenica.ui.resources.photo_error
import app.vjezbenica.ui.resources.photo_hint_crop
import app.vjezbenica.ui.resources.photo_hint_pick
import app.vjezbenica.ui.resources.photo_opening
import app.vjezbenica.ui.resources.photo_pick
import app.vjezbenica.ui.resources.photo_sample
import app.vjezbenica.ui.resources.photo_take
import app.vjezbenica.ui.resources.photo_too_small
import app.vjezbenica.ui.resources.preview_shuffle_puzzles
import app.vjezbenica.ui.resources.step_age
import app.vjezbenica.ui.resources.step_name
import app.vjezbenica.ui.resources.step_photo
import app.vjezbenica.ui.resources.step_preview
import app.vjezbenica.ui.resources.theme_label
import app.vjezbenica.workbook.AgeGroup
import app.vjezbenica.workbook.MAX_NAME_LENGTH
import app.vjezbenica.workbook.NameCheck
import app.vjezbenica.workbook.Page
import app.vjezbenica.workbook.WorkbookLanguage
import app.vjezbenica.workbook.WorkbookTheme
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.readBytes
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** Wider than this, controls and preview sit side by side; narrower, they stack (phones). */
private val TWO_COLUMNS = 900.dp

private const val PAGE_ASPECT = (Page.WIDTH / Page.HEIGHT).toFloat()

/**
 * One screen, phone first: 1 age, 2 photo and crop, 3 name, 4 preview of the pages, then download.
 * On wide windows the preview sits beside the controls; on phones the download bar stays at
 * the bottom of the screen.
 */
@Composable
fun WorkbookScreen(state: WorkbookState) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        if (state.fontsFailed) {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(stringResource(Res.string.load_failed), color = MaterialTheme.colorScheme.error)
            }
            return@Surface
        }
        BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            if (maxWidth >= TWO_COLUMNS) {
                Row(
                    Modifier.fillMaxSize().padding(horizontal = 32.dp),
                    horizontalArrangement = Arrangement.spacedBy(48.dp),
                ) {
                    Column(
                        Modifier.width(400.dp).verticalScroll(rememberScrollState()).padding(vertical = 40.dp),
                        verticalArrangement = Arrangement.spacedBy(32.dp),
                    ) {
                        Header()
                        AgeStep(state)
                        PhotoStep(state)
                        NameStep(state)
                        DownloadPanel(state)
                        Footer()
                    }
                    Column(Modifier.weight(1f).padding(vertical = 40.dp)) {
                        // Two pages side by side, never taller than the window leaves room for.
                        val byWidth = (this@BoxWithConstraints.maxWidth - 400.dp - 112.dp) / 2
                        val byHeight = (this@BoxWithConstraints.maxHeight - 200.dp) * PAGE_ASPECT
                        PreviewStep(state, pageWidth = minOf(byWidth, byHeight, 420.dp).coerceAtLeast(160.dp))
                    }
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    Column(
                        Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(32.dp),
                    ) {
                        Header()
                        AgeStep(state)
                        PhotoStep(state)
                        NameStep(state)
                        PreviewStep(state, pageWidth = (this@BoxWithConstraints.maxWidth * 0.74f).coerceAtMost(380.dp))
                        Footer()
                    }
                    HorizontalDivider()
                    Box(Modifier.background(MaterialTheme.colorScheme.surface).padding(16.dp).navigationBarsPadding()) {
                        DownloadPanel(state)
                    }
                }
            }
        }
    }
}

@Composable
private fun Header() {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(Res.string.app_title),
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.semantics { heading() },
        )
        Text(stringResource(Res.string.app_intro), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            stringResource(Res.string.app_privacy),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Footer() {
    Column {
        HorizontalDivider()
        Text(
            stringResource(Res.string.app_footer),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp),
        )
    }
}

@Composable
private fun Step(number: Int, title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                Modifier.size(28.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "$number",
                    color = MaterialTheme.colorScheme.onPrimary,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        }
        content()
    }
}

@Composable
private fun AgeStep(state: WorkbookState) {
    Step(1, stringResource(Res.string.step_age)) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            AgeGroup.entries.forEachIndexed { index, ageGroup ->
                SegmentedButton(
                    selected = state.ageGroup == ageGroup,
                    onClick = { state.onAgeGroupChosen(ageGroup) },
                    shape = SegmentedButtonDefaults.itemShape(index, AgeGroup.entries.size),
                ) {
                    Text(stringResource(Res.string.age_option, ageGroup.label))
                }
            }
        }
        Hint(stringResource(Res.string.age_hint))
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            WorkbookLanguage.entries.forEachIndexed { index, language ->
                SegmentedButton(
                    selected = state.language == language,
                    onClick = { state.onLanguageChosen(language) },
                    shape = SegmentedButtonDefaults.itemShape(index, WorkbookLanguage.entries.size),
                ) {
                    Text(language.label)
                }
            }
        }
        Hint(
            stringResource(
                if (state.language.usesCroatianDigraphs) {
                    Res.string.language_hint_croatian
                } else {
                    Res.string.language_hint_english
                },
            ),
        )
        ThemePicker(state.theme, state::onThemeChosen)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThemePicker(selectedTheme: WorkbookTheme, onChosen: (WorkbookTheme) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(Res.string.theme_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (theme in WorkbookTheme.entries) {
                val isSelected = theme == selectedTheme
                val border = if (isSelected) theme.nameColor.toColor() else MaterialTheme.colorScheme.outlineVariant
                val bg = if (isSelected) theme.coverColor.toColor() else MaterialTheme.colorScheme.surface
                Row(
                    Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(bg)
                        .border(if (isSelected) 2.dp else 1.dp, border, RoundedCornerShape(999.dp))
                        .clickable(role = Role.RadioButton) { onChosen(theme) }
                        .semantics { selected = isSelected }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(Modifier.size(14.dp).background(theme.frameColor.toColor(), CircleShape))
                    Text(
                        theme.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isSelected) theme.onCoverColor.toColor() else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun PhotoStep(state: WorkbookState) {
    val scope = rememberCoroutineScope()
    val picker = rememberFilePickerLauncher(type = FileKitType.Image) { file ->
        if (file != null) scope.launch { state.openPhotoSource { file.readBytes() } }
    }
    val camera = rememberCameraLauncher { readBytes -> scope.launch { state.openPhotoSource(readBytes) } }

    Step(2, stringResource(Res.string.step_photo)) {
        val photo = state.photo
        val crop = state.crop
        when {
            state.photoStatus == PhotoStatus.Opening -> Notice {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                Text(stringResource(Res.string.photo_opening))
            }
            photo != null && crop != null -> {
                Hint(stringResource(Res.string.photo_hint_crop))
                Cropper(
                    photo = photo,
                    value = crop,
                    onChange = state::onCropChanged,
                    description = stringResource(Res.string.crop_area),
                    zoomLabel = stringResource(Res.string.crop_zoom),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (state.isCropTooSmall) {
                    Notice(warning = true) {
                        Icon(Icons.Default.Warning, null, tint = WorkbookColors.warningIcon)
                        Text(stringResource(Res.string.photo_too_small), color = WorkbookColors.warningText)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { picker.launch() }) { Text(stringResource(Res.string.photo_change)) }
                    if (camera != null) {
                        OutlinedButton(onClick = camera.launch) { Text(stringResource(Res.string.photo_take)) }
                    }
                }
            }
            else -> {
                Hint(stringResource(Res.string.photo_hint_pick))
                Button(onClick = { picker.launch() }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text(stringResource(Res.string.photo_pick))
                }
                if (camera != null) {
                    OutlinedButton(onClick = camera.launch, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text(stringResource(Res.string.photo_take))
                    }
                }
                TextButton(
                    onClick = { scope.launch { state.loadSamplePhoto() } },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(Res.string.photo_sample))
                }
            }
        }
        if (state.photoError) {
            Notice(error = true) {
                Text(stringResource(Res.string.photo_error), color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun NameStep(state: WorkbookState) {
    val check = state.nameCheck
    Step(3, stringResource(Res.string.step_name)) {
        OutlinedTextField(
            value = state.typedName,
            onValueChange = state::onNameTyped,
            label = { Text(stringResource(Res.string.name_label)) },
            placeholder = { Text(stringResource(Res.string.name_placeholder)) },
            singleLine = true,
            isError = check is NameCheck.BadCharacter || check is NameCheck.TooLong,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Done,
            ),
            textStyle = MaterialTheme.typography.titleLarge.copy(fontFamily = null),
            modifier = Modifier.fillMaxWidth(),
            supportingText = {
                Column {
                    when (check) {
                        is NameCheck.BadCharacter -> Text(
                            stringResource(Res.string.name_bad_character, check.character),
                        )
                        NameCheck.TooLong -> Text(stringResource(Res.string.name_too_long, MAX_NAME_LENGTH))
                        else -> Text(stringResource(Res.string.name_help, MAX_NAME_LENGTH))
                    }
                    if (state.isNameSmall) Text(stringResource(Res.string.name_small))
                }
            },
        )
    }
}

@Composable
private fun PreviewStep(state: WorkbookState, pageWidth: Dp) {
    Step(4, stringResource(Res.string.step_preview)) {
        val pages = state.pages
        if (pages == null) {
            Box(
                Modifier.width(pageWidth).aspectRatio(PAGE_ASPECT)
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }
        } else {
            PagePreview(pages, state.cropImage?.bitmap, pageWidth)
            if (state.ageGroup == AgeGroup.AGES_5_TO_6) {
                OutlinedButton(onClick = state::onShufflePuzzles) {
                    Icon(Icons.Default.Refresh, null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.preview_shuffle_puzzles))
                }
            }
        }
    }
}

@Composable
private fun DownloadPanel(state: WorkbookState) {
    val output = rememberPdfOutput()
    val pdf = state.pdf
    val status = when {
        pdf is PdfStatus.Failed -> stringResource(Res.string.pdf_failed)
        pdf is PdfStatus.Ready -> stringResource(Res.string.pdf_ready)
        else -> when (state.missing) {
            WorkbookState.Missing.FixName -> stringResource(Res.string.pdf_fix_name)
            WorkbookState.Missing.PhotoAndName -> stringResource(Res.string.pdf_missing_photo_and_name)
            WorkbookState.Missing.Photo -> stringResource(Res.string.pdf_missing_photo)
            WorkbookState.Missing.Name -> stringResource(Res.string.pdf_missing_name)
            null -> stringResource(Res.string.pdf_building)
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (pdf is PdfStatus.Building) CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
            Text(
                status,
                style = MaterialTheme.typography.bodySmall,
                color = if (pdf is PdfStatus.Failed) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (pdf is PdfStatus.Failed) {
                Button(onClick = state::retryPdf, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Icon(Icons.Default.Refresh, null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.pdf_retry))
                }
            } else {
                val ready = pdf as? PdfStatus.Ready
                Button(
                    onClick = { ready?.let { output.save(it.bytes, it.fileName) } },
                    enabled = ready != null,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Text(stringResource(Res.string.pdf_download))
                }
                val share = output.share
                if (share != null) {
                    OutlinedButton(
                        onClick = { ready?.let { share(it.bytes, it.fileName) } },
                        enabled = ready != null,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Default.Share, null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(Res.string.pdf_share))
                    }
                }
            }
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun Notice(warning: Boolean = false, error: Boolean = false, content: @Composable () -> Unit) {
    val (background, border) = when {
        warning -> WorkbookColors.warningBackground to WorkbookColors.warningBorder
        error -> WorkbookColors.errorBackground to WorkbookColors.errorBorder
        else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.surfaceVariant
    }
    Row(
        Modifier.fillMaxWidth()
            .background(background, RoundedCornerShape(12.dp))
            .border(1.dp, border, RoundedCornerShape(12.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) { content() }
}
