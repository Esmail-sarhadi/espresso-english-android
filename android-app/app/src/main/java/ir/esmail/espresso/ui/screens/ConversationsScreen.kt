package ir.esmail.espresso.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.esmail.espresso.R
import ir.esmail.espresso.data.ConversationDrill
import ir.esmail.espresso.data.ContentBundle
import ir.esmail.espresso.data.PronunciationScorer
import ir.esmail.espresso.data.PronunciationScore
import ir.esmail.espresso.playback.SoundManager
import ir.esmail.espresso.tour.tourAnchor
import ir.esmail.espresso.ui.AppViewModel
import ir.esmail.espresso.ui.Fa
import ir.esmail.espresso.ui.components.SoftIconButton
import ir.esmail.espresso.ui.components.ThinProgress
import ir.esmail.espresso.ui.components.rememberSpeaker
import ir.esmail.espresso.ui.theme.espresso

private val DRILL_LEVELS = listOf("همه", "A1", "A2", "B1", "B2", "C1", "C2")

/**
 * 400 short conversation drills: pick a topic and a level, hear the other person's line,
 * answer aloud, get a word-by-word pronunciation score and the model answer with a tip.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConversationsScreen(vm: AppViewModel, bundle: ContentBundle, bottomInset: Dp, onClose: () -> Unit) {
    val palette = espresso
    val drills = bundle.conversations
    val settings by vm.settings.collectAsStateWithLifecycle()

    var level by remember { mutableStateOf("همه") }
    var topic by remember { mutableStateOf("همه") }
    var search by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<ConversationDrill?>(null) }

    val topics = remember(drills) {
        listOf("همه" to "همه موضوع‌ها") + drills.map { it.topic to it.topicFa }.distinctBy { it.first }
    }

    val filtered = remember(drills, level, topic, search) {
        drills.filter {
            (level == "همه" || it.cefr == level || (level == "A2" && it.cefr == "A2-B1")) &&
                (topic == "همه" || it.topic == topic) &&
                (search.isBlank() || "${it.titleFa} ${it.reply} ${it.focus} ${it.contrast}".contains(search.trim(), ignoreCase = true))
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .padding(horizontal = 20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SoftIconButton(Icons.Rounded.Close, "بستن", onClose, background = Color.Transparent)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text("تمرین‌های مکالمه", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                Text("${Fa.num(drills.size)} تمرین کوتاه · بازخورد واژه‌به‌واژه · آفلاین", style = MaterialTheme.typography.bodySmall, color = palette.textTertiary)
            }
        }

        Spacer(Modifier.height(12.dp))

        if (selected == null) {
            androidx.compose.material3.OutlinedTextField(value = search, onValueChange = { search = it }, singleLine = true,
                label = { Text("جستجوی موقعیت، صدای هدف یا جمله") }, modifier = Modifier.fillMaxWidth())
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.tourAnchor(ir.esmail.espresso.tour.A.CONVOS_LAB)) {
                    androidx.compose.material3.TextButton(onClick = { topic = "pronunciation-lab"; level = "همه" }) { Text("آزمایشگاه تلفظ") }
                }
                Text("${Fa.num(filtered.size)} تمرین", style = MaterialTheme.typography.labelSmall, color = palette.textTertiary, modifier = Modifier.padding(top = 16.dp))
            }
            DrillList(
                drills = filtered,
                topics = topics,
                level = level,
                topic = topic,
                done = settings.conversationsDone.coerceAtMost(drills.size),
                total = drills.size,
                bottomInset = bottomInset,
                onLevel = { level = it },
                onTopic = { topic = it },
                onPick = { selected = it },
            )
        } else {
            DrillRunner(
                drill = selected!!,
                queue = filtered,
                done = settings.conversationsDone.coerceAtMost(drills.size),
                total = drills.size,
                bottomInset = bottomInset,
                vm = vm,
                onNext = {
                    val q = filtered
                    val i = q.indexOfFirst { it.id == selected?.id }
                    selected = q.getOrNull(i + 1)
                },
                onBackToList = { selected = null },
            )
        }
    }
}

@Composable
private fun DrillList(
    drills: List<ConversationDrill>,
    topics: List<Pair<String, String>>,
    level: String,
    topic: String,
    done: Int,
    total: Int,
    bottomInset: Dp,
    onLevel: (String) -> Unit,
    onTopic: (String) -> Unit,
    onPick: (ConversationDrill) -> Unit,
) {
    val palette = espresso
    var showTopics by remember { mutableStateOf(false) }
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = bottomInset + 24.dp),
    ) {
        item {
            Column(
                Modifier
                    .fillMaxWidth()
                    .tourAnchor(ir.esmail.espresso.tour.A.CONVOS_LIST),
            ) {
                val shape = RoundedCornerShape(24.dp)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(132.dp)
                        .shadow(10.dp, shape, ambientColor = palette.accent.copy(alpha = 0.10f), spotColor = Color.Black.copy(alpha = 0.35f))
                        .clip(shape)
                        .background(Brush.verticalGradient(listOf(palette.surfaceHigh, palette.surface)))
                        .border(1.dp, palette.outline, shape),
                ) {
                    Row(Modifier.fillMaxSize().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(horizontal = 6.dp)) {
                            Box(
                                Modifier.width(26.dp).height(3.dp).clip(RoundedCornerShape(2.dp))
                                    .background(Brush.horizontalGradient(listOf(palette.accent, palette.coral))),
                            )
                            Spacer(Modifier.height(8.dp))
                            Text("مکالمهٔ واقعی، بدون معلم", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Text("جملهٔ طرف مقابل را می‌شنوی، جواب می‌دهی و بازخورد می‌گیری", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            Spacer(Modifier.height(8.dp))
                            Box(
                                Modifier.clip(CircleShape).background(palette.mint.copy(alpha = 0.16f))
                                    .border(1.dp, palette.mint.copy(alpha = 0.4f), CircleShape),
                            ) {
                                Text(
                                    "${Fa.num(done)} از ${Fa.num(total)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.mint,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Box(
                            Modifier.weight(0.8f).fillMaxHeight().clip(RoundedCornerShape(18.dp))
                                .background(Brush.radialGradient(listOf(palette.accent.copy(alpha = 0.16f), Color.Transparent)))
                                .border(1.dp, palette.accent.copy(alpha = 0.22f), RoundedCornerShape(18.dp)),
                        ) {
                            Image(
                                painter = painterResource(if (palette.isDark) R.drawable.art_convos else R.drawable.art_convos_light),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp)),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                ThinProgress(progress = done.toFloat() / total.coerceAtLeast(1), modifier = Modifier.fillMaxWidth())
            }
        }

        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DRILL_LEVELS.forEach { lvl ->
                    FilterChip(text = lvl, active = level == lvl, onClick = { onLevel(lvl) })
                }
            }
        }

        item {
            Box {
                androidx.compose.material3.OutlinedButton(onClick = { showTopics = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("موضوع: ${topics.firstOrNull { it.first == topic }?.second ?: topic}", color = palette.accent)
                }
                androidx.compose.material3.DropdownMenu(expanded = showTopics, onDismissRequest = { showTopics = false },
                    modifier = Modifier.height(320.dp).background(palette.surface)) {
                    topics.forEach { (key, label) ->
                        androidx.compose.material3.DropdownMenuItem(text = { Text(label, color = if (topic == key) palette.accent else palette.textPrimary) },
                            onClick = { onTopic(key); showTopics = false })
                    }
                }
            }
        }
        if (drills.isEmpty()) {
            item { Text("تمرینی با این جستجو پیدا نشد؛ سطح یا موضوع را تغییر بده.", color = palette.textSecondary, modifier = Modifier.padding(20.dp)) }
        }

        items(drills, key = { it.id }) { drill ->
            DrillCard(drill = drill, onClick = { onPick(drill) })
        }
    }
}

@Composable
private fun FilterChip(text: String, active: Boolean, onClick: () -> Unit) {
    val palette = espresso
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (active) palette.accent else palette.surface)
            .border(1.dp, if (active) palette.accent else palette.outline, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = if (active) palette.accentInk else palette.textSecondary,
        )
    }
}

@Composable
private fun DrillCard(drill: ConversationDrill, onClick: () -> Unit) {
    val palette = espresso
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(palette.surface)
            .border(1.dp, palette.outline, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(palette.accentSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.ChatBubbleOutline, null, tint = palette.accent, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(drill.topicFa, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                Text(drill.titleFa, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            }
            Text(drill.cefr, style = MaterialTheme.typography.labelMedium, color = palette.mint)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            drill.line,
            style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Ltr, textAlign = TextAlign.Left),
            color = palette.textPrimary,
            maxLines = 1,
        )
    }
}

@Composable
private fun DrillRunner(
    drill: ConversationDrill,
    queue: List<ConversationDrill>,
    done: Int,
    total: Int,
    bottomInset: Dp,
    vm: AppViewModel,
    onNext: () -> Unit,
    onBackToList: () -> Unit,
) {
    val palette = espresso
    val context = LocalContext.current
    val speaker = rememberSpeaker()

    var score by remember { mutableStateOf<PronunciationScore?>(null) }
    var revealed by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var attempts by remember { mutableIntStateOf(0) }
    var credited by remember(drill.id) { mutableStateOf(false) }

    LaunchedEffect(drill.id) {
        score = null
        revealed = false
        message = null
        attempts = 0
        if (speaker.available) speaker.say(drill.line, 0.95f)
    }

    fun speak(text: String) { if (speaker.available) speaker.say(text, 0.95f) }

    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val list = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val text = list?.firstOrNull()
            if (text.isNullOrBlank()) {
                message = "چیزی شنیده نشد. دوباره بگو."
                return@rememberLauncherForActivityResult
            }
            val s = PronunciationScorer.score(drill.reply, text)
            score = s
            revealed = true
            attempts += 1
            vm.recordAttempt(drill.reply, text, s.overall)
            if (s.overall >= 70) {
                vm.playSound(SoundManager.CORRECT)
                if (!credited) {
                    vm.setConversationsDone(done + 1)
                    credited = true
                }
            } else {
                vm.playSound(SoundManager.WRONG)
            }
        } else {
            message = "تشخیص صوت متوقف شد."
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) launchSpeech(speechLauncher, drill.reply, drill.accent) { message = it } else message = "برای گفتن، اجازهٔ میکروفون لازم است."
    }

    fun listen() {
        message = null
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            launchSpeech(speechLauncher, drill.reply, drill.accent) { message = it }
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = bottomInset + 20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SoftIconButton(Icons.Rounded.ArrowBack, "بازگشت به فهرست", onBackToList, background = Color.Transparent)
            Spacer(Modifier.width(4.dp))
            Column(Modifier.weight(1f)) {
                Text("${drill.topicFa} · ${drill.cefr}", style = MaterialTheme.typography.labelLarge, color = palette.accent)
                Text(drill.titleFa, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            }
            Text("${Fa.num(done)}/${Fa.num(total)}", style = MaterialTheme.typography.labelMedium, color = palette.textTertiary)
        }
        Spacer(Modifier.height(10.dp))

        Text("موقعیت: ${drill.settingFa}", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        if (drill.focus.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(palette.accentSoft).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(drill.focus, color = palette.accent, style = MaterialTheme.typography.titleMedium)
                Text("${drill.ipa}   ·   ${drill.contrast}", color = palette.textPrimary, style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Ltr))
                Text(drill.tipFa, color = palette.textSecondary, style = MaterialTheme.typography.bodyMedium)
                drill.practiceStepsFa.forEachIndexed { index, step -> Text("${Fa.num(index + 1)}. $step", color = palette.textSecondary, style = MaterialTheme.typography.bodySmall) }
                Text(drill.reply, color = palette.textPrimary, style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Ltr))
                Text(drill.replyFa, color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            androidx.compose.material3.TextButton(onClick = { speak(drill.reply) }) { Text("شنیدن پاسخ نمونه") }
            androidx.compose.material3.TextButton(onClick = { if (speaker.available) speaker.say(drill.reply, 0.7f) }) { Text("شنیدن آهسته") }
        }
        Text("امتیاز، تطبیق واژه‌های بازشناسی‌شده است؛ سنجش تخصصی صدای واج‌ها نیست.", color = palette.textTertiary, style = MaterialTheme.typography.labelSmall)
        Spacer(Modifier.height(14.dp))

        // The other person's bubble.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(palette.lilac.copy(alpha = 0.2f))
                    .clickable { speak(drill.line) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.VolumeUp, null, tint = palette.lilac, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.outline, RoundedCornerShape(18.dp))
                    .padding(14.dp),
            ) {
                Text(
                    drill.line,
                    style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Ltr, textAlign = TextAlign.Left),
                    color = palette.textPrimary,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (drill.lineFa.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(drill.lineFa, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        AnimatedContent(targetState = score, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "score") { s ->
            if (s != null) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (s.overall >= 70) palette.mint.copy(alpha = 0.12f) else palette.danger.copy(alpha = 0.12f),
                        )
                        .padding(14.dp),
                ) {
                    Text(
                        if (s.overall >= 70) "عالی بود" else "یک بار دیگر امتحان کن",
                        style = MaterialTheme.typography.titleSmall,
                        color = if (s.overall >= 70) palette.mint else palette.danger,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text("شنیده شد: ${s.recognized}", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    Text("تلفظ: ${Fa.num(s.overall)}٪", style = MaterialTheme.typography.labelMedium, color = if (s.overall >= 70) palette.mint else palette.danger)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        s.words.forEach { w ->
                            Box(
                                Modifier
                                    .clip(CircleShape)
                                    .background(
                                        if (w.correct) palette.mint.copy(alpha = 0.16f)
                                        else palette.danger.copy(alpha = 0.16f),
                                    )
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                            ) {
                                Text(
                                    w.word,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (w.correct) palette.mint else palette.danger,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (revealed) {
            Spacer(Modifier.height(12.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.accentSoft.copy(alpha = 0.4f))
                    .border(1.dp, palette.accent.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                    .padding(14.dp),
            ) {
                Text("پاسخ نمونه:", style = MaterialTheme.typography.labelMedium, color = palette.accent)
                Spacer(Modifier.height(4.dp))
                Text(
                    drill.reply,
                    style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Ltr, textAlign = TextAlign.Left),
                    color = palette.textPrimary,
                )
                if (drill.replyFa.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(drill.replyFa, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                }
                if (drill.tipFa.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text("نکته: ${drill.tipFa}", style = MaterialTheme.typography.bodySmall, color = palette.textTertiary)
                }
            }
        }

        message?.let { Spacer(Modifier.height(6.dp)); Text(it, style = MaterialTheme.typography.bodySmall, color = palette.danger) }

        Spacer(Modifier.height(24.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("تلاش: ${Fa.num(attempts)}", style = MaterialTheme.typography.labelSmall, color = palette.textTertiary, modifier = Modifier.weight(1f))
            Button(
                onClick = { listen() },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.accentInk),
                modifier = Modifier.padding(bottom = bottomInset + 16.dp),
            ) {
                Icon(Icons.Rounded.Mic, null)
                Spacer(Modifier.width(6.dp))
                Text("بگو")
            }
            Spacer(Modifier.width(10.dp))
            if (revealed && queue.isNotEmpty()) {
                Button(
                    onClick = onNext,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.surfaceHigh, contentColor = palette.textPrimary),
                    modifier = Modifier.padding(bottom = bottomInset + 16.dp),
                ) {
                    Text("بعدی")
                }
            }
        }
    }
}

private fun launchSpeech(
    speechLauncher: androidx.activity.compose.ManagedActivityResultLauncher<Intent, androidx.activity.result.ActivityResult>,
    prompt: String,
    accent: String,
    onError: (String) -> Unit,
) {
    runCatching {
        speechLauncher.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (accent == "gb") "en-GB" else "en-US")
            putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
        })
    }.onFailure { onError("تشخیص گفتار روی این دستگاه در دسترس نیست؛ پاسخ نمونه و تمرین شنیداری همچنان قابل استفاده‌اند.") }
}
