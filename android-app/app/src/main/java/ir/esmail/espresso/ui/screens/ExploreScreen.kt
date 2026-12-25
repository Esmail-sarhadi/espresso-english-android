package ir.esmail.espresso.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.TextAlign
import ir.esmail.espresso.ui.theme.LtrTextStyle
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.esmail.espresso.data.ContentBundle
import ir.esmail.espresso.data.Episode
import ir.esmail.espresso.data.ExternalRef
import ir.esmail.espresso.data.PodcastRef
import ir.esmail.espresso.R
import ir.esmail.espresso.tour.A
import ir.esmail.espresso.tour.tourAnchor
import ir.esmail.espresso.ui.Fa
import ir.esmail.espresso.ui.SectionArtBanner
import ir.esmail.espresso.ui.components.EpisodeCard
import ir.esmail.espresso.ui.components.LevelBadge
import ir.esmail.espresso.ui.components.SectionTitle
import ir.esmail.espresso.ui.components.SoftIconButton
import ir.esmail.espresso.ui.theme.CoverPalette
import ir.esmail.espresso.ui.theme.espresso

private data class LevelInfo(
    val cefr: String,
    val fa: String,
    val en: String,
    val color: Color,
)

internal data class CategoryItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val color: Color,
    val onClick: () -> Unit,
)

/** Maps a category id to its glossy 3D icon pair (dark, light). */
internal fun categoryArt(id: String): Pair<Int, Int>? = when (id) {
    "vocab" -> R.drawable.ic3d_vocab to R.drawable.ic3d_vocab_light
    "podcasts", "podcast" -> R.drawable.ic3d_podcasts to R.drawable.ic3d_podcasts_light
    "phrases" -> R.drawable.ic3d_phrases to R.drawable.ic3d_phrases_light
    "grammar" -> R.drawable.ic3d_grammar to R.drawable.ic3d_grammar_light
    "speaking", "talk" -> R.drawable.ic3d_conversation to R.drawable.ic3d_conversation_light
    "stories" -> R.drawable.ic3d_stories to R.drawable.ic3d_stories_light
    "pronunciation" -> R.drawable.ic3d_mic to R.drawable.ic3d_mic_light
    "music" -> R.drawable.ic3d_music to R.drawable.ic3d_music_light
    "film" -> R.drawable.ic3d_film to R.drawable.ic3d_film_light
    "animation" -> R.drawable.ic3d_animation to R.drawable.ic3d_animation_light
    "documentary" -> R.drawable.ic3d_documentary to R.drawable.ic3d_documentary_light
    "kids" -> R.drawable.ic3d_kids to R.drawable.ic3d_kids_light
    "exam" -> R.drawable.ic3d_exam to R.drawable.ic3d_exam_light
    "business" -> R.drawable.ic3d_business to R.drawable.ic3d_business_light
    "books" -> R.drawable.ic3d_books to R.drawable.ic3d_books_light
    "all" -> R.drawable.ic3d_explore to R.drawable.ic3d_explore_light
    else -> null
}

private val LEVELS = listOf(
    LevelInfo("A1", "مبتدی", "Beginner", Color(0xFF57C785)),
    LevelInfo("A2", "پیش‌متوسط", "Pre-Intermediate", Color(0xFF4E8DFF)),
    LevelInfo("B1", "متوسط", "Intermediate", Color(0xFFA06BFF)),
    LevelInfo("B2", "بالاتر از متوسط", "Upper-Intermediate", Color(0xFFFF6FAE)),
    LevelInfo("C1", "پیشرفته", "Advanced", Color(0xFFFFB84D)),
    LevelInfo("C2", "تسلط", "Mastery", Color(0xFF3BB6D9)),
)

/**
 * «کاوش» — the organised discovery hub: real CEFR levels, interactive course collections,
 * popular categories, American/British podcast shelves and the external-resource catalog.
 *
 * Only lessons, stories and role-plays are played inside the app. Third-party podcasts, films and
 * exam boards are opened on their official site; their media is never bundled.
 */
@Composable
fun ExploreScreen(
    bundle: ContentBundle,
    bottomInset: Dp,
    onOpenLibraryFilter: (filterKey: String, filterValue: String) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenPodcasts: () -> Unit,
    onOpenRoleplay: () -> Unit,
    onOpenConversations: () -> Unit = {},
    onOpenSongs: () -> Unit,
    onOpenSpeak: () -> Unit,
    onOpenEpisode: (Episode) -> Unit,
) {
    val palette = espresso
    val context = LocalContext.current
    val stories = remember(bundle) { bundle.episodes.filter { it.id.startsWith("story-") } }
    var sheetKind by remember { mutableStateOf<String?>(null) }

    val categories = listOf(
        CategoryItem("podcasts", "پادکست‌ها", "${Fa.num(bundle.podcasts.size)} منبع معتبر", Icons.Rounded.Podcasts, palette.sky, onOpenPodcasts),
        CategoryItem("vocab", "واژگان", "${Fa.num(bundle.episodes.count { it.category == "vocabulary" })} درس در بافت", Icons.Rounded.MenuBook, palette.lilac) {
            onOpenLibraryFilter("category", "vocabulary")
        },
        CategoryItem("phrases", "عبارت‌های روزمره", "${Fa.num(bundle.episodes.count { it.category == "phrases" })} درس کوتاه", Icons.Rounded.RecordVoiceOver, palette.coral) {
            onOpenLibraryFilter("category", "phrases")
        },
        CategoryItem("grammar", "گرامر", "${Fa.num(bundle.episodes.count { it.category == "grammar" })} درس کاربردی", Icons.Rounded.School, palette.accent) {
            onOpenLibraryFilter("category", "grammar")
        },
        CategoryItem("speaking", "تمرین مکالمه", "${Fa.num(bundle.conversations.size)} تمرین با بازخورد", Icons.Rounded.Forum, palette.mint, onOpenConversations),
        CategoryItem("stories", "داستان و کتاب", "${Fa.num(stories.size)} داستان سطح‌بندی‌شده", Icons.Rounded.AutoStories, palette.mint) {
            onOpenLibraryFilter("collection", "stories")
        },
        CategoryItem("pronunciation", "تمرین تلفظ", "بگو و نمره بگیر", Icons.Rounded.Mic, palette.coral, onOpenSpeak),
        CategoryItem("music", "موسیقی و ترانه", "متن همگام با ترجمه", Icons.Rounded.GraphicEq, palette.lilac, onOpenSongs),
        CategoryItem("film", "فیلم و سریال", "منابع تماشا · فقط لینک", Icons.Rounded.Movie, palette.sky) { sheetKind = "film" },
        CategoryItem("animation", "انیمیشن", "TED-Ed و Kurzgesagt", Icons.Rounded.AutoAwesome, palette.accent) { sheetKind = "animation" },
        CategoryItem("documentary", "مستند", "BBC Earth و Nat Geo", Icons.Rounded.Public, palette.mint) { sheetKind = "documentary" },
        CategoryItem("kids", "کودکان", "منابع ساده A1–A2", Icons.Rounded.ChildCare, palette.coral) { sheetKind = "kids" },
        CategoryItem("exam", "آیلتس و تافل", "سایت‌های رسمی آزمون", Icons.Rounded.EmojiEvents, palette.lilac) { sheetKind = "exam" },
        CategoryItem("business", "کسب‌وکار", "انگلیسی محیط کار", Icons.Rounded.Work, palette.sky) { sheetKind = "business" },
        CategoryItem("books", "کتاب‌های رایگان", "مالکیت عمومی", Icons.Rounded.MenuBook, palette.mint) { sheetKind = "book" },
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(top = 16.dp, bottom = bottomInset + 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("کاوش", style = MaterialTheme.typography.headlineLarge, color = palette.textPrimary)
                    Spacer(Modifier.height(3.dp))
                    Text(
                        "بر اساس سطح، موضوع و لهجه انتخاب کن؛ همه‌چیز دسته‌بندی‌شده",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textTertiary,
                    )
                }
                SoftIconButton(
                    icon = Icons.Rounded.Search,
                    contentDescription = "جست‌وجو",
                    onClick = onOpenSearch,
                    background = palette.accentSoft,
                    tint = palette.accent,
                )
            }
        }

        item {
            SectionArtBanner(
                art = R.drawable.art_explore,
                artLight = R.drawable.art_explore_light,
                title = "از هر سطحی که هستی، از همین‌جا شروع کن",
                subtitle = "درس، داستان، مکالمه و پادکست؛ همه با سطح واقعی CEFR",
                modifier = Modifier.padding(horizontal = 18.dp),
                height = 132,
            )
        }

        item {
            Column(Modifier.padding(horizontal = 18.dp)) {
                Column(Modifier.fillMaxWidth()) {
                    SectionTitle(title = "منابع سطح‌بندی‌شده")
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "سطح واقعی هر درس، بدون برچسب الکی؛ روی سطح خودت بزن.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textTertiary,
                    )
                }
                Spacer(Modifier.height(12.dp))
                LEVELS.chunked(2).forEachIndexed { rowIndex, pair ->
                    if (rowIndex > 0) Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (rowIndex == 0) Modifier.tourAnchor(A.EXPLORE_LEVELS) else Modifier),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        pair.forEach { level ->
                            val count = bundle.episodes.count { Fa.cefrBucket(it.cefr) == level.cefr }
                            LevelTile(
                                level = level,
                                count = count,
                                modifier = Modifier.weight(1f),
                                onClick = { onOpenLibraryFilter("cefr", level.cefr) },
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        item {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SectionTitle(title = "دوره‌های تعاملی", modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        CourseCard(
                            title = "قصه‌های کوتاه",
                            subtitle = "داستان اورجینال با متن، ترجمه و آزمون",
                            meta = "${Fa.num(stories.size)} داستان · A2 تا C1",
                            icon = Icons.Rounded.AutoStories,
                            color = palette.mint,
                            onClick = { onOpenLibraryFilter("collection", "stories") },
                        )
                    }
                    item {
                        CourseCard(
                            title = "مکالمه و نقش‌آفرینی",
                            subtitle = "جواب بده، نمرهٔ تلفظ بگیر",
                            meta = "۲۸ سناریو · چهار مرحله",
                            icon = Icons.Rounded.Forum,
                            color = palette.coral,
                            onClick = onOpenRoleplay,
                        )
                    }
                    item {
                        CourseCard(
                            title = "تمرین‌های مکالمه",
                            subtitle = "تمرین کوتاه با بازخورد واژه‌به‌واژه",
                            meta = "${Fa.num(bundle.conversations.size)} تمرین · A1 تا C2",
                            icon = Icons.Rounded.RecordVoiceOver,
                            color = palette.sky,
                            onClick = onOpenConversations,
                        )
                    }
                    item {
                        CourseCard(
                            title = "واژگان در بافت",
                            subtitle = "تفاوت‌ها، هم‌نشینی‌ها و کاربرد واقعی",
                            meta = "${Fa.num(bundle.episodes.count { it.category == "vocabulary" })} درس · A2 تا B2",
                            icon = Icons.Rounded.MenuBook,
                            color = palette.lilac,
                            onClick = { onOpenLibraryFilter("category", "vocabulary") },
                        )
                    }
                    item {
                        CourseCard(
                            title = "گرامر کاربردی",
                            subtitle = "نکته‌هایی که در مکالمه فرق می‌گذارند",
                            meta = "${Fa.num(bundle.episodes.count { it.category == "grammar" })} درس",
                            icon = Icons.Rounded.School,
                            color = palette.accent,
                            onClick = { onOpenLibraryFilter("category", "grammar") },
                        )
                    }
                }
            }
        }

        item {
            Column(Modifier.padding(horizontal = 18.dp)) {
                SectionTitle(title = "دسته‌بندی‌های محبوب")
                Spacer(Modifier.height(4.dp))
                Text(
                    "پادکست، کتاب، فیلم، انیمیشن، موسیقی و آزمون؛ هرکدام سر جای خودش.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textTertiary,
                )
                Spacer(Modifier.height(12.dp))
                categories.chunked(2).forEachIndexed { rowIndex, pair ->
                    if (rowIndex > 0) Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { item ->
                            PopularCategoryTile(item = item, modifier = Modifier.weight(1f))
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        podcastShelf(
            title = "آمریکن",
            subtitle = "پادکست‌های لهجهٔ آمریکایی",
            podcasts = bundle.podcasts.filter { it.accent.equals("American", true) },
            onOpen = { openUrl(context, it.url) },
            onOpenAll = onOpenPodcasts,
        )

        podcastShelf(
            title = "بریتیش",
            subtitle = "پادکست‌های لهجهٔ بریتانیایی",
            podcasts = bundle.podcasts.filter { it.accent.equals("British", true) },
            onOpen = { openUrl(context, it.url) },
            onOpenAll = onOpenPodcasts,
        )

        val otherPodcasts = bundle.podcasts.filter {
            !it.accent.equals("American", true) && !it.accent.equals("British", true)
        }
        if (otherPodcasts.isNotEmpty()) {
            podcastShelf(
                title = "استرالیا و بین‌المللی",
                subtitle = "تنوع لهجه‌ها برای گوش شنواتر",
                podcasts = otherPodcasts,
                onOpen = { openUrl(context, it.url) },
                onOpenAll = onOpenPodcasts,
            )
        }

        item {
            Column(Modifier.padding(horizontal = 18.dp)) {
                SectionTitle(title = "راویان و مدرسان")
                Spacer(Modifier.height(4.dp))
                Text(
                    "چهره‌های پشت پادکست‌ها؛ برای دیدن کارشان روی هرکدام بزن.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textTertiary,
                )
                Spacer(Modifier.height(12.dp))
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                itemsIndexed(bundle.podcasts, key = { _, p -> p.name }) { index, podcast ->
                    SpeakerCircle(
                        podcast = podcast,
                        color = CoverPalette[index % CoverPalette.size],
                        onClick = { openUrl(context, podcast.url) },
                    )
                }
            }
        }

        if (stories.isNotEmpty()) {
            item {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SectionTitle(
                            title = "داستان‌های سطح‌بندی‌شده",
                            modifier = Modifier.weight(1f),
                            trailing = "همه",
                            onTrailingClick = { onOpenLibraryFilter("collection", "stories") },
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(stories, key = { it.id }) { story ->
                            EpisodeCard(
                                episode = story,
                                index = bundle.episodes.indexOf(story),
                                progress = null,
                                onClick = { onOpenEpisode(story) },
                            )
                        }
                    }
                }
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.surfaceHigh)
                    .padding(14.dp),
            ) {
                Text(
                    "درس‌ها، داستان‌ها و نقش‌آفرینی‌ها داخل برنامه و آفلاین اجرا می‌شوند. " +
                        "پادکست‌ها، فیلم‌ها و منابع بیرونی فقط به سایت رسمی خودشان لینک می‌شوند و " +
                        "فایل صوتی یا تصویری آن‌ها در برنامه ذخیره نمی‌شود.",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textTertiary,
                )
            }
        }
    }

    val kind = sheetKind
    if (kind != null) {
        ExternalSheet(
            kind = kind,
            items = bundle.externals.filter { it.kind == kind },
            onOpen = { openUrl(context, it.url) },
            onDismiss = { sheetKind = null },
        )
    }
}

@Composable
private fun LevelTile(level: LevelInfo, count: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val palette = espresso
    val available = count > 0
    val shape = RoundedCornerShape(22.dp)
    val badgeInk = if (level.color.luminance() > 0.42f) Color(0xFF1A121E) else Color(0xFFFFFFFF)
    val badgeDeep = lerp(level.color, Color(0xFF17101F), if (palette.isDark) 0.34f else 0.22f)
    val levelIndex = LEVELS.indexOfFirst { it.cefr == level.cefr }.coerceAtLeast(0)
    val levelArt: Pair<Int, Int> = when (level.cefr) {
        "A1" -> R.drawable.ic3d_vocab to R.drawable.ic3d_vocab_light
        "A2" -> R.drawable.ic3d_stories to R.drawable.ic3d_stories_light
        "B1" -> R.drawable.ic3d_conversation to R.drawable.ic3d_conversation_light
        "B2" -> R.drawable.ic3d_podcasts to R.drawable.ic3d_podcasts_light
        "C1" -> R.drawable.ic3d_grammar to R.drawable.ic3d_grammar_light
        else -> R.drawable.ic3d_exam to R.drawable.ic3d_exam_light
    }

    Column(
        modifier = modifier
            .height(166.dp)
            .shadow(if (available) 8.dp else 0.dp, shape)
            .clip(shape)
            .background(palette.surface)
            .background(
                Brush.linearGradient(
                    colors = if (palette.isDark) {
                        listOf(level.color.copy(alpha = 0.26f), palette.surface, palette.surfaceHigh)
                    } else {
                        listOf(palette.surface, level.color.copy(alpha = 0.15f), Color.White)
                    },
                ),
            )
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        level.color.copy(alpha = if (available) 0.9f else 0.3f),
                        level.color.copy(alpha = 0.22f),
                        palette.accent.copy(alpha = 0.32f),
                    ),
                ),
                shape = shape,
            )
            .clickable(enabled = available, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .shadow(4.dp, RoundedCornerShape(15.dp))
                    .clip(RoundedCornerShape(15.dp))
                    .background(Brush.linearGradient(listOf(level.color, badgeDeep)))
                    .border(
                        1.dp,
                        Brush.linearGradient(
                            listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.08f)),
                        ),
                        RoundedCornerShape(15.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = level.cefr,
                    style = LtrTextStyle.copy(fontSize = 17.sp, fontWeight = FontWeight.ExtraBold),
                    color = badgeInk,
                    textAlign = TextAlign.Center,
                )
            }

            Box(
                modifier = Modifier
                    .size(58.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(level.color.copy(alpha = 0.34f), Color.Transparent),
                        ),
                        CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(if (palette.isDark) levelArt.first else levelArt.second),
                    contentDescription = null,
                    modifier = Modifier.size(50.dp),
                    contentScale = ContentScale.Fit,
                )
            }
        }

        Spacer(Modifier.height(7.dp))
        Text(
            text = level.fa,
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
            fontWeight = FontWeight.ExtraBold,
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Clip,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = if (available) "${Fa.num(count)} درس" else "به‌زودی",
            style = MaterialTheme.typography.labelMedium,
            color = palette.textSecondary,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            for (i in 0 until 6) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(3.5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (i <= levelIndex && available) level.color
                            else palette.outline.copy(alpha = 0.55f),
                        ),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = level.en,
            style = LtrTextStyle.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Medium),
            color = palette.textTertiary,
            textAlign = TextAlign.Left,
            maxLines = 1,
            overflow = TextOverflow.Clip,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun CourseCard(
    title: String,
    subtitle: String,
    meta: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit,
) {
    val palette = espresso
    Column(
        modifier = Modifier
            .width(230.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(palette.surface)
            .border(1.dp, palette.outline, RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(86.dp)
                .background(
                    Brush.linearGradient(
                        listOf(color.copy(alpha = 0.42f), color.copy(alpha = 0.10f), palette.surfaceHigh),
                    ),
                ),
        ) {
            val courseArt: Pair<Int, Int>? = when (title) {
                "قصه‌های کوتاه" -> R.drawable.ic3d_stories to R.drawable.ic3d_stories_light
                "مکالمه و نقش‌آفرینی" -> R.drawable.ic3d_conversation to R.drawable.ic3d_conversation_light
                "تمرین‌های مکالمه" -> R.drawable.ic3d_mic to R.drawable.ic3d_mic_light
                "واژگان در بافت" -> R.drawable.ic3d_vocab to R.drawable.ic3d_vocab_light
                "گرامر کاربردی" -> R.drawable.ic3d_grammar to R.drawable.ic3d_grammar_light
                else -> null
            }
            if (courseArt != null) {
                Image(
                    painter = painterResource(if (palette.isDark) courseArt.first else courseArt.second),
                    contentDescription = null,
                    modifier = Modifier.size(56.dp).align(Alignment.CenterStart).padding(start = 14.dp),
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(38.dp).align(Alignment.CenterStart).padding(start = 16.dp),
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .clip(CircleShape)
                    .background(palette.background.copy(alpha = 0.45f))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(meta, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.18f)),
            )
        }
        Column(Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
            Spacer(Modifier.height(3.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun PopularCategoryTile(item: CategoryItem, modifier: Modifier = Modifier) {
    val palette = espresso
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(palette.surface)
            .border(1.dp, palette.outline, RoundedCornerShape(18.dp))
            .clickable(onClick = item.onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.linearGradient(listOf(item.color, item.color.copy(alpha = 0.65f)))),
            contentAlignment = Alignment.Center,
        ) {
            val art = categoryArt(item.id)
            if (art != null) {
                Image(
                    painter = painterResource(if (palette.isDark) art.first else art.second),
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                )
            } else {
                Icon(item.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(21.dp))
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                item.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(1.dp))
            Text(
                item.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.podcastShelf(
    title: String,
    subtitle: String,
    podcasts: List<PodcastRef>,
    onOpen: (PodcastRef) -> Unit,
    onOpenAll: () -> Unit,
) {
    if (podcasts.isEmpty()) return
    item {
        Column(Modifier.padding(horizontal = 18.dp)) {
            SectionTitle(title = title, trailing = "همه", onTrailingClick = onOpenAll)
            Spacer(Modifier.height(3.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = espresso.textTertiary)
        }
        Spacer(Modifier.height(12.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(podcasts, key = { it.name }) { podcast ->
                PodcastMiniCard(podcast = podcast, onClick = { onOpen(podcast) })
            }
        }
    }
}

@Composable
private fun PodcastMiniCard(podcast: PodcastRef, onClick: () -> Unit) {
    val palette = espresso
    Column(
        modifier = Modifier
            .width(232.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(palette.surface)
            .border(1.dp, palette.outline, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(13.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(palette.accentSoft),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    podcast.name.take(1).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.accent,
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    podcast.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    podcast.host,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = palette.textTertiary, modifier = Modifier.size(15.dp))
        }
        Spacer(Modifier.height(9.dp))
        Text(
            podcast.descriptionFa,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary,
            maxLines = 2,
            minLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(9.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            LevelBadge(podcast.level)
            Text(
                podcast.accent,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textTertiary,
            )
            Spacer(Modifier.weight(1f))
            podcast.badge.takeIf { it.isNotBlank() }?.let {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.mint.copy(alpha = 0.14f))
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = palette.mint)
                }
            }
        }
    }
}

@Composable
private fun SpeakerCircle(podcast: PodcastRef, color: Color, onClick: () -> Unit) {
    val palette = espresso
    Column(
        modifier = Modifier.width(94.dp).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(color, color.copy(alpha = 0.62f)))),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = initials(podcast.host),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
            )
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = podcast.host,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = podcast.name,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = palette.textTertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ExternalSheet(
    kind: String,
    items: List<ExternalRef>,
    onOpen: (ExternalRef) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = espresso
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = palette.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(kindTitle(kind), style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
            Spacer(Modifier.height(4.dp))
            Text(
                "فقط معرفی و لینک به منبع رسمی؛ فایل صوتی یا تصویری در برنامه پخش نمی‌شود.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textTertiary,
            )
            Spacer(Modifier.height(14.dp))
            if (items.isEmpty()) {
                Text("در حال حاضر موردی ثبت نشده است.", style = MaterialTheme.typography.bodyMedium, color = palette.textTertiary)
            }
            items.forEach { ref ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.surfaceHigh)
                        .clickable { onOpen(ref) }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(palette.accentSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(ref.title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                        if (ref.subtitleFa.isNotBlank()) {
                            Text(ref.subtitleFa, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (ref.level.isNotBlank()) {
                                Text(ref.level, style = MaterialTheme.typography.labelSmall, color = palette.textTertiary)
                            }
                            if (ref.accent.isNotBlank()) {
                                Text(ref.accent, style = MaterialTheme.typography.labelSmall, color = palette.textTertiary)
                            }
                        }
                    }
                    if (ref.badge.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(palette.mint.copy(alpha = 0.14f))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Text(ref.badge, style = MaterialTheme.typography.labelSmall, color = palette.mint)
                        }
                    }
                }
            }
        }
    }
}

private fun kindTitle(kind: String): String = when (kind) {
    "film" -> "فیلم و سریال"
    "animation" -> "انیمیشن"
    "documentary" -> "مستند"
    "kids" -> "کودکان"
    "exam" -> "آیلتس و تافل"
    "business" -> "کسب‌وکار"
    "book" -> "کتاب‌های رایگان"
    "music" -> "موسیقی"
    "listening" -> "شنیداری بیشتر"
    else -> "منابع"
}

private fun initials(name: String): String =
    name.split(Regex("[\\s&–\\-]+"))
        .filter { it.isNotBlank() }
        .take(2)
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
        .joinToString("")
        .ifBlank { "EN" }

private fun openUrl(context: Context, url: String) {
    if (url.isBlank()) return
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
}
