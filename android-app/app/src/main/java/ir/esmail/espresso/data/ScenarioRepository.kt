package ir.esmail.espresso.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/** Loads the bundled branching scenarios from assets once. */
class ScenarioRepository(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    @Volatile
    private var cached: List<Scenario>? = null

    suspend fun all(): List<Scenario> = cached ?: withContext(Dispatchers.IO) {
        runCatching {
            json.decodeFromString<List<Scenario>>(context.assets.open("content/scenarios.json").bufferedReader().use { it.readText() })
        }.getOrElse { emptyList() }.also { cached = it }
    }
}
