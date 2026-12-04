package ir.esmail.espresso.data

/**
 * Pure merge rules for importing a backup. Kept free of Android/Room so they are unit-tested on the
 * JVM; [UserRepository.importSnapshot] applies them row by row.
 *
 * Principles: never lose a completion, never lose a later review, never add the same day's
 * listening twice, never overwrite a setting the device already has.
 */
object BackupMerge {

    fun progress(current: ProgressEntity?, incoming: ProgressEntity): ProgressEntity? {
        if (current == null) return incoming
        val merged = current.copy(
            // A finished lesson on the backup wins over a half-finished one here; otherwise keep the
            // furthest position seen on either device.
            positionMs = if (incoming.completed && !current.completed) incoming.positionMs
            else maxOf(current.positionMs, incoming.positionMs),
            durationMs = if (current.durationMs > 0) current.durationMs else incoming.durationMs,
            completed = current.completed || incoming.completed,
            updatedAt = maxOf(current.updatedAt, incoming.updatedAt),
        )
        return if (merged == current) null else merged
    }

    fun word(current: SavedWordEntity?, incoming: SavedWordEntity): Pair<SavedWordEntity, Boolean>? {
        // returns (row to write, isNew); null when nothing changes
        if (current == null) return incoming.copy(id = 0) to true
        val later = incoming.lastReviewAt > current.lastReviewAt
        val merged = current.copy(
            meaning = if (current.meaning.isBlank() || current.meaning == "—") incoming.meaning else current.meaning,
            definition = current.definition.ifBlank { incoming.definition },
            example = current.example.ifBlank { incoming.example },
            ipa = current.ipa.ifBlank { incoming.ipa },
            // The more recent review decides the box / due date; review counts are a max, never a sum
            // (summing would make a card look more practised than it is).
            box = if (later) incoming.box else current.box,
            dueAt = if (later) incoming.dueAt else current.dueAt,
            reviews = maxOf(current.reviews, incoming.reviews),
            lastReviewAt = maxOf(current.lastReviewAt, incoming.lastReviewAt),
            mastered = current.mastered || incoming.mastered,
        )
        return if (merged == current) null else merged to false
    }

    fun phrase(current: SavedPhraseEntity?, incoming: SavedPhraseEntity): Pair<SavedPhraseEntity, Boolean>? {
        if (current == null) return incoming.copy(id = 0) to true
        val later = incoming.lastReviewAt > current.lastReviewAt
        val merged = current.copy(
            fa = if (current.fa.isBlank()) incoming.fa else current.fa,
            note = current.note.ifBlank { incoming.note },
            box = if (later) incoming.box else current.box,
            dueAt = if (later) incoming.dueAt else current.dueAt,
            reviews = maxOf(current.reviews, incoming.reviews),
            lastReviewAt = maxOf(current.lastReviewAt, incoming.lastReviewAt),
            mastered = current.mastered || incoming.mastered,
        )
        return if (merged == current) null else merged to false
    }

    /** Same day on two devices is not additive: keep the larger, listening is not "double". */
    fun daily(current: DailyListenEntity?, incoming: DailyListenEntity): DailyListenEntity? =
        if (current == null || incoming.millis > current.millis) incoming else null

    /** Quizzes / attempts / reviews are appended unless one with the same timestamp exists. */
    fun <T> isNew(timestamp: Long, existing: Set<Long>): Boolean = timestamp !in existing
}
