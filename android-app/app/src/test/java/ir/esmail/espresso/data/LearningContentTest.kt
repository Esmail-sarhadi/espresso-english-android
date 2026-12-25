package ir.esmail.espresso.data

import java.io.File
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class LearningContentTest {
    private val json = Json { ignoreUnknownKeys = true }
    private fun read(name: String) = File("src/main/assets/content/$name.json").readText()

    @Test fun everyPodcastHasACompleteInternalStudyPath() {
        val episodes = json.decodeFromString<List<Episode>>(read("episodes"))
        val podcasts = json.decodeFromString<List<PodcastRef>>(read("podcasts"))
        val ids = episodes.map { it.id }.toSet()
        assertEquals(29, podcasts.size)
        podcasts.forEach {
            assertEquals(it.name, 6, it.studyStepsFa.size)
            assertTrue(it.name, it.lessonIds.isNotEmpty())
            assertTrue(it.name, it.lessonIds.all(ids::contains))
        }
    }

    @Test fun newLessonsHaveTranslationsAndConsistentWordTiming() {
        val new = json.decodeFromString<List<Episode>>(read("episodes")).filter { it.source == "espresso-original" }
        assertEquals(83, new.size)
        new.forEach { episode ->
            assertTrue(episode.id, episode.segments.size >= 6)
            assertTrue(episode.id, episode.vocab.size >= 3)
            assertTrue(episode.id, episode.phrases.isNotEmpty())
            episode.segments.forEach { segment ->
                assertTrue(segment.id, segment.fa.isNotBlank())
                assertEquals(segment.text, segment.words.joinToString(" ") { it.w })
                assertTrue(segment.end > segment.start)
                assertTrue(segment.words.all { it.e > it.s && it.s >= segment.start && it.e <= segment.end })
            }
        }
    }

    @Test fun everyNewScenarioHasReachableTerminatingSteps() {
        val scenarios = json.decodeFromString<List<Scenario>>(read("scenarios"))
        val new = scenarios.filter { it.id.startsWith("practice-") }
        assertEquals(24, new.size)
        new.forEach { scenario ->
            val nodes = scenario.nodes.associateBy { it.id }
            var next = "n1"
            val visited = mutableSetOf<String>()
            while (next != "end") {
                assertTrue(scenario.id, visited.add(next))
                val node = requireNotNull(nodes[next])
                assertTrue(node.options.any { !it.correct && it.next == node.id })
                assertTrue(node.options.all { it.next == "end" || it.next in nodes })
                next = node.options.first { it.correct }.next
            }
            assertEquals(4, visited.size)
        }
    }

    @Test fun pronunciationLabContainsThirtyTargetsWithThreeUniqueSentencesEach() {
        val drills = json.decodeFromString<List<ConversationDrill>>(read("conversations"))
        val lab = drills.filter { it.topic == "pronunciation-lab" }
        assertEquals(90, lab.size)
        assertEquals(30, lab.groupBy { it.focus }.size)
        assertTrue(lab.all { it.ipa.isNotBlank() && it.contrast.isNotBlank() && it.practiceStepsFa.size == 4 })
        assertEquals(90, lab.map { it.reply }.distinct().size)
        assertEquals(drills.size, drills.map { it.id }.distinct().size)
    }
}
