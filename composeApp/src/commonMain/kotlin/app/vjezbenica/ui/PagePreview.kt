package app.vjezbenica.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.vjezbenica.ui.resources.Res
import app.vjezbenica.ui.resources.preview_next
import app.vjezbenica.ui.resources.preview_page
import app.vjezbenica.ui.resources.preview_pages_range
import app.vjezbenica.ui.resources.preview_previous
import app.vjezbenica.workbook.Page
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** The 8 pages side by side, swiped or stepped through with the arrows. */
@Composable
fun PagePreview(pages: List<Page>, crop: ImageBitmap?, pageWidth: Dp, modifier: Modifier = Modifier) {
    val pager = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HorizontalPager(
            state = pager,
            pageSize = PageSize.Fixed(pageWidth),
            pageSpacing = 12.dp,
            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
            modifier = Modifier.fillMaxWidth(),
        ) { index ->
            val page = pages[index]
            Surface(shape = RoundedCornerShape(6.dp), shadowElevation = 4.dp) {
                PageCanvas(page, crop, stringResource(Res.string.preview_page, page.number, pages.size))
            }
        }
        // Compute how many full pages fit side by side so wide screens show e.g. "Pages 1–2 of 8"
        // instead of skipping a page at the end of the scroll.
        val layout = pager.layoutInfo
        val pagesPerView = if (layout.pageSize > 0) {
            ((layout.viewportSize.width + layout.pageSpacing) / (layout.pageSize + layout.pageSpacing))
                .coerceIn(1, pages.size)
        } else {
            1
        }
        val lastShown = if (pager.canScrollForward) {
            (pager.currentPage + pagesPerView).coerceAtMost(pages.size)
        } else {
            pages.size
        }
        val firstShown = (lastShown - pagesPerView + 1).coerceAtLeast(1)
        val label = if (firstShown == lastShown) {
            stringResource(Res.string.preview_page, firstShown, pages.size)
        } else {
            stringResource(Res.string.preview_pages_range, firstShown, lastShown, pages.size)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedIconButton(
                onClick = { scope.launch { pager.animateScrollToPage(pager.targetPage - 1) } },
                enabled = pager.canScrollBackward,
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(Res.string.preview_previous))
            }
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
            )
            OutlinedIconButton(
                onClick = { scope.launch { pager.animateScrollToPage(pager.targetPage + 1) } },
                enabled = pager.canScrollForward,
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(Res.string.preview_next))
            }
        }
    }
}
