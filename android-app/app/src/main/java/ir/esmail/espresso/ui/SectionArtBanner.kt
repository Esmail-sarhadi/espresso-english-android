package ir.esmail.espresso.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.esmail.espresso.ui.theme.espresso

/**
 * Glass split-card banner: the copy lives on the card surface (readable in both themes) and the
 * 3D art sits in its own glowing frame beside it — text never overlaps the artwork.
 * [art] is the dark-theme render, [artLight] the daylight render of the same scene.
 */
@Composable
fun SectionArtBanner(
    @DrawableRes art: Int,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    @DrawableRes artLight: Int = art,
    height: Int = 128,
) {
    val palette = espresso
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier
            .fillMaxWidth()
            .height(height.dp)
            .shadow(10.dp, shape, ambientColor = palette.accent.copy(alpha = 0.10f), spotColor = Color.Black.copy(alpha = 0.35f))
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(palette.surfaceHigh, palette.surface),
                ),
            )
            .border(1.dp, palette.outline, shape),
    ) {
        Row(Modifier.fillMaxSize().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(horizontal = 6.dp)) {
                Box(
                    Modifier
                        .width(26.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Brush.horizontalGradient(listOf(palette.accent, palette.coral))),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
            }
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier
                    .weight(0.85f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.radialGradient(
                            listOf(palette.accent.copy(alpha = 0.16f), Color.Transparent),
                        ),
                    )
                    .border(1.dp, palette.accent.copy(alpha = 0.22f), RoundedCornerShape(18.dp)),
            ) {
                Image(
                    painter = painterResource(if (palette.isDark) art else artLight),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp)),
                )
            }
        }
    }
}
