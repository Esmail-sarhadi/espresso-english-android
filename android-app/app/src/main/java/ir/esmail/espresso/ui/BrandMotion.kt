package ir.esmail.espresso.ui

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ir.esmail.espresso.R
import ir.esmail.espresso.ui.theme.espresso
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun BrandMotion(size: Dp = 132.dp, modifier: Modifier = Modifier) {
    val palette = espresso
    val context = LocalContext.current

    val scale = remember { Animatable(0.55f) }
    val alpha = remember { Animatable(0f) }
    val rot = remember { Animatable(-18f) }
    val orbit = remember { Animatable(0f) }
    val sheen = remember { Animatable(0f) }
    val bars = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        val durationScale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        )
        if (durationScale == 0f) {
            scale.snapTo(1f)
            alpha.snapTo(1f)
            rot.snapTo(0f)
            orbit.snapTo(1f)
            sheen.snapTo(1f)
            bars.snapTo(1f)
        } else {
            coroutineScope {
                launch {
                    scale.animateTo(1.08f, tween(420, easing = FastOutSlowInEasing))
                    scale.animateTo(
                        1f,
                        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                    )
                }
                launch {
                    alpha.animateTo(1f, tween(320))
                    rot.animateTo(0f, tween(950, easing = FastOutSlowInEasing))
                }
                launch { orbit.animateTo(1f, tween(1300, easing = FastOutSlowInEasing)) }
                launch {
                    delay(380)
                    sheen.animateTo(1f, tween(880, easing = FastOutSlowInEasing))
                }
                launch {
                    delay(560)
                    bars.animateTo(1f, tween(1100, easing = FastOutSlowInEasing))
                }
            }
        }
    }

    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val s = this.size.minDimension
            val c = center
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.accent.copy(alpha = 0.30f * alpha.value), Color.Transparent),
                    center = c,
                    radius = s * 0.55f,
                ),
                radius = s * 0.55f,
                center = c,
            )
            val ringInset = s * 0.03f
            val ringSize = Size(s - ringInset * 2, s - ringInset * 2)
            val topLeft = Offset(ringInset, ringInset)
            drawArc(
                color = palette.accent.copy(alpha = 0.85f),
                startAngle = -90f,
                sweepAngle = 265f * orbit.value,
                useCenter = false,
                topLeft = topLeft,
                size = ringSize,
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round),
            )
            drawArc(
                color = palette.coral.copy(alpha = 0.9f),
                startAngle = 90f,
                sweepAngle = 80f * orbit.value,
                useCenter = false,
                topLeft = Offset(ringInset + 4.dp.toPx(), ringInset + 4.dp.toPx()),
                size = Size(ringSize.width - 8.dp.toPx(), ringSize.height - 8.dp.toPx()),
                style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round),
            )
        }

        Image(
            painter = painterResource(R.drawable.brand_emblem),
            contentDescription = "نشان Espresso English",
            modifier = Modifier
                .size(size * 0.84f)
                .graphicsLayer {
                    this.alpha = alpha.value
                    scaleX = scale.value
                    scaleY = scale.value
                    rotationZ = rot.value
                    compositingStrategy = CompositingStrategy.Offscreen
                }
                .drawWithContent {
                    drawContent()
                    if (sheen.value > 0f && sheen.value < 1f) {
                        val w = this.size.width
                        val h = this.size.height
                        val cx = -w * 0.45f + w * 1.9f * sheen.value
                        val band = w * 0.30f
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.52f),
                                    Color.Transparent,
                                ),
                                start = Offset(cx - band, 0f),
                                end = Offset(cx + band * 0.35f, h),
                            ),
                            blendMode = BlendMode.SrcAtop,
                        )
                    }
                },
        )

        Canvas(
            Modifier
                .align(Alignment.BottomCenter)
                .size(width = size * 0.42f, height = size * 0.15f)
                .graphicsLayer { this.alpha = (bars.value * 2.2f).coerceIn(0f, 1f) },
        ) {
            val w = this.size.width
            val h = this.size.height
            drawRoundRect(
                color = palette.surface.copy(alpha = 0.94f),
                topLeft = Offset.Zero,
                size = Size(w, h),
                cornerRadius = CornerRadius(h / 2f, h / 2f),
            )
            drawRoundRect(
                color = palette.accent.copy(alpha = 0.45f),
                topLeft = Offset.Zero,
                size = Size(w, h),
                cornerRadius = CornerRadius(h / 2f, h / 2f),
                style = Stroke(width = 1.dp.toPx()),
            )
            val targets = floatArrayOf(0.45f, 0.82f, 1f, 0.72f, 0.5f)
            val barW = h * 0.16f
            val gap = (w - h * 0.44f - barW * 5) / 4f
            var x = h * 0.22f
            for (i in 0 until 5) {
                val local = ((bars.value - i * 0.1f) / 0.6f).coerceIn(0f, 1f)
                val bh = (h * 0.62f) * targets[i] * local
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(palette.accent, palette.coral)),
                    topLeft = Offset(x, (h - bh) / 2f),
                    size = Size(barW, bh.coerceAtLeast(1f)),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                )
                x += barW + gap
            }
        }
    }
}
