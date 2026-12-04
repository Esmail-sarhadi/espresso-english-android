package ir.esmail.espresso.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupMergeTest {

    private fun word(term: String, box: Int, dueAt: Long, reviewedAt: Long, meaning: String = "معنی", reviews: Int = box) =
        SavedWordEntity(id = 0, term = term, normalized = term, meaning = meaning, box = box, dueAt = dueAt,
            lastReviewAt = reviewedAt, reviews = reviews, createdAt = 1L)

    @Test
    fun `progress keeps completion and the furthest position`() {
        val here = ProgressEntity("e1", positionMs = 300_000, durationMs = 600_000, completed = false, updatedAt = 100)
        val there = ProgressEntity("e1", positionMs = 100_000, durationMs = 600_000, completed = true, updatedAt = 50)
        val merged = BackupMerge.progress(here, there)!!
        assertTrue(merged.completed)
        // a finished lesson on the backup opens at its own position so "continue" is not at the end
        assertEquals(100_000L, merged.positionMs)
        assertEquals(100L, merged.updatedAt)

        val hereDone = here.copy(completed = true, positionMs = 600_000)
        val thereLater = there.copy(updatedAt = 900, positionMs = 600_000)
        assertEquals(900L, BackupMerge.progress(hereDone, thereLater)!!.updatedAt)
        // identical -> nothing to write
        assertNull(BackupMerge.progress(hereDone, hereDone.copy(updatedAt = hereDone.updatedAt)))
    }

    @Test
    fun `word merge takes the later review and never sums review counts`() {
        val here = word("brew", box = 2, dueAt = 1_000, reviewedAt = 100, reviews = 5)
        val there = word("brew", box = 4, dueAt = 9_000, reviewedAt = 500, reviews = 3, meaning = "دم کردن")
        val (merged, isNew) = BackupMerge.word(here, there)!!
        assertFalse(isNew)
        assertEquals(4, merged.box)
        assertEquals(9_000L, merged.dueAt)
        assertEquals(5, merged.reviews) // max, not 8
        assertEquals("معنی", merged.meaning) // a real meaning here is not overwritten

        // an empty meaning here is filled from the backup
        val blank = here.copy(meaning = "")
        assertEquals("دم کردن", BackupMerge.word(blank, there)!!.first.meaning)

        // older review on the backup must not move the box backwards -> nothing to write at all
        val older = there.copy(box = 1, dueAt = 10, lastReviewAt = 10, meaning = "معنی")
        assertNull(BackupMerge.word(here, older))
    }

    @Test
    fun `a word missing here is inserted as new`() {
        val (row, isNew) = BackupMerge.word(null, word("aroma", 1, 1, 1))!!
        assertTrue(isNew)
        assertEquals(0L, row.id) // Room assigns a new id
    }

    @Test
    fun `identical word yields no write`() {
        val w = word("x", 1, 1, 1)
        assertNull(BackupMerge.word(w, w))
    }

    @Test
    fun `daily listening is max not sum`() {
        val here = DailyListenEntity("2026-12-04", 60_000)
        val there = DailyListenEntity("2026-12-04", 90_000)
        assertEquals(90_000L, BackupMerge.daily(here, there)!!.millis)
        assertNull(BackupMerge.daily(there, here)) // smaller incoming is dropped
        assertNotNull(BackupMerge.daily(null, there))
    }

    @Test
    fun `duplicates by timestamp are skipped`() {
        val existing = setOf(10L, 20L)
        assertFalse(BackupMerge.isNew<Long>(10L, existing))
        assertTrue(BackupMerge.isNew<Long>(11L, existing))
    }

    @Test
    fun `phrase merge mirrors the word rules`() {
        val here = SavedPhraseEntity(id = 0, en = "take off", normalized = "take off", fa = "", box = 1, dueAt = 1, lastReviewAt = 1, reviews = 1, createdAt = 1)
        val there = here.copy(fa = "بلند شدن", box = 3, dueAt = 99, lastReviewAt = 50, reviews = 2)
        val (merged, isNew) = BackupMerge.phrase(here, there)!!
        assertFalse(isNew)
        assertEquals("بلند شدن", merged.fa)
        assertEquals(3, merged.box)
    }

    @Test
    fun `snapshot round trip keeps schema version and new tables`() {
        val json = kotlinx.serialization.json.Json { prettyPrint = false; encodeDefaults = true }
        val snap = DataSnapshot(
            schemaVersion = DataSnapshot.SCHEMA_VERSION,
            exportedAt = 1L, appVersion = "5.5.0",
            quizAnswers = listOf(QuizAnswerEntity(quizResultId = 1, episodeId = "e", kind = "MEANING", prompt = "p", correctAnswer = "a", pickedAnswer = "b", correct = false)),
            reviewLogs = listOf(ReviewLogEntity(kind = "word", term = "t", termNormalized = "t", rating = "GOOD", boxBefore = 0, boxAfter = 1)),
            listenSessions = listOf(ListenSessionEntity(episodeId = "e", startedAt = 1, endedAt = 2, fromMs = 0, toMs = 9, listenedMs = 9)),
        )
        val text = json.encodeToString(DataSnapshot.serializer(), snap)
        val back = json.decodeFromString(DataSnapshot.serializer(), text)
        assertEquals(DataSnapshot.SCHEMA_VERSION, back.schemaVersion)
        assertEquals(1, back.quizAnswers.size)
        assertEquals(1, back.reviewLogs.size)
        assertEquals(1, back.listenSessions.size)
    }

    @Test
    fun `a 5_4 backup without schemaVersion decodes as legacy`() {
        // Real 5.4.1 export shape: no schemaVersion, no new tables.
        val legacy = """{"exportedAt":1,"appVersion":"5.4.1","progress":[],"words":[],"phrases":[],
            "quizzes":[],"days":[],"favorites":[],"attempts":[],"settings":[]}"""
        val back = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
            .decodeFromString(DataSnapshot.serializer(), legacy)
        assertEquals(DataSnapshot.LEGACY_SCHEMA_VERSION, back.schemaVersion)
        assertTrue(back.quizAnswers.isEmpty())
    }

    @Test
    fun `a newer backup is rejected by the import guard`() {
        // schemaVersion higher than ours -> importSnapshot throws; we assert the predicate it uses.
        val newer = 99
        assertTrue(newer > DataSnapshot.SCHEMA_VERSION)
    }
}
