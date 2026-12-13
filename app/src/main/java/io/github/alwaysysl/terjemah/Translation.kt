package io.github.alwaysysl.terjemah

enum class Tone { AUTO, FORMAL, CASUAL }

data class Note(val term: String, val meaning: String)

data class Translation(
    val from: String,
    val to: String,
    val text: String,
    val notes: List<Note>,
    val engine: String,
    /** True when the engine can follow tone instructions (LLM engines). */
    val supportsTone: Boolean,
)

interface Engine {
    val name: String
    /** Blocking call. Run it off the main thread. */
    fun translate(text: String, tone: Tone): Translation
}

/** Tries each engine in order and returns the first success. */
class EngineChain(private val engines: List<Engine>) {

    class AllFailed(val errors: List<Pair<String, Throwable>>) : Exception()

    fun translate(text: String, tone: Tone): Translation {
        val errors = mutableListOf<Pair<String, Throwable>>()
        var partial: Translation? = null
        for (engine in engines) {
            try {
                val result = engine.translate(text, tone)
                if (!looksIncomplete(text, result.text)) return result
                // An LLM sometimes drops part of the text; try the next engine, keep this as a last resort.
                if (partial == null || result.text.length > partial.text.length) partial = result
                errors += engine.name to IllegalStateException("terjemahan tidak lengkap")
            } catch (e: Exception) {
                errors += engine.name to e
            }
        }
        return partial ?: throw AllFailed(errors)
    }

    /**
     * Signs that the engine dropped part of the text: the result is under half the original length
     * (EN↔ID rarely shrinks that much), or it has at least 2 fewer sentences than the original.
     */
    private fun looksIncomplete(source: String, translated: String): Boolean {
        if (source.length < MIN_CHECK_LENGTH) return false
        if (translated.length < source.length * MIN_LENGTH_RATIO) return true
        return sentences(translated) <= sentences(source) - 2
    }

    private fun sentences(text: String) = SENTENCE_END.findAll(text).count()

    companion object {
        private const val MIN_CHECK_LENGTH = 40
        private const val MIN_LENGTH_RATIO = 0.5
        /** Sentence end: . ! ? or … optionally followed by closing quotes/brackets, then space or end. */
        private val SENTENCE_END = Regex("[.!?…]+[\"”’')\\]]*(?=\\s|$)")

        fun from(settings: Settings): EngineChain {
            val engines = mutableListOf<Engine>()
            settings.geminiKey.takeIf { it.isNotBlank() }?.let { engines += GeminiEngine(it) }
            settings.groqKey.takeIf { it.isNotBlank() }?.let { engines += GroqEngine(it) }
            engines += GoogleEngine()
            return EngineChain(engines)
        }
    }
}
