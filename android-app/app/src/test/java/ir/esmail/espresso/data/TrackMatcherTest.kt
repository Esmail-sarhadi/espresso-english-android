package ir.esmail.espresso.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackMatcherTest {

    private fun hit(title: String, artist: String, dur: Double = 0.0, synced: Boolean = true) = TrackHit(
        trackName = title,
        artistName = artist,
        duration = dur,
        syncedLyrics = if (synced) "[00:01.00]line" else null,
        plainLyrics = if (!synced) "line" else null,
    )

    @Test
    fun `strips official video and bitrate junk from titles`() {
        val t = "Coldplay - Yellow (Official Video) [4K] mp3 320kbps"
        val clean = TrackMatcher.cleanTitle(t, "Coldplay")
        assertTrue("clean=$clean", clean.contains("Yellow"))
        assertFalse(clean.contains("Official", ignoreCase = true))
        assertFalse(clean.contains("mp3", ignoreCase = true))
        assertFalse(clean.contains("320"))
        val norm = TrackMatcher.normalizeTitle(t, "Coldplay")
        assertEquals("yellow", norm)
    }

    @Test
    fun `folds arabic kaf and yeh plus diacritics`() {
        assertEquals(TrackMatcher.fold("کلی"), TrackMatcher.fold("كلي"))
        assertEquals(TrackMatcher.fold("پاییز"), TrackMatcher.fold("پاییز"))
        assertEquals("اصاله", TrackMatcher.fold("أَصَالَة"))
        assertEquals(TrackMatcher.fold("Siyah"), TrackMatcher.fold("siyah"))
    }

    @Test
    fun `normalizes artist topic and vevo suffixes`() {
        assertEquals("coldplay", TrackMatcher.normalizeArtist("Coldplay - Topic"))
        assertEquals("coldplay", TrackMatcher.normalizeArtist("ColdplayVEVO".replace("VEVO", " VEVO")))
        assertEquals("coldplay", TrackMatcher.normalizeArtist("ColdplayVEVO"))
    }

    @Test
    fun `search query avoids repeating artist already in title`() {
        val q = TrackMatcher.searchQuery("Coldplay - Yellow (Official Audio)", "Coldplay")
        assertEquals("coldplay yellow", TrackMatcher.fold(q))
        val q2 = TrackMatcher.searchQuery("Yellow", "Coldplay")
        assertTrue(q2.contains("Yellow"))
        assertTrue(q2.contains("Coldplay"))
    }

    @Test
    fun `query candidates degrade from specific to forgiving`() {
        val c = TrackMatcher.queryCandidates("Yellow (Official Video)", "Coldplay")
        assertTrue(c.isNotEmpty())
        assertTrue(c.size <= 5)
        assertEquals(c.distinct(), c)
        assertTrue(c.last() == "yellow")
    }

    @Test
    fun `typo query ranks the real song first`() {
        val target = "Yelow"
        val correct = hit("Yellow", "Coldplay", 269.0, synced = true)
        val unrelated = hit("Yellow Submarine Cartoon Theme", "Kids Band", 120.0, synced = true)
        val wrongArtist = hit("Yellow", "Unknown Cover Band", 269.0, synced = false)
        val scores = listOf(unrelated, wrongArtist, correct).map {
            it to TrackMatcher.scoreHit(it, target, "Coldplay", 267)
        }
        assertEquals(correct.trackName, scores.maxByOrNull { it.second }!!.first.trackName)
        assertEquals("Coldplay", scores.maxByOrNull { it.second }!!.first.artistName)
        assertTrue("top score should be high", scores.maxOf { it.second } >= 0.85)
    }

    @Test
    fun `remix and karaoke candidates are penalised against clean target`() {
        val base = TrackMatcher.scoreHit(hit("Yellow", "Coldplay", 269.0), "Yellow", "Coldplay", 269)
        val karaoke = TrackMatcher.scoreHit(hit("Yellow (Karaoke Version)", "Coldplay Karaoke", 269.0), "Yellow", "Coldplay", 269)
        val remix = TrackMatcher.scoreHit(hit("Yellow - Remix", "Coldplay", 269.0), "Yellow", "Coldplay", 269)
        assertTrue(base > karaoke + 0.15)
        assertTrue(base > remix + 0.05)
    }

    @Test
    fun `remastered dash suffix still matches base title`() {
        assertTrue(TrackMatcher.isSameTrack("Yellow", "Coldplay", "Yellow - Remastered 2021", "Coldplay"))
        assertTrue(TrackMatcher.isSameTrack("Yellow (Live in Buenos Aires)", "Coldplay", "Yellow", "Coldplay"))
        assertTrue(TrackMatcher.isSameTrack("زرد", "Yellow · Espresso English", "Yellow"))
        assertTrue(TrackMatcher.isSameTrack("زرد", "اسپرسو انگلیش · Yellow", "Coldplay - Yellow"))
        assertFalse(TrackMatcher.isSameTrack("Yesterday", "The Beatles", "Yellow", "Coldplay"))
        assertFalse(TrackMatcher.isSameTrack("", "", "Yellow"))
    }

    @Test
    fun `version tags detected on target allow matching remix`() {
        val targetRemix = TrackMatcher.scoreHit(hit("Yellow (Remix)", "Coldplay", 270.0), "Yellow remix", "Coldplay", 270)
        val plain = TrackMatcher.scoreHit(hit("Yellow", "Coldplay", 269.0), "Yellow remix", "Coldplay", 270)
        assertTrue(targetRemix > plain)
    }

    @Test
    fun `all repository playback contracts hold`() {
        assertTrue(LyricsRepository.matchesPlayback("زرد", "Yellow · Espresso English", "Yellow"))
        assertTrue(LyricsRepository.matchesPlayback("Yellow (Live in Buenos Aires)", "Coldplay", "Yellow"))
        assertTrue(LyricsRepository.matchesPlayback("Yellow", "Coldplay", "Yellow - Remastered 2021"))
        assertTrue(!LyricsRepository.matchesPlayback("Yesterday", "The Beatles", "Yellow"))
        assertTrue(!LyricsRepository.matchesPlayback("", "", "Yellow"))
        assertTrue(LyricsRepository.matchesPlayback("Yellow", "Coldplay", "Coldplay - Yellow"))
        assertTrue(LyricsRepository.matchesPlayback("زرد", "اسپرسو انگلیش · Yellow", "Coldplay - Yellow"))
    }
}
