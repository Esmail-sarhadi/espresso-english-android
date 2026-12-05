package ir.esmail.espresso.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PronunciationScorerTest {

    @Test
    fun `identical sentence scores 100`() {
        val s = PronunciationScorer.score("Can I have a latte, please?", "Can I have a latte, please?")
        assertEquals(100, s.overall)
        assertEquals(6, s.correctCount)
    }

    @Test
    fun `contractions match their expanded form`() {
        val s = PronunciationScorer.score("I'd like a medium", "I would like a medium")
        assertEquals(100, s.overall)
        // and the other direction: a contracted answer to an expanded target
        assertEquals(100, PronunciationScorer.score("I would like a medium", "I'd like a medium").overall)
        assertEquals(100, PronunciationScorer.score("We'll see", "we will see").overall)
    }

    @Test
    fun `one wrong word is reported and does not sink the score`() {
        val s = PronunciationScorer.score("For three nights, until Friday", "For three nights, until Friday")
        assertEquals(100, s.overall)
        val wrong = PronunciationScorer.score("For three nights, until Friday", "For free nights, until Friday")
        assertTrue(wrong.overall < 100)
        assertTrue(wrong.words.any { !it.correct && it.word == "three" })
    }

    @Test
    fun `insertions and deletions do not shift every later word`() {
        val s = PronunciationScorer.score("Regular milk, please", "Um regular milk please thanks")
        assertTrue("got ${s.overall}", s.overall >= 75)
        assertEquals(3, s.correctCount)
    }

    @Test
    fun `fillers are dropped but real words kept`() {
        val s = PronunciationScorer.score("Regular milk, please", "Um, regular milk please, thanks")
        assertTrue("got ${s.overall}", s.overall >= 75)
        // "like" is a real word here and must count
        assertEquals(100, PronunciationScorer.score("I like tea", "I like tea").overall)
    }

    @Test
    fun `empty recognition is zero`() {
        assertEquals(0, PronunciationScorer.score("hello there", "").overall)
    }
}
