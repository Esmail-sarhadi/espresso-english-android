package ir.esmail.espresso.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class MultilingualLyricsTest {
    @Test fun parsesPersianFrenchAndKoreanWithoutChangingTheText() {
        val lines = LyricsRepository.parseLines(TrackHit(plainLyrics = "سلام دنیا\nJe chante pour toi\n오늘도 노래해요"))
        assertEquals(listOf("سلام دنیا", "Je chante pour toi", "오늘도 노래해요"), lines.map { it.english })
        assertTrue(lines.none { it.isTimed })
    }

    @Test fun parsesArabicLrcWithMultipleTimestamps() {
        val lines = LyricsRepository.parseLines(TrackHit(syncedLyrics = "[00:01.50][00:04.25]يا قلبي\n[00:07.00]أغنية جديدة"))
        assertEquals(listOf(1500L, 4250L, 7000L), lines.map { it.timeMs })
        assertEquals("يا قلبي", lines[1].english)
        assertEquals(1, LyricsRepository.activeLineIndex(lines, 5000))
    }

    @Test fun identityTranslationPreservesLineIndicesAndNeedsNoNetwork() = runBlocking {
        var progress = 0
        val result = OnlineTranslator().translateLines(listOf("Bonjour", "", "Au revoir"), "fr", "fr") { done, _, _ -> progress = done }
        assertEquals(mapOf(0 to "Bonjour", 1 to "", 2 to "Au revoir"), result.getOrThrow())
        assertEquals(3, progress)
    }

    @Test fun emptyLyricsDoNotRequireNetwork() = runBlocking {
        assertTrue(OnlineTranslator().translateLines(emptyList(), "auto", "fa").getOrThrow().isEmpty())
    }

    @Test fun languageCatalogIncludesMajorScriptsAndUniqueCodes() {
        val codes = OnlineTranslator.languages.map { it.first }
        assertEquals(codes.distinct().size, codes.size)
        assertTrue(codes.containsAll(listOf("fa", "ar", "en", "fr", "tr", "de", "ru", "ja", "ko", "zh-CN", "hi", "ur")))
        assertTrue(codes.size >= 90)
        assertFalse(codes.contains("auto"))
    }

    @Test fun namesExplainAutomaticDetection() {
        assertEquals("تشخیص خودکار", OnlineTranslator.languageName("auto"))
        assertEquals("فارسی", OnlineTranslator.languageName("fa"))
    }
}
