package ir.esmail.espresso.data

import kotlinx.serialization.Serializable

/**
 * A branching role-play scenario (architecture 3 of the AI-conversation feasibility doc).
 *
 * The learner picks (or says) a reply at each node; every reply has feedback and leads to the next
 * node. No server, no live model: the conversation is authored, the speech recognition and the
 * pronunciation scoring are the ones already on the device.
 */
@Serializable
data class Scenario(
    val id: String,
    val title: String,
    val titleFa: String,
    val settingFa: String,
    val goalFa: String,
    val cefr: String,
    val accent: String,
    val topics: List<String> = emptyList(),
    val nodes: List<ScenarioNode>,
)

@Serializable
data class ScenarioNode(
    val id: String,
    /** What the other person says (English), shown and spoken aloud. */
    val line: String,
    val lineFa: String = "",
    /** Optional coaching hint before the learner answers. */
    val hintFa: String = "",
    val options: List<ScenarioOption>,
    val endFa: String = "",
)

@Serializable
data class ScenarioOption(
    val id: String,
    /** The learner's reply (English). */
    val say: String,
    val sayFa: String = "",
    val correct: Boolean,
    val feedbackFa: String,
    val next: String,
)
