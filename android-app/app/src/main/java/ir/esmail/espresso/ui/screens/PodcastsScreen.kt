package ir.esmail.espresso.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ir.esmail.espresso.data.ContentBundle
import ir.esmail.espresso.data.PodcastRef
import ir.esmail.espresso.R
import ir.esmail.espresso.tour.tourAnchor
import ir.esmail.espresso.ui.Fa
import ir.esmail.espresso.ui.SectionArtBanner
import ir.esmail.espresso.ui.components.FilterPill
import ir.esmail.espresso.ui.components.LevelBadge
import ir.esmail.espresso.ui.components.SoftIconButton
import ir.esmail.espresso.ui.components.ltrStart
import ir.esmail.espresso.ui.theme.CoverPalette
import ir.esmail.espresso.ui.theme.espresso

@Composable
fun PodcastsScreen(
    bundle: ContentBundle,
    bottomInset: Dp,
    onClose: () -> Unit = {},
    onOpenLesson: (ir.esmail.espresso.data.Episode) -> Unit,
) {
    val palette = espresso
    var level by rememberSaveable { mutableStateOf("all") }

    val visible = remember(level) {
        val filtered = if (level == "all") bundle.podcasts else bundle.podcasts.filter { it.level == level }
        filtered.sortedWith(compareBy({ levelRank(it.level) }, { it.name }))
    }
    val american = visible.filter { it.accent.equals("American", ignoreCase = true) }
    val british = visible.filter { it.accent.equals("British", ignoreCase = true) }
    val other = visible.filter {
        !it.accent.equals("American", ignoreCase = true) && !it.accent.equals("British", ignoreCase = true)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(top = 12.dp, bottom = bottomInset + 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(Modifier.padding(horizontal = 18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SoftIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "بازگشت",
                        onClick = onClose,
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "پادکست‌ها",
                            style = MaterialTheme.typography.headlineLarge,
                            color = palette.textPrimary,
                        )
                        Text(
                            text = "${Fa.num(bundle.podcasts.size)} پادکست معتبر، جدا شده بر اساس لهجه و سطح",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textTertiary,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "برای هر پادکست یک مسیر شش‌مرحله‌ای و درس تمرینی اختصاصی داریم؛ قسمت اصلی را از صاحب اثر گوش بده، سپس شنیدن، خلاصه‌گویی و سایه‌خوانی را اینجا تمرین کن.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textTertiary,
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Brush.linearGradient(listOf(palette.accentSoft, palette.surface)))
                        .border(1.dp, palette.accent.copy(alpha = 0.22f), RoundedCornerShape(20.dp))
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = Fa.num(bundle.episodes.size),
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.accent,
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "درس آمادهٔ پخش در همین برنامه، با زیرنویس واژه‌به‌واژه و ترجمهٔ فارسی",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "all" to "همهٔ سطوح",
                        "beginner" to "مقدماتی",
                        "intermediate" to "متوسط",
                        "advanced" to "پیشرفته",
                    ).forEach { (key, label) ->
                        FilterPill(label, level == key, onClick = { level = key })
                    }
                }
            }
        }

        item {
            SectionArtBanner(
                art = R.drawable.art_podcasts,
                artLight = R.drawable.art_podcasts_light,
                title = "با پادکست، گوش انگلیسی‌ات را قوی کن",
                subtitle = "لهجه و سطح واقعی هر پادکست؛ گوش بده، یاد بگیر، لذت ببر",
                height = 140,
                modifier = Modifier.padding(horizontal = 18.dp),
            )
            Spacer(Modifier.height(14.dp))
        }

        podcastShelf("آمریکایی", "American English", american, bundle, onOpenLesson)
        podcastShelf("بریتیش", "British English", british, bundle, onOpenLesson)
        podcastShelf("سایر لهجه‌ها", "Australian, Canadian & varied", other, bundle, onOpenLesson)

        if (visible.isEmpty()) {
            item {
                Text(
                    text = "پادکستی با این سطح ثبت نشده است.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textTertiary,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 24.dp),
                )
            }
        }

        item {
            Text(
                text = "همهٔ لینک‌ها به سایت رسمی صاحبان پادکست باز می‌شوند. برنامه محتوای این پادکست‌ها را میزبانی نمی‌کند.",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textTertiary,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp),
            )
        }
    }
}

private fun levelRank(level: String): Int = when (level.lowercase()) {
    "beginner" -> 0
    "intermediate" -> 1
    "advanced" -> 2
    else -> 3
}

private fun androidx.compose.foundation.lazy.LazyListScope.podcastShelf(
    title: String,
    subtitle: String,
    podcasts: List<PodcastRef>,
    bundle: ContentBundle,
    onOpenLesson: (ir.esmail.espresso.data.Episode) -> Unit,
) {
    if (podcasts.isEmpty()) return
    item(key = "shelf-$title") {
        val palette = espresso
        Row(
            modifier = Modifier.padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.ltrStart(),
                    color = palette.textTertiary,
                )
            }
            Text(
                text = Fa.num(podcasts.size),
                style = MaterialTheme.typography.labelMedium,
                color = palette.textTertiary,
            )
        }
    }
    itemsIndexed(podcasts, key = { _, it -> "podcast-${it.name}" }) { index, podcast ->
        PodcastCard(podcast = podcast, bundle = bundle, onOpenLesson = onOpenLesson, anchorFirst = index == 0)
    }
}

@Composable
private fun PodcastCard(podcast: PodcastRef, bundle: ContentBundle, onOpenLesson: (ir.esmail.espresso.data.Episode) -> Unit, anchorFirst: Boolean = false) {
    var expanded by rememberSaveable(podcast.name) { mutableStateOf(false) }
    val palette = espresso
    val context = LocalContext.current
    val accent = CoverPalette[podcast.name.hashCode().let { if (it < 0) -it else it } % CoverPalette.size]

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(palette.surface)
            .border(1.dp, palette.outline, RoundedCornerShape(24.dp))
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = podcast.name.take(1).uppercase(),
                    style = MaterialTheme.typography.headlineSmall,
                    color = accent,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = podcast.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold).ltrStart(),
                    color = palette.textPrimary,
                )
                Text(
                    text = podcast.host,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textTertiary,
                )
            }
            if (podcast.badge.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.mint.copy(alpha = 0.16f))
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = podcast.badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.mint,
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Text(
            text = podcast.descriptionFa,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary,
        )

        if (podcast.whyFa.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.surfaceHigh)
                    .padding(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(34.dp)
                        .clip(CircleShape)
                        .background(accent),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = podcast.whyFa,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        androidx.compose.material3.OutlinedButton(
            onClick = { expanded = !expanded },
            modifier = Modifier
                .fillMaxWidth()
                .then(if (anchorFirst) Modifier.tourAnchor(ir.esmail.espresso.tour.A.PODCAST_PATH) else Modifier),
        ) {
            Text(if (expanded) "بستن مسیر آموزشی" else "شروع مسیر آموزشی · ۶ مرحله", color = palette.accent)
        }
        androidx.compose.animation.AnimatedVisibility(expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(vertical = 12.dp)) {
                podcast.studyStepsFa.forEachIndexed { index, step ->
                    Row(verticalAlignment = Alignment.Top) {
                        Box(Modifier.size(28.dp).clip(CircleShape).background(palette.accentSoft), contentAlignment = Alignment.Center) {
                            Text(Fa.num(index + 1), color = palette.accent, style = MaterialTheme.typography.labelMedium)
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(step, color = palette.textSecondary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    }
                }
                podcast.lessonIds.mapNotNull(bundle::episode).forEach { lesson ->
                    androidx.compose.material3.Button(onClick = { onOpenLesson(lesson) }, modifier = Modifier.fillMaxWidth(),
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.accentInk)) {
                        Text("تمرین داخلی: ${lesson.titleFa}")
                    }
                }
                Text("تمرین‌ها اختصاصی برنامه‌اند؛ صدا و متن قسمت رسمی این پادکست بازنشر نشده است.", style = MaterialTheme.typography.labelSmall, color = palette.textTertiary)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (podcast.level.isNotBlank()) LevelBadge(podcast.level)
            Spacer(Modifier.width(6.dp))
            if (podcast.accent.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.surfaceHigh)
                        .padding(horizontal = 9.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = podcast.accent,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(palette.accent.copy(alpha = 0.14f))
                    .clickable {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(podcast.url)))
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "سایت پادکست",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.accent,
                )
                Spacer(Modifier.width(5.dp))
                Icon(
                    imageVector = Icons.Rounded.OpenInNew,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}
