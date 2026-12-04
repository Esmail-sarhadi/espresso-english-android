package ir.esmail.espresso.tour

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ir.esmail.espresso.ui.Fa
import ir.esmail.espresso.ui.theme.espresso
import kotlinx.coroutines.delay

/**
 * Draws the scrim with a transparent hole around [frame.anchorBounds] and a Persian tooltip.
 *
 * Touch routing (the part no Compose library does right on 1.7.x):
 *  - A tap **inside** the hole is NOT consumed; hit-testing then falls through to the real UI
 *    underneath because this overlay lives in the same window. The app handles it normally.
 *  - A tap on the scrim is consumed (and, when the step expects nothing, means "next").
 * We read events in [PointerEventPass.Initial] so the decision is made before children.
 */
@Composable
fun TourOverlay(
    frame: TourFrame,
    boundsProvider: (String) -> Rect?,
    onNext: () -> Unit,
    onLater: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = espresso
    val density = LocalDensity.current
    // Bounds are read a frame after the target composed; a stale Rect.Zero would hide the hole.
    // Re-read the anchor for a few frames: the target may not have been laid out yet.
    var anchor by remember(frame.step.id) { mutableStateOf(frame.anchorBounds) }
    LaunchedEffect(frame.step.id, frame.anchorBounds) {
        repeat(3) { anchor = frame.step.anchor?.let(boundsProvider); if (anchor != null) return@LaunchedEffect; delay(50) }
    }

    Box(modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            val scrim = palette.scrim.copy(alpha = 0.78f)
            val hole = anchor?.let { inflateForHole(it) }
            val full = Path().apply { addRect(Rect(Offset.Zero, size)) }
            val cut = hole?.let { Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(it, androidx.compose.ui.geometry.CornerRadius(28f, 28f))) } }
            val path = if (cut != null) Path.combine(PathOperation.Difference, full, cut) else full
            drawPath(path, scrim)
            hole?.let {
                drawRoundRect(
                    brush = Brush.sweepGradient(listOf(palette.accent, palette.mint, palette.lilac, palette.accent)),
                    topLeft = it.topLeft,
                    size = it.size,
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(28f, 28f),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx()),
                )
            }
        }

        // Touch gate = four opaque-to-touch rectangles AROUND the hole. Nothing is placed over the
        // hole itself, so hit-testing goes straight to the real UI underneath (Compose has no way to
        // forward a consumed event to a sibling; not covering the area is the only correct trick).
        val hole = anchor?.let { inflateForHole(it) }
        val density = LocalDensity.current
        val screenH = with(density) { androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp.toPx() }
        val screenW = with(density) { androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp.toPx() }
        if (hole == null) {
            ScrimTapCatcher(Modifier.fillMaxSize(), frame.step.expects == TourAction.NONE, onNext)
        } else {
            ScrimTapCatcher(Modifier.fillMaxWidth().height(with(density) { hole.top.toDp() }), enabled = frame.step.expects == TourAction.NONE, onNext)
            ScrimTapCatcher(Modifier.fillMaxWidth().height(with(density) { (screenH - hole.bottom).coerceAtLeast(0f).toDp() }).align(Alignment.BottomCenter), enabled = frame.step.expects == TourAction.NONE, onNext)
            ScrimTapCatcher(Modifier.width(with(density) { hole.left.toDp() }).height(with(density) { hole.height.toDp() }).align(Alignment.CenterStart).offset(y = with(density) { (hole.top - (screenH - hole.height) / 2f).toDp() }), enabled = frame.step.expects == TourAction.NONE, onNext)
            ScrimTapCatcher(Modifier.width(with(density) { (screenW - hole.right).coerceAtLeast(0f).toDp() }).height(with(density) { hole.height.toDp() }).align(Alignment.CenterEnd).offset(y = with(density) { (hole.top - (screenH - hole.height) / 2f).toDp() }), enabled = frame.step.expects == TourAction.NONE, onNext)
        }
        val showCardBelow = (anchor?.let { it.center.y < screenH / 2f } ?: true)
        val bottomInset = ir.esmail.espresso.ui.LocalBottomInset.current
        TourTooltip(
            frame = frame,
            modifier = Modifier
                .align(if (showCardBelow) Alignment.BottomCenter else Alignment.TopCenter)
                .padding(horizontal = 20.dp)
                .padding(top = 28.dp, bottom = 28.dp + bottomInset),
            onNext = onNext,
            onLater = onLater,
        )
    }
}

private fun inflateForHole(r: Rect): Rect =
    Rect(r.left - 14f, r.top - 14f, r.right + 14f, r.bottom + 14f)

@Composable
private fun ScrimTapCatcher(modifier: Modifier, enabled: Boolean, onNext: () -> Unit) {
    androidx.compose.foundation.layout.Box(
        modifier.pointerInput(enabled) {
            if (!enabled) return@pointerInput
            detectTapGestures { onNext() }
        },
    )
}

@Composable
private fun TourTooltip(frame: TourFrame, modifier: Modifier, onNext: () -> Unit, onLater: () -> Unit) {
    val palette = espresso
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(palette.surface)
            .semantics { contentDescription = "tour tooltip ${frame.step.title}" }
            .padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "گام ${Fa.num(frame.index + 1)} از ${Fa.num(frame.total)}",
                style = MaterialTheme.typography.labelMedium,
                color = palette.accent,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "بعداً ادامه می‌دهم",
                style = MaterialTheme.typography.labelLarge,
                color = palette.textTertiary,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onLater)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        // Progress rail
        Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(palette.surfaceHigh)) {
            Box(
                Modifier
                    .fillMaxWidth((frame.index + 1f) / frame.total)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(palette.accent, palette.mint))),
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(text = frame.step.title, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
        Spacer(Modifier.height(8.dp))
        Text(
            text = frame.step.body,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary,
            textAlign = TextAlign.Start,
        )
        Spacer(Modifier.height(18.dp))
        val ready = frame.step.expects == TourAction.NONE || frame.actionDone
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = when {
                    frame.step.expects == TourAction.NONE -> ""
                    frame.actionDone -> "انجام شد ✓"
                    else -> "حالا خودت این کار را روی صفحه انجام بده"
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (frame.actionDone) palette.mint else palette.textTertiary,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (ready) palette.accent else palette.surfaceHigh)
                    .clickable(enabled = ready, onClick = onNext)
                    .padding(horizontal = 22.dp, vertical = 12.dp),
            ) {
                Text(
                    text = frame.step.cta,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (ready) palette.accentInk else palette.textTertiary,
                )
            }
        }
    }
}

@Composable
fun TourPersonalisationChip(selected: Boolean, label: String, onClick: () -> Unit) {
    val palette = espresso
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = if (selected) palette.accentInk else palette.textSecondary,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) palette.accent else palette.surfaceHigh)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    )
}
