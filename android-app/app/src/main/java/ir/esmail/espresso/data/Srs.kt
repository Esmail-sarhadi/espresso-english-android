package ir.esmail.espresso.data

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

/**
 * Leitner style scheduling: 0 → 1 → 3 → 7 → 16 → 35 → 70 days.
 *
 * All "day" arithmetic goes through [Dates] and the device time zone, so a due date is always a
 * wall-clock day for the learner — never an epoch bucket that shifts when the clock or the time
 * zone changes.
 */
object Srs {

    val intervalsDays = intArrayOf(0, 1, 3, 7, 16, 35, 70)

    const val MASTERED_BOX = 5

    /** Same-day re-learning steps (minutes) for the lowest boxes so a missed card comes back today. */
    private val againMinutes = intArrayOf(10, 10, 15, 20, 30, 45, 60)

    fun nextDue(box: Int, rating: Rating, now: Long, zone: ZoneId = ZoneId.systemDefault()): Pair<Int, Long> {
        val current = box.coerceIn(0, intervalsDays.lastIndex)
        val next = when (rating) {
            Rating.AGAIN -> 0
            Rating.GOOD -> (current + 1).coerceAtMost(intervalsDays.lastIndex)
            Rating.EASY -> (current + 2).coerceAtMost(intervalsDays.lastIndex)
        }
        val dueAt = when {
            next == 0 -> now + TimeUnit.MINUTES.toMillis(againMinutes[current].toLong())
            // Due exactly at the start of the day `interval` days from now, local time — derived
            // from `now`, never from the wall clock, so the result is deterministic and testable.
            else -> Dates.startOfDay(
                Instant.ofEpochMilli(now).atZone(zone).toLocalDate().plusDays(intervalsDays[next].toLong()), zone,
            )
        }
        return next to dueAt
    }

    /**
     * Orders a due queue for one session and caps it so a learner who was away for three weeks is
     * not shown 400 cards. Most overdue first, then lowest box (the weakest cards), then oldest.
     */
    fun <T> planSession(due: List<T>, box: (T) -> Int, dueAt: (T) -> Long, limit: Int = DAILY_LIMIT): List<T> {
        if (due.size <= limit) return due.sortedWith(compareBy(box).thenBy(dueAt))
        // Keep a share of the limit for the weakest cards even if they are not the most overdue.
        val weakest = due.sortedWith(compareBy(box).thenBy(dueAt)).take(limit / 2)
        val weakestKeys = weakest.toSet()
        val oldest = due.filter { it !in weakestKeys }.sortedBy(dueAt).take(limit - weakest.size)
        return (weakest + oldest).sortedWith(compareBy(box).thenBy(dueAt))
    }

    const val DAILY_LIMIT = 40
}

enum class Rating { AGAIN, GOOD, EASY }

enum class ThemeMode { SYSTEM, DARK, LIGHT }

data class AppSettings(
    val theme: ThemeMode = ThemeMode.DARK,
    val fontScale: Float = 1f,
    val speed: Float = 1f,
    val autoPlayNext: Boolean = true,
    val autoScroll: Boolean = true,
    val soundEffects: Boolean = true,
    val dailyGoalMinutes: Int = 15,
    val useNaturalVoice: Boolean = true,
    /** 5.5.0: personalisation from the onboarding tour. */
    val cefrLevel: String = "",
    val accent: String = "",
    val topics: String = "",
    /** 5.5.0: daily review reminder, "HH:mm" in device local time; blank = off. */
    val reminderTime: String = "",
    /** 5.7.0: conversation drills completed (out of the bundled 400). */
    val conversationsDone: Int = 0,
) {
    companion object {
        const val KEY_THEME = "theme"
        const val KEY_FONT = "font_scale"
        const val KEY_SPEED = "speed"
        const val KEY_AUTOPLAY = "auto_play_next"
        const val KEY_AUTOSCROLL = "auto_scroll"
        const val KEY_SOUND = "sound_effects"
        const val KEY_DAILY_GOAL = "daily_goal_minutes"
        const val KEY_NATURAL_VOICE = "natural_voice"
        const val KEY_CEFR = "cefr_level"
        const val KEY_ACCENT = "accent"
        const val KEY_TOPICS = "topics"
        const val KEY_REMINDER = "reminder_time"
        const val KEY_CONVERSATIONS_DONE = "conversations_done"

        fun from(rows: List<SettingEntity>): AppSettings {
            val map = rows.associate { it.key to it.value }
            return AppSettings(
                theme = runCatching { ThemeMode.valueOf(map[KEY_THEME] ?: "DARK") }.getOrDefault(ThemeMode.DARK),
                fontScale = map[KEY_FONT]?.toFloatOrNull()?.coerceIn(0.85f, 1.35f) ?: 1f,
                speed = map[KEY_SPEED]?.toFloatOrNull()?.coerceIn(0.5f, 1.5f) ?: 1f,
                autoPlayNext = map[KEY_AUTOPLAY]?.let { it == "1" } ?: true,
                autoScroll = map[KEY_AUTOSCROLL]?.let { it == "1" } ?: true,
                soundEffects = map[KEY_SOUND]?.let { it == "1" } ?: true,
                dailyGoalMinutes = map[KEY_DAILY_GOAL]?.toIntOrNull()?.coerceIn(1, 240) ?: 15,
                useNaturalVoice = map[KEY_NATURAL_VOICE]?.let { it == "1" } ?: true,
                cefrLevel = map[KEY_CEFR].orEmpty(),
                accent = map[KEY_ACCENT].orEmpty(),
                topics = map[KEY_TOPICS].orEmpty(),
                reminderTime = map[KEY_REMINDER]?.takeIf { isValidReminderTime(it) }.orEmpty(),
                conversationsDone = map[KEY_CONVERSATIONS_DONE]?.toIntOrNull()?.coerceIn(0, 100_000) ?: 0,
            )
        }

        /** "HH:mm" with 00..23 / 00..59. */
        fun isValidReminderTime(value: String): Boolean = Regex("^([01]\\d|2[0-3]):[0-5]\\d$").matches(value)
    }
}

data class LearnerStats(
    val wordsSaved: Int = 0,
    val wordsMastered: Int = 0,
    val wordsDue: Int = 0,
    val minutesListened: Int = 0,
    val streakDays: Int = 0,
    val lessonsFinished: Int = 0,
    val quizzesTaken: Int = 0,
    val averageScore: Int = 0,
    val phrasesSaved: Int = 0,
    val phrasesMastered: Int = 0,
    val phrasesDue: Int = 0,
    val favorites: Int = 0,
    val speakingAttempts: Int = 0,
    val averageSpeakingScore: Int = 0,
    val todayMinutes: Int = 0,
    val goalMinutes: Int = 15,
    /** 5.5.0: reviews done today (words + phrases), for the reminder copy and stats. */
    val reviewsToday: Int = 0,
)

object Dates {
    private val iso = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    fun dayKey(millis: Long = System.currentTimeMillis(), zone: ZoneId = ZoneId.systemDefault()): String =
        iso.format(Instant.ofEpochMilli(millis).atZone(zone).toLocalDate())

    fun dayKey(date: LocalDate): String = iso.format(date)

    fun parseDay(key: String): LocalDate? = runCatching { LocalDate.parse(key, iso) }.getOrNull()

    fun parseDayMillis(key: String, zone: ZoneId = ZoneId.systemDefault()): Long? =
        parseDay(key)?.atStartOfDay(zone)?.toInstant()?.toEpochMilli()

    fun prettyDay(key: String): String = parseDay(key)?.toString() ?: key

    fun today(zone: ZoneId = ZoneId.systemDefault()): LocalDate =
        Instant.now().atZone(zone).toLocalDate()

    fun startOfDay(date: LocalDate, zone: ZoneId = ZoneId.systemDefault()): Long =
        date.atStartOfDay(zone).toInstant().toEpochMilli()

    fun isSameDay(a: Long, b: Long, zone: ZoneId = ZoneId.systemDefault()): Boolean =
        dayKey(a, zone) == dayKey(b, zone)

    /** Millis until the next local HH:mm, or 0 if that moment is now-ish. */
    fun millisUntil(time: String, now: LocalDateTime): Long {
        val (h, m) = time.split(":").map { it.toInt() }
        var target = now.toLocalDate().atTime(h, m)
        if (!target.isAfter(now.plusSeconds(30))) target = target.plusDays(1)
        return java.time.Duration.between(now, target).toMillis()
    }

    /**
     * Consecutive days with at least [thresholdMs] of listening, counting back from today.
     * A day counts via [dayKey] in the device zone, so DST or a time-zone change cannot split a day.
     */
    fun streak(days: List<DailyListenEntity>, thresholdMs: Long = TimeUnit.MINUTES.toMillis(1),
               zone: ZoneId = ZoneId.systemDefault()): Int {
        val active = days.filter { it.millis >= thresholdMs }.map { it.day }.toHashSet()
        if (active.isEmpty()) return 0

        var cursor = today(zone)
        if (cursor.toString() !in active && dayKey(cursor) !in active) {
            // Today may simply not have started yet – a streak is still alive if yesterday was active.
            cursor = cursor.minusDays(1)
            if (dayKey(cursor) !in active) return 0
        }
        var streak = 0
        while (dayKey(cursor) in active) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }
}
