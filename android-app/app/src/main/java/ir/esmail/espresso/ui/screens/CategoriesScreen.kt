package ir.esmail.espresso.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ir.esmail.espresso.data.ContentBundle
import ir.esmail.espresso.ui.Fa
import ir.esmail.espresso.ui.components.LevelBadge
import ir.esmail.espresso.ui.theme.CoverPalette
import ir.esmail.espresso.ui.theme.espresso

private data class Cat(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    /** null = "coming soon" tile (no content yet); otherwise the filter to apply in Library. */
    val filter: Pair<String, String>?,
    val count: Int,
)

/**
 * "Categories" — the organised, level-banded front door (podcast, vocabulary, grammar, speaking,
 * listening, pronunciation, stories/books, exam). Tiles with no licensed content yet are shown as
 * «به‌زودی» instead of pretending; nothing is a fake level.
 */
@Composable
fun CategoriesScreen(
    bundle: ContentBundle,
    bottomInset: Dp,
    onOpenLibrary: (filterKey: String, filterValue: String) -> Unit,
) {
    val palette = espresso
    val eps = bundle.episodes
    val cats = listOf(
        Cat("podcast", "پادکست", "همهٔ درس‌های صوتی با متن همگام", Icons.Rounded.GraphicEq, "category" to "__all__", eps.size),
        Cat("vocabulary", "واژگان", "واژه و عبارت در بافت", Icons.Rounded.MenuBook, "category" to "vocabulary", eps.count { it.category == "vocabulary" }),
        Cat("phrases", "عبارت‌ها", "عبارت‌های کاربردی روزمره", Icons.Rounded.RecordVoiceOver, "category" to "phrases", eps.count { it.category == "phrases" }),
        Cat("grammar", "گرامر", "نکته‌های دستور زبان کاربردی", Icons.Rounded.School, "category" to "grammar", eps.count { it.category == "grammar" }),
        Cat("conversation", "مکالمه و اسپیکینگ", "گفتگوی واقعی و تمرین", Icons.Rounded.RecordVoiceOver, "category" to "conversation", eps.count { it.category == "conversation" }),
        Cat("listening", "لیسنینگ", "گوش دادن به سرعت طبیعی", Icons.Rounded.Headphones, "category" to "listening", eps.count { it.category == "listening" }),
        Cat("pronunciation", "تلفظ", "تلفظ و آوا", Icons.Rounded.Subtitles, "category" to "pronunciation", eps.count { it.category == "pronunciation" }),
        Cat("stories", "داستان و کتاب سطح‌بندی‌شده", "داستان‌های کوتاه و بلند", Icons.Rounded.MenuBook, null, 0),
        Cat("film", "فیلم و سریال", "فقط معرفی و لینک — بدون پخش", Icons.Rounded.Headphones, null, 0),
        Cat("music", "موسیقی و ترانه", "ترانهٔ همگام از ابزارهای هوشمند", Icons.Rounded.GraphicEq, null, 0),
        Cat("exam", "آیلتس و تافل", "منابع آزمون", Icons.Rounded.School, null, 0),
        Cat("kids", "کودک و نوجوان", "محتوا برای سنین پایین", Icons.Rounded.MenuBook, null, 0),
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(top = 18.dp, bottom = bottomInset + 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(Modifier.padding(horizontal = 18.dp)) {
                Text("دسته‌بندی‌ها", style = MaterialTheme.typography.headlineLarge, color = palette.textPrimary)
                Spacer(Modifier.height(4.dp))
                Text(
                    "${Fa.num(eps.size)} درس، سطح‌بندی‌شده از A2 تا C1 با لهجهٔ آمریکایی و بریتیش",
                    style = MaterialTheme.typography.bodyMedium, color = palette.textTertiary,
                )
                Spacer(Modifier.height(16.dp))
                // CEFR strip: which levels actually have content
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("A1", "A2", "B1", "B2", "C1", "C2").forEach { c ->
                        val n = eps.count { Fa.cefrBucket(it.cefr) == c }
                        val has = n > 0
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (has) palette.accentSoft else palette.surfaceHigh)
                                .border(1.dp, if (has) palette.accent.copy(alpha = 0.35f) else palette.outline, RoundedCornerShape(14.dp))
                                .clickable(enabled = has) { onOpenLibrary("cefr", c) }
                                .padding(vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(c, style = MaterialTheme.typography.titleSmall, color = if (has) palette.accent else palette.textTertiary)
                            Text(if (has) Fa.num(n) + " درس" else "به‌زودی", style = MaterialTheme.typography.labelSmall, color = palette.textTertiary)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("us" to "آمریکایی", "gb" to "بریتیش").forEach { (id, label) ->
                        val n = eps.count { it.accent == id }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.surface)
                                .border(1.dp, palette.outline, RoundedCornerShape(14.dp))
                                .clickable { onOpenLibrary("accent", id) }
                                .padding(vertical = 10.dp, horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(10.dp).clip(CircleShape).background(if (id == "us") palette.mint else palette.lilac))
                            Spacer(Modifier.width(8.dp))
                            Text("لهجهٔ $label", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary, modifier = Modifier.weight(1f))
                            Text(Fa.num(n) + " درس", style = MaterialTheme.typography.labelSmall, color = palette.textTertiary)
                        }
                    }
                }
            }
        }

        items(cats, key = { it.id }) { cat ->
            val accentColor = CoverPalette[(cat.id.hashCode().let { if (it < 0) -it else it }) % CoverPalette.size]
            val ready = cat.filter != null
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        if (ready) Brush.linearGradient(listOf(accentColor.copy(alpha = 0.22f), palette.surface))
                        else Brush.linearGradient(listOf(palette.surfaceHigh, palette.surface)),
                    )
                    .border(1.dp, if (ready) accentColor.copy(alpha = 0.35f) else palette.outline, RoundedCornerShape(22.dp))
                    .clickable(enabled = ready) {
                        cat.filter?.let { (k, v) -> onOpenLibrary(k, if (v == "__all__") "all" else v) }
                    }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (ready) accentColor.copy(alpha = 0.2f) else palette.surfaceHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(cat.icon, contentDescription = null, tint = if (ready) accentColor else palette.textTertiary, modifier = Modifier.size(24.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(cat.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = if (ready) palette.textPrimary else palette.textTertiary)
                    Spacer(Modifier.height(2.dp))
                    Text(cat.subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                }
                if (ready) {
                    Text("${Fa.num(cat.count)} درس", style = MaterialTheme.typography.labelLarge, color = accentColor)
                } else {
                    Box(Modifier.clip(CircleShape).background(palette.surfaceHigh).padding(horizontal = 10.dp, vertical = 4.dp)) {
                        Text("به‌زودی", style = MaterialTheme.typography.labelSmall, color = palette.textTertiary)
                    }
                }
            }
        }
    }
}

@Suppress("unused")
private val unusedLevel = ::LevelBadge
@Suppress("unused")
private val unusedAlign = TextAlign.Start
@Suppress("unused")
private val unusedColor: Color = Color.Transparent
