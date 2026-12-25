package ir.esmail.espresso.tour

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.esmail.espresso.ui.Fa
import ir.esmail.espresso.ui.LocalBottomInset
import ir.esmail.espresso.ui.theme.espresso
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Non-blocking spotlight overlay:
 *  - Draws on a single Canvas with NO pointerInput modifiers, so touches outside AND inside the
 *    hole reach the real app underneath. The user can always scroll, tap tabs or press Back.
 *  - Places the tooltip above or below the highlighted hole (never on top of it), or docked at the
 *    bottom when no small anchor is on screen.
 */
@Composable
fun TourOverlay(
    frame: TourFrame,
    boundsProvider: (String) -> Rect?,
    onNext: () -> Unit,
    onLater: () -> Unit,
    onPrevious: () -> Unit,
    onGoToStep: () -> Unit,
    offRoute: Boolean,
    canPrevious: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = espresso
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val screenW = with(density) { configuration.screenWidthDp.dp.toPx() }
    val screenH = with(density) { configuration.screenHeightDp.dp.toPx() }
    val bottomNavPx = with(density) { LocalBottomInset.current.toPx() }

    val liveAnchor = if (offRoute) null else (frame.step.anchor?.let { boundsProvider(it) } ?: frame.anchorBounds)
    val padPx = with(density) { 10.dp.toPx() }
    val maxHoleH = screenH * 0.30f
    val hole: Rect? = liveAnchor?.let { r ->
        val inflated = Rect(r.left - padPx, r.top - padPx, r.right + padPx, r.bottom + padPx)
        if (inflated.height > maxHoleH || inflated.height < 28f || inflated.bottom < 40f || inflated.top > screenH - bottomNavPx - 40f) {
            null
        } else {
            inflated
        }
    }

    LaunchedEffect(frame.step.id, frame.actionDone) {
        if (frame.actionDone && frame.step.expects == TourAction.REVEAL_MEANING) {
            delay(1600)
            onNext()
        }
    }

    Box(modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            val scrim = Color(0xFF0B0812).copy(alpha = if (hole != null) 0.46f else 0.34f)
            val full = Path().apply { addRect(Rect(Offset.Zero, size)) }
            if (hole != null) {
                val cr = CornerRadius(24.dp.toPx(), 24.dp.toPx())
                val cut = Path().apply { addRoundRect(RoundRect(hole, cr)) }
                val ringPath = Path().apply { addRoundRect(RoundRect(hole, cr)) }
                drawPath(ringPath, palette.accent.copy(alpha = 0.16f), style = Stroke(width = 12.dp.toPx()))
                drawPath(Path.combine(PathOperation.Difference, full, cut), scrim)
                drawRoundRect(
                    brush = Brush.sweepGradient(
                        colors = listOf(palette.accent, palette.coral, palette.accent, palette.accent),
                        center = hole.center,
                    ),
                    topLeft = hole.topLeft,
                    size = hole.size,
                    cornerRadius = cr,
                    style = Stroke(width = 2.5.dp.toPx()),
                )
            } else {
                drawPath(full, scrim)
            }
        }

        var cardSize by remember { mutableStateOf(IntSize.Zero) }
        val marginPx = with(density) { 14.dp.toPx() }
        val sidePx = with(density) { 16.dp.toPx() }
        val topSafePx = with(density) { 44.dp.toPx() }
        val bottomSafePx = maxOf(bottomNavPx, with(density) { 24.dp.toPx() }) + with(density) { 12.dp.toPx() }

        val yPx = run {
            val ch = cardSize.height
            if (ch == 0) return@run (screenH - ch - bottomSafePx).coerceAtLeast(topSafePx).roundToInt()
            if (hole != null) {
                val spaceBelow = screenH - bottomSafePx - hole.bottom
                val spaceAbove = hole.top - topSafePx
                val placeBelow = spaceBelow >= ch || spaceBelow >= spaceAbove
                val raw = if (placeBelow) hole.bottom + marginPx else hole.top - marginPx - ch
                raw.coerceIn(topSafePx, (screenH - bottomSafePx - ch).coerceAtLeast(topSafePx)).roundToInt()
            } else {
                (screenH - bottomSafePx - ch).coerceAtLeast(topSafePx).roundToInt()
            }
        }

        TourTooltipCard(
            frame = frame,
            offRoute = offRoute,
            holeMissing = frame.step.anchor != null && hole == null && !offRoute,
            onNext = onNext,
            onLater = onLater,
            onPrevious = onPrevious,
            onGoToStep = onGoToStep,
            canPrevious = canPrevious,
            modifier = Modifier
                .offset { IntOffset(0, yPx) }
                .padding(horizontal = 16.dp)
                .onSizeChanged { cardSize = it },
        )
    }
}

@Composable
private fun TourTooltipCard(
    frame: TourFrame,
    offRoute: Boolean,
    holeMissing: Boolean,
    onNext: () -> Unit,
    onLater: () -> Unit,
    onPrevious: () -> Unit,
    onGoToStep: () -> Unit,
    canPrevious: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = espresso
    val shape = RoundedCornerShape(24.dp)
    val maxCardH = (LocalConfiguration.current.screenHeightDp * 0.44f).dp

    Column(
        modifier
            .fillMaxWidth()
            .shadow(16.dp, shape)
            .clip(shape)
            .background(palette.surface)
            .border(1.dp, palette.accent.copy(alpha = 0.32f), shape)
            .heightIn(max = maxCardH)
            .verticalScroll(rememberScrollState())
            .semantics { contentDescription = "tour tooltip ${frame.step.title}" }
            .padding(horizontal = 18.dp, vertical = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(palette.accentSoft)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "گام ${Fa.num(frame.index + 1)} از ${Fa.num(frame.total)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.accent,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = "توقف تور",
                style = MaterialTheme.typography.labelMedium,
                color = palette.textTertiary,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onLater)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
            )
            Spacer(Modifier.width(4.dp))
            Box(
                Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onLater),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "بستن تور", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
            }
        }

        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(palette.surfaceHigh)) {
            Box(
                Modifier
                    .fillMaxWidth(((frame.index + 1f) / frame.total.coerceAtLeast(1)).coerceIn(0.04f, 1f))
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(palette.warmGradient)),
            )
        }

        Spacer(Modifier.height(12.dp))
        Text(
            text = frame.step.title,
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp, lineHeight = 26.sp),
            fontWeight = FontWeight.ExtraBold,
            color = palette.textPrimary,
            textAlign = TextAlign.Start,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = frame.step.body,
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
            color = palette.textSecondary,
            textAlign = TextAlign.Start,
        )

        if (offRoute) {
            Spacer(Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.accentSoft)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    "هنوز در این صفحه نیستی",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    "برو به این صفحه ←",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.accent,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onGoToStep)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        } else if (frame.step.expects != TourAction.NONE || holeMissing) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = when {
                    frame.step.expects == TourAction.TAP_ANY_WORD && frame.actionDone -> "انجام شد ✓ — معنی را ببین و بعد «بعدی» را بزن"
                    frame.step.expects != TourAction.NONE && frame.actionDone -> "انجام شد ✓"
                    frame.step.expects != TourAction.NONE -> "اختیاری: روی قسمت روشن‌شده بزن یا مستقیم «بعدی» را بزن"
                    else -> "برای دیدن قسمت روشن‌شده کمی صفحه را بالا یا پایین بکش"
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (frame.actionDone) palette.mint else palette.accent,
            )
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            if (canPrevious) {
                TextButton(onClick = onPrevious) {
                    Text("قبلی", color = palette.textSecondary, fontWeight = FontWeight.Medium)
                }
            } else {
                Spacer(Modifier.width(4.dp))
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.horizontalGradient(palette.warmGradient))
                    .clickable(onClick = onNext)
                    .padding(horizontal = 26.dp, vertical = 11.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = frame.step.cta,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.accentInk,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
