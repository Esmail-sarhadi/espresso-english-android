package ir.esmail.espresso.data

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Pure-Kotlin fuzzy song matching used by song recognition and lyrics search.
 * Media sessions are messy: titles arrive as "Artist - Title (Official Video) [HD] mp3",
 * Persian/Arabic letters mix ي/ی and ك/ک, artists carry "- Topic"/"VEVO", and featured singers
 * sit inside brackets. Exact-string comparison throws away the right track over those details.
 */
object TrackMatcher {

    private val junkInsideBrackets = Regex(
        "(?i)\\b(official|video|music|audio|lyric|lyrics|visualizer|hd|hq|4k|1080p|720p|mp3|m4a|320|320kbps|kbps|" +
            "download|subtitles?|cc|fan[ -]?made|unofficial|tiktok|version|edit|cut|clip|mv|full)\\b|" +
            "دانلود|موزیک|موسیقی|فیلم|ترجمه|مترجم|زیرنویس|نسخه",
    )

    private val versionTagPattern =
        "(?i)\\b(remix|live|cover|karaoke|instrumental|acoustic|sped[ -]?up|slowed|reverb|nightcore|8d|remaster(?:ed)?(?:\\s*\\d{2,4})?|tribute)\\b"

    val versionTagRegexPublic: Regex get() = Regex(versionTagPattern)

    private val versionTagRegex = Regex(versionTagPattern)

    private val bracketContentRegex = Regex("""[\(\[\{]([^\)\]\}]*)[\)\]\}]""")
    private val featuredRegex = Regex("""(?i)\b(?:feat\.?|ft\.?|featuring)\s+([^&\-\)\]]+)""")

    private val channelSuffixes = listOf("- topic", "topic", "vevo", "official", "official channel", "music")

    /** Lowercases, folds Persian/Arabic variants, strips harakat/diacritics and normalises separators. */
    fun fold(raw: String): String {
        if (raw.isBlank()) return ""
        val sb = StringBuilder(raw.length)
        for (ch in raw.lowercase()) {
            val mapped = when (ch) {
                'ي', 'ى', 'ی' -> 'ی'
                'ك', 'ک' -> 'ک'
                'أ', 'إ', 'آ', 'ٱ' -> 'ا'
                'ة' -> 'ه'
                'ؤ' -> 'و'
                'ئ' -> 'ی'
                '\u200c', '\u200f', '\u200e' -> ' '
                else -> ch
            }
            val type = Character.getType(mapped)
            if (type == Character.NON_SPACING_MARK.toInt() ||
                type == Character.COMBINING_SPACING_MARK.toInt() ||
                type == Character.ENCLOSING_MARK.toInt()
            ) {
                continue
            }
            sb.append(mapped)
        }
        return sb.toString()
            .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
            .trim()
            .replace(Regex("\\s+"), " ")
    }

    /** Removes channel branding like "- Topic" or "VEVO" from an artist string. */
    fun normalizeArtist(raw: String): String {
        var a = raw.replace('–', '-').replace('—', '-').trim()
        val segs = a.split(Regex("\\s+[-–—]\\s+")).map { it.trim() }
        if (segs.size >= 2 && fold(segs.last()).let { last -> channelSuffixes.any { last == fold(it) } }) {
            a = segs.dropLast(1).joinToString(" - ")
        }
        a = a.replace(Regex("(?i)vevo\\s*$"), " ").trim()
        a = a.replace(featuredRegex, " ").replace(Regex("""\s*[\(\[\{][^\)\]\}]*[\)\]\}]"""), " ")
        return fold(a)
    }

    /**
     * Normalises a track title for matching. Returns cleaned title without bracket junk, channel
     * prefixes or featured-artist tails; keeps meaningful words like "remix" only via [versionTag].
     */
    fun normalizeTitle(raw: String, artistHint: String = ""): String {
        var t = raw.replace('–', '-').replace('—', '-').replace('_', ' ').trim()
        t = t.replace(Regex("(?i)https?://\\S+|www\\.\\S+"), " ")
        t = t.replace(Regex("(?i)\\.(mp3|m4a|wav|mp4|flac)\\b"), " ")
        // Strip "Artist - " prefix (or swapped "Title - Artist" suffix when artist matches).
        val dashParts = t.split(Regex("\\s+-\\s+")).map { it.trim() }.filter { it.isNotEmpty() }
        if (dashParts.size >= 2) {
            val a = normalizeArtist(artistHint)
            val firstIsArtist = a.isNotEmpty() && similarity(fold(dashParts.first()), a) > 0.85
            val lastIsArtist = a.isNotEmpty() && similarity(fold(dashParts.last()), a) > 0.85
            t = when {
                firstIsArtist && !lastIsArtist -> dashParts.drop(1).joinToString(" ")
                lastIsArtist && !firstIsArtist -> dashParts.dropLast(1).joinToString(" ")
                else -> dashParts.joinToString(" ")
            }
        }
        // Remove bracket groups that are pure metadata noise; keep other bracket words for now.
        t = bracketContentRegex.replace(t) { m ->
            val inner = m.groupValues[1]
            if (junkInsideBrackets.containsMatchIn(inner)) " " else inner
        }
        t = t.replace(featuredRegex, " ")
        // Remove leftover standalone junk words that appear at start/end of file titles.
        t = t.replace(
            Regex("(?i)^(?:download\\s+|music\\s+|new\\s+)+(\\s*)|(?:\\s+)(?:download|mp3|m4a|فول\\s*البوم|دانلود)$"),
            " ",
        )
        t = t.replace(Regex("(?i)\\b\\d{2,3}\\s*kbps\\b|\\b(?:mp3|m4a|wav|flac)\\b"), " ")
        return fold(t)
    }

    /** Clean human-readable / search-friendly query from a raw media title. */
    fun cleanTitle(raw: String, artistHint: String = ""): String {
        var t = raw.replace('–', '-').replace('—', '-').trim()
        t = t.replace(Regex("(?i)https?://\\S+|www\\.\\S+"), " ")
        t = t.replace(Regex("(?i)\\.(mp3|m4a|wav|mp4|flac)\\b"), " ")
        t = bracketContentRegex.replace(t) { m ->
            val inner = m.groupValues[1]
            if (junkInsideBrackets.containsMatchIn(inner)) " " else m.value
        }
        t = t.replace(featuredRegex, " ")
        val dashParts = t.split(Regex("\\s+-\\s+")).map { it.trim() }.filter { it.isNotEmpty() }
        if (dashParts.size >= 2) {
            val a = normalizeArtist(artistHint)
            val firstIsArtist = a.isNotEmpty() && similarity(fold(dashParts.first()), a) > 0.85
            t = if (firstIsArtist) dashParts.drop(1).joinToString(" - ") else dashParts.joinToString(" - ")
        }
        t = t.replace(Regex("(?i)\\b\\d{2,3}\\s*kbps\\b|\\b(?:mp3|m4a|wav|flac)\\b"), " ")
        return t.replace(Regex("\\s{2,}"), " ").replace(Regex("^[-\\s]+|[-\\s]+$"), "").trim()
    }

    /** Cleaned search query combining title and artist (de-duplicated when metadata puts both in title). */
    fun searchQuery(title: String, artist: String = ""): String {
        val a = normalizeArtist(artist)
        val cleanT = cleanTitle(title, artist)
        val tFold = fold(cleanT)
        val aClean = cleanArtist(artist)
        if (aClean.isBlank()) return cleanT
        val artistTokens = a.split(' ').filter { it.isNotEmpty() }
        val titleTokens = tFold.split(' ').filter { it.isNotEmpty() }.toSet()
        if (artistTokens.isNotEmpty() && titleTokens.containsAll(artistTokens)) return cleanT
        return "$aClean $cleanT".trim()
    }

    private fun cleanArtist(raw: String): String {
        var a = raw.replace(Regex("(?i)vevo\\s*$"), " ")
        a = a.replace(Regex("(?i)\\s*[-–—]\\s*topic\\b"), " ")
        a = a.replace(Regex("""\s*[\(\[\{][^\)\]\}]*[\)\]\}]"""), " ")
        return a.trim().replace(Regex("\\s{2,}"), " ")
    }

    /** Ordered list of queries to try from most specific to most forgiving. */
    fun queryCandidates(title: String, artist: String = ""): List<String> {
        val aClean = cleanArtist(artist)
        val baseTitle = cleanTitle(title, artist)
        val baseNorm = normalizeTitle(title, artist)
        val noVersion = baseTitle
            .replace(bracketContentRegex, " ")
            .replace(versionTagRegex, " ")
            .replace(Regex("\\s{2,}"), " ")
            .trim()
        return linkedSetOf<String>().apply {
            if (baseTitle.isNotBlank() && aClean.isNotBlank() && !fold(baseTitle).contains(fold(aClean))) {
                add("$baseTitle $aClean")
            }
            if (baseTitle.isNotBlank()) add(baseTitle)
            if (noVersion.isNotBlank() && noVersion != baseTitle) {
                if (aClean.isNotBlank()) add("$noVersion $aClean")
                add(noVersion)
            }
            if (aClean.isNotBlank() && baseNorm.isNotBlank()) add("$baseNorm $aClean")
            if (baseNorm.isNotBlank()) add(baseNorm)
        }.filter { it.isNotBlank() }.take(5)
    }

    /** Levenshtein similarity ratio in 0..1. */
    fun levenshteinRatio(a: String, b: String): Double {
        if (a == b) return 1.0
        if (a.isEmpty() || b.isEmpty()) return 0.0
        val shorter = if (a.length <= b.length) a else b
        val longer = if (a.length <= b.length) b else a
        var prev = IntArray(shorter.length + 1) { it }
        var cur = IntArray(shorter.length + 1)
        for (i in 1..longer.length) {
            cur[0] = i
            val lc = longer[i - 1]
            for (j in 1..shorter.length) {
                val cost = if (lc == shorter[j - 1]) 0 else 1
                cur[j] = min(min(cur[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost)
            }
            val tmp = prev; prev = cur; cur = tmp
        }
        val dist = prev[shorter.length]
        return (1.0 - dist.toDouble() / max(a.length, b.length)).coerceIn(0.0, 1.0)
    }

    /** Jaro-Winkler similarity in 0..1 — good for small spelling typos and transliteration shifts. */
    fun jaroWinkler(a: String, b: String): Double {
        if (a == b) return 1.0
        if (a.isEmpty() || b.isEmpty()) return 0.0
        val matchDist = max(a.length, b.length) / 2 - 1
        val aMatches = BooleanArray(a.length)
        val bMatches = BooleanArray(b.length)
        var matches = 0
        for (i in a.indices) {
            val start = max(0, i - matchDist)
            val end = min(b.length - 1, i + matchDist)
            for (j in start..end) {
                if (!bMatches[j] && a[i] == b[j]) {
                    aMatches[i] = true
                    bMatches[j] = true
                    matches++
                    break
                }
            }
        }
        if (matches == 0) return 0.0
        var transpositions = 0
        var k = 0
        for (i in a.indices) {
            if (!aMatches[i]) continue
            while (!bMatches[k]) k++
            if (a[i] != b[k]) transpositions++
            k++
        }
        val m = matches.toDouble()
        val jaro = (m / a.length + m / b.length + (m - transpositions / 2.0) / m) / 3.0
        var prefix = 0
        for (i in 0 until min(4, min(a.length, b.length))) {
            if (a[i] == b[i]) prefix++ else break
        }
        return jaro + prefix * 0.1 * (1.0 - jaro)
    }

    /** Token-set Dice coefficient in 0..1 — ignores word order and missing/extra tokens gracefully. */
    private fun tokenDice(a: String, b: String): Double {
        val ta = a.split(' ').filter { it.length > 1 }.toSet()
        val tb = b.split(' ').filter { it.length > 1 }.toSet()
        if (ta.isEmpty() || tb.isEmpty()) return 0.0
        val inter = ta.intersect(tb).size
        return 2.0 * inter / (ta.size + tb.size)
    }

    /** Character-bigram Dice coefficient (multiset) — catches single-word spelling typos like "yelow". */
    private fun bigramDice(ca: String, cb: String): Double {
        if (ca.length < 2 || cb.length < 2) return 0.0
        val countsA = HashMap<String, Int>()
        for (i in 0 until ca.length - 1) {
            val g = ca.substring(i, i + 2)
            countsA[g] = (countsA[g] ?: 0) + 1
        }
        var inter = 0
        for (i in 0 until cb.length - 1) {
            val g = cb.substring(i, i + 2)
            val left = countsA[g] ?: 0
            if (left > 0) {
                inter++
                countsA[g] = left - 1
            }
        }
        return 2.0 * inter / ((ca.length - 1) + (cb.length - 1))
    }

    /** Combined fuzzy string similarity in 0..1 on normalised text. */
    fun similarity(aRaw: String, bRaw: String): Double {
        val a = fold(aRaw)
        val b = fold(bRaw)
        if (a.isEmpty() || b.isEmpty()) return if (a == b) 1.0 else 0.0
        if (a == b) return 1.0
        val ca = a.replace(" ", "")
        val cb = b.replace(" ", "")
        if (ca == cb) return 0.98
        val lev = levenshteinRatio(ca, cb)
        val jw = jaroWinkler(ca, cb)
        val dice = if (' ' !in a || ' ' !in b) {
            bigramDice(ca, cb)
        } else {
            max(tokenDice(a, b), bigramDice(ca, cb) * 0.85)
        }
        var score = 0.42 * lev + 0.30 * jw + 0.28 * dice
        // Containment bonus: "yellow" vs "yellow acoustic version" still overlaps strongly on core.
        val minC = min(ca.length, cb.length)
        if (minC >= 4 && (ca.contains(cb) || cb.contains(ca))) {
            val containment = minC.toDouble() / max(ca.length, cb.length)
            score = max(score, 0.72 + 0.26 * containment)
        }
        return score.coerceIn(0.0, 1.0)
    }

    /** Version descriptors ("remix", "live", ...) found in text. */
    fun versionTags(raw: String): Set<String> =
        versionTagRegex.findAll(raw.lowercase()).map { m ->
            val head = m.value.lowercase().split(' ')[0]
            if (head == "remastered") "remaster" else head
        }.toSet()

    /**
     * Scores a catalogue hit against the target track (0..1).
     * Title dominates, artist disambiguates, duration breaks ties, lyrics readiness helps a little.
     */
    fun scoreHit(
        hitTitle: String,
        hitArtist: String,
        hitDurationSec: Double,
        hasLyrics: Boolean,
        hasSyncedLyrics: Boolean,
        provider: String,
        targetTitle: String,
        targetArtist: String = "",
        targetDurationSec: Int = 0,
    ): Double {
        val normTargetArtist = normalizeArtist(targetArtist)
        var normTargetTitle = normalizeTitle(targetTitle, targetArtist)
        val normHitTitle = normalizeTitle(hitTitle, hitArtist)
        val normHitArtist = normalizeArtist(hitArtist)

        // Media-session queries often glue artist and title together ("Coldplay Yellow"); drop the
        // artist tokens from the title side so a clean "Yellow" hit is not penalised for missing them.
        if (normTargetArtist.isNotEmpty()) {
            val artistTokens = normTargetArtist.split(' ').filter { it.isNotEmpty() }.toSet()
            val titleTokens = normTargetTitle.split(' ').filter { it.isNotEmpty() }
            if (artistTokens.isNotEmpty() && titleTokens.containsAll(artistTokens)) {
                val remaining = titleTokens.filter { it !in artistTokens }
                if (remaining.isNotEmpty()) normTargetTitle = remaining.joinToString(" ")
            }
        }

        // Also compare against dash-stripped alternate split in case artist is embedded in hitTitle.
        val titleDirect = similarity(normTargetTitle, normHitTitle)
        val hitParts = hitTitle.split(Regex("\\s+[-–—]\\s+")).map { normalizeTitle(it, hitArtist) }.filter { it.isNotBlank() }
        val targetParts = (listOf(normTargetTitle) +
            targetTitle.split(Regex("\\s+[-–—]\\s+")).map { normalizeTitle(it, targetArtist) })
            .filter { it.isNotBlank() }.distinct()
        val targetTokensInHit = hitParts.maxOfOrNull { hp -> targetParts.maxOfOrNull { tp -> similarity(tp, hp) } ?: 0.0 } ?: 0.0
        val exactSegment = targetParts.isNotEmpty() && hitParts.isNotEmpty() &&
            targetParts.maxOf { tp -> hitParts.maxOf { hp -> if (tp == hp) 1.0 else 0.0 } } >= 1.0
        val titleScoreRaw = when {
            exactSegment -> 1.0
            targetTokensInHit >= 0.95 -> max(titleDirect, targetTokensInHit)
            else -> max(titleDirect, targetTokensInHit * 0.96)
        }

        // Version match is part of title identity: "Yellow - Remix" must not score 1.0 for target "Yellow"
        // just because a dash segment matched, and karaoke/tribute/cover must lose clearly to the studio cut.
        val targetTags = versionTags(targetTitle)
        val hitTags = versionTags(hitTitle)
        val extraVersions = (hitTags - targetTags) - setOf("remaster")
        val missingVersions = (targetTags - hitTags) - setOf("remaster")
        val heavyVersions = setOf("karaoke", "tribute", "cover", "nightcore", "8d")
        val heavyExtra = extraVersions.any { it in heavyVersions }
        val titleScore = when {
            heavyExtra -> min(titleScoreRaw, 0.55)
            extraVersions.isNotEmpty() -> min(titleScoreRaw, 0.84)
            missingVersions.isNotEmpty() -> min(titleScoreRaw, 0.90)
            else -> titleScoreRaw
        }

        val artistScore = when {
            normTargetArtist.isEmpty() || normHitArtist.isEmpty() -> 0.72
            normTargetArtist == normHitArtist -> 1.0
            else -> similarity(normTargetArtist, normHitArtist)
        }

        val durationScore = when {
            targetDurationSec <= 0 || hitDurationSec <= 0 -> 0.75
            else -> {
                val diff = abs(hitDurationSec - targetDurationSec)
                when {
                    diff <= 2.0 -> 1.0
                    diff <= 5.0 -> 0.9
                    diff <= 10.0 -> 0.7
                    diff <= 20.0 -> 0.4
                    diff <= 40.0 -> 0.15
                    else -> 0.0
                }
            }
        }

        var score = 0.62 * titleScore + 0.24 * artistScore + 0.14 * durationScore
        if (extraVersions.isNotEmpty()) score -= if (heavyExtra) 0.28 else 0.12
        if (missingVersions.isNotEmpty()) score -= 0.10

        // Small readiness nudges only when relevance and version match are already clean.
        if (score >= 0.45 && extraVersions.isEmpty() && missingVersions.isEmpty()) {
            if (hasSyncedLyrics) score += 0.045 else if (hasLyrics) score += 0.025
            if (provider == TrackHit.PROVIDER_LRCLIB) score += 0.01
        }
        return score.coerceIn(0.0, 1.0)
    }

    fun scoreHit(
        hit: TrackHit,
        targetTitle: String,
        targetArtist: String = "",
        targetDurationSec: Int = 0,
    ): Double = scoreHit(
        hitTitle = hit.trackName,
        hitArtist = hit.artistName,
        hitDurationSec = hit.duration,
        hasLyrics = hit.hasLyrics,
        hasSyncedLyrics = !hit.syncedLyrics.isNullOrBlank(),
        provider = hit.provider,
        targetTitle = targetTitle,
        targetArtist = targetArtist,
        targetDurationSec = targetDurationSec,
    )

    /** Whether a track title and artist look like the same song. */
    fun isSameTrack(
        snapshotTitle: String,
        snapshotArtist: String,
        trackTitle: String,
        trackArtist: String = "",
    ): Boolean {
        val snapBlob = "$snapshotTitle $snapshotArtist"
        val snapNormTitle = normalizeTitle(snapshotTitle, snapshotArtist)
        val snapNormArtist = normalizeArtist(snapshotArtist)
        val trNormTitle = normalizeTitle(trackTitle, trackArtist)
        val trNormArtist = normalizeArtist(trackArtist)
        if (trNormTitle.isEmpty() || snapBlob.isBlank()) return false

        // Catalogue titles can be "Coldplay - Yellow"; try the segment forms too.
        val trackCandidates = linkedSetOf(trNormTitle)
        for (part in trackTitle.split(Regex("\\s+[-–—]\\s+"))) {
            val n = normalizeTitle(part)
            if (n.length >= 2) trackCandidates.add(n)
        }

        val snapCandidates = linkedSetOf(snapNormTitle)
        snapCandidates.add(normalizeTitle(snapshotTitle.replace(bracketContentRegex, " "), snapshotArtist))
        for (part in (snapshotTitle + " · " + snapshotArtist).split(Regex("[·•|/]|\\s+[-–—]\\s+"))) {
            val cleaned = normalizeTitle(part)
            if (cleaned.length >= 3 && !cleaned.contains("espresso") && !cleaned.contains("اسپرسو")) {
                snapCandidates.add(cleaned)
            }
        }
        for (w in fold("$snapshotTitle $snapshotArtist").split(' ')) {
            if (w.length >= 4 && w != "espresso" && w != "اسپرسو" && w != "انگلیش" && w != "english") {
                snapCandidates.add(w)
            }
        }
        snapCandidates.remove("")

        val bestTitleScore = trackCandidates.maxOf { tc ->
            snapCandidates.maxOf { sc ->
                val s = similarity(sc, tc)
                if (sc == tc) 1.0 else s
            }
        }
        if (bestTitleScore < 0.72) return false
        if (trNormArtist.isNotEmpty() && snapNormArtist.isNotEmpty()) {
            val artistSim = similarity(snapNormArtist, trNormArtist)
            val embeddedArtist = trackCandidates.any { tc -> snapBlob.lowercase().contains(tc) } &&
                fold(snapBlob).contains(fold(trNormArtist).take(6).ifEmpty { "~~~" })
            if (artistSim < 0.55 && bestTitleScore < 0.88 && !embeddedArtist) return false
        }
        return true
    }
}
