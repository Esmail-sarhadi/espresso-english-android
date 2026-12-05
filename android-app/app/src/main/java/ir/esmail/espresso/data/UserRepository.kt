package ir.esmail.espresso.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/**
 * Single writer for everything the learner creates. The UI never touches the DAO directly so
 * every rule (spaced repetition, streak bookkeeping, de-duplication of saved words) lives here.
 */
class UserRepository(
    private val dao: AppDao,
    private val activity: ActivityDao,
    private val appVersion: String,
) {

    val progress: Flow<Map<String, ProgressEntity>> =
        dao.progressFlow().map { list -> list.associateBy { it.episodeId } }

    val words: Flow<List<SavedWordEntity>> = dao.wordsFlow()

    val quizzes: Flow<List<QuizResultEntity>> = dao.quizFlow()

    val daily: Flow<List<DailyListenEntity>> = dao.dailyFlow()

    val settings: Flow<AppSettings> = dao.settingsFlow().map { AppSettings.from(it) }

    val phrases: Flow<List<SavedPhraseEntity>> = dao.phrasesFlow()

    val favorites: Flow<List<FavoriteEntity>> = dao.favoritesFlow()

    val attempts: Flow<List<PronunciationAttemptEntity>> = dao.attemptsFlow()

    /** Every Leitner rating, newest first; feeds the Stats "reviews today" tile. */
    val reviewLogs: Flow<List<ReviewLogEntity>> = activity.recentReviewLogsFlow(500)

    val stats: Flow<LearnerStats> = combine(
        words, phrases, favorites, attempts, daily, quizzes, progress, settings, reviewLogs,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val words = values[0] as List<SavedWordEntity>
        @Suppress("UNCHECKED_CAST")
        val phrases = values[1] as List<SavedPhraseEntity>
        @Suppress("UNCHECKED_CAST")
        val favorites = values[2] as List<FavoriteEntity>
        @Suppress("UNCHECKED_CAST")
        val attempts = values[3] as List<PronunciationAttemptEntity>
        @Suppress("UNCHECKED_CAST")
        val daily = values[4] as List<DailyListenEntity>
        @Suppress("UNCHECKED_CAST")
        val quizzes = values[5] as List<QuizResultEntity>
        @Suppress("UNCHECKED_CAST")
        val progress = values[6] as Map<String, ProgressEntity>
        @Suppress("UNCHECKED_CAST")
        val settings = values[7] as AppSettings
        @Suppress("UNCHECKED_CAST")
        val reviews = values[8] as List<ReviewLogEntity>

        val now = System.currentTimeMillis()
        val zone = java.time.ZoneId.systemDefault()
        val finished = progress.values.count { it.completed }
        val average = if (quizzes.isEmpty()) {
            0
        } else {
            quizzes.sumOf { if (it.total == 0) 0 else (it.score * 100) / it.total } / quizzes.size
        }
        val today = Dates.dayKey(now, zone)
        val minutesToday = (daily.firstOrNull { it.day == today }?.millis ?: 0L) / 60_000L
        val startOfToday = Dates.startOfDay(Dates.today(zone), zone)
        LearnerStats(
            wordsSaved = words.size,
            wordsMastered = words.count { it.mastered },
            wordsDue = words.count { !it.mastered && it.dueAt <= now },
            minutesListened = (daily.sumOf { it.millis } / 60_000L).toInt(),
            streakDays = Dates.streak(daily, zone = zone),
            lessonsFinished = finished,
            quizzesTaken = quizzes.size,
            averageScore = average,
            phrasesSaved = phrases.size,
            phrasesMastered = phrases.count { it.mastered },
            phrasesDue = phrases.count { !it.mastered && it.dueAt <= now },
            favorites = favorites.size,
            speakingAttempts = attempts.size,
            averageSpeakingScore = if (attempts.isEmpty()) 0 else attempts.sumOf { it.score } / attempts.size,
            todayMinutes = minutesToday.toInt(),
            goalMinutes = settings.dailyGoalMinutes,
            reviewsToday = reviews.count { it.reviewedAt >= startOfToday },
        )
    }

    suspend fun progressOf(episodeId: String): ProgressEntity? = dao.progressOf(episodeId)

    suspend fun saveProgress(episodeId: String, positionMs: Long, durationMs: Long, listenedDeltaMs: Long) {
        if (durationMs <= 0L) return
        val now = System.currentTimeMillis()
        val position = positionMs.coerceIn(0L, durationMs)
        val previous = dao.progressOf(episodeId)
        // Completion is STICKY: replaying a finished lesson from the start must never erase it.
        // Resume position is kept at the furthest point reached so replaying does not reset the
        // learner to zero — except when they explicitly resume mid-way (handled by the player).
        val reachedEnd = position >= durationMs - 2_000L
        val completed = (previous?.completed == true) || reachedEnd
        val storedPosition = if (completed && previous?.completed == true && position < (previous.positionMs / 2)) {
            // A finished lesson replayed from the start: remember where they actually are so
            // "continue" opens at that spot rather than at the end marker.
            position
        } else {
            maxOf(position, previous?.positionMs ?: 0L)
        }
        dao.putProgress(
            ProgressEntity(
                episodeId = episodeId,
                positionMs = storedPosition,
                durationMs = durationMs,
                completed = completed,
                updatedAt = now,
            ),
        )
        // Accumulate every positive delta (the player reports ~50 ms ticks). A threshold here
        // used to discard all of them, which is why daily minutes and the streak stayed at 0.
        if (listenedDeltaMs > 0L) {
            val day = Dates.dayKey(now)
            val existing = dao.dayOf(day)
            dao.putDay(DailyListenEntity(day, (existing?.millis ?: 0L) + listenedDeltaMs))
        }
    }

    /** @return true when the word is now in the notebook. */
    suspend fun toggleWord(meaning: WordMeaning, episode: Episode?): Boolean {
        val key = WordForm.normalize(meaning.term)
        if (key.isEmpty()) return false
        val existing = dao.wordByKey(key)
        if (existing != null) {
            dao.deleteWord(existing)
            return false
        }
        val now = System.currentTimeMillis()
        dao.insertWord(
            SavedWordEntity(
                term = meaning.term,
                normalized = key,
                meaning = meaning.fa,
                ipa = meaning.ipa,
                partOfSpeech = meaning.pos,
                definition = meaning.en,
                example = meaning.example,
                episodeId = episode?.id,
                episodeTitle = episode?.titleFa?.ifBlank { episode.title },
                createdAt = now,
                box = 0,
                dueAt = now,
            ),
        )
        return true
    }

    suspend fun isSaved(term: String): Boolean = dao.wordByKey(WordForm.normalize(term)) != null

    suspend fun deleteWord(word: SavedWordEntity) = dao.deleteWord(word)

    /** Updates a saved word's meaning in place (the notebook "edit meaning" action). */
    suspend fun editWordMeaning(word: SavedWordEntity, meaning: String) {
        val trimmed = meaning.trim()
        if (trimmed.isEmpty() || trimmed == word.meaning) return
        dao.updateWord(word.copy(meaning = trimmed))
    }

    suspend fun rate(word: SavedWordEntity, rating: Rating): SavedWordEntity {
        val now = System.currentTimeMillis()
        val (box, dueAt) = Srs.nextDue(word.box, rating, now)
        val reviews = word.reviews + 1
        val updated = word.copy(
            box = box,
            dueAt = dueAt,
            reviews = reviews,
            lastReviewAt = now,
            mastered = box >= Srs.MASTERED_BOX && reviews >= 3,
        )
        dao.updateWord(updated)
        activity.insertReviewLog(
            ReviewLogEntity(
                kind = KIND_WORD,
                term = word.term,
                termNormalized = word.normalized,
                rating = rating.name,
                boxBefore = word.box,
                boxAfter = box,
                reviewedAt = now,
            ),
        )
        return updated
    }

    /** Due words for today's session, weakest/most-overdue first, capped by [Srs.DAILY_LIMIT]. */
    suspend fun dueWords(limit: Int = Srs.DAILY_LIMIT): List<SavedWordEntity> {
        val due = dao.dueWords(System.currentTimeMillis(), 500)
        return Srs.planSession(due, { it.box }, { it.dueAt }, limit)
    }

    suspend fun recordQuiz(episode: Episode, score: Int, total: Int, answers: List<QuizAnswerEntity> = emptyList()) {
        val now = System.currentTimeMillis()
        val resultId = dao.insertQuiz(
            QuizResultEntity(
                episodeId = episode.id,
                episodeTitle = episode.titleFa.ifBlank { episode.title },
                score = score,
                total = total,
                takenAt = now,
            ),
        )
        answers.forEach { activity.insertQuizAnswer(it.copy(quizResultId = resultId, episodeId = episode.id, answeredAt = now)) }
    }

    suspend fun setTheme(mode: ThemeMode) = dao.putSetting(SettingEntity(AppSettings.KEY_THEME, mode.name))

    suspend fun setFontScale(scale: Float) =
        dao.putSetting(SettingEntity(AppSettings.KEY_FONT, scale.toString()))

    suspend fun setSpeed(speed: Float) =
        dao.putSetting(SettingEntity(AppSettings.KEY_SPEED, speed.toString()))

    suspend fun setAutoPlayNext(enabled: Boolean) =
        dao.putSetting(SettingEntity(AppSettings.KEY_AUTOPLAY, if (enabled) "1" else "0"))

    suspend fun setAutoScroll(enabled: Boolean) =
        dao.putSetting(SettingEntity(AppSettings.KEY_AUTOSCROLL, if (enabled) "1" else "0"))

    suspend fun setSoundEffects(enabled: Boolean) =
        dao.putSetting(SettingEntity(AppSettings.KEY_SOUND, if (enabled) "1" else "0"))

    suspend fun setPersonalisation(cefr: String, accent: String, topics: String) {
        dao.putSetting(SettingEntity(AppSettings.KEY_CEFR, cefr))
        dao.putSetting(SettingEntity(AppSettings.KEY_ACCENT, accent))
        dao.putSetting(SettingEntity(AppSettings.KEY_TOPICS, topics))
    }

    suspend fun setAccent(accent: String) = dao.putSetting(SettingEntity(AppSettings.KEY_ACCENT, accent))

    suspend fun setReminderTime(time: String) {
        val value = time.takeIf { AppSettings.isValidReminderTime(it) }.orEmpty()
        dao.putSetting(SettingEntity(AppSettings.KEY_REMINDER, value))
    }

    suspend fun setConversationsDone(count: Int) {
        dao.putSetting(SettingEntity(AppSettings.KEY_CONVERSATIONS_DONE, count.coerceIn(0, 100_000).toString()))
    }

    // ---- phrases --------------------------------------------------------------------------

    /** @return true when the phrase is now saved. */
    suspend fun togglePhrase(phrase: PhraseItem, episode: Episode?): Boolean {
        val key = WordForm.normalize(phrase.en)
        if (key.isEmpty()) return false
        val existing = dao.phraseByKey(key)
        if (existing != null) {
            dao.deletePhrase(existing)
            return false
        }
        val now = System.currentTimeMillis()
        dao.insertPhrase(
            SavedPhraseEntity(
                en = phrase.en,
                normalized = key,
                fa = phrase.fa,
                note = phrase.note,
                episodeId = episode?.id,
                episodeTitle = episode?.titleFa?.ifBlank { episode.title },
                createdAt = now,
                dueAt = now,
            ),
        )
        return true
    }

    suspend fun isPhraseSaved(en: String): Boolean = dao.phraseByKey(WordForm.normalize(en)) != null

    suspend fun deletePhrase(phrase: SavedPhraseEntity) = dao.deletePhrase(phrase)

    suspend fun editPhraseMeaning(phrase: SavedPhraseEntity, meaning: String) {
        val trimmed = meaning.trim()
        if (trimmed.isEmpty() || trimmed == phrase.fa) return
        dao.updatePhrase(phrase.copy(fa = trimmed))
    }

    suspend fun ratePhrase(phrase: SavedPhraseEntity, rating: Rating): SavedPhraseEntity {
        val now = System.currentTimeMillis()
        val (box, dueAt) = Srs.nextDue(phrase.box, rating, now)
        val reviews = phrase.reviews + 1
        val updated = phrase.copy(
            box = box,
            dueAt = dueAt,
            reviews = reviews,
            lastReviewAt = now,
            mastered = box >= Srs.MASTERED_BOX && reviews >= 3,
        )
        dao.updatePhrase(updated)
        activity.insertReviewLog(
            ReviewLogEntity(
                kind = KIND_PHRASE,
                term = phrase.en,
                termNormalized = phrase.normalized,
                rating = rating.name,
                boxBefore = phrase.box,
                boxAfter = box,
                reviewedAt = now,
            ),
        )
        return updated
    }

    suspend fun duePhrases(limit: Int = Srs.DAILY_LIMIT): List<SavedPhraseEntity> {
        val due = dao.duePhrases(System.currentTimeMillis(), 500)
        return Srs.planSession(due, { it.box }, { it.dueAt }, limit)
    }

    // ---- favourites -----------------------------------------------------------------------

    /** @return true when the lesson is now a favourite. */
    suspend fun toggleFavorite(episodeId: String): Boolean {
        if (dao.favoriteOf(episodeId) != null) {
            dao.removeFavorite(episodeId)
            return false
        }
        dao.putFavorite(FavoriteEntity(episodeId, System.currentTimeMillis()))
        return true
    }

    suspend fun isFavorite(episodeId: String): Boolean = dao.favoriteOf(episodeId) != null

    // ---- speaking -------------------------------------------------------------------------

    suspend fun recordAttempt(target: String, recognized: String, score: Int) {
        dao.insertAttempt(
            PronunciationAttemptEntity(
                target = target,
                recognized = recognized,
                score = score.coerceIn(0, 100),
                createdAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun setDailyGoal(minutes: Int) =
        dao.putSetting(SettingEntity(AppSettings.KEY_DAILY_GOAL, minutes.coerceIn(1, 240).toString()))

    suspend fun setNaturalVoice(enabled: Boolean) =
        dao.putSetting(SettingEntity(AppSettings.KEY_NATURAL_VOICE, if (enabled) "1" else "0"))

    /** Snapshot of every learner-created record, serialised for the export/share feature. */
    suspend fun exportSnapshot(): String {
        val snapshot = DataSnapshot(
            schemaVersion = DataSnapshot.SCHEMA_VERSION,
            exportedAt = System.currentTimeMillis(),
            appVersion = appVersion,
            progress = dao.allProgress(),
            words = dao.allWords(),
            phrases = dao.allPhrases(),
            quizzes = dao.allQuizzes(),
            days = dao.allDays(),
            favorites = dao.allFavorites(),
            attempts = dao.allAttempts(),
            settings = dao.allSettings(),
            quizAnswers = activity.allAnswers(),
            reviewLogs = activity.allReviewLogs(),
            listenSessions = activity.allListenSessions(),
        )
        return kotlinx.serialization.json.Json { prettyPrint = true }
            .encodeToString(DataSnapshot.serializer(), snapshot)
    }

    /**
     * Merges a backup into this device. Never a blind overwrite:
     *  - progress: keep the higher position / the `completed` flag / the later `updatedAt`
     *  - words & phrases: union; an existing entry keeps its identity but takes the better box
     *    and the later review, and a missing meaning is filled in
     *  - quizzes / answers / attempts / review logs: appended, duplicates by timestamp skipped
     *  - daily listening: max per day (the same day on two devices is not additive)
     *  - settings: only keys absent on this device are taken
     *
     * @return a human readable summary (Persian) for the UI.
     */
    suspend fun importSnapshot(json: String): ImportSummary {
        val incoming = runCatching {
            kotlinx.serialization.json.Json { ignoreUnknownKeys = true; isLenient = true }
                .decodeFromString(DataSnapshot.serializer(), json)
        }.getOrElse { throw IllegalArgumentException("فایل پشتیبان معتبر نیست (${it.message?.take(60) ?: "خطای خواندن"}).") }
        if (incoming.schemaVersion > DataSnapshot.SCHEMA_VERSION) {
            throw IllegalArgumentException("این پشتیبان از نسخهٔ جدیدتر برنامه ساخته شده است؛ اول برنامه را به‌روزرسانی کن.")
        }

        var progressMerged = 0
        for (p in incoming.progress) {
            val merged = BackupMerge.progress(dao.progressOf(p.episodeId), p)
            if (merged != null) { dao.putProgress(merged); progressMerged++ }
        }

        var wordsAdded = 0
        var wordsImproved = 0
        for (w in incoming.words) {
            val result = BackupMerge.word(dao.wordByKey(w.normalized), w) ?: continue
            if (result.second) { dao.insertWord(result.first); wordsAdded++ }
            else { dao.updateWord(result.first); wordsImproved++ }
        }

        var phrasesAdded = 0
        for (ph in incoming.phrases) {
            val result = BackupMerge.phrase(dao.phraseByKey(ph.normalized), ph) ?: continue
            if (result.second) { dao.insertPhrase(result.first); phrasesAdded++ } else dao.updatePhrase(result.first)
        }

        val existingQuizTimes = dao.allQuizzes().map { it.takenAt }.toHashSet()
        var quizzesAdded = 0
        for (q in incoming.quizzes) {
            if (!BackupMerge.isNew<Long>(q.takenAt, existingQuizTimes)) continue
            val newId = dao.insertQuiz(q.copy(id = 0))
            incoming.quizAnswers.filter { it.quizResultId == q.id }
                .forEach { activity.insertQuizAnswer(it.copy(id = 0, quizResultId = newId)) }
            quizzesAdded++
        }

        val existingAttemptTimes = dao.allAttempts().map { it.createdAt }.toHashSet()
        var attemptsAdded = 0
        for (a in incoming.attempts) {
            if (!BackupMerge.isNew<Long>(a.createdAt, existingAttemptTimes)) continue
            dao.insertAttempt(a.copy(id = 0)); attemptsAdded++
        }

        val existingReviewTimes = activity.allReviewLogs().map { it.kind to it.reviewedAt }.toHashSet()
        var reviewsAdded = 0
        for (r in incoming.reviewLogs) {
            if ((r.kind to r.reviewedAt) in existingReviewTimes) continue
            activity.insertReviewLog(r.copy(id = 0)); reviewsAdded++
        }

        for (d in incoming.days) {
            val merged = BackupMerge.daily(dao.dayOf(d.day), d)
            if (merged != null) dao.putDay(merged)
        }

        val existingFavs = dao.allFavorites().map { it.episodeId }.toHashSet()
        for (f in incoming.favorites) if (f.episodeId !in existingFavs) dao.putFavorite(f)

        val existingSettings = dao.allSettings().map { it.key }.toHashSet()
        for (s in incoming.settings) if (s.key !in existingSettings) dao.putSetting(s)

        return ImportSummary(
            progress = progressMerged, wordsAdded = wordsAdded, wordsImproved = wordsImproved,
            phrasesAdded = phrasesAdded, quizzes = quizzesAdded, attempts = attemptsAdded, reviews = reviewsAdded,
        )
    }

    data class ImportSummary(
        val progress: Int, val wordsAdded: Int, val wordsImproved: Int, val phrasesAdded: Int,
        val quizzes: Int, val attempts: Int, val reviews: Int,
    ) {
        val totalWords: Int get() = wordsAdded + wordsImproved
    }

    suspend fun clearLearningData() {
        dao.clearWords()
        dao.clearPhrases()
        dao.clearQuizzes()
        dao.clearProgress()
        dao.clearDays()
        dao.clearFavorites()
        dao.clearAttempts()
        activity.clearAnswers()
        activity.clearReviewLogs()
        activity.clearListenSessions()
    }

    companion object {
        const val KIND_WORD = "word"
        const val KIND_PHRASE = "phrase"
    }
}
