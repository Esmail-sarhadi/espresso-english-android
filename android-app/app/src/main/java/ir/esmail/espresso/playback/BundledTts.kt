package ir.esmail.espresso.playback

import android.content.Context
import android.util.Log
import com.github.csukuangfj.piper.phonemize.piperPhonemizeInitialize
import com.github.csukuangfj.piper.phonemize.piperPhonemizeText
import com.k2fsa.sherpa.onnx.GeneratedAudio
import com.k2fsa.sherpa.onnx.GenerationConfig
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig

/**
 * On-device neural TTS. The Piper voice and the sherpa-onnx runtime are both bundled with the
 * APK, so synthesis never needs a network connection or pre-installed system voice data.
 *
 * Important: this model was trained with the espeak voice `en-us`. `OfflineTts.lang()` reports
 * the BCP-47 language `en_US`, which espeak-ng does not understand — passing it to the
 * phonemizer produced zero phonemes and therefore zero audio samples (the v3 bug). We always
 * phonemize with the model's espeak voice, never with [OfflineTts.lang].
 */
class BundledTts(private val context: Context, private val voiceDir: String = DEFAULT_VOICE_DIR) {

    private companion object {
        const val TAG = "BundledTts"
        const val DEFAULT_VOICE_DIR = "tts/voice"
        // Keep each synthesis call small: piper splits on punctuation, and very long blobs can
        // exhaust the native buffer. Segments are synthesized separately and joined by TtsCache.
        const val MAX_CHARS_PER_CHUNK = 320
        val WHITESPACE = Regex("\\s+")
    }

    private val modelFile: String get() = "$voiceDir/${voiceConfig.model}"
    private val tokensFile: String get() = "$voiceDir/${voiceConfig.tokens}"
    private val dataDir: String get() = "$voiceDir/${voiceConfig.dataDir}"

    /** The espeak voice this Piper model expects, read from the model's `.onnx.json`. */
    private val phonemizeVoice: String get() = voiceConfig.espeakVoice

    private val voiceConfig: VoiceConfig by lazy { readVoiceConfig(voiceDir) }

    private var tts: OfflineTts? = null
    private val lock = Any()

    val ready: Boolean get() = tts != null

    private fun ensure(): OfflineTts = synchronized(lock) {
        tts?.let { return@synchronized it }
        // The piper-phonemize AAR ships its own 17 MB copy of espeak-ng-data in assets/, which
        // would be merged into our APK. We already bundle the identical data under the voice dir,
        // so pre-seed filesDir/espeak-ng-data from our copy: the library then skips its own
        // extraction path entirely and we can exclude the duplicate at packaging time.
        seedEspeakData()
        val initResult = piperPhonemizeInitialize(context.applicationContext)
        Log.i(TAG, "piper espeak init result=$initResult")
        val vits = OfflineTtsVitsModelConfig(
            model = modelFile,
            lexicon = "",
            tokens = tokensFile,
            // sherpa-onnx >= 2.0 ignores dataDir and takes piper_phonemize codepoints instead.
            dataDir = "",
            dictDir = "",
            noiseScale = 0.667f,
            noiseScaleW = 0.8f,
            lengthScale = 1f,
        )
        val model = OfflineTtsModelConfig(
            vits = vits,
            numThreads = 2,
            debug = false,
            provider = "cpu",
        )
        val config = OfflineTtsConfig(
            model = model,
            ruleFsts = "",
            ruleFars = "",
            maxNumSentences = 1,
            silenceScale = 0.2f,
        )
        OfflineTts(context.assets, config).also {
            tts = it
            Log.i(TAG, "offline voice ready: lang=${it.lang()} @ ${it.sampleRate()} Hz")
        }
    }

    private data class VoiceConfig(
        val model: String,
        val tokens: String,
        val dataDir: String,
        val espeakVoice: String,
    )

    /** Reads `<voiceDir>/voice.json` (manifest for one bundled voice), with sane defaults. */
    private fun readVoiceConfig(dir: String): VoiceConfig {
        val json = org.json.JSONObject(
            runCatching {
                context.assets.open("$dir/voice.json").bufferedReader().use { it.readText() }
            }.getOrElse {
                Log.w(TAG, "voice.json missing in $dir; falling back to lessac defaults")
                "{}"
            },
        )
        return VoiceConfig(
            model = json.optString("model", "en_US-lessac-medium.onnx"),
            tokens = json.optString("tokens", "tokens.txt"),
            dataDir = json.optString("dataDir", "espeak-ng-data"),
            espeakVoice = json.optString("espeakVoice", "en-us"),
        )
    }

    /**
     * Copies our bundled espeak data into the location piper-phonemize expects.
     *
     * The walk is recursive (see [AssetTreeCopier]): `assets.list()` returns the `lang` and
     * `voices` sub-directories next to the `*_dict` files, and the old flat copy threw on the
     * first directory, so nothing was ever copied and the phonemizer never initialised.
     */
    private fun seedEspeakData() {
        val target = java.io.File(context.applicationContext.filesDir, "espeak-ng-data")
        val marker = java.io.File(target, "en_dict")
        if (marker.exists() && marker.length() > 0L &&
            java.io.File(target, "voices").isDirectory &&
            java.io.File(target, "lang").isDirectory
        ) {
            return
        }
        // A half-seeded tree from an older build must not be merged with; start clean.
        target.deleteRecursively()
        try {
            val result = AssetTreeCopier.copy(AssetManagerSource(context.assets), dataDir, target)
            Log.i(TAG, "seeded espeak data (${result.filesCopied} files, ${result.dirsCreated} dirs)")
        } catch (error: Throwable) {
            Log.w(TAG, "espeak seed failed", error)
        }
    }

    private class AssetManagerSource(private val assets: android.content.res.AssetManager) :
        AssetTreeCopier.Source {
        override fun list(path: String): Array<String>? = runCatching { assets.list(path) }.getOrNull()
        override fun open(path: String): java.io.InputStream = assets.open(path)
    }

    val sampleRate: Int get() = ensure().sampleRate()

    /** Synthesizes one short piece of text into PCM samples. Called off the main thread. */
    fun synthesize(text: String, speed: Float = 1f): GeneratedAudio {
        val clean = text.trim().replace(WHITESPACE, " ")
        require(clean.isNotEmpty()) { "متنی برای ساخت صوت وجود ندارد." }

        // Phonemes always come from piperPhonemizeText; if one long sentence yields none,
        // split it at a word boundary and synthesize the halves separately.
        val engine = ensure()
        val audio = synthesizeWithPhonemes(engine, clean, speed)
        if (audio != null && audio.samples.isNotEmpty()) return audio

        Log.w(TAG, "phoneme path produced no audio for: ${clean.take(80)}")
        if (clean.length > 60) {
            val mid = clean.lastIndexOf(' ', clean.length / 2).takeIf { it > 0 } ?: (clean.length / 2)
            val left = synthesize(clean.substring(0, mid), speed)
            val right = synthesize(clean.substring(mid), speed)
            return GeneratedAudio(left.samples + right.samples, left.sampleRate)
        }

        error("صوت برای «${clean.take(40)}» ساخته نشد (هیچ نمونه‌ای تولید نشد).")
    }

    private fun synthesizeWithPhonemes(
        engine: OfflineTts,
        text: String,
        speed: Float,
    ): GeneratedAudio? {
        val phonemes = piperPhonemizeText(text, phonemizeVoice) ?: return null
        val codepoints = try {
            Array(phonemes.numSentences) { i -> phonemes.getPhonemes(i) }
        } finally {
            phonemes.close()
        }
        if (codepoints.isEmpty() || codepoints.all { it.isEmpty() }) {
            Log.w(TAG, "no phonemes for: ${text.take(80)}")
            return null
        }
        val config = GenerationConfig(
            speed = speed.coerceIn(0.5f, 1.5f),
            sid = 0,
            phonemeCodepoints = codepoints,
        )
        return runCatching { engine.generateWithConfig(text = "", config = config) }.getOrElse {
            Log.w(TAG, "generateWithConfig failed", it)
            null
        }
    }

}
