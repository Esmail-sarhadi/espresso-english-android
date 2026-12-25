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
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import ir.esmail.espresso.data.PronunciationScorer
import ir.esmail.espresso.data.PronunciationScore
import ir.esmail.espresso.R
import ir.esmail.espresso.ui.SectionArtBanner
import ir.esmail.espresso.data.Scenario
import ir.esmail.espresso.data.ScenarioNode
import ir.esmail.espresso.data.ScenarioOption
import ir.esmail.espresso.playback.SoundManager
import ir.esmail.espresso.tour.tourAnchor
import ir.esmail.espresso.ui.AppViewModel
import ir.esmail.espresso.ui.Fa
import ir.esmail.espresso.ui.components.SoftIconButton
import ir.esmail.espresso.ui.components.rememberSpeaker
import ir.esmail.espresso.ui.theme.espresso

/**
 * Branching role-play (architecture 3, offline): the other person's line is shown and spoken; the
 * learner answers by tapping a reply or by saying it (device speech recognition + word-level
 * pronunciation score). Wrong replies get a rule-based explanation and the node repeats.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoleplayScreen(vm: AppViewModel, bottomInset: Dp, onClose: () -> Unit) {
    val palette = espresso
    val context = LocalContext.current
    val speaker = rememberSpeaker()
    var scenarios by remember { mutableStateOf<List<Scenario>>(emptyList()) }
    var current by remember { mutableStateOf<Scenario?>(null) }
    var search by remember { mutableStateOf("") }
    var level by remember { mutableStateOf("همه") }
    var nodeId by remember { mutableStateOf("n1") }
    var feedback by remember { mutableStateOf<String?>(null) }
    var right by remember { mutableStateOf(false) }
    var score by remember { mutableStateOf<PronunciationScore?>(null) }
    var heard by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var done by remember { mutableStateOf(false) }
    var correctCount by remember { mutableIntStateOf(0) }
    var attempts by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) { scenarios = vm.scenarios.all() }

    val node: ScenarioNode? = current?.nodes?.firstOrNull { it.id == nodeId }

    fun speak(text: String) { if (speaker.available) speaker.say(text, 0.95f) }

    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val list = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val text = list?.firstOrNull()
            if (text.isNullOrBlank()) { message = "چیزی شنیده نشد. دوباره بگو."; return@rememberLauncherForActivityResult }
            heard = text
            val n = node ?: return@rememberLauncherForActivityResult
            // Match the recognised sentence against the replies: best token overlap wins.
            val recognised = PronunciationScorer.normalise(text).toSet()
            var best: ScenarioOption? = null
            var bestScore = 0.0
            for (o in n.options) {
                val words = PronunciationScorer.normalise(o.say).toSet()
                val overlap = words.intersect(recognised).size.toDouble() / maxOf(1, words.size)
                if (overlap > bestScore) { bestScore = overlap; best = o }
            }
            val chosen = best
            val s = PronunciationScorer.score(chosen?.say ?: text, text)
            score = s
            attempts += 1
            if (chosen == null || bestScore < 0.5) {
                message = "نشنیدم. می‌توانی یکی از گزینه‌ها را بزنی یا واضح‌تر بگویی."
            } else {
                right = chosen.correct
                if (chosen.correct) { correctCount += 1; vm.playSound(SoundManager.CORRECT) } else vm.playSound(SoundManager.WRONG)
                feedback = chosen.feedbackFa
                if (chosen.correct && chosen.next != "end") { nodeId = chosen.next }
                else if (chosen.next == "end") done = true
            }
            vm.recordAttempt(chosen?.say ?: text, text, s.overall)
        } else {
            message = "تشخیص صوت متوقف شد."
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            runCatching {
                speechLauncher.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
                    putExtra(RecognizerIntent.EXTRA_PROMPT, node?.options?.firstOrNull()?.say ?: "")
                })
            }.onFailure { message = "تشخیص گفتار در این دستگاه در دسترس نیست." }
        } else message = "برای گفتن، اجازهٔ میکروفون لازم است."
    }
    fun listen() {
        val n = node ?: return
        if (done) return
        feedback = null; score = null; heard = null; message = null
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            runCatching {
                speechLauncher.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
                    putExtra(RecognizerIntent.EXTRA_PROMPT, n.options.firstOrNull { it.correct }?.say ?: "")
                })
            }.onFailure { message = "تشخیص گفتار در این دستگاه در دسترس نیست." }
        } else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }
    fun pick(o: ScenarioOption) {
        if (done) return
        feedback = null; score = null; heard = null; message = null
        right = o.correct; attempts += 1
        if (o.correct) { correctCount += 1; vm.playSound(SoundManager.CORRECT) } else vm.playSound(SoundManager.WRONG)
        feedback = o.feedbackFa
        vm.recordAttempt(o.say, o.say, if (o.correct) 100 else 0)
        if (o.correct) { if (o.next == "end") done = true else nodeId = o.next }
    }

    val runnerScroll = rememberScrollState()
    Column(Modifier.fillMaxSize().background(palette.background).statusBarsPadding()
        .then(if (current != null) Modifier.verticalScroll(runnerScroll) else Modifier).padding(horizontal = 20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SoftIconButton(Icons.Rounded.Close, "بستن", onClose, background = Color.Transparent)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text("تمرین مکالمه", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                Text("نقش‌آفرینی شاخه‌دار · آفلاین · با تشخیص گفتار", style = MaterialTheme.typography.bodySmall, color = palette.textTertiary)
            }
        }
        Spacer(Modifier.height(14.dp))

        if (current == null) {
            androidx.compose.material3.OutlinedTextField(value = search, onValueChange = { search = it }, singleLine = true,
                label = { Text("جستجوی موقعیت · ${Fa.num(scenarios.size)} سناریو") }, modifier = Modifier.fillMaxWidth())
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("همه", "A1", "A2", "B1", "B2", "C1").forEach { item ->
                    androidx.compose.material3.TextButton(onClick = { level = item }) { Text(item, color = if (level == item) palette.accent else palette.textSecondary) }
                }
            }
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = bottomInset + 20.dp),
                modifier = Modifier.tourAnchor(ir.esmail.espresso.tour.A.ROLEPLAY_BUBBLE),
            ) {
                item {
                    SectionArtBanner(
                        art = R.drawable.art_roleplay,
                artLight = R.drawable.art_roleplay_light,
                        title = "نقش‌آفرینی کن، واقعی حرف بزن",
                        subtitle = "مکالمه‌های شاخه‌دار آفلاین با تشخیص گفتار و بازخورد تلفظ",
                        height = 140,
                    )
                    Spacer(Modifier.height(4.dp))
                }
                items(scenarios.filter { (level == "همه" || it.cefr.contains(level)) && (search.isBlank() || "${it.title} ${it.titleFa} ${it.settingFa}".contains(search.trim(), true)) }, key = { it.id }) { sc ->
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(palette.surface)
                            .border(1.dp, palette.outline, RoundedCornerShape(20.dp))
                            .clickable { current = sc; nodeId = "n1"; done = false; correctCount = 0; attempts = 0; feedback = null; score = null; heard = null; message = null }
                            .padding(16.dp),
                    ) {
                        Text(sc.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.accent, textAlign = TextAlign.Left, modifier = Modifier.fillMaxWidth())
                        Text(sc.titleFa, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                        Spacer(Modifier.height(6.dp))
                        Text(sc.settingFa, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        Spacer(Modifier.height(6.dp))
                        Text("${sc.cefr} · ${Fa.accent(sc.accent)} · ${Fa.num(sc.nodes.size)} مرحله", style = MaterialTheme.typography.labelSmall, color = palette.textTertiary)
                    }
                }
            }
            return@Column
        }

        val n = node
        if (n != null && !done) {
            Text("مرحله ${Fa.num((current?.nodes?.indexOf(n) ?: 0) + 1)} از ${Fa.num(current?.nodes?.size ?: 0)}", color = palette.accent, style = MaterialTheme.typography.labelMedium)
            ir.esmail.espresso.ui.components.ThinProgress(progress = ((current?.nodes?.indexOf(n) ?: 0) + 1f) / (current?.nodes?.size ?: 1), modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp))
            LaunchedEffect(n.id) { speak(n.line) }
            // other person's bubble
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.tourAnchor(ir.esmail.espresso.tour.A.ROLEPLAY_BUBBLE),
            ) {
                Box(Modifier.size(36.dp).clip(CircleShape).background(palette.lilac.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.VolumeUp, null, tint = palette.lilac, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(palette.surface).border(1.dp, palette.outline, RoundedCornerShape(18.dp)).padding(14.dp)) {
                    Text(
                        n.line,
                        style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Ltr, textAlign = TextAlign.Left),
                        color = palette.textPrimary,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (n.lineFa.isNotBlank()) { Spacer(Modifier.height(4.dp)); Text(n.lineFa, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary) }
                }
            }
            if (n.hintFa.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text("راهنما: ${n.hintFa}", style = MaterialTheme.typography.labelMedium, color = palette.accent)
            }
            Spacer(Modifier.height(16.dp))
            AnimatedContent(targetState = feedback, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "fb") { fb ->
                if (fb != null) {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                        .background(if (right) palette.mint.copy(alpha = 0.12f) else palette.danger.copy(alpha = 0.12f))
                        .padding(14.dp)) {
                        Text(if (right) "درست بود" else "این‌طور نیست", style = MaterialTheme.typography.titleSmall, color = if (right) palette.mint else palette.danger)
                        Spacer(Modifier.height(4.dp))
                        Text(fb, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                        score?.let { s ->
                            Spacer(Modifier.height(6.dp))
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
                            val missed = s.words.count { !it.correct }
                            if (missed > 0) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "واژه‌های قرمز را آرام‌تر و واضح‌تر تکرار کن.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                )
                            } else {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "همهٔ واژه‌ها را درست گفتی.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.mint,
                                )
                            }
                        }
                    }
                }
            }
            if (feedback != null) Spacer(Modifier.height(12.dp))
            message?.let { Spacer(Modifier.height(6.dp)); Text(it, style = MaterialTheme.typography.bodySmall, color = palette.danger) }
            Spacer(Modifier.height(12.dp))
            Text("جواب تو:", style = MaterialTheme.typography.labelMedium, color = palette.textTertiary)
            Spacer(Modifier.height(8.dp))
            n.options.forEach { o ->
                Text(
                    text = o.say,
                    style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Ltr, textAlign = TextAlign.Left),
                    color = palette.textPrimary,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(14.dp)).background(palette.surface).border(1.dp, palette.outline, RoundedCornerShape(14.dp))
                        .clickable { pick(o) }.padding(horizontal = 14.dp, vertical = 12.dp),
                )
                if (o.sayFa.isNotBlank()) Text("  ${o.sayFa}", style = MaterialTheme.typography.labelSmall, color = palette.textTertiary, modifier = Modifier.padding(start = 6.dp, bottom = 4.dp))
            }
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${Fa.num(correctCount)} درست از ${Fa.num(attempts)} تلاش", style = MaterialTheme.typography.labelSmall, color = palette.textTertiary, modifier = Modifier.weight(1f))
                Button(onClick = { listen() }, colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.accentInk), modifier = Modifier.padding(bottom = bottomInset + 16.dp)) {
                    Icon(Icons.Rounded.Mic, null); Spacer(Modifier.width(6.dp)); Text("بگو")
                }
            }
        } else if (done) {
            val endFa = current?.nodes?.lastOrNull { it.endFa.isNotBlank() }?.endFa.orEmpty()
            Column(Modifier.fillMaxWidth().padding(top = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(64.dp).clip(CircleShape).background(palette.mint.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.VolumeUp, null, tint = palette.mint, modifier = Modifier.size(28.dp))
                }
                Spacer(Modifier.height(16.dp))
                Text("مرور تمام شد", style = MaterialTheme.typography.headlineSmall, color = palette.textPrimary)
                Spacer(Modifier.height(8.dp))
                Text(endFa, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary, textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                Text("${Fa.num(correctCount)} پاسخ درست از ${Fa.num(attempts)} تلاش", style = MaterialTheme.typography.labelMedium, color = palette.textTertiary)
                Spacer(Modifier.height(24.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { current = null; done = false }, colors = ButtonDefaults.buttonColors(containerColor = palette.surfaceHigh, contentColor = palette.textPrimary)) { Text("سناریوهای دیگر") }
                    Button(onClick = { nodeId = "n1"; done = false; correctCount = 0; attempts = 0 }, colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.accentInk)) { Text("دوباره") }
                }
            }
        }
    }
}
