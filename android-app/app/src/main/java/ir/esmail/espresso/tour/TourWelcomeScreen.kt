package ir.esmail.espresso.tour

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ir.esmail.espresso.ui.Fa
import ir.esmail.espresso.ui.theme.espresso

private val LEVELS = listOf("A1", "A2", "B1", "B2", "C1", "C2")
private val ACCENTS = listOf("us" to "آمریکایی", "gb" to "بریتیش")
private val TOPICS = listOf(
    "travel" to "سفر", "work" to "کار", "daily" to "مکالمهٔ روزمره", "exam" to "آزمون (آیلتس/تافل)",
    "culture" to "فرهنگ و فیلم", "pron" to "تلفظ",
)
private val GOALS = listOf(5, 10, 15, 30)

data class Personalisation(
    val cefr: String = "B1",
    val accent: String = "us",
    val topics: Set<String> = setOf("daily"),
    val goalMinutes: Int = 15,
)

/**
 * Mandatory first screen of the tour: who you are. Choices feed Home/Library suggestions and the
 * daily goal. No permission is requested here.
 */
@Composable
fun TourWelcomeScreen(
    initial: Personalisation,
    onDone: (Personalisation) -> Unit,
    onLater: () -> Unit,
) {
    val palette = espresso
    var cefr by remember { mutableStateOf(initial.cefr) }
    var accent by remember { mutableStateOf(initial.accent) }
    var topics by remember { mutableStateOf(initial.topics) }
    var goal by remember { mutableIntStateOf(initial.goalMinutes) }

    Column(
        Modifier
            .fillMaxSize()
            // Opaque: the welcome replaces the screen underneath; the soft wash is drawn on top
            // of the solid colour, never instead of it.
            .background(palette.background)
            .background(
                Brush.verticalGradient(
                    listOf(palette.lilac.copy(alpha = 0.18f), Color.Transparent, Color.Transparent),
                ),
            )
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp)
            .padding(top = 56.dp, bottom = 24.dp),
    ) {
        Text("به Espresso English خوش آمدی", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
        Spacer(Modifier.height(6.dp))
        Text(
            "چهار انتخاب کوتاه تا پیشنهادها و هدف روزانه‌ات مناسب تو باشد. بعداً از تنظیمات عوض می‌شود.",
            style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary,
        )
        Spacer(Modifier.height(26.dp))

        SectionLabel("سطحت کجاست؟")
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            LEVELS.forEach { lvl ->
                val selected = lvl == cefr
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) palette.accent else palette.surfaceHigh)
                        .clickable { cefr = lvl }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        lvl, style = MaterialTheme.typography.titleSmall,
                        color = if (selected) palette.accentInk else palette.textSecondary,
                    )
                }
            }
        }
        if (cefr == "A1" || cefr == "C2") {
            Spacer(Modifier.height(6.dp))
            Text(
                "برای $cefr فعلاً درس اختصاصی کم داریم؛ پیشنهادها از نزدیک‌ترین سطح شروع می‌شوند.",
                style = MaterialTheme.typography.labelSmall, color = palette.textTertiary,
            )
        }

        Spacer(Modifier.height(22.dp))
        SectionLabel("کدام لهجه را بیشتر می‌خواهی؟")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ACCENTS.forEach { (id, label) ->
                val selected = id == accent
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) palette.accentSoft else palette.surface)
                        .border(1.dp, if (selected) palette.accent else palette.outline, RoundedCornerShape(14.dp))
                        .clickable { accent = id }
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label, style = MaterialTheme.typography.titleSmall,
                        color = if (selected) palette.accent else palette.textPrimary,
                    )
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        SectionLabel("دربارهٔ چی بیشتر می‌خواهی بخوانی؟")
        FlowChips(
            items = TOPICS.map { it.first to it.second },
            selected = topics,
        ) { t -> topics = if (t in topics) topics - t else topics + t }

        Spacer(Modifier.height(22.dp))
        SectionLabel("هدف روزانهٔ گوش دادن")
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GOALS.forEach { g ->
                val selected = g == goal
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) palette.accent else palette.surfaceHigh)
                        .clickable { goal = g }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "${Fa.num(g)} دقیقه", style = MaterialTheme.typography.labelLarge,
                        color = if (selected) palette.accentInk else palette.textSecondary,
                    )
                }
            }
        }

        Spacer(Modifier.height(30.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.horizontalGradient(palette.warmGradient))
                .clickable { onDone(Personalisation(cefr, accent, topics, goal)) }
                .padding(vertical = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("شروع تور", style = MaterialTheme.typography.titleMedium, color = palette.accentInk, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "بعداً ادامه می‌دهم",
            style = MaterialTheme.typography.labelLarge,
            color = palette.textTertiary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().clickable(onClick = onLater).padding(vertical = 8.dp),
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    val palette = espresso
    Text(text, style = MaterialTheme.typography.labelLarge, color = palette.accent)
    Spacer(Modifier.height(10.dp))
}

/** Simple two-row chip group; Compose 1.7 has no FlowRow without an opt-in we want to avoid here. */
@Composable
private fun FlowChips(items: List<Pair<String, String>>, selected: Set<String>, onToggle: (String) -> Unit) {
    val palette = espresso
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (id, label) ->
                    val on = id in selected
                    val bg by animateColorAsState(if (on) palette.accentSoft else palette.surface, label = "chip")
                    Box(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(bg)
                            .border(1.dp, if (on) palette.accent.copy(alpha = 0.6f) else palette.outline, RoundedCornerShape(12.dp))
                            .clickable { onToggle(id) }
                            .padding(vertical = 12.dp, horizontal = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            label, style = MaterialTheme.typography.labelLarge,
                            color = if (on) palette.accent else palette.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
