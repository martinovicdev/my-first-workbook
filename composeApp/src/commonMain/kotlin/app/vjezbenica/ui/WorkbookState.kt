package app.vjezbenica.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import app.vjezbenica.font.Font
import app.vjezbenica.pdf.WorkbookPdf
import app.vjezbenica.photo.CropState
import app.vjezbenica.ui.photo.CropImage
import app.vjezbenica.ui.photo.OpenedPhoto
import app.vjezbenica.ui.photo.createSamplePhoto
import app.vjezbenica.ui.photo.openPhoto
import app.vjezbenica.ui.photo.renderCrop
import app.vjezbenica.ui.resources.Res
import app.vjezbenica.workbook.AgeGroup
import app.vjezbenica.workbook.NameCheck
import app.vjezbenica.workbook.Page
import app.vjezbenica.workbook.WorkbookFonts
import app.vjezbenica.workbook.WorkbookInput
import app.vjezbenica.workbook.WorkbookLanguage
import app.vjezbenica.workbook.WorkbookTheme
import app.vjezbenica.workbook.checkName
import app.vjezbenica.workbook.limitTyping
import app.vjezbenica.workbook.pdfFileName
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Below this share of its full size on page 2, the parent is told the name prints small. */
private const val SMALL_NAME_SHARE = 0.6

/** The crop image follows the crop shortly after the parent stops moving it. */
private const val CROP_SETTLE_MS = 180L

/** The PDF is built shortly after photo and name are both valid, before any tap. */
private const val PDF_SETTLE_MS = 450L

private const val NAME_PLACEHOLDER = "NAME"

enum class PhotoStatus { Empty, Opening, Ready }

sealed interface PdfStatus {
    /** Photo or name still missing. */
    data object Waiting : PdfStatus
    data object Building : PdfStatus
    class Ready(val bytes: ByteArray, val fileName: String) : PdfStatus
    data object Failed : PdfStatus
}

/**
 * Everything on the one screen: age group, language, theme, photo and crop, name, the pages and
 * the PDF. Plain observable state plus two debounced pipelines; it has no platform code, so it
 * runs the same everywhere.
 */
@Stable
class WorkbookState {
    var fonts: WorkbookFonts? by mutableStateOf(null)
        private set
    var fontsFailed by mutableStateOf(false)
        private set

    var photoStatus by mutableStateOf(PhotoStatus.Empty)
        private set
    var photoError by mutableStateOf(false)
        private set
    var photo: OpenedPhoto? by mutableStateOf(null)
        private set
    var crop: CropState? by mutableStateOf(null)
        private set
    var cropImage: CropImage? by mutableStateOf(null)
        private set

    var ageGroup by mutableStateOf(AgeGroup.AGES_2_TO_3)
        private set
    var language by mutableStateOf(WorkbookLanguage.ENGLISH)
        private set
    var theme by mutableStateOf(WorkbookTheme.TERRACOTTA)
        private set
    var puzzleSeed by mutableIntStateOf(0)
        private set

    var typedName by mutableStateOf("")
        private set
    var pdf: PdfStatus by mutableStateOf(PdfStatus.Waiting)
        private set
    private var retries by mutableIntStateOf(0)

    val nameCheck: NameCheck get() = checkName(typedName)
    private val printedName: String? get() = (nameCheck as? NameCheck.Ok)?.printed

    val isCropTooSmall: Boolean
        get() {
            val p = photo ?: return false
            return crop?.isTooSmall(p.width, p.height) ?: false
        }

    val isNameSmall: Boolean
        get() {
            val f = fonts ?: return false
            val name = printedName ?: return false
            return ageGroup.template.smallestNameShare(f, name, language) < SMALL_NAME_SHARE
        }

    /** What still stops the download, for the status line. */
    val missing: Missing?
        get() = when {
            nameCheck !is NameCheck.Ok && nameCheck !is NameCheck.Empty -> Missing.FixName
            photo == null && printedName == null -> Missing.PhotoAndName
            photo == null -> Missing.Photo
            printedName == null -> Missing.Name
            else -> null
        }

    /** The pages as they look right now, placeholders included. Rebuilt only when an input changes. */
    val pages: List<Page>? by derivedStateOf {
        val f = fonts ?: return@derivedStateOf null
        val name = printedName
        ageGroup.template.pages(
            WorkbookInput(
                fonts = f,
                name = name ?: NAME_PLACEHOLDER,
                namePlaceholder = name == null,
                hasPhoto = cropImage != null,
                language = language,
                theme = theme,
                puzzleSeed = puzzleSeed,
            ),
        )
    }

    fun onAgeGroupChosen(value: AgeGroup) {
        ageGroup = value
    }

    fun onLanguageChosen(value: WorkbookLanguage) {
        language = value
    }

    fun onThemeChosen(value: WorkbookTheme) {
        theme = value
    }

    fun onShufflePuzzles() {
        puzzleSeed++
    }

    fun onNameTyped(value: String) {
        typedName = limitTyping(value)
    }

    fun onCropChanged(value: CropState) {
        val p = photo ?: return
        crop = value.clamped(p.width, p.height)
    }

    fun retryPdf() {
        retries++
    }

    suspend fun loadFonts() {
        if (fonts != null) return
        try {
            val titanBytes = Res.readBytes("font/titan_one.ttf")
            val arimoBytes = Res.readBytes("font/arimo.ttf")
            fonts = withContext(Dispatchers.Default) {
                WorkbookFonts(
                    titan = Font.parse(titanBytes),
                    arimo = Font.parse(arimoBytes),
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            fontsFailed = true
        }
    }

    suspend fun openPhotoBytes(bytes: ByteArray) = openPhotoSource { bytes }

    suspend fun openPhotoSource(readBytes: suspend () -> ByteArray) {
        photoError = false
        photoStatus = PhotoStatus.Opening
        try {
            val bytes = readBytes()
            val opened = withContext(Dispatchers.Default) { openPhoto(bytes) }
            photo = opened
            crop = CropState.initial(opened.width, opened.height)
            cropImage = null
            photoStatus = PhotoStatus.Ready
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            photoError = true
            photoStatus = if (photo != null) PhotoStatus.Ready else PhotoStatus.Empty
        }
    }

    /** Loads the built-in illustrated portrait (and a sample name if empty) for a one-click preview. */
    suspend fun loadSamplePhoto() {
        photoError = false
        photoStatus = PhotoStatus.Opening
        val sample = withContext(Dispatchers.Default) { createSamplePhoto() }
        photo = sample
        crop = CropState.initial(sample.width, sample.height)
        cropImage = null
        photoStatus = PhotoStatus.Ready
        if (typedName.isBlank()) {
            typedName = if (language.usesCroatianDigraphs) "Ljubica" else "Luka"
        }
    }

    /** Runs for as long as the screen is shown: keeps the crop image and the PDF up to date. */
    suspend fun run() = coroutineScope {
        launch {
            snapshotFlow { photo to crop }.collectLatest { (p, c) ->
                if (p == null || c == null) return@collectLatest
                delay(CROP_SETTLE_MS)
                cropImage = withContext(Dispatchers.Default) { renderCrop(p, c) }
            }
        }
        launch {
            snapshotFlow {
                PdfRequest(fonts, ageGroup, language, theme, puzzleSeed, printedName, cropImage, retries)
            }.collectLatest { request ->
                val f = request.fonts
                val name = request.name
                val image = request.crop
                if (f == null || name == null || image == null) {
                    pdf = PdfStatus.Waiting
                    return@collectLatest
                }
                pdf = PdfStatus.Building
                delay(PDF_SETTLE_MS)
                pdf = try {
                    val bytes = withContext(Dispatchers.Default) {
                        val input = WorkbookInput(
                            fonts = f,
                            name = name,
                            namePlaceholder = false,
                            hasPhoto = true,
                            language = request.language,
                            theme = request.theme,
                            puzzleSeed = request.puzzleSeed,
                        )
                        WorkbookPdf.write(
                            pages = request.ageGroup.template.pages(input),
                            cropJpeg = image.jpeg,
                            title = request.language.documentTitle,
                        )
                    }
                    PdfStatus.Ready(bytes, pdfFileName(name, request.ageGroup, request.language))
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    PdfStatus.Failed
                }
            }
        }
    }

    private data class PdfRequest(
        val fonts: WorkbookFonts?,
        val ageGroup: AgeGroup,
        val language: WorkbookLanguage,
        val theme: WorkbookTheme,
        val puzzleSeed: Int,
        val name: String?,
        val crop: CropImage?,
        val retries: Int,
    )

    enum class Missing { FixName, PhotoAndName, Photo, Name }
}

@Composable
fun rememberWorkbookState(): WorkbookState = remember { WorkbookState() }
