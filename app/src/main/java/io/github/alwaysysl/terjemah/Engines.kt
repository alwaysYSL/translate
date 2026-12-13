package io.github.alwaysysl.terjemah

import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

/** Gemini via the Interactions API (v1). Free tier: about 15 requests/min, 500/day on Flash-Lite. */
class GeminiEngine(private val apiKey: String) : Engine {
    override val name = "Gemini"

    override fun translate(text: String, tone: Tone): Translation {
        val body = JSONObject()
            .put("model", MODEL)
            .put("system_instruction", Prompt.system(tone))
            .put("input", text)
            .put("store", false)
            .put("generation_config", JSONObject().put("thinking_level", "minimal").put("max_output_tokens", 2048))
            .put(
                "response_format",
                JSONObject().put("type", "text").put("mime_type", "application/json").put("schema", Prompt.schema()),
            )
        val res = JSONObject(Http.post(URL, body.toString(), mapOf("x-goog-api-key" to apiKey)))
        val out = StringBuilder()
        val steps = res.optJSONArray("steps") ?: JSONArray()
        for (i in 0 until steps.length()) {
            val step = steps.optJSONObject(i) ?: continue
            if (step.optString("type") != "model_output") continue
            val content = step.optJSONArray("content") ?: continue
            for (j in 0 until content.length()) {
                val part = content.optJSONObject(j) ?: continue
                if (part.optString("type") == "text") out.append(part.optString("text"))
            }
        }
        return Prompt.parse(out.toString(), name)
    }

    companion object {
        const val MODEL = "gemini-3.5-flash-lite"
        private const val URL = "https://generativelanguage.googleapis.com/v1/interactions"
    }
}

/** Groq, OpenAI-compatible API. Free tier: 30 requests/min, 1,000/day. */
class GroqEngine(private val apiKey: String) : Engine {
    override val name = "Groq"

    override fun translate(text: String, tone: Tone): Translation {
        val messages = JSONArray()
            .put(JSONObject().put("role", "system").put("content", Prompt.system(tone)))
            .put(JSONObject().put("role", "user").put("content", text))
        val body = JSONObject()
            .put("model", MODEL)
            .put("messages", messages)
            .put("response_format", JSONObject().put("type", "json_object"))
            .put("reasoning_effort", "low")
            .put("include_reasoning", false)
            .put("temperature", 0.5)
            .put("max_completion_tokens", 2048)
        val res = JSONObject(Http.post(URL, body.toString(), mapOf("Authorization" to "Bearer $apiKey")))
        val content = res.getJSONArray("choices").getJSONObject(0).getJSONObject("message").optString("content")
        return Prompt.parse(content, name)
    }

    companion object {
        const val MODEL = "openai/gpt-oss-120b"
        private const val URL = "https://api.groq.com/openai/v1/chat/completions"
    }
}

/** Unofficial Google Translate endpoint. No key, no notes, may be rate-limited. */
class GoogleEngine : Engine {
    override val name = "Google"

    override fun translate(text: String, tone: Tone): Translation {
        var target = LangGuess.targetFor(LangGuess.guess(text))
        var result = request(text, target)
        // If Google detected the text is already in the target language, flip direction.
        if (result.first == target) {
            target = LangGuess.targetFor(target)
            result = request(text, target)
        }
        return Translation(result.first, target, result.second, emptyList(), name, supportsTone = false)
    }

    /** Returns (detected source language, translated text). */
    private fun request(text: String, target: String): Pair<String, String> {
        val url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=$target&dt=t&q=" +
            URLEncoder.encode(text, "UTF-8")
        val json = JSONArray(Http.get(url))
        val parts = json.getJSONArray(0)
        val out = StringBuilder()
        for (i in 0 until parts.length()) {
            parts.optJSONArray(i)?.optString(0)?.takeIf { it != "null" }?.let(out::append)
        }
        val detected = json.optString(2).ifBlank { "?" }
        require(out.isNotBlank()) { "hasil kosong" }
        return detected to out.toString().trim()
    }
}
