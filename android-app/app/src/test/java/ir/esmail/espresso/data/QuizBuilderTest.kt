package ir.esmail.espresso.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuizBuilderTest {

    private val episode = Episode(
        id = "t-1", title = "T", category = "vocabulary", level = "intermediate", duration = 60.0,
        accent = "gb",
        segments = listOf(
            Segment(id = "s1", start = 0.0, end = 3.0, text = "She decided to take up a new hobby this year.", fa = "او تصمیم گرفت امسال سرگرمی تازه‌ای شروع کند."),
            Segment(id = "s2", start = 3.0, end = 6.0, text = "He was so tired that he put off the meeting until tomorrow.", fa = "او آن‌قدر خسته بود که جلسه را به فردا انداخت."),
            Segment(id = "s3", start = 6.0, end = 9.0, text = "They get along well with their neighbours despite the noise.", fa = "آن‌ها با وجود سر و صدا با همسایه‌ها خوب کنار می‌آیند."),
            Segment(id = "s4", start = 9.0, end = 12.0, text = "I will look into the problem as soon as I have time.", fa = "تا وقتی وقت پیدا کنم مشکل را بررسی می‌کنم."),
        ),
        vocab = (1..8).map { i ->
            VocabItem(
                term = listOf("take up", "put off", "get along", "look into", "hobby", "tired", "meeting", "noise")[i - 1],
                fa = listOf("شروع کردن", "انداختن", "کنار آمدن", "بررسی کردن", "سرگرمی", "خسته", "جلسه", "سر و صدا")[i - 1],
                ipa = "/t${i}/", pos = "verb", en = "def $i", example = "ex $i",
            )
        },
        phrases = emptyList(),
    )

    @Test
    fun `every question has a rule-based explanation and unique options`() {
        val qs = QuizBuilder.build(episode, emptyMap(), 14)
        assertTrue("expected questions, got ${qs.size}", qs.size >= 6)
        for (q in qs) {
            assertTrue("explanation blank for ${q.kind}", q.explanation.isNotBlank())
            assertEquals("options must be unique: ${q.options}", q.options.size, q.options.toSet().size)
            assertEquals(4, q.options.size)
            assertTrue(q.correctIndex in q.options.indices)
            // a wrong pick must be explained too
            if (q.kind != QuizKind.CLOZE) assertTrue(q.whyWrong.isNotBlank())
        }
    }

    @Test
    fun `cloze explanation quotes the sentence translation`() {
        val cloze = QuizBuilder.build(episode, emptyMap(), 14).first { it.kind == QuizKind.CLOZE }
        assertTrue(cloze.explanation.contains("یعنی"))
        assertTrue(cloze.whyWrong.contains("معنای دیگری"))
        assertTrue(cloze.prompt.contains("____"))
    }

    @Test
    fun `a new seed produces a different order and a different pick`() {
        val a = QuizBuilder.build(episode, emptyMap(), 14, seed = 1L)
        val b = QuizBuilder.build(episode, emptyMap(), 14, seed = 1L + 7919L)
        assertEquals(a, QuizBuilder.build(episode, emptyMap(), 14, seed = 1L)) // deterministic
        assertNotEquals(a.map { it.prompt }, b.map { it.prompt })
    }

    @Test
    fun `pronunciation questions only when IPA exists`() {
        val withIpa = QuizBuilder.build(episode, emptyMap(), 14).count { it.kind == QuizKind.PRONUNCIATION }
        assertTrue(withIpa > 0)
        val noIpa = episode.copy(vocab = episode.vocab.map { it.copy(ipa = "") })
        assertEquals(0, QuizBuilder.build(noIpa, emptyMap(), 14).count { it.kind == QuizKind.PRONUNCIATION })
    }

    @Test
    fun `too little material yields no quiz`() {
        val tiny = episode.copy(vocab = episode.vocab.take(2), segments = episode.segments.take(1))
        assertTrue(QuizBuilder.build(tiny, emptyMap(), 14).isEmpty())
    }
}
