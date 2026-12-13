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
        for (engine in engines) {
            try {
                return engine.translate(text, tone)
            } catch (e: Exception) {
                errors += engine.name to e
            }
        }
        throw AllFailed(errors)
    }

    companion object {
        fun from(settings: Settings): EngineChain {
            val engines = mutableListOf<Engine>()
            settings.geminiKey.takeIf { it.isNotBlank() }?.let { engines += GeminiEngine(it) }
            settings.groqKey.takeIf { it.isNotBlank() }?.let { engines += GroqEngine(it) }
            engines += GoogleEngine()
            return EngineChain(engines)
        }
    }
}
