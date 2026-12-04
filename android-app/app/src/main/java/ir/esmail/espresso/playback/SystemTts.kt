package ir.esmail.espresso.playback

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.Locale

/**
 * Uses the device's own speech engine (Google TTS on most phones). Its neural voices sound far
 * more natural than a small bundled model and add ZERO bytes to the APK.
 *
 * Accent (5.5.0): `setLanguage(Locale.UK)` only asks for the *closest* voice, so the accent is
 * pinned by picking a `Voice` whose locale is exactly `en-GB` / `en-US` after `onVoicesChanged`.
 * When the engine has no such voice we still speak with whatever English it has, and [accentMatched]
 * tells the settings screen the truth.
 */
class SystemTts(context: Context) {

    private val ready = CompletableDeferred<Boolean>()
    private val tts: TextToSpeech

    @Volatile
    private var available = false

    @Volatile
    private var currentAccent: String = "us"

    /** False when the engine could not offer the requested accent (user was warned in Settings). */
    @Volatile
    var accentMatched: Boolean = true
        private set

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val language = tts.setLanguage(Locale.US)
                available = language == TextToSpeech.LANG_AVAILABLE ||
                    language == TextToSpeech.LANG_COUNTRY_AVAILABLE ||
                    language == TextToSpeech.LANG_COUNTRY_VAR_AVAILABLE
            }
            ready.complete(available)
        }
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) { pending[utteranceId]?.complete(true) }
            override fun onError(utteranceId: String?) { pending[utteranceId]?.complete(false) }
        })
    }

    private val pending = java.util.concurrent.ConcurrentHashMap<String, CompletableDeferred<Boolean>>()

    /** Switches between "us" and "gb" by selecting an exact-locale system voice when one exists. */
    fun setAccent(accent: String) {
        if (accent == currentAccent && voicesChosen) return
        currentAccent = accent
        voicesChosen = false
        applyAccent()
    }

    @Volatile
    private var voicesChosen = false

    private fun applyAccent() {
        if (!available) return
        val want = when (currentAccent) {
            "gb" -> "en-GB"
            else -> "en-US"
        }
        val locale = Locale.forLanguageTag(want)
        runCatching {
            val voices = tts.voices.orEmpty()
            val exact = voices.filter { it.locale == locale && !it.isNetworkConnectionRequired }
                .ifEmpty { voices.filter { it.locale == locale } }
                .ifEmpty { voices.filter { it.locale.language == "en" && it.locale.country.equals(if (currentAccent == "gb") "GB" else "US", ignoreCase = true) } }
            if (exact.isNotEmpty()) {
                // Prefer a high-quality (neural) voice when the engine exposes quality.
                val chosen = exact.sortedByDescending { it.quality }.first()
                tts.voice = chosen
                accentMatched = true
            } else {
                tts.language = locale
                accentMatched = false
            }
            voicesChosen = true
        }.onFailure {
            tts.language = locale
            accentMatched = false
            voicesChosen = true
        }
    }

    suspend fun isAvailable(): Boolean = withTimeoutOrNull(3_000) { ready.await() } ?: false

    suspend fun isAccentMatched(): Boolean = isAvailable() && accentMatched

    /** Synthesizes text to a WAV file. Returns false if the engine cannot do it. */
    suspend fun synthesize(text: String, file: File): Boolean = withContext(Dispatchers.IO) {
        if (!isAvailable()) return@withContext false
        if (!voicesChosen) applyAccent()
        val id = "espresso-${System.nanoTime()}"
        val done = CompletableDeferred<Boolean>()
        pending[id] = done
        val params = hashMapOf(
            TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID to id,
        )
        @Suppress("DEPRECATION")
        val result = tts.synthesizeToFile(text, params, file.absolutePath)
        if (result != TextToSpeech.SUCCESS) {
            pending.remove(id)
            return@withContext false
        }
        val ok = withTimeoutOrNull(20_000) { done.await() } ?: false
        pending.remove(id)
        ok && file.exists() && file.length() > 1_024L
    }

    fun shutdown() {
        runCatching { tts.shutdown() }
    }
}
